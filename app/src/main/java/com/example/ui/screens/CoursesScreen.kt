package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CourseSummary
import com.example.data.initialsFromName
import com.example.ui.components.AvatarBadge
import com.example.ui.components.neuDark
import com.example.ui.components.neuInset
import com.example.ui.components.neuRaised
import com.example.ui.components.neuRaisedSm
import com.example.ui.viewmodel.NoteCollegeUiState

@Composable
fun CoursesScreen(
    uiState: NoteCollegeUiState,
    onOpenCourseTasks: (String) -> Unit,
    onOpenAllTasks: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenAddReminder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val courses = uiState.courseSummaries
    val settings = uiState.settings
    val isOffline = settings.isOfflineMode
    val avatarInitials = initialsFromName(settings.googleAccountName)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 128.dp),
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
                    Text(
                        text = "Note College",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        text = "${courses.size} mata kuliah aktif",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Daftar Tugas",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                AvatarBadge(initials = avatarInitials, onClick = onOpenAccount)
            }
        }

        // Offline & Online Sync Banner Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaised(cornerRadius = 24.dp)
                    .clickable(role = Role.Button, onClick = onOpenAccount)
                    .padding(16.dp)
                    .testTag("sync_banner_card"),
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
                            imageVector = Icons.Filled.CloudSync,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = if (settings.driveConnected) "Google Drive & Lokal" else "Penyimpanan Lokal HP",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (settings.driveConnected) {
                                "Siap sinkron ke Drive & Google Kalender"
                            } else {
                                "Ketuk untuk hubungkan akun Google"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.size(8.dp))
                Box(
                    modifier = Modifier
                        .neuRaisedSm(cornerRadius = 50.dp)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = when {
                            isOffline -> "Offline"
                            settings.driveConnected -> "Terhubung"
                            else -> "Lokal"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }

        if (courses.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(cornerRadius = 28.dp)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .neuInset(cornerRadius = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        text = "Belum Ada Mata Kuliah",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Daftar mata kuliah akan otomatis terbentuk setelah kamu menambahkan tugas atau pengingat kuliah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Row(
                        modifier = Modifier
                            .neuDark(cornerRadius = 50.dp, fillColor = MaterialTheme.colorScheme.primary)
                            .clickable(role = Role.Button, onClick = onOpenAddReminder)
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                            .testTag("courses_empty_add_btn"),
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
                            text = "Tambah Pengingat Baru",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                }
            }
        } else {
            itemsIndexed(courses, key = { _, item -> item.code }) { index, course ->
                CourseProgressCard(
                    course = course,
                    styleIndex = index,
                    onClick = { onOpenCourseTasks(course.code) },
                )
            }
        }

        // Quick link to All Tasks
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuRaisedSm(cornerRadius = 20.dp)
                    .clickable(role = Role.Button, onClick = onOpenAllTasks)
                    .padding(vertical = 14.dp)
                    .testTag("open_all_tasks_from_courses"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Lihat Semua Tugas (${uiState.pendingCount} belum selesai)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun CourseProgressCard(
    course: CourseSummary,
    styleIndex: Int,
    onClick: () -> Unit,
) {
    val icon = when (course.iconKey) {
        "terminal" -> Icons.Filled.Terminal
        "biotech" -> Icons.Filled.Biotech
        else -> Icons.Filled.MenuBook
    }
    val iconBoxModifier = when (styleIndex % 3) {
        0 -> Modifier
            .size(44.dp)
            .neuDark(cornerRadius = 12.dp, fillColor = MaterialTheme.colorScheme.primary)
        1 -> Modifier
            .size(44.dp)
            .neuDark(cornerRadius = 12.dp, fillColor = MaterialTheme.colorScheme.secondary)
        else -> Modifier
            .size(44.dp)
            .neuRaisedSm(cornerRadius = 12.dp)
    }
    val iconTint = if (styleIndex % 3 == 2) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val barColor = if (styleIndex % 3 == 1) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 24.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp)
            .testTag("course_card_${course.code}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = iconBoxModifier,
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = course.name,
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (course.name.equals(course.code, ignoreCase = true)) {
                        course.code
                    } else {
                        "${course.code} · ${course.name}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = course.percentLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = course.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .height(10.dp)
                    .neuInset(cornerRadius = 5.dp)
                    .padding(2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(course.progress.coerceIn(0.05f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
        }
    }
}
