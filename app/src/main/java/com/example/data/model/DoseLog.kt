package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "dose_logs")
data class DoseLog(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val medicationId: String,
    val scheduledTime: Long,
    val acknowledgedTime: Long?,
    val status: String // "taken", "skipped"
)
