package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Medication
import com.example.ui.theme.WarningOrange
import com.example.util.SchedulingEngine
import com.example.util.UrgencyLevel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddMedicationForm(
    onAdd: (name: String, dosage: String, color: String, intervalHours: Int, totalPills: Int, pillsPerDose: Int, startTime: Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("") }
    var color by remember { mutableStateOf("blue") }

    // Interal preset selection
    val intervalPresets = listOf(
        PresetOption("Every 4h", 4),
        PresetOption("Every 6h", 6),
        PresetOption("Every 8h", 8),
        PresetOption("Every 12h", 12),
        PresetOption("Once daily", 24),
        PresetOption("Every 2 days", 48)
    )
    var selectedIntervalHours by remember { mutableIntStateOf(8) }
    var useCustomInterval by remember { mutableStateOf(false) }
    var customIntervalString by remember { mutableStateOf("") }

    val effectiveInterval = if (useCustomInterval) {
        customIntervalString.toIntOrNull() ?: 8
    } else {
        selectedIntervalHours
    }

    // Strip presets
    val pillCountPresets = listOf(7, 10, 14, 21, 28, 30)
    var selectedTotalPills by remember { mutableIntStateOf(14) }
    var customPillString by remember { mutableStateOf("14") }

    var pillsPerDose by remember { mutableIntStateOf(1) }

    var startNow by remember { mutableStateOf(true) }
    // Pre-filled relative calendar shift (e.g. start hours to delay)
    var startDelayHoursString by remember { mutableStateOf("0") }

    val computedStartTime = remember(startNow, startDelayHoursString) {
        val delayMs = if (!startNow) (startDelayHoursString.toLongOrNull() ?: 0L) * 3600L * 1000L else 0L
        System.currentTimeMillis() + delayMs
    }

    // Dynamic schedule preview calculation
    val previewMed = remember(name, dosage, color, effectiveInterval, selectedTotalPills, pillsPerDose, computedStartTime) {
        Medication(
            name = name.ifBlank { "Medication" },
            dosage = dosage,
            color = color,
            intervalHours = effectiveInterval,
            startTime = computedStartTime,
            nextDoseTime = computedStartTime,
            totalPills = selectedTotalPills,
            remainingPills = selectedTotalPills,
            pillsPerDose = pillsPerDose
        )
    }
    val previewSchedule = remember(previewMed) { SchedulingEngine.calculateSchedule(previewMed) }

    val isFormValid = name.isNotBlank() && effectiveInterval > 0 && selectedTotalPills > 0 && pillsPerDose > 0

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Form Header with Back control
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .testTag("form_back_button")
                    .size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Default.ArrowBack,
                    contentDescription = "Go Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "Add Medication",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Configure your reminder schedule",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                )
            }
        }

        // Section: Medication Identity Details
        FormSection(title = "Medication Details") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Name Input
                Column {
                    Text(
                        text = "NAME *",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("e.g. Amoxicillin, Vitamin D") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("med_name_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        )
                    )
                }

                // Dosage Input
                Column {
                    Text(
                        text = "DOSAGE",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = dosage,
                        onValueChange = { dosage = it },
                        placeholder = { Text("e.g. 500mg, 1 tablet") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("med_dosage_input"),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        )
                    )
                }

                // Color Selection Row
                Column {
                    Text(
                        text = "COLOR",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val colorsList = listOf("blue", "green", "purple", "orange", "pink", "teal")
                        colorsList.forEach { colorId ->
                            val medColor = getMedColor(colorId)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(medColor)
                                    .clickable { color = colorId }
                                    .border(
                                        width = if (color == colorId) 4.dp else 0.dp,
                                        color = if (color == colorId) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Section: Reminders & Schedule Intervals
        FormSection(title = "Reminder Interval") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Preset options grid / chip set
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    intervalPresets.forEach { preset ->
                        val isSelected = !useCustomInterval && selectedIntervalHours == preset.hours
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(40))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                )
                                .clickable {
                                    useCustomInterval = false
                                    selectedIntervalHours = preset.hours
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = preset.label,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        }
                    }

                    // Custom toggle chip
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(40))
                            .background(
                                if (useCustomInterval) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                            )
                            .clickable { useCustomInterval = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Custom",
                            fontSize = 13.sp,
                            fontWeight = if (useCustomInterval) FontWeight.Bold else FontWeight.Medium,
                            color = if (useCustomInterval) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }
                }

                // Custom Interval Input
                AnimatedVisibility(visible = useCustomInterval) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = customIntervalString,
                            onValueChange = { input ->
                                if (input.isEmpty() || input.all { it.isDigit() }) {
                                    customIntervalString = input
                                }
                            },
                            placeholder = { Text("e.g. 10") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .width(120.dp)
                                .height(48.dp)
                                .testTag("custom_interval_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Text(text = "hours interval", fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                    }
                }

                // Start now vs Starting delay
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { startNow = !startNow }
                    ) {
                        Checkbox(
                            checked = startNow,
                            onCheckedChange = { startNow = it }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Start Immediately",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    AnimatedVisibility(visible = !startNow) {
                        Column {
                            Text(
                                text = "START DELAY (HOURS FROM NOW)",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = startDelayHoursString,
                                onValueChange = { input ->
                                    if (input.isEmpty() || input.all { it.isDigit() }) {
                                        startDelayHoursString = input
                                    }
                                },
                                placeholder = { Text("e.g. 2") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section: Strip Blister Inventory Setup
        FormSection(title = "Strip Inventory") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Total pills chip sets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pillCountPresets.forEach { count ->
                        val isSelected = selectedTotalPills == count
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                )
                                .clickable {
                                    selectedTotalPills = count
                                    customPillString = count.toString()
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$count",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                // Custom Total Pills Input
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = customPillString,
                        onValueChange = { input ->
                            if (input.isEmpty() || input.all { it.isDigit() }) {
                                customPillString = input
                                selectedTotalPills = input.toIntOrNull() ?: 14
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .width(120.dp)
                            .height(48.dp)
                            .testTag("total_pills_input"),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Text(text = "total pills in strip", fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f))
                }

                // Pills Per Dose Setting
                Column {
                    Text(
                        text = "PILLS PER DOSE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(1, 2, 3).forEach { doseVal ->
                            val isSelected = pillsPerDose == doseVal
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                    )
                                    .clickable { pillsPerDose = doseVal }
                                    .border(
                                        width = if (isSelected) 1.dp else 0.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.outline else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$doseVal",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Smart Schedule Preview Card (with high border contrast)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.04f)
            ),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Smart Schedule",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Smart Schedule Preview",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PreviewCell(
                        label = "Total Doses",
                        value = "${previewSchedule.totalDoses}",
                        modifier = Modifier.weight(1f)
                    )

                    PreviewCell(
                        label = "Days Covered",
                        value = String.format("%.1f d", previewSchedule.daysRemaining),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                PreviewCell(
                    label = "Blister Strip exhaustion date",
                    value = if (previewSchedule.totalDoses > 0) SchedulingEngine.formatDateTime(previewSchedule.exhaustionDate) else "—",
                    modifier = Modifier.fillMaxWidth()
                )

                if (previewSchedule.urgencyLevel != UrgencyLevel.SAFE) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Short supply",
                            tint = WarningOrange,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Short supply — consider a larger strip count",
                            color = WarningOrange,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Action add medication submission button
        Button(
            onClick = {
                if (isFormValid) {
                    onAdd(
                        name.trim(),
                        dosage.trim(),
                        color,
                        effectiveInterval,
                        selectedTotalPills,
                        pillsPerDose,
                        computedStartTime
                    )
                }
            },
            enabled = isFormValid,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("submit_medication_button")
        ) {
            Text("Add Medication", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun FormSection(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
fun PreviewCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.05f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

data class PresetOption(
    val label: String,
    val hours: Int
)
