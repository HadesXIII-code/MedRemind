package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.DoseLog
import com.example.data.model.Medication
import com.example.data.repository.MedicationRepository
import com.example.util.SchedulingEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ActiveScreen {
    DAILY,
    INVENTORY,
    ADD
}

class MedicationViewModel(private val repository: MedicationRepository) : ViewModel() {

    // Expose screen view state
    val activeScreen = MutableStateFlow(ActiveScreen.DAILY)

    // Expose medications and logs reactively from database
    val medications: StateFlow<List<Medication>> = repository.medications
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val doseLogs: StateFlow<List<DoseLog>> = repository.doseLogs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun setScreen(screen: ActiveScreen) {
        activeScreen.value = screen
    }

    fun addMedication(
        name: String,
        dosage: String,
        color: String,
        intervalHours: Int,
        totalPills: Int,
        pillsPerDose: Int,
        startTime: Long
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val partialMed = Medication(
                name = name,
                dosage = dosage,
                color = color,
                intervalHours = intervalHours,
                startTime = startTime,
                nextDoseTime = startTime,
                totalPills = totalPills,
                remainingPills = totalPills,
                pillsPerDose = pillsPerDose
            )
            // Compute real nextDoseTime
            val schedule = SchedulingEngine.calculateSchedule(partialMed)
            val fullMed = partialMed.copy(nextDoseTime = schedule.nextDoseTime)

            repository.addMedication(fullMed)
        }
    }

    fun acknowledgeDose(medicationId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val medList = medications.value
            val med = medList.find { it.id == medicationId } ?: return@launch

            val newRemaining = (med.remainingPills - med.pillsPerDose).coerceAtLeast(0)
            val updatedMed = med.copy(remainingPills = newRemaining)
            val schedule = SchedulingEngine.calculateSchedule(updatedMed)
            val finalMed = updatedMed.copy(nextDoseTime = schedule.nextDoseTime)

            repository.updateMedication(finalMed)

            // Log dose
            val log = DoseLog(
                medicationId = medicationId,
                scheduledTime = med.nextDoseTime,
                acknowledgedTime = System.currentTimeMillis(),
                status = "taken"
            )
            repository.addDoseLog(log)
        }
    }

    fun skipDose(medicationId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val medList = medications.value
            val med = medList.find { it.id == medicationId } ?: return@launch

            // Advance target, don't change pill count
            val nextTime = med.nextDoseTime + med.intervalHours * 3600 * 1000L
            val finalMed = med.copy(nextDoseTime = nextTime)

            repository.updateMedication(finalMed)

            // Log dose skip
            val log = DoseLog(
                medicationId = medicationId,
                scheduledTime = med.nextDoseTime,
                acknowledgedTime = System.currentTimeMillis(),
                status = "skipped"
            )
            repository.addDoseLog(log)
        }
    }

    fun refillStrip(medicationId: String, newCount: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val medList = medications.value
            val med = medList.find { it.id == medicationId } ?: return@launch

            // Reset start time to now & update counts
            val updated = med.copy(
                totalPills = newCount,
                remainingPills = newCount,
                startTime = System.currentTimeMillis()
            )
            val schedule = SchedulingEngine.calculateSchedule(updated)
            val finalMed = updated.copy(nextDoseTime = schedule.nextDoseTime)

            repository.updateMedication(finalMed)
        }
    }

    fun deleteMedication(medicationId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val medList = medications.value
            val med = medList.find { it.id == medicationId } ?: return@launch
            repository.deleteMedication(med)
        }
    }
}

class MedicationViewModelFactory(private val repository: MedicationRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MedicationViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MedicationViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
