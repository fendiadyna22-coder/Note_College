package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.MONTH_NAMES_ID
import com.example.data.MONTH_SHORT_ID
import com.example.data.ScheduleViewMode
import com.example.data.TaskEntity
import com.example.data.dayOfWeekNameId
import com.example.data.dayOfWeekShortLetterId
import com.example.data.daysInMonth
import com.example.data.initialsFromName
import com.example.data.leadingDaysMonFirst
import com.example.data.todayDay
import com.example.data.todayMonth
import com.example.data.todayYear
import com.example.ui.components.AvatarBadge
import com.example.ui.components.CircularTaskProgressRing
import com.example.ui.components.PeriodProgressCard
import com.example.ui.components.neuDark
import com.example.ui.components.neuInset
import com.example.ui.components.neuRaised
import com.example.ui.components.neuRaisedSm
import com.example.ui.theme.MarkerBlue
import com.example.ui.theme.MarkerCharcoal
import com.example.ui.theme.MarkerGreen
import com.example.ui.theme.MarkerPurple
import com.example.ui.theme.MarkerRed
import com.example.ui.viewmodel.NoteCollegeUiState
import java.util.Calendar

private fun markerColorOrNull(hex: String): Color? = when (hex.uppercase()) {
    "#2B2F3A" -> MarkerCharcoal
    "#3B5998" -> MarkerBlue
    "#B91C1C" -> MarkerRed
    "#15803D" -> MarkerGreen
    "#6D28D9" -> MarkerPurple
    else -> null
}

private fun resolveTaskAccentColor(task: TaskEntity): Color? {
    return markerColorOrNull(task.markerColorHex) ?: if (task.isImportant) MarkerRed else null
}

private fun resolveDayPrimaryColor(dayTasks: List<TaskEntity>): Color? {
    val importantColored = dayTasks.firstOrNull { it.isImportant }?.let { resolveTaskAccentColor(it) }
    if (importantColored != null) return importantColored
    return dayTasks.firstNotNullOfOrNull { resolveTaskAccentColor(it) }
}

private data class WeekDayEntry(
    val year: Int,
    val month: Int,
    val day: Int,
    val shortLetter: String,
)

private fun currentWeekDates(year: Int, month: Int, anchorDay: Int): List<WeekDayEntry> {
    val cal = Calendar.getInstance().apply {
        set(year, (month - 1).coerceIn(0, 11), anchorDay.coerceIn(1, daysInMonth(year, month)))
    }
    val offsetFromMonday = when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        Calendar.SUNDAY -> 6
        else -> 0
    }
    cal.add(Calendar.DAY_OF_YEAR, -offsetFromMonday)
    return List(7) {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val entry = WeekDayEntry(
            year = y,
            month = m,
            day = d,
            shortLetter = dayOfWeekShortLetterId(y, m, d),
        )
        cal.add(Calendar.DAY_OF_YEAR, 1)
        entry
    }
}

@Composable
fun ScheduleScreen(
    uiState: NoteCollegeUiState,
    activeMode: ScheduleViewMode,
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    onSelectMode: (ScheduleViewMode) -> Unit,
    onSelectYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
    onSelectDay: (Int) -> Unit,
    onSelectDate: (day: Int, month: Int, year: Int) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onOpenDayDetail: (day: Int, month: Int, year: Int) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenAddReminder: (day: Int, month: Int, year: Int) -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val yearNow = todayYear()
    val monthNow = todayMonth()
    val dayNow = todayDay()
    val dayNameNow = dayOfWeekNameId(yearNow, monthNow, dayNow)
    val todayHeader = "$dayNameNow, $dayNow ${MONTH_NAMES_ID.getOrElse(monthNow - 1) { "" }} $yearNow"
    val isViewingToday = selectedYear == yearNow && selectedMonth == monthNow && selectedDay == dayNow
    val avatarInitials = initialsFromName(uiState.settings.googleAccountName)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // App Header with Live Real Date + Quick Jump to Today
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Note College",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = todayHeader,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Kalender & Jadwal",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!isViewingToday) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .neuRaisedSm(cornerRadius = 50.dp)
                                    .clickable(role = Role.Button, onClick = onJumpToToday)
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("jump_to_today_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Hari Ini",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }
                AvatarBadge(initials = avatarInitials, onClick = onOpenAccount)
            }
        }

        // 4-Way Neumorphic Inset View Switcher: Tahun / Bulan / Minggu / Harian
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuInset(cornerRadius = 50.dp)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ScheduleViewMode.entries.forEach { mode ->
                    val isSelected = mode == activeMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .then(
                                if (isSelected) {
                                    Modifier.neuDark(cornerRadius = 50.dp, fillColor = MaterialTheme.colorScheme.primary)
                                } else {
                                    Modifier.clip(CircleShape)
                                },
                            )
                            .clickable(role = Role.Tab) { onSelectMode(mode) }
                            .padding(vertical = 10.dp)
                            .testTag("schedule_tab_${mode.name}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Switchable Schedule Content
        item {
            AnimatedContent(
                targetState = activeMode,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val offsetSpring = spring<IntOffset>(
                        dampingRatio = 0.88f,
                        stiffness = 440f,
                    )
                    val fadeInSpec = tween<Float>(durationMillis = 160)
                    val fadeOutSpec = tween<Float>(durationMillis = 120)
                    if (forward) {
                        (slideInHorizontally(offsetSpring) { it / 2 } + fadeIn(fadeInSpec)) togetherWith
                            (slideOutHorizontally(offsetSpring) { -it / 4 } + fadeOut(fadeOutSpec))
                    } else {
                        (slideInHorizontally(offsetSpring) { -it / 2 } + fadeIn(fadeInSpec)) togetherWith
                            (slideOutHorizontally(offsetSpring) { it / 4 } + fadeOut(fadeOutSpec))
                    }
                },
                label = "schedule_mode_content",
            ) { mode ->
                when (mode) {
                    ScheduleViewMode.DAY -> DayScheduleView(
                        tasks = uiState.tasks,
                        year = selectedYear,
                        month = selectedMonth,
                        selectedDay = selectedDay,
                        onSelectDate = onSelectDate,
                        onShiftWeek = onShiftWeek,
                        onOpenDayDetail = onOpenDayDetail,
                        onOpenAddReminder = onOpenAddReminder,
                        onToggleTaskDone = onToggleTaskDone,
                    )
                    ScheduleViewMode.WEEK -> WeekScheduleView(
                        tasks = uiState.tasks,
                        year = selectedYear,
                        month = selectedMonth,
                        anchorDay = selectedDay,
                        onShiftWeek = onShiftWeek,
                        onOpenDayDetail = onOpenDayDetail,
                        onOpenAddReminder = { onOpenAddReminder(selectedDay, selectedMonth, selectedYear) },
                    )
                    ScheduleViewMode.MONTH -> MonthScheduleView(
                        tasks = uiState.tasks,
                        year = selectedYear,
                        month = selectedMonth,
                        selectedDay = selectedDay,
                        onShiftMonth = onShiftMonth,
                        onSelectDay = onSelectDay,
                        onSelectDate = onSelectDate,
                        onOpenDayDetail = { d -> onOpenDayDetail(d, selectedMonth, selectedYear) },
                    )
                    ScheduleViewMode.YEAR -> YearScheduleView(
                        tasks = uiState.tasks,
                        year = selectedYear,
                        selectedMonth = selectedMonth,
                        driveConnected = uiState.settings.driveConnected,
                        onSelectYear = onSelectYear,
                        onSelectMonthAndOpen = { m ->
                            onSelectMonth(m)
                            onSelectMode(ScheduleViewMode.MONTH)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DayScheduleView(
    tasks: List<TaskEntity>,
    year: Int,
    month: Int,
    selectedDay: Int,
    onSelectDate: (day: Int, month: Int, year: Int) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onOpenDayDetail: (day: Int, month: Int, year: Int) -> Unit,
    onOpenAddReminder: (day: Int, month: Int, year: Int) -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit,
) {
    val weekEntries = currentWeekDates(year, month, selectedDay)
    val dayTasks = tasks
        .filter { it.year == year && it.month == month && it.dayOfMonth == selectedDay }
        .sortedWith(compareBy({ it.hour }, { it.minute }))
    val dayDoneCount = dayTasks.count { it.isDone }
    val selectedMonthName = MONTH_NAMES_ID.getOrElse(month - 1) { "" }
    val selectedDayName = dayOfWeekNameId(year, month, selectedDay)

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        // Week Strip Navigation Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(role = Role.Button) { onShiftWeek(-1) }
                    .semantics { contentDescription = "Minggu sebelumnya" }
                    .testTag("day_week_prev_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .neuRaisedSm(cornerRadius = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChevronLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Text(
                text = "$selectedDayName, $selectedDay $selectedMonthName $year",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(role = Role.Button) { onShiftWeek(1) }
                    .semantics { contentDescription = "Minggu berikutnya" }
                    .testTag("day_week_next_btn"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .neuRaisedSm(cornerRadius = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // 7-Day Week Strip with Color Marker Dots
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            weekEntries.forEach { entry ->
                val isSelected = entry.day == selectedDay && entry.month == month && entry.year == year
                val entryTasks = tasks.filter {
                    it.year == entry.year && it.month == entry.month && it.dayOfMonth == entry.day
                }
                val entryColors = entryTasks.mapNotNull { resolveTaskAccentColor(it) }.distinct()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .then(
                            if (isSelected) {
                                Modifier.neuDark(cornerRadius = 18.dp, fillColor = MaterialTheme.colorScheme.primary)
                            } else {
                                Modifier.neuRaisedSm(cornerRadius = 18.dp)
                            },
                        )
                        .clickable(role = Role.Button) {
                            onSelectDate(entry.day, entry.month, entry.year)
                        }
                        .padding(vertical = 8.dp)
                        .testTag("week_strip_day_${entry.day}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${entry.day}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    Text(
                        text = entry.shortLetter,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    if (entryColors.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            entryColors.take(3).forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else color),
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.height(5.dp))
                    }
                }
            }
        }

        // Daily Circular Progress Card
        PeriodProgressCard(
            title = "Progres Tugas Harian",
            doneCount = dayDoneCount,
            totalCount = dayTasks.size,
            emptySubtitle = "Belum ada tugas untuk tanggal ini",
            testTag = "daily_progress_card",
        )

        if (dayTasks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 24.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .neuInset(cornerRadius = 23.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.EventAvailable,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                val monthShort = MONTH_SHORT_ID.getOrElse(month - 1) { "" }
                Text(
                    text = "Belum Ada Jadwal ($selectedDay $monthShort)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Tambahkan pengingat tugas atau jadwal kuliah untuk tanggal ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier
                        .neuDark(cornerRadius = 50.dp, fillColor = MaterialTheme.colorScheme.primary)
                        .clickable(role = Role.Button) { onOpenAddReminder(selectedDay, month, year) }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("schedule_day_empty_add_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Tambah Pengingat",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        } else {
            val focalTask = dayTasks.first()
            val remainingTasks = dayTasks.drop(1)
            val focalAccent = resolveTaskAccentColor(focalTask) ?: MaterialTheme.colorScheme.primary

            Column(modifier = Modifier.fillMaxWidth()) {
                // Focal Card on Rail
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                ) {
                    TimelineRailColumn(
                        isFilled = true,
                        isLast = remainingTasks.isEmpty(),
                        accentColor = focalAccent,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (remainingTasks.isEmpty()) 4.dp else 20.dp)
                            .neuDark(cornerRadius = 24.dp, fillColor = focalAccent)
                            .clickable(role = Role.Button) {
                                onOpenDayDetail(focalTask.dayOfMonth, focalTask.month, focalTask.year)
                            }
                            .padding(16.dp)
                            .testTag("schedule_urgent_card"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (focalTask.isImportant) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Tugas Penting",
                                        tint = Color(0xFFFDE047),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = focalTask.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = focalTask.formattedTimeDot,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.86f),
                            )
                        }
                        Text(
                            text = "${focalTask.courseCode} · ${focalTask.note}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = buildString {
                                    if (focalTask.isImportant) append("Prioritas Penting · ")
                                    append(if (focalTask.isAlarmEnabled) "Alarm aktif" else "Tersimpan lokal")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f),
                            )

                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(
                                        role = Role.Checkbox,
                                        onClick = { onToggleTaskDone(focalTask) },
                                    )
                                    .semantics { contentDescription = "Tandai ${focalTask.title} selesai" }
                                    .testTag("schedule_urgent_check"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (focalTask.isDone) {
                                                MaterialTheme.colorScheme.surface
                                            } else {
                                                Color.White.copy(alpha = 0.2f)
                                            },
                                        )
                                        .border(
                                            1.dp,
                                            Color.White.copy(alpha = 0.4f),
                                            RoundedCornerShape(10.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (focalTask.isDone) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            Color.White
                                        },
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                remainingTasks.forEachIndexed { idx, task ->
                    TimelineTextItem(
                        title = task.title,
                        time = task.formattedTimeDot,
                        subtitle = "${task.courseCode} · ${task.note}",
                        isDone = task.isDone,
                        isImportant = task.isImportant,
                        accentColor = resolveTaskAccentColor(task) ?: MaterialTheme.colorScheme.primary,
                        onClick = { onOpenDayDetail(task.dayOfMonth, task.month, task.year) },
                        isLast = idx == remainingTasks.lastIndex,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineRailColumn(
    isFilled: Boolean,
    isLast: Boolean,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    Box(
        modifier = Modifier
            .width(20.dp)
            .fillMaxHeight(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .width(2.dp)
                .then(if (isLast) Modifier.height(14.dp) else Modifier.fillMaxHeight())
                .background(accentColor.copy(alpha = 0.7f)),
        )
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(
                    if (isFilled) accentColor else MaterialTheme.colorScheme.surface,
                )
                .border(
                    width = 2.dp,
                    color = if (isFilled) MaterialTheme.colorScheme.surface else accentColor,
                    shape = CircleShape,
                ),
        )
    }
}

@Composable
private fun TimelineTextItem(
    title: String,
    time: String,
    subtitle: String,
    isDone: Boolean,
    isImportant: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    isLast: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        TimelineRailColumn(isFilled = false, isLast = isLast, accentColor = accentColor)
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 4.dp else 22.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(accentColor),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isImportant) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MarkerRed.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "Penting",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MarkerRed,
                            )
                        }
                    }
                }
                Text(
                    text = time,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WeekScheduleView(
    tasks: List<TaskEntity>,
    year: Int,
    month: Int,
    anchorDay: Int,
    onShiftWeek: (Int) -> Unit,
    onOpenDayDetail: (day: Int, month: Int, year: Int) -> Unit,
    onOpenAddReminder: () -> Unit,
) {
    val weekEntries = currentWeekDates(year, month, anchorDay)
    val first = weekEntries.first()
    val last = weekEntries.last()
    val firstMonthShort = MONTH_SHORT_ID.getOrElse(first.month - 1) { "" }
    val lastMonthShort = MONTH_SHORT_ID.getOrElse(last.month - 1) { "" }
    val rangeLabel = if (first.month == last.month) {
        "${first.day} – ${last.day} $lastMonthShort ${last.year}"
    } else {
        "${first.day} $firstMonthShort – ${last.day} $lastMonthShort ${last.year}"
    }

    val weekDaySet = weekEntries.map { Triple(it.year, it.month, it.day) }.toSet()
    val weekTasks = tasks
        .filter { Triple(it.year, it.month, it.dayOfMonth) in weekDaySet }
        .sortedWith(compareBy({ it.year }, { it.month }, { it.dayOfMonth }, { it.hour }, { it.minute }))
    val weekDoneCount = weekTasks.count { it.isDone }

    val groupedByDay = weekTasks.groupBy { Triple(it.year, it.month, it.dayOfMonth) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button) { onShiftWeek(-1) }
                        .semantics { contentDescription = "Minggu sebelumnya" }
                        .testTag("week_view_prev_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .neuRaisedSm(cornerRadius = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = rangeLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button) { onShiftWeek(1) }
                        .semantics { contentDescription = "Minggu berikutnya" }
                        .testTag("week_view_next_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .neuRaisedSm(cornerRadius = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Text(
                text = "${weekTasks.size} tugas",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary,
            )
        }

        // Weekly Circular Progress Card
        PeriodProgressCard(
            title = "Progres Tugas Mingguan",
            doneCount = weekDoneCount,
            totalCount = weekTasks.size,
            emptySubtitle = "Belum ada tugas pada minggu ini",
            testTag = "weekly_progress_card",
        )

        if (groupedByDay.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 24.dp)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Belum Ada Jadwal Minggu Ini",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Jadwal mingguan akan muncul setelah kamu menambahkan pengingat tugas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier
                        .neuDark(cornerRadius = 50.dp, fillColor = MaterialTheme.colorScheme.primary)
                        .clickable(role = Role.Button, onClick = onOpenAddReminder)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Tambah Pengingat",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        } else {
            groupedByDay.entries.forEach { (key, dayTasks) ->
                val (y, m, d) = key
                val dayName = dayOfWeekNameId(y, m, d)
                val mShort = MONTH_SHORT_ID.getOrElse(m - 1) { "" }
                val isToday = dayTasks.firstOrNull()?.isToday == true
                val allDone = dayTasks.all { it.isDone }
                val hasImportant = dayTasks.any { it.isImportant }
                val accentColor = resolveDayPrimaryColor(dayTasks)

                if (isToday) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuDark(
                                cornerRadius = 24.dp,
                                fillColor = accentColor ?: MaterialTheme.colorScheme.primary,
                            )
                            .clickable(role = Role.Button) { onOpenDayDetail(d, m, y) }
                            .padding(16.dp)
                            .testTag("week_card_$d"),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "$dayName, $d $mShort",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (hasImportant) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.22f))
                                            .padding(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "Penting",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .padding(horizontal = 10.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "Hari ini",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                        Text(
                            text = dayTasks.joinToString(" & ") { it.title },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = dayTasks.joinToString(" · ") { it.formattedTimeDot },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                } else {
                    WeekRaisedCard(
                        dateLabel = "$dayName, $d $mShort" + if (allDone) " · Selesai" else "",
                        timeLabel = dayTasks.first().formattedTimeDot,
                        title = dayTasks.joinToString(" & ") { it.title },
                        subtitle = dayTasks.first().note,
                        isDone = allDone,
                        hasImportant = hasImportant,
                        markerColor = accentColor,
                        onClick = { onOpenDayDetail(d, m, y) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekRaisedCard(
    dateLabel: String,
    timeLabel: String,
    title: String,
    subtitle: String,
    isDone: Boolean,
    hasImportant: Boolean,
    markerColor: Color?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 24.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (markerColor != null) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(markerColor),
                    )
                }
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (hasImportant) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MarkerRed.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "Penting",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MarkerRed,
                        )
                    }
                }
            }
            if (isDone) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Selesai",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
            ),
            color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthScheduleView(
    tasks: List<TaskEntity>,
    year: Int,
    month: Int,
    selectedDay: Int,
    onShiftMonth: (Int) -> Unit,
    onSelectDay: (Int) -> Unit,
    onSelectDate: (day: Int, month: Int, year: Int) -> Unit,
    onOpenDayDetail: (Int) -> Unit,
) {
    val monthName = MONTH_NAMES_ID.getOrElse(month - 1) { "" }
    val monthShort = MONTH_SHORT_ID.getOrElse(month - 1) { "" }
    val totalDays = daysInMonth(year, month)
    val leadingEmpty = leadingDaysMonFirst(year, month)
    val prevMonth = if (month <= 1) 12 else month - 1
    val prevYear = if (month <= 1) year - 1 else year
    val prevMonthDays = daysInMonth(prevYear, prevMonth)
    val nextMonth = if (month >= 12) 1 else month + 1
    val nextYear = if (month >= 12) year + 1 else year

    val monthTasks = tasks.filter { it.year == year && it.month == month }
    val monthDoneCount = monthTasks.count { it.isDone }
    val tasksByDay = monthTasks.groupBy { it.dayOfMonth }
    val selectedDayTasks = tasksByDay[selectedDay].orEmpty()

    val isCurrentMonth = year == todayYear() && month == todayMonth()
    val todayDayNum = todayDay()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button) { onShiftMonth(-1) }
                        .semantics { contentDescription = "Bulan sebelumnya" }
                        .testTag("month_prev_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .neuRaisedSm(cornerRadius = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = "$monthName $year",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button) { onShiftMonth(1) }
                        .semantics { contentDescription = "Bulan berikutnya" }
                        .testTag("month_next_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .neuRaisedSm(cornerRadius = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Text(
                text = "${monthTasks.size} tugas",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neuRaised(cornerRadius = 24.dp)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEachIndexed { idx, label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (idx == 6) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = if (idx == 6) MarkerRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            val totalCells = ((leadingEmpty + totalDays + 6) / 7) * 7
            for (row in 0 until totalCells / 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        when {
                            cellIndex < leadingEmpty -> {
                                val adjDay = prevMonthDays - leadingEmpty + 1 + cellIndex
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(role = Role.Button) {
                                            onSelectDate(adjDay, prevMonth, prevYear)
                                        }
                                        .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "$adjDay",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                                    )
                                }
                            }
                            cellIndex < leadingEmpty + totalDays -> {
                                val dayNum = cellIndex - leadingEmpty + 1
                                val isSelected = dayNum == selectedDay
                                val isTodayCell = isCurrentMonth && dayNum == todayDayNum
                                val isSunday = col == 6
                                val dayTasks = tasksByDay[dayNum].orEmpty()
                                val hasTask = dayTasks.isNotEmpty()
                                val hasImportant = dayTasks.any { it.isImportant }
                                val distinctColors = dayTasks.mapNotNull { resolveTaskAccentColor(it) }.distinct()
                                val primaryMarkerColor = resolveDayPrimaryColor(dayTasks)

                                val cellShape = RoundedCornerShape(12.dp)
                                val cellModifier = when {
                                    primaryMarkerColor != null && isSelected -> {
                                        val ringColor = if (primaryMarkerColor == MarkerCharcoal) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                        Modifier
                                            .clip(cellShape)
                                            .border(2.dp, ringColor, cellShape)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(primaryMarkerColor)
                                    }
                                    primaryMarkerColor != null && isTodayCell -> {
                                        Modifier
                                            .clip(cellShape)
                                            .border(2.dp, MaterialTheme.colorScheme.secondary, cellShape)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(primaryMarkerColor)
                                    }
                                    primaryMarkerColor != null -> {
                                        Modifier
                                            .clip(cellShape)
                                            .background(primaryMarkerColor)
                                    }
                                    isSelected && isTodayCell -> {
                                        Modifier
                                            .clip(cellShape)
                                            .border(2.dp, MaterialTheme.colorScheme.secondary, cellShape)
                                            .padding(2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                    }
                                    isSelected -> {
                                        Modifier.neuDark(
                                            cornerRadius = 12.dp,
                                            fillColor = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    isTodayCell -> {
                                        Modifier
                                            .clip(cellShape)
                                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f))
                                            .border(1.5.dp, MaterialTheme.colorScheme.secondary, cellShape)
                                    }
                                    hasTask -> {
                                        Modifier.neuRaisedSm(cornerRadius = 12.dp)
                                    }
                                    else -> {
                                        Modifier.clip(cellShape)
                                    }
                                }

                                val textColor = when {
                                    primaryMarkerColor != null -> Color.White
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    isTodayCell || hasTask -> MaterialTheme.colorScheme.secondary
                                    isSunday -> MarkerRed
                                    else -> MaterialTheme.colorScheme.onSurface
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .then(cellModifier)
                                        .clickable(role = Role.Button) { onSelectDay(dayNum) }
                                        .padding(vertical = 5.dp)
                                        .testTag("month_day_$dayNum"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "$dayNum",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (isSelected || hasTask || isTodayCell) {
                                                    FontWeight.Bold
                                                } else {
                                                    FontWeight.Medium
                                                },
                                            ),
                                            color = textColor,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            when {
                                                distinctColors.isNotEmpty() -> {
                                                    if (hasImportant) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Star,
                                                            contentDescription = "Prioritas Penting",
                                                            tint = Color(0xFFFDE047),
                                                            modifier = Modifier.size(6.dp),
                                                        )
                                                    }
                                                    distinctColors.take(3).forEach { c ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (primaryMarkerColor != null) Color.White else c,
                                                                ),
                                                        )
                                                    }
                                                }
                                                hasTask -> {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                if (isSelected) {
                                                                    Color.White
                                                                } else {
                                                                    MaterialTheme.colorScheme.secondary
                                                                },
                                                            ),
                                                    )
                                                }
                                                else -> Spacer(Modifier.height(4.dp))
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                val adjDay = cellIndex - (leadingEmpty + totalDays) + 1
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(role = Role.Button) {
                                            onSelectDate(adjDay, nextMonth, nextYear)
                                        }
                                        .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "$adjDay",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Priority & Date Color Legend
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuInset(cornerRadius = 16.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("calendar_priority_legend"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Legenda Warna & Prioritas",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LegendChip(
                        color = MarkerRed,
                        label = "Tugas Penting",
                        showStar = true,
                    )
                    LegendChip(color = MarkerCharcoal, label = "Biasa")
                    LegendChip(color = MarkerBlue, label = "Kuliah")
                    LegendChip(color = MarkerGreen, label = "Ringan")
                    LegendChip(color = MarkerPurple, label = "Ujian")
                    LegendOutlinedChip(
                        borderColor = MaterialTheme.colorScheme.secondary,
                        label = "Hari Ini / Tanpa Warna",
                    )
                }
            }
        }

        // Monthly Circular Progress Card
        PeriodProgressCard(
            title = "Progres Tugas Bulanan",
            doneCount = monthDoneCount,
            totalCount = monthTasks.size,
            emptySubtitle = "Belum ada tugas di bulan $monthName",
            testTag = "monthly_progress_card",
        )

        // Selected Day Summary Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .neuRaised(cornerRadius = 24.dp)
                .clickable(role = Role.Button) { onOpenDayDetail(selectedDay) }
                .padding(16.dp)
                .testTag("selected_day_summary_card"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val activeCount = selectedDayTasks.count { !it.isDone }
                val dayPrimaryColor = resolveDayPrimaryColor(selectedDayTasks)
                val dayHasImportant = selectedDayTasks.any { it.isImportant }
                val summaryTitle = if (selectedDayTasks.isNotEmpty()) {
                    "$selectedDay $monthShort · $activeCount Tenggat Aktif"
                } else {
                    "$selectedDay $monthShort · Belum Ada Tugas"
                }
                val summaryDesc = if (selectedDayTasks.isNotEmpty()) {
                    selectedDayTasks.joinToString(" & ") { "${it.courseCode} (${it.formattedTime.removeSuffix(" WIB")})" } + " · Ketuk untuk detail"
                } else {
                    "Ketuk untuk melihat atau menambah pengingat tanggal $selectedDay $monthShort"
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (dayPrimaryColor != null) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(dayPrimaryColor),
                        )
                    }
                    Text(
                        text = summaryTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (dayHasImportant) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(MarkerRed.copy(alpha = 0.14f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "Penting",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MarkerRed,
                            )
                        }
                    }
                }
                Text(
                    text = summaryDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Lihat detail hari",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun LegendChip(
    color: Color,
    label: String,
    showStar: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            if (showStar) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(7.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LegendOutlinedChip(
    borderColor: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .border(1.5.dp, borderColor, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun YearScheduleView(
    tasks: List<TaskEntity>,
    year: Int,
    selectedMonth: Int,
    driveConnected: Boolean,
    onSelectYear: (Int) -> Unit,
    onSelectMonthAndOpen: (Int) -> Unit,
) {
    val yearTasks = tasks.filter { it.year == year }
    val yearDoneCount = yearTasks.count { it.isDone }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button) { onSelectYear(year - 1) }
                        .semantics { contentDescription = "Tahun sebelumnya" }
                        .testTag("year_prev_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .neuRaisedSm(cornerRadius = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronLeft,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    text = "Tahun $year",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button) { onSelectYear(year + 1) }
                        .semantics { contentDescription = "Tahun berikutnya" }
                        .testTag("year_next_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .neuRaisedSm(cornerRadius = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Text(
                text = "${yearTasks.size} tugas",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.secondary,
            )
        }

        // Yearly Circular Progress Card
        PeriodProgressCard(
            title = "Progres Tugas Tahunan",
            doneCount = yearDoneCount,
            totalCount = yearTasks.size,
            emptySubtitle = "Belum ada tugas pada tahun $year",
            testTag = "yearly_progress_card",
        )

        for (row in 0 until 4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for (col in 0 until 3) {
                    val mIdx = row * 3 + col
                    val monthNum = mIdx + 1
                    val isSelected = monthNum == selectedMonth
                    val monthTasks = yearTasks.filter { it.month == monthNum }
                    val count = monthTasks.size
                    val monthDone = monthTasks.count { it.isDone }
                    val monthColors = monthTasks.mapNotNull { resolveTaskAccentColor(it) }.distinct()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (isSelected) {
                                    Modifier.neuDark(
                                        cornerRadius = 22.dp,
                                        fillColor = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    Modifier.neuRaisedSm(cornerRadius = 22.dp)
                                },
                            )
                            .clickable(role = Role.Button) { onSelectMonthAndOpen(monthNum) }
                            .padding(12.dp)
                            .testTag("year_month_$monthNum"),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = MONTH_SHORT_ID[mIdx],
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            CircularTaskProgressRing(
                                doneCount = monthDone,
                                totalCount = count,
                                ringSize = 28.dp,
                                strokeWidth = 3.dp,
                                progressColor = if (isSelected) Color(0xFF93C5FD) else MaterialTheme.colorScheme.secondary,
                                trackColor = if (isSelected) {
                                    Color.White.copy(alpha = 0.22f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                textColor = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "$count tugas",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    count > 0 -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            if (monthColors.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    monthColors.take(2).forEach { c ->
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else c),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .neuRaised(cornerRadius = 24.dp)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Total $year · ${yearTasks.size} Pengingat",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (driveConnected) {
                        "Semua jadwal tersimpan lokal & siap sinkron Google Drive"
                    } else {
                        "Tersimpan di penyimpanan lokal perangkat"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Filled.CloudDone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
