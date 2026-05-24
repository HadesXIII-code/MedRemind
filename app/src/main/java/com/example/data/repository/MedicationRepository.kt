package com.example.data.repository

import com.example.data.dao.MedicationDao
import com.example.data.model.DoseLog
import com.example.data.model.Medication
import kotlinx.coroutines.flow.Flow

class MedicationRepository(private val dao: MedicationDao) {
    val medications: Flow<List<Medication>> = dao.getAllMedications()
    val doseLogs: Flow<List<DoseLog>> = dao.getAllDoseLogs()

    suspend fun addMedication(medication: Medication) {
        dao.insertMedication(medication)
    }

    suspend fun updateMedication(medication: Medication) {
        dao.updateMedication(medication)
    }

    suspend fun deleteMedication(medication: Medication) {
        dao.deleteMedication(medication)
        dao.deleteDoseLogsForMedication(medication.id)
    }

    suspend fun addDoseLog(log: DoseLog) {
        dao.insertDoseLog(log)
    }
}
