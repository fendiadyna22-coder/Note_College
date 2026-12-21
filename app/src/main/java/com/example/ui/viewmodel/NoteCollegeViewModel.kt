package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.GoogleUserProfile
import com.example.cloud.GoogleWorkspaceSyncManager
import com.example.data.AppScreen
import com.example.data.CourseSummary
import com.example.data.LocalStorageManager
import com.example.data.MONTH_SHORT_ID
import com.example.data.NoteCollegeDatabase
import com.example.data.NoteCollegeRepository
import com.example.data.ScheduleViewMode
import com.example.data.SettingsRepository
import com.example.data.SettingsState
import com.example.data.TaskEntity
import com.example.data.todayDay
import com.example.data.todayMonth
import com.example.data.todayYear
import com.example.notifications.NotificationHelper
import com.example.widget.TodayDeadlineWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NoteCollegeUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val settings: SettingsState = SettingsState(),
    val isSyncing: Boolean = false,
    val syncStatusFeedback: String? = null,
    val localStorageFeedback: String? = null,
    val cacheClearedBanner: Boolean = false,
    val notificationFeedback: String? = null,
) {
    val homeChecklistTasks: List<TaskEntity>
        get() = tasks.sortedWith(
            compareByDescending<TaskEntity> { it.isToday }
                .thenBy { it.isDone }
                .thenBy { it.year }
                .thenBy { it.month }
                .thenBy { it.dayOfMonth }
                .thenBy { it.hour }
                .thenBy { it.minute },
        )

    val upcomingDeadlineTasks: List<TaskEntity>
        get() = tasks
            .filter { !it.isDone }
            .sortedWith(
                compareByDescending<TaskEntity> { it.isToday }
                    .thenBy { it.year }
                    .thenBy { it.month }
                    .thenBy { it.dayOfMonth }
                    .thenBy { it.hour }
                    .thenBy { it.minute },
            )

    val pendingCount: Int get() = tasks.count { !it.isDone }
    val doneCount: Int get() = tasks.count { it.isDone }
    val syncedCount: Int get() = tasks.count { it.isSynced }

    val courseSummaries: List<CourseSummary>
        get() {
            if (tasks.isEmpty()) return emptyList()
            val grouped = tasks.groupBy { it.courseCode.uppercase(Locale.getDefault()) }
            return grouped.entries.map { (_, courseTasks) ->
                val representative = courseTasks.first()
                val code = representative.courseCode
                val name = representative.courseName.ifBlank { code }
                val total = courseTasks.size
                val done = courseTasks.count { it.isDone }
                val rawProgress = if (total == 0) 0f else done.toFloat() / total.toFloat()
                val percent = (rawProgress * 100).toInt()
                val nextPending = courseTasks
                    .filter { !it.isDone }
                    .sortedWith(compareBy({ it.year }, { it.month }, { it.dayOfMonth }, { it.hour }, { it.minute }))
                    .firstOrNull()
                val subtitle = if (nextPending != null) {
                    val monthShort = MONTH_SHORT_ID.getOrElse(nextPending.month - 1) { "" }
                    val dayText = when {
                        nextPending.isToday -> "hari ini"
                        nextPending.isTomorrow -> "besok"
                        else -> "${nextPending.dayOfMonth} $monthShort"
                    }
                    "Tenggat $dayText ${nextPending.formattedTime} · $done/$total selesai"
                } else {
                    "Semua $total tugas selesai · Tersimpan lokal"
                }
                val iconKey = when {
                    code.contains("CS", ignoreCase = true) || code.contains("IF", ignoreCase = true) -> "terminal"
                    code.contains("BIO", ignoreCase = true) -> "biotech"
                    else -> "menu_book"
                }
                CourseSummary(
                    code = code,
                    name = name,
                    subtitle = subtitle,
                    progress = rawProgress,
                    percentLabel = "$percent%",
                    iconKey = iconKey,
                    totalTasks = total,
                    doneTasks = done,
                )
            }.sortedBy { it.code }
        }
}

class NoteCollegeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NoteCollegeRepository(
        taskDao = NoteCollegeDatabase.getDatabase(application).taskDao(),
        settingsRepository = SettingsRepository(application),
    )

    private var activeAccessToken: String? = null

    private val _isSyncing = MutableStateFlow(false)
    private val _syncStatusFeedback = MutableStateFlow<String?>(null)
    private val _localStorageFeedback = MutableStateFlow<String?>(null)
    private val _cacheClearedBanner = MutableStateFlow(false)
    private val _notificationFeedback = MutableStateFlow<String?>(null)

    private val _backStack = MutableStateFlow<List<AppScreen>>(
        listOf(AppScreen.Schedule(ScheduleViewMode.MONTH)),
    )
    val currentScreen: StateFlow<AppScreen> = MutableStateFlow<AppScreen>(
        AppScreen.Schedule(ScheduleViewMode.MONTH),
    ).also { flow ->
        viewModelScope.launch {
            _backStack.collect { stack ->
                flow.value = stack.lastOrNull() ?: AppScreen.Schedule(ScheduleViewMode.MONTH)
            }
        }
    }.asStateFlow()

    private val _scheduleMode = MutableStateFlow(ScheduleViewMode.MONTH)
    val scheduleMode: StateFlow<ScheduleViewMode> = _scheduleMode.asStateFlow()

    private val _selectedScheduleYear = MutableStateFlow(todayYear())
    val selectedScheduleYear: StateFlow<Int> = _selectedScheduleYear.asStateFlow()

    private val _selectedScheduleMonth = MutableStateFlow(todayMonth())
    val selectedScheduleMonth: StateFlow<Int> = _selectedScheduleMonth.asStateFlow()

    private val _selectedScheduleDay = MutableStateFlow(todayDay())
    val selectedScheduleDay: StateFlow<Int> = _selectedScheduleDay.asStateFlow()

    private val _openFilterPanelOnAllTasks = MutableStateFlow(false)
    val openFilterPanelOnAllTasks: StateFlow<Boolean> = _openFilterPanelOnAllTasks.asStateFlow()

    private val baseUiState = combine(
        repository.allTasks,
        repository.settings,
        _isSyncing,
        _syncStatusFeedback,
        _cacheClearedBanner,
    ) { tasks, settings, syncing, syncFeedback, cacheCleared ->
        NoteCollegeUiState(
            tasks = tasks,
            settings = settings,
            isSyncing = syncing,
            syncStatusFeedback = syncFeedback,
            cacheClearedBanner = cacheCleared,
        )
    }

    val uiState: StateFlow<NoteCollegeUiState> = combine(
        baseUiState,
        _notificationFeedback,
        _localStorageFeedback,
    ) { base, notifFeedback, localFeedback ->
        base.copy(
            notificationFeedback = notifFeedback,
            localStorageFeedback = localFeedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NoteCollegeUiState(),
    )

    init {
        NotificationHelper.ensureChannels(getApplication())
        viewModelScope.launch {
            refreshStorageStatsAndWidget()
        }
    }

    fun currentOAuthToken(): String? = activeAccessToken

    fun openRealCalendarOnAppLaunch() {
        _selectedScheduleYear.value = todayYear()
        _selectedScheduleMonth.value = todayMonth()
        _selectedScheduleDay.value = todayDay()
        val top = _backStack.value.lastOrNull()
        val isRootScreen = top == null ||
            top is AppScreen.Home ||
            top is AppScreen.Courses ||
            top is AppScreen.Schedule
        if (isRootScreen) {
            _scheduleMode.value = ScheduleViewMode.MONTH
            _backStack.value = listOf(AppScreen.Schedule(ScheduleViewMode.MONTH))
        }
    }

    fun navigateTo(screen: AppScreen, resetRoot: Boolean = false) {
        if (screen is AppScreen.Schedule) {
            _scheduleMode.value = screen.initialMode
        }
        _backStack.value = if (resetRoot) {
            listOf(screen)
        } else {
            val current = _backStack.value
            if (current.lastOrNull() == screen) current else current + screen
        }
    }

    fun selectDockTab(tabIndex: Int) {
        when (tabIndex) {
            0 -> navigateTo(AppScreen.Home, resetRoot = true)
            1 -> navigateTo(AppScreen.Courses, resetRoot = true)
            2 -> navigateTo(AppScreen.Schedule(_scheduleMode.value), resetRoot = true)
        }
    }

    fun openAddReminderFromWidget() {
        _backStack.value = listOf(
            AppScreen.Home,
            AppScreen.NewReminder(
                preselectedDay = todayDay(),
                preselectedMonth = todayMonth(),
                preselectedYear = todayYear(),
            ),
        )
    }

    fun openTodayDetailFromWidget() {
        _backStack.value = listOf(
            AppScreen.Home,
            AppScreen.DayDetail(
                day = todayDay(),
                month = todayMonth(),
                year = todayYear(),
            ),
        )
    }

    fun openAllTasksWithFilter(course: String? = null, expandFilters: Boolean = false) {
        _openFilterPanelOnAllTasks.value = expandFilters
        navigateTo(AppScreen.AllTasks(initialCourse = course))
    }

    fun clearOpenFilterFlag() {
        _openFilterPanelOnAllTasks.value = false
    }

    fun navigateBack(): Boolean {
        val current = _backStack.value
        return if (current.size > 1) {
            _backStack.value = current.dropLast(1)
            true
        } else {
            false
        }
    }

    fun setScheduleMode(mode: ScheduleViewMode) {
        _scheduleMode.value = mode
    }

    fun setSelectedScheduleYear(year: Int) {
        val safeYear = year.coerceIn(2000, 2100)
        _selectedScheduleYear.value = safeYear
        val maxDay = com.example.data.daysInMonth(safeYear, _selectedScheduleMonth.value)
        _selectedScheduleDay.value = _selectedScheduleDay.value.coerceIn(1, maxDay)
    }

    fun setSelectedScheduleMonth(month: Int) {
        val safeMonth = month.coerceIn(1, 12)
        _selectedScheduleMonth.value = safeMonth
        val maxDay = com.example.data.daysInMonth(_selectedScheduleYear.value, safeMonth)
        _selectedScheduleDay.value = _selectedScheduleDay.value.coerceIn(1, maxDay)
    }

    fun setSelectedScheduleDay(day: Int) {
        val maxDay = com.example.data.daysInMonth(_selectedScheduleYear.value, _selectedScheduleMonth.value)
        _selectedScheduleDay.value = day.coerceIn(1, maxDay)
    }

    fun setSelectedScheduleDate(year: Int, month: Int, day: Int) {
        val safeYear = year.coerceIn(2000, 2100)
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = com.example.data.daysInMonth(safeYear, safeMonth)
        _selectedScheduleYear.value = safeYear
        _selectedScheduleMonth.value = safeMonth
        _selectedScheduleDay.value = day.coerceIn(1, maxDay)
    }

    fun shiftScheduleMonth(deltaMonths: Int) {
        val cal = java.util.Calendar.getInstance().apply {
            set(_selectedScheduleYear.value, _selectedScheduleMonth.value - 1, 1)
            add(java.util.Calendar.MONTH, deltaMonths)
        }
        val newYear = cal.get(java.util.Calendar.YEAR)
        val newMonth = cal.get(java.util.Calendar.MONTH) + 1
        val maxDay = com.example.data.daysInMonth(newYear, newMonth)
        _selectedScheduleYear.value = newYear
        _selectedScheduleMonth.value = newMonth
        _selectedScheduleDay.value = _selectedScheduleDay.value.coerceIn(1, maxDay)
    }

    fun shiftScheduleWeek(deltaWeeks: Int) {
        val maxCurrent = com.example.data.daysInMonth(_selectedScheduleYear.value, _selectedScheduleMonth.value)
        val cal = java.util.Calendar.getInstance().apply {
            set(_selectedScheduleYear.value, _selectedScheduleMonth.value - 1, _selectedScheduleDay.value.coerceIn(1, maxCurrent))
            add(java.util.Calendar.DAY_OF_YEAR, deltaWeeks * 7)
        }
        _selectedScheduleYear.value = cal.get(java.util.Calendar.YEAR)
        _selectedScheduleMonth.value = cal.get(java.util.Calendar.MONTH) + 1
        _selectedScheduleDay.value = cal.get(java.util.Calendar.DAY_OF_MONTH)
    }

    fun jumpScheduleToToday() {
        _selectedScheduleYear.value = todayYear()
        _selectedScheduleMonth.value = todayMonth()
        _selectedScheduleDay.value = todayDay()
    }

    fun toggleTaskDone(task: TaskEntity) {
        viewModelScope.launch {
            repository.toggleDone(task)
            persistLocalSnapshotAndRefreshWidget()
        }
    }

    fun toggleTaskAlarm(task: TaskEntity) {
        val nextAlarm = !task.isAlarmEnabled
        val currentSettings = uiState.value.settings
        viewModelScope.launch {
            repository.toggleAlarm(task)
            if (nextAlarm && currentSettings.notificationsEnabled) {
                NotificationHelper.scheduleTaskReminder(
                    context = getApplication(),
                    task = task.copy(isAlarmEnabled = true),
                    leadTimeKey = currentSettings.leadTimeKey,
                    withSoundAndVibration = currentSettings.alarmEnabled,
                    postImmediateBanner = true,
                )
            } else if (!nextAlarm) {
                NotificationHelper.cancelTaskReminder(getApplication(), task.id)
            }
            persistLocalSnapshotAndRefreshWidget()
        }
    }

    fun addReminder(
        title: String,
        courseRaw: String,
        note: String,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        isImportant: Boolean,
        markerColorHex: String,
        returnToSchedule: Boolean = false,
        navigateAfterSave: Boolean = true,
    ) {
        val parts = courseRaw.trim().split("·", "-", limit = 2)
        val code = parts.firstOrNull()?.trim()?.ifBlank { "KULIAH" } ?: "KULIAH"
        val name = if (parts.size > 1) {
            parts[1].trim().ifBlank { code }
        } else {
            code
        }

        val currentSettings = uiState.value.settings
        val entity = TaskEntity(
            title = title.trim(),
            courseCode = code,
            courseName = name,
            note = note.trim().ifBlank { "Pengingat tersimpan lokal dan siap disinkronkan." },
            year = year,
            month = month,
            dayOfMonth = day,
            hour = hour,
            minute = minute,
            isDone = false,
            isAlarmEnabled = true,
            isImportant = isImportant,
            markerColorHex = markerColorHex,
            isSynced = false,
        )
        viewModelScope.launch {
            val insertedId = repository.addTask(entity)
            _selectedScheduleYear.value = year
            _selectedScheduleMonth.value = month
            _selectedScheduleDay.value = day

            if (navigateAfterSave) {
                if (returnToSchedule) {
                    _scheduleMode.value = ScheduleViewMode.DAY
                    _backStack.value = listOf(AppScreen.Schedule(ScheduleViewMode.DAY))
                } else {
                    val cleanedStack = _backStack.value.dropLastWhile {
                        it is AppScreen.NewReminder || it is AppScreen.AddOptions || it is AppScreen.DayDetail
                    }.ifEmpty { listOf(AppScreen.Home) }
                    _backStack.value = cleanedStack + AppScreen.DayDetail(
                        day = day,
                        month = month,
                        year = year,
                    )
                }
            }

            if (currentSettings.notificationsEnabled) {
                NotificationHelper.scheduleTaskReminder(
                    context = getApplication(),
                    task = entity.copy(id = insertedId),
                    leadTimeKey = currentSettings.leadTimeKey,
                    withSoundAndVibration = currentSettings.alarmEnabled,
                    postImmediateBanner = true,
                )
            }
            persistLocalSnapshotAndRefreshWidget()

            val token = activeAccessToken
            if (!token.isNullOrBlank() && currentSettings.autoBackupEnabled && !currentSettings.isOfflineMode) {
                syncWithGoogleToken(token, silent = true)
            }
        }
    }

    fun toggleOfflineMode() {
        val next = !uiState.value.settings.isOfflineMode
        viewModelScope.launch { repository.settingsRepository.setOfflineMode(next) }
    }

    fun setNotificationsEnabled(value: Boolean) {
        val alarmOn = uiState.value.settings.alarmEnabled
        viewModelScope.launch {
            repository.settingsRepository.setNotificationsEnabled(value)
            if (value) {
                val posted = NotificationHelper.showStatusOrTestNotification(
                    context = getApplication(),
                    title = "Notifikasi Tenggat Aktif",
                    body = "Note College akan mengingatkan tugas & jadwal kuliah tepat waktu.",
                    withSoundAndVibration = alarmOn,
                )
                showNotificationFeedback(
                    if (posted) {
                        "Notifikasi diaktifkan & dikirim ke bilah status"
                    } else {
                        "Aktif (izinkan notifikasi sistem untuk tampil di bilah status)"
                    },
                )
            }
        }
    }

    fun sendTestNotification() {
        val currentState = uiState.value
        val nextTask = currentState.tasks.firstOrNull { !it.isDone }
        val posted = if (nextTask != null) {
            NotificationHelper.showTaskReminderNotification(
                context = getApplication(),
                taskId = nextTask.id,
                title = "Pengingat: ${nextTask.title}",
                courseCode = nextTask.courseCode,
                timeText = nextTask.formattedTime,
                note = nextTask.note,
                withSoundAndVibration = currentState.settings.alarmEnabled,
            )
        } else {
            NotificationHelper.showStatusOrTestNotification(
                context = getApplication(),
                title = "Pengingat Kuliah Note College",
                body = "Notifikasi tenggat tugas dan jadwal kuliah berjalan normal.",
                withSoundAndVibration = currentState.settings.alarmEnabled,
            )
        }
        showNotificationFeedback(
            if (posted) "Notifikasi berhasil ditampilkan di bilah status!" else "Izin notifikasi belum aktif di perangkat.",
        )
    }

    private fun showNotificationFeedback(message: String) {
        viewModelScope.launch {
            _notificationFeedback.value = message
            delay(2600)
            _notificationFeedback.value = null
        }
    }

    private fun showLocalFeedback(message: String) {
        viewModelScope.launch {
            _localStorageFeedback.value = message
            delay(2800)
            _localStorageFeedback.value = null
        }
    }

    private fun showSyncFeedbackTemporary(message: String) {
        viewModelScope.launch {
            _syncStatusFeedback.value = message
            delay(2600)
            _syncStatusFeedback.value = null
        }
    }

    fun setAlarmEnabled(value: Boolean) {
        viewModelScope.launch { repository.settingsRepository.setAlarmEnabled(value) }
    }

    fun setLeadTime(value: String) {
        viewModelScope.launch { repository.settingsRepository.setLeadTime(value) }
    }

    fun setOfflineCacheEnabled(value: Boolean) {
        viewModelScope.launch { repository.settingsRepository.setOfflineCacheEnabled(value) }
    }

    fun setWifiOnlySync(value: Boolean) {
        viewModelScope.launch { repository.settingsRepository.setWifiOnlySync(value) }
    }

    fun setBackupMediaEnabled(value: Boolean) {
        viewModelScope.launch { repository.settingsRepository.setBackupMediaEnabled(value) }
    }

    fun setAutoBackupEnabled(value: Boolean) {
        viewModelScope.launch { repository.settingsRepository.setAutoBackupEnabled(value) }
    }

    fun setSyncCalendarEnabled(value: Boolean) {
        viewModelScope.launch { repository.settingsRepository.setSyncCalendarEnabled(value) }
    }

    fun onGoogleAuthFailed(message: String) {
        showSyncFeedbackTemporary(message)
    }

    fun onGoogleAuthorized(profile: GoogleUserProfile, runSyncImmediately: Boolean = true) {
        activeAccessToken = profile.accessToken
        viewModelScope.launch {
            repository.settingsRepository.setGoogleAccountConnected(
                email = profile.email,
                displayName = profile.displayName,
            )
            if (runSyncImmediately) {
                syncWithGoogleToken(profile.accessToken)
            } else {
                showSyncFeedbackTemporary("Akun Google terhubung (${profile.email})")
            }
        }
    }

    fun syncWithGoogleToken(accessToken: String, silent: Boolean = false) {
        if (_isSyncing.value) return
        activeAccessToken = accessToken
        viewModelScope.launch {
            _isSyncing.value = true
            if (!silent) {
                _syncStatusFeedback.value = "Menyinkronkan Drive & Kalender..."
            }
            val currentTasks = withContext(Dispatchers.IO) { repository.getAllTasksSync() }
            val syncCal = uiState.value.settings.syncCalendarEnabled || uiState.value.settings.gcalAuthorized
            val result = GoogleWorkspaceSyncManager.syncTasksToDriveAndCalendar(
                accessToken = accessToken,
                tasks = currentTasks,
                syncCalendar = syncCal,
            )
            result.onSuccess { report ->
                val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
                val stamp = "Baru saja, ${formatter.format(Date())} WIB"
                repository.syncAllTasks(stamp)
                report.driveQuotaLabel?.takeIf { it.isNotBlank() }?.let { quota ->
                    repository.settingsRepository.setDriveQuotaLabel(quota)
                }
                persistLocalSnapshotAndRefreshWidget()
                _isSyncing.value = false
                if (!silent) {
                    val calMsg = if (syncCal) " & ${report.calendarEventsSynced} ke Kalender" else ""
                    showSyncFeedbackTemporary("Drive tersinkron$calMsg")
                }
            }.onFailure { err ->
                _isSyncing.value = false
                showSyncFeedbackTemporary(err.localizedMessage ?: "Gagal sinkronisasi Google")
            }
        }
    }

    fun restoreFromDriveWithToken(accessToken: String) {
        if (_isSyncing.value) return
        activeAccessToken = accessToken
        viewModelScope.launch {
            _isSyncing.value = true
            _syncStatusFeedback.value = "Memulihkan dari Drive..."
            val result = GoogleWorkspaceSyncManager.restoreTasksFromDrive(accessToken)
            result.onSuccess { restoredTasks ->
                repository.replaceAllTasks(restoredTasks.map { it.copy(isSynced = true) })
                val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
                repository.settingsRepository.setLastSyncTime("Dipulihkan, ${formatter.format(Date())} WIB")
                persistLocalSnapshotAndRefreshWidget()
                _isSyncing.value = false
                showSyncFeedbackTemporary("${restoredTasks.size} tugas dipulihkan dari Drive")
            }.onFailure { err ->
                _isSyncing.value = false
                showSyncFeedbackTemporary(err.localizedMessage ?: "Gagal memulihkan dari Drive")
            }
        }
    }

    fun disconnectGoogleAccount() {
        val token = activeAccessToken
        activeAccessToken = null
        viewModelScope.launch {
            GoogleWorkspaceSyncManager.clearLocalCredentials(getApplication(), token)
            repository.settingsRepository.disconnectGoogleAccount()
            showSyncFeedbackTemporary("Koneksi akun Google diputus")
        }
    }

    fun saveSnapshotToPhoneStorage() {
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) {
                val tasks = repository.getAllTasksSync()
                LocalStorageManager.saveBackupToAppStorage(getApplication(), tasks)
            }
            repository.settingsRepository.setCacheSize(info.totalSizeLabel)
            repository.settingsRepository.setLocalBackupPathLabel(info.filePathLabel)
            showLocalFeedback("Tersimpan ke penyimpanan HP (${info.taskCount} tugas · ${info.totalSizeLabel})")
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val tasks = repository.getAllTasksSync()
                LocalStorageManager.exportBackupToUri(getApplication(), uri, tasks)
            }
            result.onSuccess { count ->
                showLocalFeedback("Diekspor $count tugas ke file lokal HP (.json)")
            }.onFailure { err ->
                showLocalFeedback(err.localizedMessage ?: "Gagal mengekspor cadangan.")
            }
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                LocalStorageManager.importBackupFromUri(getApplication(), uri)
            }
            result.onSuccess { imported ->
                if (imported.isEmpty()) {
                    showLocalFeedback("Berkas cadangan kosong atau tidak valid.")
                } else {
                    repository.insertAllTasks(imported)
                    persistLocalSnapshotAndRefreshWidget()
                    showLocalFeedback("${imported.size} tugas dipulihkan dari penyimpanan HP")
                }
            }.onFailure { err ->
                showLocalFeedback(err.localizedMessage ?: "Gagal membaca berkas cadangan.")
            }
        }
    }

    fun clearTempCacheAndResetLocalIfRequested(clearTasks: Boolean = false) {
        viewModelScope.launch {
            if (clearTasks) {
                repository.clearAllTasks()
            }
            val sizeLabel = withContext(Dispatchers.IO) {
                LocalStorageManager.clearLocalBackupFiles(getApplication())
            }
            repository.settingsRepository.setCacheSize(sizeLabel)
            TodayDeadlineWidgetProvider.refreshAllWidgets(getApplication())
            _cacheClearedBanner.value = true
            delay(1800)
            _cacheClearedBanner.value = false
        }
    }

    private suspend fun persistLocalSnapshotAndRefreshWidget() {
        val info = withContext(Dispatchers.IO) {
            val tasks = repository.getAllTasksSync()
            if (tasks.isEmpty()) {
                LocalStorageManager.clearLocalBackupFiles(getApplication())
                val sizeLabel = LocalStorageManager.computeLocalStorageSizeLabel(getApplication())
                "Dokumen Aplikasi/NoteCollege_Backup.json" to sizeLabel
            } else {
                val snapshot = LocalStorageManager.saveBackupToAppStorage(getApplication(), tasks)
                snapshot.filePathLabel to snapshot.totalSizeLabel
            }
        }
        repository.settingsRepository.setLocalBackupPathLabel(info.first)
        repository.settingsRepository.setCacheSize(info.second)
        TodayDeadlineWidgetProvider.refreshAllWidgets(getApplication())
    }

    private suspend fun refreshStorageStatsAndWidget() {
        val sizeLabel = withContext(Dispatchers.IO) {
            LocalStorageManager.computeLocalStorageSizeLabel(getApplication())
        }
        repository.settingsRepository.setCacheSize(sizeLabel)
        TodayDeadlineWidgetProvider.refreshAllWidgets(getApplication())
    }
}
