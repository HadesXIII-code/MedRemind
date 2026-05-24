package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.database.AppDatabase
import com.example.data.repository.MedicationRepository
import com.example.ui.components.DailyView
import com.example.ui.components.InventoryView
import com.example.ui.components.AddMedicationForm
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.ActiveScreen
import com.example.ui.viewmodel.MedicationViewModel
import com.example.ui.viewmodel.MedicationViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize Room Core Infrastructure
        val database = AppDatabase.getDatabase(this)
        val repository = MedicationRepository(database.medicationDao())
        val viewModelFactory = MedicationViewModelFactory(repository)

        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkTheme by remember { mutableStateOf(systemDark) }

            MyApplicationTheme(darkTheme = darkTheme) {
                val viewModel: MedicationViewModel = viewModel(factory = viewModelFactory)
                val medications by viewModel.medications.collectAsState()
                val activeScreen by viewModel.activeScreen.collectAsState()

                val context = LocalContext.current
                val now = System.currentTimeMillis()

                // Calculate total due doses for badge feedback
                val dueDoses = remember(medications, now) {
                    medications.count { it.active && !it.isExhausted && it.nextDoseTime <= now }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        topBar = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .background(MaterialTheme.colorScheme.background)
                            ) {
                                // 1. App Logo / Branding Row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        // Dynamic, high-contrast, professional brand logos generated for dark and light modes
                                        // Dark mode: logo_dark (represents Picsart_26-05-24_05-55-04-619.png)
                                        // Light mode: logo_light (represents Picsart_26-05-24_05-55-37-894.png)
                                        val logoResId = if (darkTheme) R.drawable.logo_dark else R.drawable.logo_light
                                        Image(
                                            painter = painterResource(id = logoResId),
                                            contentDescription = "MedRemind App Logo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Column {
                                            Text(
                                                text = "MedRemind",
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Black,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                letterSpacing = (-0.3).sp
                                            )
                                            val activeCount = medications.size
                                            Text(
                                                text = if (activeCount == 0) "No medications" else "$activeCount medication${if (activeCount != 1) "s" else ""} tracked",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
                                                lineHeight = 12.sp
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Show due alert if any dose is due
                                        if (dueDoses > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .background(MaterialTheme.colorScheme.error, RoundedCornerShape(50))
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = "$dueDoses due",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }

                                        // Dark/Light Theme Switcher button
                                        IconButton(
                                            onClick = { darkTheme = !darkTheme },
                                            modifier = Modifier.testTag("theme_toggle_button")
                                        ) {
                                            Text(
                                                text = if (darkTheme) "☀️" else "🌙",
                                                fontSize = 18.sp
                                            )
                                        }
                                    }
                                }

                                // 2. Bottom Tab Navigation (Only visible when not on ADD screen)
                                if (activeScreen != ActiveScreen.ADD) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            // Tab: Daily
                                            val isDaily = activeScreen == ActiveScreen.DAILY
                                            TabItemChip(
                                                selected = isDaily,
                                                label = "Daily",
                                                onClick = { viewModel.setScreen(ActiveScreen.DAILY) },
                                                badgeValue = if (dueDoses > 0 && !isDaily) dueDoses else 0,
                                                modifier = Modifier.testTag("tab_daily")
                                            )

                                            // Tab: Inventory
                                            val isInventory = activeScreen == ActiveScreen.INVENTORY
                                            TabItemChip(
                                                selected = isInventory,
                                                label = "Inventory",
                                                onClick = { viewModel.setScreen(ActiveScreen.INVENTORY) },
                                                badgeValue = 0,
                                                modifier = Modifier.testTag("tab_inventory")
                                            )
                                        }

                                        // "+ Add" prompt action button to toggle form
                                        Button(
                                            onClick = { viewModel.setScreen(ActiveScreen.ADD) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .height(38.dp)
                                                .testTag("add_medication_tab_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Add,
                                                contentDescription = "Add",
                                                modifier = Modifier.size(16.dp),
                                                tint = Color.White
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text("Add", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                                .navigationBarsPadding()
                        ) {
                            AnimatedContent(
                                targetState = activeScreen,
                                transitionSpec = {
                                    fadeIn() togetherWith fadeOut()
                                },
                                label = "ScreenTransition"
                            ) { screen ->
                                when (screen) {
                                    ActiveScreen.DAILY -> {
                                        DailyView(
                                            medications = medications,
                                            onTake = { id ->
                                                viewModel.acknowledgeDose(id)
                                                val m = medications.find { it.id == id }
                                                Toast.makeText(context, "Dose Taken — ${m?.name ?: "Medication"}", Toast.LENGTH_SHORT).show()
                                            },
                                            onSkip = { id ->
                                                viewModel.skipDose(id)
                                                val m = medications.find { it.id == id }
                                                Toast.makeText(context, "Dose Skipped — ${m?.name ?: "Medication"}", Toast.LENGTH_SHORT).show()
                                            },
                                            onNavigateToAdd = {
                                                viewModel.setScreen(ActiveScreen.ADD)
                                            }
                                        )
                                    }
                                    ActiveScreen.INVENTORY -> {
                                        InventoryView(
                                            medications = medications,
                                            onRefill = { id, count ->
                                                viewModel.refillStrip(id, count)
                                                val m = medications.find { it.id == id }
                                                Toast.makeText(context, "Refilled Strip: ${m?.name ?: "Medication"} with $count pills", Toast.LENGTH_SHORT).show()
                                            },
                                            onDelete = { id ->
                                                val m = medications.find { it.id == id }
                                                viewModel.deleteMedication(id)
                                                Toast.makeText(context, "Deleted ${m?.name ?: "Medication"}", Toast.LENGTH_SHORT).show()
                                            },
                                            onNavigateToAdd = {
                                                viewModel.setScreen(ActiveScreen.ADD)
                                            }
                                        )
                                    }
                                    ActiveScreen.ADD -> {
                                        AddMedicationForm(
                                            onAdd = { name, dosage, color, intervalHours, totalPills, pillsPerDose, startTime ->
                                                viewModel.addMedication(
                                                    name = name,
                                                    dosage = dosage,
                                                    color = color,
                                                    intervalHours = intervalHours,
                                                    totalPills = totalPills,
                                                    pillsPerDose = pillsPerDose,
                                                    startTime = startTime
                                                )
                                                Toast.makeText(context, "$name Added Successfully!", Toast.LENGTH_SHORT).show()
                                                viewModel.setScreen(ActiveScreen.DAILY)
                                            },
                                            onBack = {
                                                viewModel.setScreen(ActiveScreen.DAILY)
                                            }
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
fun TabItemChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    badgeValue: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(40))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                else Color.Transparent
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
            )

            if (badgeValue > 0) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(MaterialTheme.colorScheme.error, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$badgeValue",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
