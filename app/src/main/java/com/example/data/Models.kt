package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar

fun todayYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

fun todayMonth(): Int = Calendar.getInstance().get(Calendar.MONTH) + 1

fun todayDay(): Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

fun initialsFromName(name: String?, fallback: String = "NC"): String {
    val clean = name?.trim().orEmpty()
    if (clean.isEmpty()) return fallback
    val parts = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase()
        parts.size == 1 -> parts[0].first().uppercaseChar().toString()
        else -> fallback
    }
}

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val courseCode: String,
    val courseName: String,
    val note: String,
    val year: Int = todayYear(),
    val month: Int = todayMonth(), // 1..12
    val dayOfMonth: Int = todayDay(), // 1..31
    val hour: Int = 14,
    val minute: Int = 0,
    val isDone: Boolean = false,
    val isAlarmEnabled: Boolean = true,
    val isImportant: Boolean = false,
    val markerColorHex: String = "#2B2F3A",
    val isSynced: Boolean = false,
) {
    val formattedTime: String
        get() = String.format("%02d:%02d WIB", hour, minute)

    val formattedTimeDot: String
        get() = String.format("%02d.%02d WIB", hour, minute)

    val isToday: Boolean
        get() {
            val cal = Calendar.getInstance()
            return year == cal.get(Calendar.YEAR) &&
                month == (cal.get(Calendar.MONTH) + 1) &&
                dayOfMonth == cal.get(Calendar.DAY_OF_MONTH)
        }

    val isTomorrow: Boolean
        get() {
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
            return year == cal.get(Calendar.YEAR) &&
                month == (cal.get(Calendar.MONTH) + 1) &&
                dayOfMonth == cal.get(Calendar.DAY_OF_MONTH)
        }
}

data class CourseSummary(
    val code: String,
    val name: String,
    val subtitle: String,
    val progress: Float,
    val percentLabel: String,
    val iconKey: String,
    val totalTasks: Int,
    val doneTasks: Int,
)

data class CalendarMarkerOption(
    val hex: String,
    val label: String,
    val contentDesc: String,
)

val DEFAULT_MARKER_OPTIONS = listOf(
    CalendarMarkerOption("none", "Tanpa Warna (Hari Biasa)", "Tanpa warna"),
    CalendarMarkerOption("#2B2F3A", "Biasa · Biru Hitam", "Warna Biru Hitam (Biasa)"),
    CalendarMarkerOption("#3B5998", "Kuliah · Biru", "Warna Biru (Kuliah)"),
    CalendarMarkerOption("#B91C1C", "Hari Penting · Merah", "Warna Merah (Hari Penting)"),
    CalendarMarkerOption("#15803D", "Ringan · Hijau", "Warna Hijau (Ringan)"),
    CalendarMarkerOption("#6D28D9", "Ujian · Ungu", "Warna Ungu (Ujian)"),
)

val MONTH_NAMES_ID = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember",
)

val MONTH_SHORT_ID = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
)

val DAY_NAMES_ID_MON_FIRST = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

fun dayOfWeekNameId(year: Int, month1Based: Int, day: Int): String {
    val cal = Calendar.getInstance().apply {
        set(year, month1Based - 1, day)
    }
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> "Senin"
        Calendar.TUESDAY -> "Selasa"
        Calendar.WEDNESDAY -> "Rabu"
        Calendar.THURSDAY -> "Kamis"
        Calendar.FRIDAY -> "Jumat"
        Calendar.SATURDAY -> "Sabtu"
        Calendar.SUNDAY -> "Minggu"
        else -> "Senin"
    }
}

fun dayOfWeekShortLetterId(year: Int, month1Based: Int, day: Int): String {
    return when (dayOfWeekNameId(year, month1Based, day)) {
        "Senin" -> "S"
        "Selasa" -> "S"
        "Rabu" -> "R"
        "Kamis" -> "K"
        "Jumat" -> "J"
        "Sabtu" -> "S"
        "Minggu" -> "M"
        else -> "S"
    }
}

fun daysInMonth(year: Int, month1Based: Int): Int {
    val cal = Calendar.getInstance().apply {
        set(year, month1Based - 1, 1)
    }
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
}

/** Leading empty cells before day 1 in a Monday-first calendar grid (0..6). */
fun leadingDaysMonFirst(year: Int, month1Based: Int): Int {
    val cal = Calendar.getInstance().apply {
        set(year, month1Based - 1, 1)
    }
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        Calendar.SATURDAY -> 5
        Calendar.SUNDAY -> 6
        else -> 0
    }
}

data class SettingsState(
    val isOfflineMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val alarmEnabled: Boolean = true,
    val leadTimeKey: String = "30m", // "15m", "30m", "1h"
    val offlineCacheEnabled: Boolean = true,
    val wifiOnlySync: Boolean = false,
    val backupMediaEnabled: Boolean = true,
    val driveConnected: Boolean = false,
    val autoBackupEnabled: Boolean = false,
    val gcalAuthorized: Boolean = false,
    val syncCalendarEnabled: Boolean = false,
    val lastSyncTime: String = "Belum pernah disinkronkan",
    val cacheSizeMb: String = "0 KB",
    val googleAccountEmail: String = "",
    val googleAccountName: String = "",
    val driveStorageUsedLabel: String = "",
    val localBackupPathLabel: String = "Dokumen Aplikasi/NoteCollege_Backup.json",
)

enum class ScheduleViewMode(val label: String) {
    YEAR("Tahun"),
    MONTH("Bulan"),
    WEEK("Minggu"),
    DAY("Harian"),
}

enum class TaskFilter(val label: String) {
    ALL("Semua"),
    PENDING("Belum Selesai"),
    TODAY("Hari Ini"),
    DONE("Selesai"),
}

sealed interface AppScreen {
    data object Home : AppScreen
    data object Courses : AppScreen
    data class Schedule(val initialMode: ScheduleViewMode = ScheduleViewMode.DAY) : AppScreen
    data class AllTasks(val initialCourse: String? = null) : AppScreen
    data class DayDetail(
        val day: Int = todayDay(),
        val month: Int = todayMonth(),
        val year: Int = todayYear(),
    ) : AppScreen
    data object AddOptions : AppScreen
    data class NewReminder(
        val preselectedDay: Int = todayDay(),
        val preselectedMonth: Int = todayMonth(),
        val preselectedYear: Int = todayYear(),
        val returnToSchedule: Boolean = false,
    ) : AppScreen
    data object AccountDrive : AppScreen
    data object Settings : AppScreen
}
