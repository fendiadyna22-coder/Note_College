package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToDrive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.cloud.GoogleAuthOutcome
import com.example.cloud.GoogleWorkspaceSyncManager
import com.example.data.initialsFromName
import com.example.notifications.NotificationHelper
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BackPillButton
import com.example.ui.components.NeumorphicSwitch
import com.example.ui.components.neuDark
import com.example.ui.components.neuInset
import com.example.ui.components.neuRaised
import com.example.ui.components.neuRaisedSm
import com.example.ui.viewmodel.NoteCollegeUiState
import com.example.ui.viewmodel.NoteCollegeViewModel
import com.example.widget.TodayDeadlineWidgetProvider
import kotlinx.coroutines.launch

private tailrec fun Context.findActivityRef(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityRef()
    else -> null
}

@Composable
fun SettingsScreen(
    uiState: NoteCollegeUiState,
    viewModel: NoteCollegeViewModel,
    onBack: () -> Unit,
    onOpenAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val activity = remember(context) { context.findActivityRef() }
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var openSettingsFallback by remember { mutableStateOf(false) }
    var widgetPinFeedback by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = NotificationHelper.hasNotificationPermission(context)
                if (hasNotifPermission) {
                    openSettingsFallback = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            openSettingsFallback = false
            viewModel.setNotificationsEnabled(true)
        } else {
            openSettingsFallback = true
        }
    }

    val settings = uiState.settings
    val avatarInitials = initialsFromName(settings.googleAccountName)

    val oauthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val act = activity ?: return@rememberLauncherForActivityResult
        coroutineScope.launch {
            when (
                val outcome = GoogleWorkspaceSyncManager.handleResolutionIntent(
                    activity = act,
                    intent = result.data,
                    hintEmail = settings.googleAccountEmail,
                    hintName = settings.googleAccountName,
                )
            ) {
                is GoogleAuthOutcome.Authorized -> viewModel.onGoogleAuthorized(outcome.profile, runSyncImmediately = true)
                is GoogleAuthOutcome.Failed -> viewModel.onGoogleAuthFailed(outcome.message)
                is GoogleAuthOutcome.NeedsResolution -> Unit
            }
        }
    }

    fun triggerGoogleConnect() {
        val act = activity ?: return
        coroutineScope.launch {
            val outcome = GoogleWorkspaceSyncManager.signInAndAuthorize(act)
            when (outcome) {
                is GoogleAuthOutcome.Authorized -> viewModel.onGoogleAuthorized(outcome.profile, runSyncImmediately = true)
                is GoogleAuthOutcome.NeedsResolution -> oauthLauncher.launch(outcome.intentSenderRequest)
                is GoogleAuthOutcome.Failed -> viewModel.onGoogleAuthFailed(outcome.message)
            }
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
                        BackPillButton(onClick = onBack, contentDescriptionText = "Kembali ke Akun")
                        Text(
                            text = "Note College",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Text(
                        text = "Pengaturan",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                AvatarBadge(initials = avatarInitials, onClick = onOpenAccount)
            }
        }

        // Section 0: Widget Layar Utama
        item {
            SettingsSectionCard(
                icon = Icons.Filled.Widgets,
                title = "Widget Tenggat Hari Ini",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Widget Layar Beranda HP",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Tampilkan daftar tenggat tugas hari ini langsung di layar utama",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .neuDark(cornerRadius = 14.dp, fillColor = MaterialTheme.colorScheme.primary)
                            .clickable(role = Role.Button) {
                                val pinned = TodayDeadlineWidgetProvider.requestPinWidget(context)
                                TodayDeadlineWidgetProvider.refreshAllWidgets(context)
                                widgetPinFeedback = if (pinned) {
                                    "Konfirmasi pemasangan widget dikirim ke layar beranda."
                                } else {
                                    "Tambahkan melalui menu Widget di layar utama HP (tahan area kosong > Widget > Note College)."
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("pin_today_widget_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Pasang Widget",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                widgetPinFeedback?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        // Section 1: Pengingat & Alarm
        item {
            SettingsSectionCard(
                icon = Icons.Filled.NotificationsActive,
                title = "Pengingat & Alarm",
            ) {
                SettingsSwitchRow(
                    title = "Notifikasi Tenggat",
                    subtitle = if (hasNotifPermission) {
                        "Tetap aktif meski tanpa internet"
                    } else {
                        "Ketuk untuk mengizinkan notifikasi perangkat"
                    },
                    checked = settings.notificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !NotificationHelper.hasNotificationPermission(context)
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            hasNotifPermission = NotificationHelper.hasNotificationPermission(context)
                            viewModel.setNotificationsEnabled(enabled)
                        }
                    },
                    testTag = "switch_notif",
                )
                SettingsSwitchRow(
                    title = "Getar & Nada Alarm",
                    subtitle = "Bunyikan alarm saat tenggat dekat",
                    checked = settings.alarmEnabled,
                    onCheckedChange = viewModel::setAlarmEnabled,
                    testTag = "switch_alarm",
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Waktu pengingat awal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("15m" to "15 mnt", "30m" to "30 mnt", "1h" to "1 jam").forEach { (key, label) ->
                            val selected = settings.leadTimeKey == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .then(
                                        if (selected) {
                                            Modifier.neuDark(
                                                cornerRadius = 14.dp,
                                                fillColor = MaterialTheme.colorScheme.primary,
                                            )
                                        } else {
                                            Modifier.neuRaisedSm(cornerRadius = 14.dp)
                                        },
                                    )
                                    .clickable(role = Role.RadioButton) { viewModel.setLeadTime(key) }
                                    .padding(vertical = 10.dp)
                                    .testTag("lead_chip_$key"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .neuDark(
                                cornerRadius = 16.dp,
                                fillColor = MaterialTheme.colorScheme.primary,
                            )
                            .clickable(role = Role.Button) {
                                hasNotifPermission = NotificationHelper.hasNotificationPermission(context)
                                if (!hasNotifPermission && !openSettingsFallback && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else if (!hasNotifPermission) {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    runCatching { context.startActivity(intent) }
                                } else {
                                    viewModel.sendTestNotification()
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("test_notification_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (hasNotifPermission) "Uji Notifikasi" else "Izinkan Notifikasi",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
                uiState.notificationFeedback?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        // Section 2: Mode Offline & Penyimpanan Lokal HP
        item {
            SettingsSectionCard(
                icon = Icons.Filled.CloudOff,
                title = "Mode Offline & Penyimpanan HP",
            ) {
                SettingsSwitchRow(
                    title = "Simpan Cache & File Lokal",
                    subtitle = "Simpan otomatis tugas ke memori lokal HP",
                    checked = settings.offlineCacheEnabled,
                    onCheckedChange = viewModel::setOfflineCacheEnabled,
                    testTag = "switch_offline_cache",
                )
                SettingsSwitchRow(
                    title = "Sinkron Hanya via Wi-Fi",
                    subtitle = "Hemat data seluler saat unggah ke Drive",
                    checked = settings.wifiOnlySync,
                    onCheckedChange = viewModel::setWifiOnlySync,
                    testTag = "switch_wifi_only",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(cornerRadius = 14.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Penyimpanan lokal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${settings.cacheSizeMb} · ${uiState.tasks.size} tugas",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Section 3: Integrasi Google Drive
        item {
            SettingsSectionCard(
                icon = Icons.Filled.AddToDrive,
                title = "Integrasi Google Drive",
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaisedSm(cornerRadius = 14.dp)
                        .clickable(role = Role.Button, onClick = onOpenAccount)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("settings_drive_link"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.googleAccountEmail.ifBlank { "Belum ada akun Google" },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (settings.driveConnected) {
                                "Terhubung ke Google Drive"
                            } else {
                                "Ketuk untuk hubungkan Google Drive"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.driveConnected) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                SettingsSwitchRow(
                    title = "Cadangkan Otomatis",
                    subtitle = "Simpan JSON tugas ke Google Drive secara berkala",
                    checked = settings.backupMediaEnabled,
                    onCheckedChange = viewModel::setBackupMediaEnabled,
                    testTag = "switch_backup_media",
                )
            }
        }

        // Section 4: Google Kalender
        item {
            SettingsSectionCard(
                icon = Icons.Filled.CalendarMonth,
                title = "Google Kalender",
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(cornerRadius = 14.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Otorisasi Akun",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (settings.gcalAuthorized && settings.googleAccountEmail.isNotBlank()) {
                                "Diotorisasi · ${settings.googleAccountEmail}"
                            } else if (settings.gcalAuthorized) {
                                "Diotorisasi ke Google Kalender"
                            } else {
                                "Belum diotorisasi"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.gcalAuthorized) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .then(
                                if (settings.gcalAuthorized) {
                                    Modifier.neuRaisedSm(cornerRadius = 12.dp)
                                } else {
                                    Modifier.neuDark(
                                        cornerRadius = 12.dp,
                                        fillColor = MaterialTheme.colorScheme.primary,
                                    )
                                },
                            )
                            .clickable(role = Role.Button) {
                                if (settings.gcalAuthorized) {
                                    viewModel.disconnectGoogleAccount()
                                } else {
                                    triggerGoogleConnect()
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("gcal_auth_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (settings.gcalAuthorized) "Putus" else "Izinkan",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (settings.gcalAuthorized) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                        )
                    }
                }
                SettingsSwitchRow(
                    title = "Sinkronkan Tenggat",
                    subtitle = "Tambahkan jadwal tugas ke Google Kalender",
                    checked = settings.syncCalendarEnabled,
                    onCheckedChange = viewModel::setSyncCalendarEnabled,
                    testTag = "switch_sync_calendar",
                )
            }
        }

        // Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .neuRaisedSm(cornerRadius = 50.dp)
                        .clickable(role = Role.Button) {
                            viewModel.clearTempCacheAndResetLocalIfRequested(clearTasks = false)
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .testTag("clear_cache_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (uiState.cacheClearedBanner) {
                            "Cache & berkas sementara dibersihkan"
                        } else {
                            "Bersihkan Cache Sementara"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_notecollege_logo),
                        contentDescription = "Logo Note College",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Note College v2.4 · Android Material 3",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 30.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .neuInset(cornerRadius = 17.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        content()
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        NeumorphicSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            labelDescription = title,
            testTag = testTag,
        )
    }
}
