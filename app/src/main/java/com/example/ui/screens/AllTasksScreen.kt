package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MONTH_SHORT_ID
import com.example.data.TaskEntity
import com.example.data.TaskFilter
import com.example.data.dayOfWeekNameId
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BackPillButton
import com.example.ui.components.NeumorphicCheckboxVisual
import com.example.ui.components.glassDark
import com.example.ui.components.glassFabBlue
import com.example.ui.components.glassLight
import com.example.ui.components.glassPill
import com.example.ui.viewmodel.NoteCollegeUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AllTasksScreen(
    uiState: NoteCollegeUiState,
    initialCourseFilter: String?,
    initiallyExpandFilterPanel: Boolean,
    onBack: () -> Unit,
    onOpenAccount: () -> Unit,
    onToggleTaskDone: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var activeFilter by rememberSaveable { mutableStateOf(TaskFilter.ALL) }
    var activeCourse by rememberSaveable { mutableStateOf(initialCourseFilter ?: "all") }
    var filterPanelExpanded by rememberSaveable { mutableStateOf(initiallyExpandFilterPanel) }

    val availableCourses = uiState.tasks.map { it.courseCode }.distinct()
    val avatarInitials = com.example.data.initialsFromName(uiState.settings.googleAccountName)

    val filteredTasks = uiState.tasks.filter { task ->
        val matchesStatus = when (activeFilter) {
            TaskFilter.ALL -> true
            TaskFilter.PENDING -> !task.isDone
            TaskFilter.TODAY -> task.isToday
            TaskFilter.DONE -> task.isDone
        }
        val matchesCourse = activeCourse == "all" || task.courseCode.equals(activeCourse, ignoreCase = true)
        val q = searchQuery.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            task.title.lowercase().contains(q) ||
            task.courseCode.lowercase().contains(q) ||
            task.courseName.lowercase().contains(q)
        matchesStatus && matchesCourse && matchesQuery
    }

    val grouped = filteredTasks
        .groupBy { Triple(it.year, it.month, it.dayOfMonth) }
        .toSortedMap(compareBy({ it.first }, { it.second }, { it.third }))

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 128.dp),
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
                        BackPillButton(
                            onClick = onBack,
                            isGlassStyle = true,
                            contentDescriptionText = "Kembali ke Beranda",
                        )
                        Text(
                            text = "Note College",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Text(
                        text = "Semua Tugas",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${uiState.pendingCount} belum selesai · ${uiState.doneCount} selesai",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AvatarBadge(initials = avatarInitials, isGlassStyle = true, onClick = onOpenAccount)
            }
        }

        // Search Bar + Collapsible Course Filter Panel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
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
                                .testTag("all_tasks_search_input"),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(
                                role = Role.Button,
                                onClick = { filterPanelExpanded = !filterPanelExpanded },
                            )
                            .semantics { contentDescription = "Buka filter mata kuliah" }
                            .testTag("toggle_filter_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .glassFabBlue(cornerRadius = 12.dp),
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

                AnimatedVisibility(
                    visible = filterPanelExpanded,
                    enter = fadeIn(tween(200, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) +
                        expandVertically(tween(200, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))),
                    exit = fadeOut(tween(180, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) +
                        shrinkVertically(tween(180, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassLight(cornerRadius = 24.dp)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Mata Kuliah",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(role = Role.Button) {
                                        activeCourse = "all"
                                        activeFilter = TaskFilter.ALL
                                        searchQuery = ""
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp)
                                    .testTag("reset_filter_button"),
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CourseFilterChip(
                                label = "Semua Matkul",
                                selected = activeCourse == "all",
                                onClick = { activeCourse = "all" },
                            )
                            availableCourses.forEach { code ->
                                CourseFilterChip(
                                    label = code,
                                    selected = activeCourse == code,
                                    onClick = { activeCourse = code },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Status Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TaskFilter.entries.forEach { filter ->
                    val selected = activeFilter == filter
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(role = Role.Tab) { activeFilter = filter }
                            .testTag("status_chip_${filter.name}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = if (selected) {
                                Modifier
                                    .glassDark(cornerRadius = 50.dp)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            } else {
                                Modifier
                                    .glassPill(cornerRadius = 50.dp)
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            },
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Grouped Day Timeline List
        if (grouped.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassLight(cornerRadius = 24.dp)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Tidak ada tugas sesuai filter saat ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            grouped.forEach { (dateKey, dayTasks) ->
                val (year, month, day) = dateKey
                val dayName = dayOfWeekNameId(year, month, day)
                val monthShort = MONTH_SHORT_ID.getOrElse(month - 1) { "" }
                val firstTask = dayTasks.firstOrNull()
                val groupHeading = when {
                    firstTask?.isToday == true -> "Hari Ini · $dayName, $day $monthShort"
                    firstTask?.isTomorrow == true -> "Besok · $dayName, $day $monthShort"
                    else -> "$dayName, $day $monthShort"
                }

                item(key = "group_${year}_${month}_$day") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = groupHeading,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Box(
                                modifier = Modifier
                                    .glassPill(cornerRadius = 50.dp)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "${dayTasks.size} jadwal",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }

                        // Timeline Rail + Cards
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            dayTasks.forEach { task ->
                                val dotColor = when {
                                    task.isDone -> MaterialTheme.colorScheme.primary
                                    task.isAlarmEnabled -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.outline
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(22.dp)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.dp)
                                                .fillMaxHeight()
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .glassLight(cornerRadius = 20.dp)
                                            .clickable(role = Role.Checkbox) { onToggleTaskDone(task) }
                                            .padding(14.dp)
                                            .testTag("all_task_row_${task.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        NeumorphicCheckboxVisual(checked = task.isDone)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = task.formattedTime,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = MaterialTheme.colorScheme.secondary,
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .glassPill(cornerRadius = 8.dp)
                                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                                ) {
                                                    Text(
                                                        text = task.courseCode,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (task.isDone) {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        } else {
                                                            MaterialTheme.colorScheme.secondary
                                                        },
                                                    )
                                                }
                                            }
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
                                        }
                                        val trailingIcon = when {
                                            !task.isSynced -> Icons.Filled.CloudOff
                                            task.isDone -> Icons.Filled.NotificationsOff
                                            task.isAlarmEnabled -> Icons.Filled.NotificationsActive
                                            else -> Icons.Filled.CloudDone
                                        }
                                        Icon(
                                            imageVector = trailingIcon,
                                            contentDescription = null,
                                            tint = if (!task.isDone && task.isAlarmEnabled && task.isSynced) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CourseFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("course_filter_$label"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = if (selected) {
                Modifier
                    .glassFabBlue(cornerRadius = 50.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            } else {
                Modifier
                    .glassPill(cornerRadius = 50.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            },
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
