package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MONTH_SHORT_ID
import com.example.data.TaskEntity
import com.example.data.dayOfWeekNameId
import com.example.data.initialsFromName
import com.example.data.todayDay
import com.example.data.todayMonth
import com.example.data.todayYear
import com.example.ui.components.AvatarBadge
import com.example.ui.components.HeroGlassRingsBackground
import com.example.ui.components.NeumorphicCheckboxVisual
import com.example.ui.components.glassDark
import com.example.ui.components.glassFabBlue
import com.example.ui.components.glassLight
import com.example.ui.components.glassPill
import com.example.ui.viewmodel.NoteCollegeUiState

@Composable
fun HomeScreen(
    uiState: NoteCollegeUiState,
    onToggleOffline: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenTodaySchedule: () -> Unit,
    onOpenAllTasks: (expandFilters: Boolean) -> Unit,
    onOpenDayDetail: (day: Int, month: Int, year: Int) -> Unit,
    onOpenAddReminder: () -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val settings = uiState.settings
    val isOffline = settings.isOfflineMode

    val yearNow = todayYear()
    val monthNow = todayMonth()
    val dayNow = todayDay()
    val dayNameNow = dayOfWeekNameId(yearNow, monthNow, dayNow)
    val monthShortNow = MONTH_SHORT_ID.getOrElse(monthNow - 1) { "" }
    val todayPillText = "$dayNow $monthShortNow"
    val todayFullText = "$dayNameNow, $dayNow $monthShortNow $yearNow"

    val firstName = settings.googleAccountName
        .trim()
        .substringBefore(" ")
        .takeIf { it.isNotBlank() }
    val greetingLine = if (firstName != null) {
        "Halo $firstName! · $todayFullText"
    } else {
        todayFullText
    }
    val avatarInitials = initialsFromName(settings.googleAccountName)

    val filteredTasks = uiState.homeChecklistTasks.filter { task ->
        val q = searchQuery.trim().lowercase()
        q.isEmpty() || task.title.lowercase().contains(q) || task.courseCode.lowercase().contains(q)
    }

    val upcomingCards = uiState.upcomingDeadlineTasks.take(5)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp),
        contentPadding = PaddingValues(bottom = 128.dp),
    ) {
        // Smoked Reflective Glass Hero Header with concentric rings + overlapping search bar
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                HeroGlassRingsBackground(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(212.dp),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp, bottom = 46.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color.White.copy(alpha = 0.92f))
                                    .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(9.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_notecollege_logo),
                                    contentDescription = "Logo Note College",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Text(
                                text = "Note College",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(
                                        role = Role.Button,
                                        onClick = onToggleOffline,
                                    )
                                    .semantics {
                                        contentDescription = if (isOffline) {
                                            "Mode Offline aktif. Ketuk untuk online."
                                        } else {
                                            "Mode Online aktif. Ketuk untuk offline."
                                        }
                                    }
                                    .testTag("sync_mode_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isOffline) Icons.Filled.CloudOff else Icons.Filled.CloudDone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (isOffline) "Offline" else "Online",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                        }

                        AvatarBadge(
                            initials = avatarInitials,
                            isGlassStyle = true,
                            onClick = onOpenAccount,
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = greetingLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pengingat waktu tugas & kuliahmu",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.widthIn(max = 290.dp),
                    )
                }

                // Overlapping Frosted Reflective Glass Search Bar
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 26.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassLight(cornerRadius = 24.dp)
                            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Cari tugas atau mata kuliah",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_search_input"),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(role = Role.Button, onClick = onOpenTodaySchedule)
                                .semantics { contentDescription = "Buka jadwal hari ini" }
                                .testTag("home_date_pill"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .glassPill(cornerRadius = 12.dp)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = todayPillText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(
                                    role = Role.Button,
                                    onClick = { onOpenAllTasks(true) },
                                )
                                .semantics { contentDescription = "Filter semua tugas" }
                                .testTag("home_tune_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .glassDark(cornerRadius = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(44.dp))
        }

        // Tenggat Terdekat Horizontal Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Tenggat Terdekat",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Semua Tugas",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(
                                role = Role.Button,
                                onClick = { onOpenAllTasks(false) },
                            )
                            .padding(horizontal = 4.dp, vertical = 12.dp)
                            .testTag("see_all_tasks_link"),
                    )
                }

                if (upcomingCards.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .glassLight(cornerRadius = 24.dp)
                            .clickable(role = Role.Button, onClick = onOpenAddReminder)
                            .padding(18.dp)
                            .testTag("home_empty_deadline_card"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .glassFabBlue(cornerRadius = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EventAvailable,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Belum ada tenggat aktif",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Ketuk untuk menambah tugas atau pengingat kuliah pertama.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Tambah pengingat",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        upcomingCards.forEachIndexed { index, task ->
                            val timeLabel = when {
                                task.isToday -> task.formattedTime
                                task.isTomorrow -> "Besok"
                                else -> "${task.dayOfMonth} ${MONTH_SHORT_ID.getOrElse(task.month - 1) { "" }}"
                            }
                            val cardIcon = when {
                                task.courseCode.contains("BIO", ignoreCase = true) -> Icons.Filled.Biotech
                                task.isImportant || task.isToday -> Icons.Filled.Alarm
                                else -> Icons.Filled.MenuBook
                            }
                            DeadlineCarouselCard(
                                icon = cardIcon,
                                timeLabel = timeLabel,
                                courseCode = task.courseCode,
                                description = task.title,
                                isDark = index % 2 == 0,
                                onClick = { onOpenDayDetail(task.dayOfMonth, task.month, task.year) },
                                testTag = "deadline_card_${task.id}",
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Pengingat Tugas Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Pengingat Tugas",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = when {
                        isOffline -> "Mode Offline (Lokal)"
                        settings.driveConnected -> "Lokal & Google Drive"
                        else -> "Tersimpan Lokal HP"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }

        if (filteredTasks.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .glassLight(cornerRadius = 20.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (searchQuery.isNotBlank()) {
                            "Tidak ada tugas yang cocok dengan \"$searchQuery\"."
                        } else {
                            "Aplikasi masih kosong. Tambahkan tugas baru atau pulihkan dari cadangan Google Drive / penyimpanan HP."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (searchQuery.isBlank()) {
                        Row(
                            modifier = Modifier
                                .glassFabBlue(cornerRadius = 50.dp)
                                .clickable(role = Role.Button, onClick = onOpenAddReminder)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("home_empty_add_button"),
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
                                text = "Tambah Tugas",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredTasks.take(6), key = { it.id }) { task ->
                HomeTaskChecklistRow(
                    task = task,
                    onClick = { onToggleTaskDone(task) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun DeadlineCarouselCard(
    icon: ImageVector,
    timeLabel: String,
    courseCode: String,
    description: String,
    isDark: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val cardModifier = if (isDark) {
        Modifier
            .width(158.dp)
            .height(202.dp)
            .glassDark(cornerRadius = 30.dp)
    } else {
        Modifier
            .width(158.dp)
            .height(202.dp)
            .glassLight(cornerRadius = 30.dp)
    }
    val fgColor = if (isDark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val subColor = if (isDark) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = cardModifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = if (isDark) {
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                    } else {
                        Modifier
                            .size(36.dp)
                            .glassPill(cornerRadius = 18.dp)
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    maxLines = 1,
                )
            }
            Text(
                text = courseCode,
                style = MaterialTheme.typography.titleMedium,
                color = fgColor,
                maxLines = 1,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = subColor,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Box(
                modifier = if (isDark) {
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                } else {
                    Modifier
                        .size(32.dp)
                        .glassPill(cornerRadius = 16.dp)
                },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = "Lihat detail $courseCode",
                    tint = fgColor,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeTaskChecklistRow(
    task: TaskEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val monthShort = MONTH_SHORT_ID.getOrElse(task.month - 1) { "" }
    val dayPrefix = when {
        task.isToday -> "Hari ini"
        task.isTomorrow -> "Besok"
        else -> "${task.dayOfMonth} $monthShort"
    }
    val subText = if (task.isDone) {
        "${task.formattedTime} · Tersimpan lokal"
    } else if (task.isAlarmEnabled) {
        "$dayPrefix, ${task.formattedTime} · Alarm aktif"
    } else {
        "$dayPrefix, ${task.formattedTime} · Tersimpan lokal"
    }

    Row(
        modifier = modifier
            .glassLight(cornerRadius = 20.dp)
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(16.dp)
            .testTag("home_task_${task.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NeumorphicCheckboxVisual(checked = task.isDone)

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                ),
                color = if (task.isDone) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall,
                color = if (!task.isDone && task.isToday && task.isAlarmEnabled) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Icon(
            imageVector = if (!task.isDone && task.isAlarmEnabled) {
                Icons.Filled.NotificationsActive
            } else {
                Icons.Filled.NotificationsOff
            },
            contentDescription = if (!task.isDone && task.isAlarmEnabled) "Alarm aktif" else "Alarm nonaktif",
            tint = if (!task.isDone && task.isAlarmEnabled) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(18.dp),
        )
    }
}
