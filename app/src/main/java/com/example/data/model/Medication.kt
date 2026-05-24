package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "medications")
data class Medication(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val dosage: String,
    val color: String, // "blue", "green", "purple", "orange", "pink", "teal"
    val intervalHours: Int,
    val startTime: Long, // timestamp
    var nextDoseTime: Long, // timestamp
    val totalPills: Int,
    val remainingPills: Int,
    val pillsPerDose: Int = 1,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isExhausted: Boolean
        get() = remainingPills <= 0
}
