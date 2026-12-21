package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToDrive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cloud.GoogleAuthOutcome
import com.example.cloud.GoogleWorkspaceSyncManager
import com.example.data.initialsFromName
import com.example.ui.components.BackPillButton
import com.example.ui.components.NeumorphicSwitch
import com.example.ui.components.neuDark
import com.example.ui.components.neuInset
import com.example.ui.components.neuRaised
import com.example.ui.components.neuRaisedSm
import com.example.ui.viewmodel.NoteCollegeUiState
import com.example.ui.viewmodel.NoteCollegeViewModel
import kotlinx.coroutines.launch

private enum class PendingGoogleAction {
    CONNECT_AND_SYNC,
    SYNC_ONLY,
    RESTORE_FROM_DRIVE,
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AccountDriveScreen(
    uiState: NoteCollegeUiState,
    viewModel: NoteCollegeViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val coroutineScope = rememberCoroutineScope()

    val settings = uiState.settings
    val driveConnected = settings.driveConnected
    val totalCount = uiState.tasks.size
    val unsyncedCount = uiState.tasks.count { !it.isSynced }
    val syncButtonLabel = if (uiState.isSyncing) "Menyinkronkan..." else "Sinkronkan"
    val initials = initialsFromName(settings.googleAccountName)

    var pendingAction by remember { mutableStateOf(PendingGoogleAction.CONNECT_AND_SYNC) }

    fun executeActionWithOutcome(outcome: GoogleAuthOutcome) {
        when (outcome) {
            is GoogleAuthOutcome.Authorized -> {
                when (pendingAction) {
                    PendingGoogleAction.CONNECT_AND_SYNC -> {
                        viewModel.onGoogleAuthorized(outcome.profile, runSyncImmediately = true)
                    }
                    PendingGoogleAction.SYNC_ONLY -> {
                        viewModel.onGoogleAuthorized(outcome.profile, runSyncImmediately = false)
                        viewModel.syncWithGoogleToken(outcome.profile.accessToken)
                    }
                    PendingGoogleAction.RESTORE_FROM_DRIVE -> {
                        viewModel.onGoogleAuthorized(outcome.profile, runSyncImmediately = false)
                        viewModel.restoreFromDriveWithToken(outcome.profile.accessToken)
                    }
                }
            }
            is GoogleAuthOutcome.Failed -> {
                viewModel.onGoogleAuthFailed(outcome.message)
            }
            is GoogleAuthOutcome.NeedsResolution -> Unit
        }
    }

    val authResolutionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val act = activity ?: return@rememberLauncherForActivityResult
        coroutineScope.launch {
            val outcome = GoogleWorkspaceSyncManager.handleResolutionIntent(
                activity = act,
                intent = result.data,
                hintEmail = settings.googleAccountEmail,
                hintName = settings.googleAccountName,
            )
            executeActionWithOutcome(outcome)
        }
    }

    fun startGoogleAuthOrAction(action: PendingGoogleAction) {
        val act = activity
        if (act == null) {
            viewModel.onGoogleAuthFailed("Aktivitas perangkat tidak tersedia.")
            return
        }
        pendingAction = action
        val cachedToken = viewModel.currentOAuthToken()
        if (cachedToken != null && action != PendingGoogleAction.CONNECT_AND_SYNC) {
            when (action) {
                PendingGoogleAction.SYNC_ONLY -> viewModel.syncWithGoogleToken(cachedToken)
                PendingGoogleAction.RESTORE_FROM_DRIVE -> viewModel.restoreFromDriveWithToken(cachedToken)
                PendingGoogleAction.CONNECT_AND_SYNC -> Unit
            }
            return
        }
        coroutineScope.launch {
            val outcome = if (settings.googleAccountEmail.isBlank()) {
                GoogleWorkspaceSyncManager.signInAndAuthorize(act)
            } else {
                GoogleWorkspaceSyncManager.requestOAuthAccess(
                    activity = act,
                    hintEmail = settings.googleAccountEmail,
                    hintName = settings.googleAccountName,
                )
            }
            if (outcome is GoogleAuthOutcome.NeedsResolution) {
                authResolutionLauncher.launch(outcome.intentSenderRequest)
            } else {
                executeActionWithOutcome(outcome)
            }
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(uri)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BackPillButton(onClick = onBack, contentDescriptionText = "Kembali ke Beranda")
                        Text(
                            text = "Note College",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Text(
                        text = "Akun & Penyimpanan",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button, onClick = onOpenSettings)
                        .semantics { contentDescription = "Buka Pengaturan" }
                        .testTag("account_settings_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .neuRaisedSm(cornerRadius = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Google Profile Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 30.dp)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .neuInset(cornerRadius = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = settings.googleAccountName.ifBlank { "Akun Google" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Box(
                            modifier = Modifier
                                .neuRaisedSm(cornerRadius = 50.dp)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = if (driveConnected) "Terhubung" else "Belum Masuk",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (driveConnected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    Text(
                        text = settings.googleAccountEmail.ifBlank {
                            "Hubungkan akun Google untuk sinkron Drive & Kalender"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (driveConnected && settings.syncCalendarEnabled) {
                            "Google Drive & Google Kalender aktif"
                        } else if (driveConnected) {
                            "Google Drive aktif"
                        } else {
                            "Saat ini hanya menggunakan penyimpanan lokal HP"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Google Drive & Google Calendar Card (Dark Charcoal Focal Card)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuDark(cornerRadius = 30.dp, fillColor = MaterialTheme.colorScheme.primary)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddToDrive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Google Drive & Kalender",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Text(
                                text = if (driveConnected) {
                                    "Cadangan Cloud & Pengingat Kalender"
                                } else {
                                    "Sinkron otomatis tugas ke cloud Google"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (driveConnected) "Aktif" else "Terputus",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }

                if (settings.driveStorageUsedLabel.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Kuota Google Drive",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        )
                        Text(
                            text = settings.driveStorageUsedLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Sinkronisasi terakhir",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        )
                        Text(
                            text = settings.lastSyncTime,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable(role = Role.Button) {
                                if (driveConnected) {
                                    startGoogleAuthOrAction(PendingGoogleAction.SYNC_ONLY)
                                } else {
                                    startGoogleAuthOrAction(PendingGoogleAction.CONNECT_AND_SYNC)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("drive_sync_now_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (driveConnected) syncButtonLabel else "Hubungkan",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                if (driveConnected) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable(role = Role.Button) {
                                startGoogleAuthOrAction(PendingGoogleAction.RESTORE_FROM_DRIVE)
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("drive_restore_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = "Pulihkan Tugas dari Google Drive",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }

                uiState.syncStatusFeedback?.let { feedback ->
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    )
                }
            }
        }

        // Local Phone Storage Backup Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 30.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .neuInset(cornerRadius = 19.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Penyimpanan Lokal HP",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${settings.cacheSizeMb} · $totalCount tugas tersimpan di perangkat",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(cornerRadius = 14.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = settings.localBackupPathLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .neuDark(cornerRadius = 14.dp, fillColor = MaterialTheme.colorScheme.primary)
                            .clickable(role = Role.Button) { viewModel.saveSnapshotToPhoneStorage() }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("save_local_storage_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Simpan Lokal",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .neuRaisedSm(cornerRadius = 14.dp)
                            .clickable(role = Role.Button) {
                                exportBackupLauncher.launch("NoteCollege_Backup.json")
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("export_local_json_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.UploadFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Ekspor File",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .neuRaisedSm(cornerRadius = 14.dp)
                            .clickable(role = Role.Button) {
                                importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .testTag("import_local_json_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Impor File",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                uiState.localStorageFeedback?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        // Cloud Sync Options (Auto Backup & Google Calendar)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 30.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .neuRaisedSm(cornerRadius = 19.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Cadangan Otomatis ke Drive",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Unggah tugas otomatis saat terhubung",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    NeumorphicSwitch(
                        checked = settings.autoBackupEnabled,
                        onCheckedChange = viewModel::setAutoBackupEnabled,
                        labelDescription = "Aktifkan cadangan otomatis ke Google Drive",
                        testTag = "switch_auto_backup",
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .neuRaisedSm(cornerRadius = 19.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Sinkron ke Google Kalender",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Buat jadwal tenggat di Kalender Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    NeumorphicSwitch(
                        checked = settings.syncCalendarEnabled,
                        onCheckedChange = viewModel::setSyncCalendarEnabled,
                        labelDescription = "Aktifkan sinkronisasi ke Google Kalender",
                        testTag = "switch_account_sync_calendar",
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(cornerRadius = 14.dp)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Status sinkronisasi tugas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = when {
                            totalCount == 0 -> "Belum ada tugas"
                            unsyncedCount == 0 && driveConnected -> "$totalCount / $totalCount tersinkron"
                            else -> "$unsyncedCount tugas lokal belum diunggah"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        // Link to Pengaturan Aplikasi
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaisedSm(cornerRadius = 24.dp)
                    .clickable(role = Role.Button, onClick = onOpenSettings)
                    .padding(16.dp)
                    .testTag("open_settings_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .neuInset(cornerRadius = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Pengaturan Aplikasi",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Widget layar utama, alarm & data lokal",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Connect / Disconnect Google Button
        item {
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaisedSm(cornerRadius = 24.dp)
                    .clickable(role = Role.Button) {
                        if (driveConnected) {
                            viewModel.disconnectGoogleAccount()
                        } else {
                            startGoogleAuthOrAction(PendingGoogleAction.CONNECT_AND_SYNC)
                        }
                    }
                    .padding(vertical = 14.dp)
                    .testTag("toggle_drive_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (driveConnected) {
                        "Putuskan Akun Google (Drive & Kalender)"
                    } else {
                        "Hubungkan Akun Google (Drive & Kalender)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (driveConnected) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                )
            }
        }
    }
}
