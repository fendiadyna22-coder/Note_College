package com.example.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class LocalBackupSnapshotInfo(
    val filePathLabel: String,
    val totalSizeLabel: String,
    val taskCount: Int,
)

object LocalStorageManager {
    private const val BACKUP_FILE_NAME = "NoteCollege_Backup.json"

    fun tasksToJson(tasks: List<TaskEntity>): String {
        val root = JSONObject()
        root.put("app", "Note College")
        root.put("schemaVersion", 2)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val arr = JSONArray()
        tasks.forEach { task ->
            val obj = JSONObject()
            obj.put("id", task.id)
            obj.put("title", task.title)
            obj.put("courseCode", task.courseCode)
            obj.put("courseName", task.courseName)
            obj.put("note", task.note)
            obj.put("year", task.year)
            obj.put("month", task.month)
            obj.put("dayOfMonth", task.dayOfMonth)
            obj.put("hour", task.hour)
            obj.put("minute", task.minute)
            obj.put("isDone", task.isDone)
            obj.put("isAlarmEnabled", task.isAlarmEnabled)
            obj.put("isImportant", task.isImportant)
            obj.put("markerColorHex", task.markerColorHex)
            obj.put("isSynced", task.isSynced)
            arr.put(obj)
        }
        root.put("tasks", arr)
        return root.toString(2)
    }

    fun jsonToTasks(json: String): List<TaskEntity> {
        if (json.isBlank()) return emptyList()
        val root = JSONObject(json)
        val arr = root.optJSONArray("tasks") ?: return emptyList()
        val list = ArrayList<TaskEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title", "").trim()
            if (title.isEmpty()) continue
            list.add(
                TaskEntity(
                    id = 0, // Auto-generate clean local ID on restore/import
                    title = title,
                    courseCode = obj.optString("courseCode", "KULIAH"),
                    courseName = obj.optString("courseName", "Mata Kuliah"),
                    note = obj.optString("note", ""),
                    year = obj.optInt("year", todayYear()),
                    month = obj.optInt("month", todayMonth()).coerceIn(1, 12),
                    dayOfMonth = obj.optInt("dayOfMonth", todayDay()).coerceIn(1, 31),
                    hour = obj.optInt("hour", 14).coerceIn(0, 23),
                    minute = obj.optInt("minute", 0).coerceIn(0, 59),
                    isDone = obj.optBoolean("isDone", false),
                    isAlarmEnabled = obj.optBoolean("isAlarmEnabled", true),
                    isImportant = obj.optBoolean("isImportant", false),
                    markerColorHex = obj.optString("markerColorHex", "#2B2F3A"),
                    isSynced = obj.optBoolean("isSynced", false),
                ),
            )
        }
        return list
    }

    fun getLocalBackupFile(context: Context): File {
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.filesDir
        if (!baseDir.exists()) {
            baseDir.mkdirs()
        }
        return File(baseDir, BACKUP_FILE_NAME)
    }

    fun saveBackupToAppStorage(context: Context, tasks: List<TaskEntity>): LocalBackupSnapshotInfo {
        val file = getLocalBackupFile(context)
        val payload = tasksToJson(tasks)
        file.writeText(payload, Charsets.UTF_8)
        return LocalBackupSnapshotInfo(
            filePathLabel = "Dokumen Aplikasi/${file.name}",
            totalSizeLabel = computeLocalStorageSizeLabel(context),
            taskCount = tasks.size,
        )
    }

    fun loadBackupFromAppStorage(context: Context): List<TaskEntity> {
        val file = getLocalBackupFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            jsonToTasks(file.readText(Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    fun clearLocalBackupFiles(context: Context): String {
        val backupFile = getLocalBackupFile(context)
        if (backupFile.exists()) {
            backupFile.delete()
        }
        return computeLocalStorageSizeLabel(context)
    }

    fun computeLocalStorageSizeLabel(context: Context): String {
        var totalBytes = 0L
        val dbFile = context.getDatabasePath("note_college.db")
        if (dbFile.exists()) totalBytes += dbFile.length()
        val walFile = File("${dbFile.path}-wal")
        if (walFile.exists()) totalBytes += walFile.length()
        val shmFile = File("${dbFile.path}-shm")
        if (shmFile.exists()) totalBytes += shmFile.length()

        val backupFile = getLocalBackupFile(context)
        if (backupFile.exists()) totalBytes += backupFile.length()

        return formatBytesLabel(totalBytes)
    }

    fun exportBackupToUri(context: Context, uri: Uri, tasks: List<TaskEntity>): Result<Int> = runCatching {
        val payload = tasksToJson(tasks)
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(payload.toByteArray(Charsets.UTF_8))
            stream.flush()
        } ?: error("Tidak dapat membuka lokasi penyimpanan.")
        tasks.size
    }

    fun importBackupFromUri(context: Context, uri: Uri): Result<List<TaskEntity>> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
            it.readText()
        } ?: error("Tidak dapat membaca berkas cadangan.")
        jsonToTasks(text)
    }

    fun formatBytesLabel(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        return if (kb < 1024.0) {
            val rounded = kotlin.math.max(1, kb.toInt())
            "$rounded KB"
        } else {
            val mb = kb / 1024.0
            String.format(Locale("id", "ID"), "%.1f MB", mb)
        }
    }
}
