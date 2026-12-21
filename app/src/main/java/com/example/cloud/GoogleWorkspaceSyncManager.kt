package com.example.cloud

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.example.R
import com.example.data.LocalStorageManager
import com.example.data.TaskEntity
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GoogleUserProfile(
    val email: String,
    val displayName: String,
    val accessToken: String,
)

sealed interface GoogleAuthOutcome {
    data class Authorized(val profile: GoogleUserProfile) : GoogleAuthOutcome
    data class NeedsResolution(val intentSenderRequest: IntentSenderRequest) : GoogleAuthOutcome
    data class Failed(val message: String) : GoogleAuthOutcome
}

data class GoogleSyncReport(
    val driveFileId: String?,
    val driveQuotaLabel: String?,
    val calendarEventsSynced: Int,
)

object GoogleWorkspaceSyncManager {
    private const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"
    private const val SCOPE_CALENDAR_EVENTS = "https://www.googleapis.com/auth/calendar.events"
    private const val SCOPE_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
    private const val SCOPE_PROFILE = "https://www.googleapis.com/auth/userinfo.profile"
    private const val BACKUP_DRIVE_NAME = "note_college_backup.json"

    private val httpClient: OkHttpClient by lazy { OkHttpClient() }

    private val requiredScopes: List<Scope> = listOf(
        Scope(SCOPE_DRIVE_FILE),
        Scope(SCOPE_CALENDAR_EVENTS),
        Scope(SCOPE_EMAIL),
        Scope(SCOPE_PROFILE),
    )

    suspend fun signInAndAuthorize(activity: Activity): GoogleAuthOutcome {
        val webClientId = activity.getString(R.string.oauth_web_client_id)
        var signedInEmail = ""
        var signedInName = ""

        // Step 1: Attempt Credential Manager Sign-In with Google so the user picks their Google account
        runCatching {
            val credentialManager = CredentialManager.create(activity)
            val option = GetSignInWithGoogleOption.Builder(webClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val response = credentialManager.getCredential(activity, request)
            val googleIdToken = GoogleIdTokenCredential.createFrom(response.credential.data)
            signedInEmail = googleIdToken.id
            signedInName = googleIdToken.displayName ?: googleIdToken.givenName ?: ""
        }

        // Step 2: Request OAuth access token for Google Drive & Google Calendar scopes
        return requestOAuthAccess(activity, hintEmail = signedInEmail, hintName = signedInName)
    }

    suspend fun requestOAuthAccess(
        activity: Activity,
        hintEmail: String = "",
        hintName: String = "",
    ): GoogleAuthOutcome {
        return try {
            val authRequest = AuthorizationRequest.builder()
                .setRequestedScopes(requiredScopes)
                .build()
            val result = authorizeAwait(activity, authRequest)
            handleAuthorizationResult(activity, result, hintEmail, hintName)
        } catch (t: Throwable) {
            GoogleAuthOutcome.Failed(
                t.localizedMessage ?: "Gagal menghubungkan akun Google di perangkat ini.",
            )
        }
    }

    suspend fun handleResolutionIntent(
        activity: Activity,
        intent: Intent?,
        hintEmail: String = "",
        hintName: String = "",
    ): GoogleAuthOutcome {
        if (intent == null) {
            return GoogleAuthOutcome.Failed("Otorisasi Google dibatalkan.")
        }
        return try {
            val result = Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(intent)
            handleAuthorizationResult(activity, result, hintEmail, hintName)
        } catch (t: Throwable) {
            GoogleAuthOutcome.Failed(t.localizedMessage ?: "Otorisasi Google gagal diselesaikan.")
        }
    }

    private suspend fun handleAuthorizationResult(
        context: Context,
        result: AuthorizationResult,
        hintEmail: String,
        hintName: String,
    ): GoogleAuthOutcome {
        if (result.hasResolution()) {
            val pendingIntent = result.pendingIntent
            if (pendingIntent != null) {
                return GoogleAuthOutcome.NeedsResolution(
                    IntentSenderRequest.Builder(pendingIntent.intentSender).build(),
                )
            }
        }
        val token = result.accessToken
        if (token.isNullOrBlank()) {
            return GoogleAuthOutcome.Failed("Token akses Google tidak tersedia.")
        }
        val fetched = fetchUserProfile(token).getOrNull()
        val email = fetched?.first?.takeIf { it.isNotBlank() } ?: hintEmail
        val name = fetched?.second?.takeIf { it.isNotBlank() }
            ?: hintName.ifBlank { email.substringBefore("@") }
        return GoogleAuthOutcome.Authorized(
            GoogleUserProfile(
                email = email,
                displayName = name,
                accessToken = token,
            ),
        )
    }

    private suspend fun authorizeAwait(
        activity: Activity,
        request: AuthorizationRequest,
    ): AuthorizationResult = suspendCancellableCoroutine { cont ->
        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            .addOnFailureListener { exc ->
                if (cont.isActive) cont.resumeWithException(exc)
            }
    }

    suspend fun clearLocalCredentials(context: Context, accessToken: String?) {
        withContext(Dispatchers.IO) {
            if (!accessToken.isNullOrBlank()) {
                runCatching {
                    val req = Request.Builder()
                        .url("https://oauth2.googleapis.com/revoke?token=${URLEncoder.encode(accessToken, "UTF-8")}")
                        .post("".toRequestBody("application/x-www-form-urlencoded".toMediaType()))
                        .build()
                    httpClient.newCall(req).execute().close()
                }
            }
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    suspend fun fetchUserProfile(accessToken: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://www.googleapis.com/oauth2/v3/userinfo")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Gagal memuat profil Google (${resp.code})")
                val json = JSONObject(resp.body?.string().orEmpty())
                val email = json.optString("email", "")
                val name = json.optString("name", "")
                email to name
            }
        }
    }

    suspend fun syncTasksToDriveAndCalendar(
        accessToken: String,
        tasks: List<TaskEntity>,
        syncCalendar: Boolean,
    ): Result<GoogleSyncReport> = withContext(Dispatchers.IO) {
        runCatching {
            val driveFileId = uploadOrUpdateDriveBackup(accessToken, tasks).getOrThrow()
            val quotaLabel = fetchDriveQuotaLabel(accessToken).getOrNull()
            var calCount = 0
            if (syncCalendar) {
                calCount = syncTasksToPrimaryCalendar(accessToken, tasks).getOrDefault(0)
            }
            GoogleSyncReport(
                driveFileId = driveFileId,
                driveQuotaLabel = quotaLabel,
                calendarEventsSynced = calCount,
            )
        }
    }

    suspend fun restoreTasksFromDrive(accessToken: String): Result<List<TaskEntity>> = withContext(Dispatchers.IO) {
        runCatching {
            val fileId = findDriveBackupFileId(accessToken).getOrThrow()
                ?: error("Belum ada berkas cadangan Note College di Google Drive.")
            val req = Request.Builder()
                .url("https://www.googleapis.com/drive/v3/files/$fileId?alt=media")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Gagal mengunduh cadangan Drive (${resp.code})")
                val bodyStr = resp.body?.string().orEmpty()
                LocalStorageManager.jsonToTasks(bodyStr)
            }
        }
    }

    private fun findDriveBackupFileId(accessToken: String): Result<String?> = runCatching {
        val query = URLEncoder.encode("name='$BACKUP_DRIVE_NAME' and trashed=false", "UTF-8")
        val url = "https://www.googleapis.com/drive/v3/files?q=$query&fields=files(id,name,modifiedTime)"
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Drive search failed (${resp.code})")
            val obj = JSONObject(resp.body?.string().orEmpty())
            val files = obj.optJSONArray("files") ?: JSONArray()
            if (files.length() > 0) files.getJSONObject(0).optString("id") else null
        }
    }

    private fun uploadOrUpdateDriveBackup(accessToken: String, tasks: List<TaskEntity>): Result<String> = runCatching {
        val existingId = findDriveBackupFileId(accessToken).getOrNull()
        val payload = LocalStorageManager.tasksToJson(tasks)
        val metadataJson = JSONObject().apply {
            put("name", BACKUP_DRIVE_NAME)
            put("mimeType", "application/json")
        }.toString()

        val multipartBody = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(metadataJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .addPart(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val url = if (existingId.isNullOrBlank()) {
            "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id"
        } else {
            "https://www.googleapis.com/upload/drive/v3/files/$existingId?uploadType=multipart&fields=id"
        }

        val builder = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
        val req = if (existingId.isNullOrBlank()) {
            builder.post(multipartBody).build()
        } else {
            builder.patch(multipartBody).build()
        }

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                error("Gagal mengunggah ke Google Drive (${resp.code})")
            }
            val obj = JSONObject(resp.body?.string().orEmpty())
            obj.optString("id", existingId.orEmpty())
        }
    }

    private fun fetchDriveQuotaLabel(accessToken: String): Result<String> = runCatching {
        val req = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/about?fields=storageQuota(usage,limit)")
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Quota fetch failed (${resp.code})")
            val root = JSONObject(resp.body?.string().orEmpty())
            val quota = root.optJSONObject("storageQuota") ?: return@runCatching ""
            val usage = quota.optString("usage", "0").toLongOrNull() ?: 0L
            val limit = quota.optString("limit", "0").toLongOrNull() ?: 0L
            if (limit > 0L) {
                val usageGb = usage / (1024.0 * 1024.0 * 1024.0)
                val limitGb = limit / (1024.0 * 1024.0 * 1024.0)
                val usedText = if (usageGb < 0.1) {
                    LocalStorageManager.formatBytesLabel(usage)
                } else {
                    String.format(Locale("id", "ID"), "%.1f GB", usageGb)
                }
                "$usedText / ${limitGb.toInt()} GB"
            } else {
                LocalStorageManager.formatBytesLabel(usage)
            }
        }
    }

    private fun syncTasksToPrimaryCalendar(
        accessToken: String,
        tasks: List<TaskEntity>,
    ): Result<Int> = runCatching {
        var syncedCount = 0
        val tz = TimeZone.getDefault()
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply {
            timeZone = tz
        }

        tasks.filter { !it.isDone }.forEach { task ->
            val startCal = Calendar.getInstance().apply {
                set(task.year, (task.month - 1).coerceIn(0, 11), task.dayOfMonth, task.hour, task.minute, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = (startCal.clone() as Calendar).apply {
                add(Calendar.MINUTE, 45)
            }

            val extKey = "nc_${task.id}_${task.year}${task.month}${task.dayOfMonth}"
            val eventJson = JSONObject().apply {
                put("summary", "[${task.courseCode}] ${task.title}")
                put("description", buildString {
                    append(task.courseName)
                    if (task.note.isNotBlank()) {
                        append("\n\n${task.note}")
                    }
                    append("\n\nDisinkronkan dari Note College")
                })
                put("start", JSONObject().apply {
                    put("dateTime", isoFormat.format(startCal.time))
                    put("timeZone", tz.id)
                })
                put("end", JSONObject().apply {
                    put("dateTime", isoFormat.format(endCal.time))
                    put("timeZone", tz.id)
                })
                put("extendedProperties", JSONObject().apply {
                    put("private", JSONObject().apply {
                        put("noteCollegeKey", extKey)
                    })
                })
                put("reminders", JSONObject().apply {
                    put("useDefault", false)
                    put("overrides", JSONArray().apply {
                        put(JSONObject().apply {
                            put("method", "popup")
                            put("minutes", 30)
                        })
                    })
                })
            }.toString()

            val existingEventId = findCalendarEventId(accessToken, extKey)
            val body = eventJson.toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = if (existingEventId == null) {
                Request.Builder()
                    .url("https://www.googleapis.com/calendar/v3/calendars/primary/events")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .post(body)
                    .build()
            } else {
                Request.Builder()
                    .url("https://www.googleapis.com/calendar/v3/calendars/primary/events/$existingEventId")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .patch(body)
                    .build()
            }
            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    syncedCount += 1
                }
            }
        }
        syncedCount
    }

    private fun findCalendarEventId(accessToken: String, extKey: String): String? {
        val encoded = URLEncoder.encode("noteCollegeKey=$extKey", "UTF-8")
        val req = Request.Builder()
            .url("https://www.googleapis.com/calendar/v3/calendars/primary/events?privateExtendedProperty=$encoded&maxResults=1")
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        return runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val items = JSONObject(resp.body?.string().orEmpty()).optJSONArray("items") ?: return@use null
                if (items.length() > 0) items.getJSONObject(0).optString("id") else null
            }
        }.getOrNull()
    }
}
