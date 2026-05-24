package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Medication
import com.example.ui.theme.WarningOrange
import com.example.util.SchedulingEngine
import com.example.util.UrgencyLevel

@Composable
fun InventoryView(
    medications: List<Medication>,
    onRefill: (String, Int) -> Unit,
    onDelete: (String) -> Unit,
    onNavigateToAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (medications.isEmpty()) {
        EmptyInventoryState(onNavigateToAdd = onNavigateToAdd)
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "BLISTER STRIP INVENTORY — ${medications.size} MEDICATION${if (medications.size != 1) "S" else ""}",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                letterSpacing = 1.sp
            )
        }

        items(medications) { med ->
            InventoryItemCard(
                medication = med,
                onRefill = onRefill,
                onDelete = onDelete
            )
        }
    }
}

@Composable
fun InventoryItemCard(
    medication: Medication,
    onRefill: (String, Int) -> Unit,
    onDelete: (String) -> Unit
) {
    val schedule = remember(medication) { SchedulingEngine.calculateSchedule(medication) }
    val displayColor = getMedColor(medication.color)
    val pct = remember(medication) {
        if (medication.totalPills > 0) {
            (medication.remainingPills.toFloat() / medication.totalPills.toFloat()) * 100f
        } else 0f
    }
    val isExhausted = medication.isExhausted

    val urgencyColor = when {
        isExhausted -> MaterialTheme.colorScheme.outline
        schedule.urgencyLevel == UrgencyLevel.CRITICAL -> MaterialTheme.colorScheme.error
        schedule.urgencyLevel == UrgencyLevel.WARNING -> WarningOrange
        else -> displayColor
    }

    var showRefillPanel by remember { mutableStateOf(false) }
    var refillCountString by remember { mutableStateOf(medication.totalPills.toString()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inventory_card_${medication.id}"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Column {
            // Colored top brand thick bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(displayColor)
            )

            Column(modifier = Modifier.padding(18.dp)) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(displayColor.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(displayColor, CircleShape)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = medication.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${medication.dosage} · ${medication.intervalHours}h interval",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = { showRefillPanel = !showRefillPanel },
                            modifier = Modifier.testTag("test_refill_button_${medication.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refill strip",
                                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }

                        IconButton(
                            onClick = { onDelete(medication.id) },
                            modifier = Modifier.testTag("test_delete_button_${medication.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete medication",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Beautiful custom Blister/Pill strip visualization
                PillStripVisualGrid(
                    remaining = medication.remainingPills,
                    total = medication.totalPills,
                    color = displayColor
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Stats Dashboard Grid (3 columns)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBox(
                        label = "Remaining",
                        value = "${medication.remainingPills}",
                        subText = "of ${medication.totalPills} total",
                        color = urgencyColor,
                        modifier = Modifier.weight(1f)
                    )

                    StatBox(
                        label = "Days Covered",
                        value = if (isExhausted) "Now" else SchedulingEngine.formatDaysRemaining(schedule.daysRemaining),
                        subText = if (isExhausted) "—" else SchedulingEngine.formatDate(schedule.exhaustionDate),
                        color = urgencyColor,
                        modifier = Modifier.weight(1.1f)
                    )

                    StatBox(
                        label = "Runs Out",
                        value = if (isExhausted) "Exhausted" else schedule.exhaustionDate.let {
                            java.text.SimpleDateFormat("MMM dd", java.util.Locale.getDefault()).format(java.util.Date(it))
                        },
                        subText = if (isExhausted) "—" else SchedulingEngine.formatTime(schedule.exhaustionDate),
                        color = urgencyColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Nice responsive level indicator progress line
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Blister Strip level",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                        Text(
                            text = "${Math.round(pct)}% remaining",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = urgencyColor
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    LinearProgressIndicator(
                        progress = { pct / 100f },
                        color = urgencyColor,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }

                // Expandable interactive refill entry panel
                AnimatedVisibility(visible = showRefillPanel) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Refill Blister Strip",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = refillCountString,
                                    onValueChange = { input ->
                                        if (input.isEmpty() || input.all { it.isDigit() }) {
                                            refillCountString = input
                                        }
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = LocalTextStyle.current.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(48.dp)
                                        .testTag("dialog_refill_count_input"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                    )
                                )

                                Text(
                                    text = "pills",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )

                                Spacer(modifier = Modifier.weight(1f))

                                Button(
                                    onClick = {
                                        val count = refillCountString.toIntOrNull() ?: medication.totalPills
                                        if (count > 0) {
                                            onRefill(medication.id, count)
                                            showRefillPanel = false
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("dialog_refill_submit")
                                ) {
                                    Text("Refill", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }

                                TextButton(
                                    onClick = { showRefillPanel = false },
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Cancel", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }

                // If urgently low warning banner
                if (schedule.urgencyLevel != UrgencyLevel.SAFE && !isExhausted) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (schedule.urgencyLevel == UrgencyLevel.CRITICAL)
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                                else WarningOrange.copy(alpha = 0.08f)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Low Warning",
                                tint = urgencyColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (schedule.urgencyLevel == UrgencyLevel.CRITICAL)
                                    "Less than 1 day left — refill urgently!"
                                else "Less than 3 days left — plan your refill.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = urgencyColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PillStripVisualGrid(
    remaining: Int,
    total: Int,
    color: Color
) {
    val displayCount = Math.min(total, 28)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Adaptive Grid Box using FlowRow
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                maxItemsInEachRow = 14
            ) {
                for (i in 0 until displayCount) {
                    val isFilled = i < remaining
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(14.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isFilled) color
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            )
                    )
                }
            }

            if (total > 28) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Showing 28 of $total pills in strip",
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun StatBox(
    label: String,
    value: String,
    subText: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.02f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.04f)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                textAlign = TextAlign.Center,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = color,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subText,
                    fontSize = 9.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun EmptyInventoryState(onNavigateToAdd: () -> Unit) {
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
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.secondary, CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Inventory list is empty",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Track your medication blister strips, see fractional days covered, and set quick refill actions.",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 20.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onNavigateToAdd,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth(0.81f)
                    .height(52.dp)
            ) {
                Text("Get Started by Adding medication", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
