package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Medication
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningOrange
import com.example.util.SchedulingEngine
import com.example.util.UrgencyLevel

@Composable
fun DailyView(
    medications: List<Medication>,
    onTake: (String) -> Unit,
    onSkip: (String) -> Unit,
    onNavigateToAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val now = System.currentTimeMillis()

    // 1. Calculate today's chronological schedule entries
    val todayEntries = remember(medications) {
        val list = mutableListOf<DoseEntry>()
        for (med in medications) {
            if (!med.active || med.isExhausted) continue
            val schedule = SchedulingEngine.calculateSchedule(med)
            val todayDoses = SchedulingEngine.getTodaysDoses(schedule.allDoseTimes)
            for (doseTime in todayDoses) {
                val diffMin = (doseTime - now) / 60000.0
                val status = when {
                    diffMin < -5 -> DoseStatus.OVERDUE
                    diffMin <= 15 -> DoseStatus.DUE
                    else -> DoseStatus.UPCOMING
                }
                list.add(DoseEntry(doseTime, med, status))
            }
        }
        list.sortedBy { it.time }
    }

    // 2. Identify the single earliest upcoming/overdue next dose
    val nextDose = remember(medications) {
        if (medications.isEmpty()) null
        else {
            var earliestMed: Medication? = null
            var earliestTime = Long.MAX_VALUE
            for (med in medications) {
                if (!med.active || med.isExhausted) continue
                if (med.nextDoseTime < earliestTime) {
                    earliestTime = med.nextDoseTime
                    earliestMed = med
                }
            }
            if (earliestMed != null) Pair(earliestMed, earliestTime) else null
        }
    }

    if (medications.isEmpty()) {
        EmptyMedicationState(onNavigateToAdd = onNavigateToAdd)
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Hero Section if we have a next dose
        nextDose?.let { (med, time) ->
            item {
                NextDoseHeroCard(
                    medication = med,
                    time = time,
                    onTake = { onTake(med.id) },
                    onSkip = { onSkip(med.id) }
                )
            }
        }

        // Today's schedule timeline header
        item {
            Column {
                Text(
                    text = "TODAY'S SCHEDULE — ${SchedulingEngine.formatDate(now).uppercase()}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (todayEntries.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No doses scheduled for today",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }

        // List today's timeline entries
        if (todayEntries.isNotEmpty()) {
            items(todayEntries) { entry ->
                TimelineEntryRow(entry = entry)
            }
        }

        // All active medications list
        item {
            Text(
                text = "ALL TRACKED MEDICATIONS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                letterSpacing = 1.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        items(medications) { med ->
            MedicationCompactCard(
                medication = med,
                onTake = { onTake(med.id) },
                onSkip = { onSkip(med.id) }
            )
        }
    }
}

@Composable
fun NextDoseHeroCard(
    medication: Medication,
    time: Long,
    onTake: () -> Unit,
    onSkip: () -> Unit
) {
    val relative = SchedulingEngine.formatRelative(time)
    val isOverdue = time < System.currentTimeMillis()
    val themeColor = getMedColor(medication.color)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("next_dose_hero_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.Transparent
        )
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            themeColor.copy(alpha = 0.85f),
                            themeColor.darken(0.3f).copy(alpha = 0.95f)
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Overdue / Next Dose badge
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isOverdue) "OVERDUE" else "NEXT REMINDER",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // Remaining pill counter bubble
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${medication.remainingPills}",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "pills left",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = medication.name,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = medication.dosage,
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = SchedulingEngine.formatTime(time),
                    color = Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp
                )

                Text(
                    text = relative,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onTake,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = themeColor
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("hero_take_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Take Dose"
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Take Dose", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onSkip,
                        border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("hero_skip_button")
                    ) {
                        Text("Skip", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun TimelineEntryRow(entry: DoseEntry) {
    val displayColor = getMedColor(entry.medication.color)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Scheduled time text
            Text(
                text = SchedulingEngine.formatTime(entry.time),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(64.dp)
            )

            // Dynamic color indicator dot
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(displayColor, CircleShape)
            )

            Spacer(modifier = Modifier.width(16.dp))

            // Med name and dosage
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.medication.name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.medication.dosage,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            // Status label
            val statusBg = when (entry.status) {
                DoseStatus.UPCOMING -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                DoseStatus.DUE -> SuccessGreen.copy(alpha = 0.15f)
                DoseStatus.OVERDUE -> MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
            }
            val statusText = when (entry.status) {
                DoseStatus.UPCOMING -> SchedulingEngine.formatRelative(entry.time)
                DoseStatus.DUE -> "DUE"
                DoseStatus.OVERDUE -> "OVERDUE"
            }
            val statusColor = when (entry.status) {
                DoseStatus.UPCOMING -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                DoseStatus.DUE -> SuccessGreen
                DoseStatus.OVERDUE -> MaterialTheme.colorScheme.error
            }

            Box(
                modifier = Modifier
                    .background(statusBg, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = statusText.uppercase(),
                    color = statusColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun MedicationCompactCard(
    medication: Medication,
    onTake: () -> Unit,
    onSkip: () -> Unit
) {
    val schedule = remember(medication) { SchedulingEngine.calculateSchedule(medication) }
    val displayColor = getMedColor(medication.color)
    val isDue = remember(medication) { !medication.isExhausted && medication.nextDoseTime <= System.currentTimeMillis() }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("med_item_card_${medication.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            1.dp,
            when {
                medication.isExhausted -> MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                schedule.urgencyLevel == UrgencyLevel.CRITICAL -> MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                schedule.urgencyLevel == UrgencyLevel.WARNING -> WarningOrange.copy(alpha = 0.3f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Colored icon background capsule
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(displayColor.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(displayColor, CircleShape)
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = medication.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (schedule.urgencyLevel != UrgencyLevel.SAFE && !medication.isExhausted) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Urgent attention",
                                tint = if (schedule.urgencyLevel == UrgencyLevel.CRITICAL) MaterialTheme.colorScheme.error else WarningOrange,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = "${medication.dosage} · every ${medication.intervalHours}h",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.padding(top = 1.dp)
                    )

                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Next dose time label
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            val timeStr = if (medication.isExhausted) "Exhausted" else SchedulingEngine.formatTime(medication.nextDoseTime)
                            Text(
                                text = timeStr,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }

                        // Remaining pills count
                        Text(
                            text = if (medication.isExhausted) "0 pills left" else "${medication.remainingPills} pills left",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isDue) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTake,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Text("Take Now", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = onSkip,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text("Skip", fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyMedicationState(onNavigateToAdd: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Styled visual circle
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "No medications tracked yet",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Add your first medication to start scheduling dose notifications and automatically track your blister strip inventory.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onNavigateToAdd,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth(0.81f)
                    .height(52.dp)
                    .testTag("empty_state_add_button")
            ) {
                Text("Add Your First Medication", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// Helper color extension for gradients
fun Color.darken(factor: Float): Color {
    return Color(
        red = (this.red * (1f - factor)).coerceIn(0f, 1f),
        green = (this.green * (1f - factor)).coerceIn(0f, 1f),
        blue = (this.blue * (1f - factor)).coerceIn(0f, 1f),
        alpha = this.alpha
    )
}

enum class DoseStatus {
    UPCOMING,
    DUE,
    OVERDUE
}

data class DoseEntry(
    val time: Long,
    val medication: Medication,
    val status: DoseStatus
)

fun getMedColor(colorStr: String): Color {
    return when (colorStr) {
        "blue" -> Color(0xFF3B82F6)
        "green" -> Color(0xFF10B981)
        "purple" -> Color(0xFF8B5CF6)
        "orange" -> Color(0xFFF97316)
        "pink" -> Color(0xFFEC4899)
        "teal" -> Color(0xFF14B8A6)
        else -> Color(0xFF5B6AF0)
    }
}
