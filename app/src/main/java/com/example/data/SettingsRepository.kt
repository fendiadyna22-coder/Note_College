package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.noteCollegeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "note_college_prefs_v2",
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val ALARM = booleanPreferencesKey("alarm_enabled")
        val LEAD_TIME = stringPreferencesKey("lead_time_key")
        val OFFLINE_CACHE = booleanPreferencesKey("offline_cache_enabled")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only_sync")
        val BACKUP_MEDIA = booleanPreferencesKey("backup_media_enabled")
        val DRIVE_CONNECTED = booleanPreferencesKey("drive_connected")
        val AUTO_BACKUP = booleanPreferencesKey("auto_backup_enabled")
        val GCAL_AUTH = booleanPreferencesKey("gcal_authorized")
        val SYNC_CALENDAR = booleanPreferencesKey("sync_calendar_enabled")
        val LAST_SYNC = stringPreferencesKey("last_sync_time")
        val CACHE_SIZE = stringPreferencesKey("cache_size_mb")
        val GOOGLE_EMAIL = stringPreferencesKey("google_account_email")
        val GOOGLE_NAME = stringPreferencesKey("google_account_name")
        val DRIVE_QUOTA = stringPreferencesKey("drive_storage_used_label")
        val LOCAL_BACKUP_PATH = stringPreferencesKey("local_backup_path_label")
    }

    val settingsFlow: Flow<SettingsState> = context.noteCollegeDataStore.data.map { prefs ->
        SettingsState(
            isOfflineMode = prefs[Keys.OFFLINE_MODE] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            alarmEnabled = prefs[Keys.ALARM] ?: true,
            leadTimeKey = prefs[Keys.LEAD_TIME] ?: "30m",
            offlineCacheEnabled = prefs[Keys.OFFLINE_CACHE] ?: true,
            wifiOnlySync = prefs[Keys.WIFI_ONLY] ?: false,
            backupMediaEnabled = prefs[Keys.BACKUP_MEDIA] ?: true,
            driveConnected = prefs[Keys.DRIVE_CONNECTED] ?: false,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP] ?: false,
            gcalAuthorized = prefs[Keys.GCAL_AUTH] ?: false,
            syncCalendarEnabled = prefs[Keys.SYNC_CALENDAR] ?: false,
            lastSyncTime = prefs[Keys.LAST_SYNC] ?: "Belum pernah disinkronkan",
            cacheSizeMb = prefs[Keys.CACHE_SIZE] ?: "0 KB",
            googleAccountEmail = prefs[Keys.GOOGLE_EMAIL] ?: "",
            googleAccountName = prefs[Keys.GOOGLE_NAME] ?: "",
            driveStorageUsedLabel = prefs[Keys.DRIVE_QUOTA] ?: "",
            localBackupPathLabel = prefs[Keys.LOCAL_BACKUP_PATH] ?: "Dokumen Aplikasi/NoteCollege_Backup.json",
        )
    }

    suspend fun setOfflineMode(value: Boolean) {
        context.noteCollegeDataStore.edit { it[Keys.OFFLINE_MODE] = value }
    }

    suspend fun setNotificationsEnabled(value: Boolean) {
        context.noteCollegeDataStore.edit { it[Keys.NOTIFICATIONS] = value }
    }

    suspend fun setAlarmEnabled(value: Boolean) {
        context.noteCollegeDataStore.edit { it[Keys.ALARM] = value }
    }

    suspend fun setLeadTime(value: String) {
        context.noteCollegeDataStore.edit { it[Keys.LEAD_TIME] = value }
    }

    suspend fun setOfflineCacheEnabled(value: Boolean) {
        context.noteCollegeDataStore.edit { it[Keys.OFFLINE_CACHE] = value }
    }

    suspend fun setWifiOnlySync(value: Boolean) {
        context.noteCollegeDataStore.edit { it[Keys.WIFI_ONLY] = value }
    }

    suspend fun setBackupMediaEnabled(value: Boolean) {
        context.noteCollegeDataStore.edit { it[Keys.BACKUP_MEDIA] = value }
    }

    suspend fun setDriveConnected(value: Boolean) {
        context.noteCollegeDataStore.edit { it[Keys.DRIVE_CONNECTED] = value }
    }

    suspend fun setAutoBackupEnabled(value: Boolean) {
        context.noteCollegeDataStore.edit { it[Keys.AUTO_BACKUP] = value }
    }

    suspend fun setGcalAuthorized(value: Boolean) {
        context.noteCollegeDataStore.edit { prefs ->
            prefs[Keys.GCAL_AUTH] = value
            if (value) prefs[Keys.SYNC_CALENDAR] = true
        }
    }

    suspend fun setSyncCalendarEnabled(value: Boolean) {
        context.noteCollegeDataStore.edit { it[Keys.SYNC_CALENDAR] = value }
    }

    suspend fun setLastSyncTime(value: String) {
        context.noteCollegeDataStore.edit { it[Keys.LAST_SYNC] = value }
    }

    suspend fun setCacheSize(value: String) {
        context.noteCollegeDataStore.edit { it[Keys.CACHE_SIZE] = value }
    }

    suspend fun setLocalBackupPathLabel(value: String) {
        context.noteCollegeDataStore.edit { it[Keys.LOCAL_BACKUP_PATH] = value }
    }

    suspend fun setDriveQuotaLabel(value: String) {
        context.noteCollegeDataStore.edit { it[Keys.DRIVE_QUOTA] = value }
    }

    suspend fun setGoogleAccountConnected(email: String, displayName: String, quotaLabel: String? = null) {
        context.noteCollegeDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_EMAIL] = email
            prefs[Keys.GOOGLE_NAME] = displayName
            prefs[Keys.DRIVE_CONNECTED] = true
            prefs[Keys.GCAL_AUTH] = true
            prefs[Keys.SYNC_CALENDAR] = true
            prefs[Keys.AUTO_BACKUP] = true
            if (!quotaLabel.isNullOrBlank()) {
                prefs[Keys.DRIVE_QUOTA] = quotaLabel
            }
        }
    }

    suspend fun disconnectGoogleAccount() {
        context.noteCollegeDataStore.edit { prefs ->
            prefs[Keys.GOOGLE_EMAIL] = ""
            prefs[Keys.GOOGLE_NAME] = ""
            prefs[Keys.DRIVE_CONNECTED] = false
            prefs[Keys.AUTO_BACKUP] = false
            prefs[Keys.GCAL_AUTH] = false
            prefs[Keys.SYNC_CALENDAR] = false
            prefs[Keys.DRIVE_QUOTA] = ""
            prefs[Keys.LAST_SYNC] = "Belum pernah disinkronkan"
        }
    }
}
