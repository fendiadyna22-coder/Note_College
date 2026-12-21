package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.DEFAULT_MARKER_OPTIONS
import com.example.data.MONTH_NAMES_ID
import com.example.data.MONTH_SHORT_ID
import com.example.data.TaskEntity
import com.example.data.daysInMonth
import com.example.data.leadingDaysMonFirst
import com.example.ui.components.AvatarBadge
import com.example.ui.components.BackPillButton
import com.example.ui.components.neuDark
import com.example.ui.components.neuInset
import com.example.ui.components.neuRaised
import com.example.ui.components.neuRaisedSm
import com.example.ui.theme.MarkerBlue
import com.example.ui.theme.MarkerCharcoal
import com.example.ui.theme.MarkerGreen
import com.example.ui.theme.MarkerPurple
import com.example.ui.theme.MarkerRed

private fun markerColorFromHex(hex: String): Color = when (hex.uppercase()) {
    "#2B2F3A" -> MarkerCharcoal
    "#3B5998" -> MarkerBlue
    "#B91C1C" -> MarkerRed
    "#15803D" -> MarkerGreen
    "#6D28D9" -> MarkerPurple
    else -> MarkerCharcoal
}

private fun markerColorOrNullForPicker(hex: String): Color? = when (hex.uppercase()) {
    "#2B2F3A" -> MarkerCharcoal
    "#3B5998" -> MarkerBlue
    "#B91C1C" -> MarkerRed
    "#15803D" -> MarkerGreen
    "#6D28D9" -> MarkerPurple
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewReminderScreen(
    preselectedDay: Int,
    preselectedMonth: Int,
    preselectedYear: Int,
    avatarInitials: String = "NC",
    existingTasks: List<TaskEntity> = emptyList(),
    onBack: () -> Unit,
    onOpenAccount: () -> Unit,
    onSave: (
        title: String,
        course: String,
        note: String,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        isImportant: Boolean,
        markerColorHex: String,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var title by rememberSaveable { mutableStateOf("") }
    var course by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var isImportant by rememberSaveable { mutableStateOf(false) }
    var selectedColorHex by rememberSaveable { mutableStateOf("#2B2F3A") }

    var viewYear by rememberSaveable { mutableIntStateOf(preselectedYear) }
    var viewMonth by rememberSaveable { mutableIntStateOf(preselectedMonth.coerceIn(1, 12)) }
    var selectedYear by rememberSaveable { mutableIntStateOf(preselectedYear) }
    var selectedMonth by rememberSaveable { mutableIntStateOf(preselectedMonth.coerceIn(1, 12)) }
    var selectedDay by rememberSaveable { mutableIntStateOf(preselectedDay.coerceIn(1, 31)) }

    var selectedHour by rememberSaveable { mutableIntStateOf(14) }
    var selectedMinute by rememberSaveable { mutableIntStateOf(0) }
    var showAnalogDial by rememberSaveable { mutableStateOf(true) }
    var clockSyncKey by remember { mutableIntStateOf(0) }

    var feedback by rememberSaveable { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    val selectedColorOption = DEFAULT_MARKER_OPTIONS.firstOrNull { it.hex == selectedColorHex }
        ?: DEFAULT_MARKER_OPTIONS[1]
    val selectedDateText = "$selectedDay ${MONTH_SHORT_ID.getOrElse(selectedMonth - 1) { "" }} $selectedYear"
    val existingTasksInViewMonth = remember(existingTasks, viewYear, viewMonth) {
        existingTasks
            .filter { it.year == viewYear && it.month == viewMonth }
            .groupBy { it.dayOfMonth }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding(),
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
                        text = "Pengingat Baru",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                AvatarBadge(initials = avatarInitials, onClick = onOpenAccount)
            }
        }

        // Nama Tugas
        item {
            InsetLabeledTextField(
                label = "Nama tugas",
                value = title,
                onValueChange = { title = it },
                placeholder = "Contoh: Tugas 1 - Laporan Praktikum",
                testTag = "input_task_title",
            )
        }

        // Mata Kuliah
        item {
            InsetLabeledTextField(
                label = "Mata kuliah",
                value = course,
                onValueChange = { course = it },
                placeholder = "Contoh: IF101 - Pemrograman Dasar",
                testTag = "input_task_course",
            )
        }

        // Prioritas Tugas Segmented Control
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Prioritas tugas",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(cornerRadius = 50.dp)
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PrioritySegmentButton(
                        label = "Biasa (Normal)",
                        icon = Icons.Filled.TaskAlt,
                        selected = !isImportant,
                        onClick = {
                            isImportant = false
                            if (selectedColorHex == "#B91C1C") selectedColorHex = "#2B2F3A"
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "priority_normal_btn",
                    )
                    PrioritySegmentButton(
                        label = "Tugas Penting",
                        icon = Icons.Filled.Star,
                        selected = isImportant,
                        onClick = {
                            isImportant = true
                            selectedColorHex = "#B91C1C"
                        },
                        modifier = Modifier.weight(1f),
                        testTag = "priority_important_btn",
                    )
                }
            }
        }

        // Tanggal Pengingat + Interactive Calendar with Color Markers
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Tanggal pengingat",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Box(
                        modifier = Modifier
                            .neuRaisedSm(cornerRadius = 12.dp)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = selectedDateText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(cornerRadius = 30.dp)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Color marker selector row
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Tandai warna tanggal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = selectedColorOption.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val isNoneSelected = selectedColorHex == "none"
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable(role = Role.Button) { selectedColorHex = "none" }
                                    .testTag("marker_none_btn"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .neuInset(cornerRadius = 50.dp)
                                        .then(
                                            if (isNoneSelected) {
                                                Modifier.border(
                                                    1.5.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    CircleShape,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = "Tanpa",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                DEFAULT_MARKER_OPTIONS.drop(1).forEach { opt ->
                                    val isSel = selectedColorHex == opt.hex
                                    val dotColor = markerColorFromHex(opt.hex)
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable(role = Role.Button) { selectedColorHex = opt.hex }
                                            .semantics { contentDescription = opt.contentDesc }
                                            .testTag("marker_${opt.hex}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (isSel) 28.dp else 24.dp)
                                                .clip(CircleShape)
                                                .then(
                                                    if (isSel) {
                                                        Modifier
                                                            .border(
                                                                2.dp,
                                                                MaterialTheme.colorScheme.primary,
                                                                CircleShape,
                                                            )
                                                            .padding(3.dp)
                                                            .clip(CircleShape)
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                                .background(dotColor),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Month Header Prev / Next
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(role = Role.Button) {
                                    if (viewMonth == 1) {
                                        viewMonth = 12
                                        viewYear -= 1
                                    } else {
                                        viewMonth -= 1
                                    }
                                }
                                .semantics { contentDescription = "Bulan sebelumnya" }
                                .testTag("cal_prev_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .neuRaisedSm(cornerRadius = 17.dp),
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
                            text = "${MONTH_NAMES_ID.getOrElse(viewMonth - 1) { "" }} $viewYear",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(role = Role.Button) {
                                    if (viewMonth == 12) {
                                        viewMonth = 1
                                        viewYear += 1
                                    } else {
                                        viewMonth += 1
                                    }
                                }
                                .semantics { contentDescription = "Bulan berikutnya" }
                                .testTag("cal_next_btn"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .neuRaisedSm(cornerRadius = 17.dp),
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

                    // Day labels
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    // Interactive Month Grid with Leading/Trailing muted days & existing task colors
                    val leadEmpty = leadingDaysMonFirst(viewYear, viewMonth)
                    val curMonthDays = daysInMonth(viewYear, viewMonth)
                    val prevMonth = if (viewMonth == 1) 12 else viewMonth - 1
                    val prevYear = if (viewMonth == 1) viewYear - 1 else viewYear
                    val prevMonthDays = daysInMonth(prevYear, prevMonth)
                    val totalCells = ((leadEmpty + curMonthDays + 6) / 7) * 7
                    val activeMarkerColor = markerColorFromHex(selectedColorHex)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (row in 0 until totalCells / 7) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                for (col in 0 until 7) {
                                    val idx = row * 7 + col
                                    when {
                                        idx < leadEmpty -> {
                                            val d = prevMonthDays - leadEmpty + 1 + idx
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "$d",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                                )
                                            }
                                        }
                                        idx < leadEmpty + curMonthDays -> {
                                            val d = idx - leadEmpty + 1
                                            val isSelected = viewYear == selectedYear && viewMonth == selectedMonth && d == selectedDay
                                            val dayExistingColors = existingTasksInViewMonth[d]
                                                .orEmpty()
                                                .mapNotNull { t ->
                                                    markerColorOrNullForPicker(t.markerColorHex)
                                                        ?: if (t.isImportant) MarkerRed else null
                                                }
                                                .distinct()

                                            val cellModifier = when {
                                                isSelected && selectedColorHex == "none" -> Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .border(
                                                        2.dp,
                                                        MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(10.dp),
                                                    )
                                                isSelected -> Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(activeMarkerColor)
                                                dayExistingColors.isNotEmpty() -> Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(dayExistingColors.first().copy(alpha = 0.16f))
                                                else -> Modifier.clip(RoundedCornerShape(10.dp))
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .then(cellModifier)
                                                    .clickable(role = Role.Button) {
                                                        selectedYear = viewYear
                                                        selectedMonth = viewMonth
                                                        selectedDay = d
                                                    }
                                                    .padding(vertical = 6.dp)
                                                    .testTag("picker_day_$d"),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = "$d",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = if (isSelected || dayExistingColors.isNotEmpty()) {
                                                                FontWeight.Bold
                                                            } else {
                                                                FontWeight.Medium
                                                            },
                                                        ),
                                                        color = if (isSelected && selectedColorHex != "none") {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else if (dayExistingColors.isNotEmpty()) {
                                                            dayExistingColors.first()
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurface
                                                        },
                                                    )
                                                    if (dayExistingColors.isNotEmpty()) {
                                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            dayExistingColors.take(3).forEach { c ->
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(4.dp)
                                                                        .clip(CircleShape)
                                                                        .background(
                                                                            if (isSelected && selectedColorHex != "none") {
                                                                                Color.White
                                                                            } else {
                                                                                c
                                                                            },
                                                                        ),
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        Spacer(Modifier.height(4.dp))
                                                    }
                                                }
                                            }
                                        }
                                        else -> {
                                            val d = idx - (leadEmpty + curMonthDays) + 1
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = "$d",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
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

        // Waktu Pengingat (Jam Analog Interaktif & Presisi 1 Menit)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Waktu pengingat (Jam Analog)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .neuRaisedSm(cornerRadius = 12.dp)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .testTag("selected_time_badge"),
                        ) {
                            Text(
                                text = String.format("%02d:%02d WIB", selectedHour, selectedMinute),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .neuRaisedSm(cornerRadius = 12.dp)
                                .clickable(role = Role.Button) { showAnalogDial = !showAnalogDial }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("toggle_time_input_mode"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (showAnalogDial) Icons.Filled.Keyboard else Icons.Filled.AccessTime,
                                    contentDescription = if (showAnalogDial) "Ganti ke ketik manual" else "Ganti ke jam analog",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (showAnalogDial) "Ketik" else "Analog",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(cornerRadius = 30.dp)
                        .padding(horizontal = 14.dp, vertical = 16.dp)
                        .testTag("analog_time_picker_card"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    key(clockSyncKey) {
                        val timePickerState = rememberTimePickerState(
                            initialHour = selectedHour,
                            initialMinute = selectedMinute,
                            is24Hour = true,
                        )

                        LaunchedEffect(timePickerState.hour, timePickerState.minute) {
                            selectedHour = timePickerState.hour
                            selectedMinute = timePickerState.minute
                        }

                        val pickerColors = TimePickerDefaults.colors(
                            clockDialColor = MaterialTheme.colorScheme.surfaceVariant,
                            clockDialSelectedContentColor = MaterialTheme.colorScheme.onSecondary,
                            clockDialUnselectedContentColor = MaterialTheme.colorScheme.onSurface,
                            selectorColor = MaterialTheme.colorScheme.secondary,
                            containerColor = MaterialTheme.colorScheme.surface,
                            timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                            timeSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                            timeSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurface,
                        )

                        if (showAnalogDial) {
                            TimePicker(
                                state = timePickerState,
                                colors = pickerColors,
                                layoutType = TimePickerLayoutType.Vertical,
                                modifier = Modifier.testTag("analog_clock_dial"),
                            )
                        } else {
                            TimeInput(
                                state = timePickerState,
                                colors = pickerColors,
                                modifier = Modifier.testTag("manual_time_input"),
                            )
                        }
                    }

                    // Presisi ±1 Menit Stepper untuk penyesuaian menit sangat detail
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuInset(cornerRadius = 18.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .neuRaisedSm(cornerRadius = 12.dp)
                                .clickable(role = Role.Button) {
                                    val totalMinutes = ((selectedHour * 60 + selectedMinute) - 1 + 1440) % 1440
                                    selectedHour = totalMinutes / 60
                                    selectedMinute = totalMinutes % 60
                                    clockSyncKey += 1
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("minute_minus_one"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = "Kurangi 1 menit",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "1 mnt",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        Text(
                            text = "Geser jarum atau atur per 1 menit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                        )

                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .neuRaisedSm(cornerRadius = 12.dp)
                                .clickable(role = Role.Button) {
                                    val totalMinutes = (selectedHour * 60 + selectedMinute + 1) % 1440
                                    selectedHour = totalMinutes / 60
                                    selectedMinute = totalMinutes % 60
                                    clockSyncKey += 1
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("minute_plus_one"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Tambah 1 menit",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "1 mnt",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }
        }

        // Catatan Tambahan
        item {
            InsetLabeledTextField(
                label = "Catatan tambahan",
                value = note,
                onValueChange = { note = it },
                placeholder = "Tulis detail tugas atau link pengumpulan...",
                singleLine = false,
                minHeightDp = 96,
                testTag = "input_task_note",
            )
        }

        // Simpan Button
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .neuDark(cornerRadius = 20.dp, fillColor = MaterialTheme.colorScheme.primary)
                    .clickable(role = Role.Button, enabled = !isSaving) {
                        val trimmed = title.trim()
                        if (trimmed.isEmpty()) {
                            feedback = "Masukkan nama tugas terlebih dahulu."
                        } else {
                            isSaving = true
                            val courseName = course.trim().ifBlank { "Kuliah" }
                            onSave(
                                trimmed,
                                courseName,
                                note,
                                selectedYear,
                                selectedMonth,
                                selectedDay,
                                selectedHour,
                                selectedMinute,
                                isImportant,
                                selectedColorHex,
                            )
                        }
                    }
                    .padding(vertical = 16.dp)
                    .testTag("save_reminder_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Simpan",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }

        if (feedback.isNotBlank()) {
            item {
                Text(
                    text = feedback,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

@Composable
private fun InsetLabeledTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    singleLine: Boolean = true,
    minHeightDp: Int = 48,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .neuInset(cornerRadius = 20.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (!singleLine) Modifier.height(minHeightDp.dp) else Modifier)
                    .testTag(testTag),
            )
        }
    }
}

@Composable
private fun PrioritySegmentButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(
                if (selected) {
                    Modifier.neuDark(cornerRadius = 50.dp, fillColor = MaterialTheme.colorScheme.primary)
                } else {
                    Modifier.clip(CircleShape)
                },
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
        )
    }
}
