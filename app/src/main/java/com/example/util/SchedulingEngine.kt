package com.example.util

import com.example.data.model.Medication
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class UrgencyLevel {
    SAFE,
    WARNING,
    CRITICAL
}

data class ScheduleCalculation(
    val exhaustionDate: Long,
    val totalDoses: Int,
    val daysRemaining: Double,
    val nextDoseTime: Long,
    val allDoseTimes: List<Long>,
    val urgencyLevel: UrgencyLevel
)

object SchedulingEngine {

    fun calculateSchedule(med: Medication): ScheduleCalculation {
        val now = System.currentTimeMillis()
        val totalDoses = if (med.pillsPerDose > 0) med.remainingPills / med.pillsPerDose else 0

        val allDoseTimes = mutableListOf<Long>()
        for (i in 0 until totalDoses) {
            val doseTime = med.startTime + i * med.intervalHours * 60 * 60 * 1000L
            allDoseTimes.add(doseTime)
        }

        val exhaustionDate = if (totalDoses > 0) allDoseTimes.last() else med.startTime
        val msRemaining = exhaustionDate - now
        val daysRemaining = (msRemaining.toDouble() / (1000.0 * 3600.0 * 24.0)).coerceAtLeast(0.0)

        // Find the first scheduled dose that is in the future. If none, fall back to exhaustionDate.
        val nextDoseTime = allDoseTimes.find { it > now } ?: exhaustionDate

        val urgencyLevel = when {
            daysRemaining <= 1.0 -> UrgencyLevel.CRITICAL
            daysRemaining <= 3.0 -> UrgencyLevel.WARNING
            else -> UrgencyLevel.SAFE
        }

        return ScheduleCalculation(
            exhaustionDate = exhaustionDate,
            totalDoses = totalDoses,
            daysRemaining = daysRemaining,
            nextDoseTime = nextDoseTime,
            allDoseTimes = allDoseTimes,
            urgencyLevel = urgencyLevel
        )
    }

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("EEE, d MMM '·' h:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatRelative(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diffMs = timestamp - now
        val diffMin = Math.round(diffMs.toDouble() / 60000.0).toInt()

        return when {
            diffMin < -60 -> {
                val h = Math.abs(diffMin / 60)
                "$h h overdue"
            }
            diffMin < 0 -> {
                val m = Math.abs(diffMin)
                "$m m overdue"
            }
            diffMin < 60 -> "in $diffMin m"
            diffMin < 1440 -> {
                val h = Math.round(diffMin.toDouble() / 60.0).toInt()
                "in $h h"
            }
            else -> {
                val d = Math.round(diffMin.toDouble() / 1440.0).toInt()
                "in $d d"
            }
        }
    }

    fun formatDaysRemaining(days: Double): String {
        if (days <= 0.0) return "Exhausted"
        if (days < 1.0) {
            val hours = Math.round(days * 24.0).toInt()
            return "$hours h left"
        }
        val d = Math.floor(days).toInt()
        val h = Math.round((days - d) * 24.0).toInt()
        return if (h == 0) "$d d left" else "$d d $h h left"
    }

    fun getTodaysDoses(allDoseTimes: List<Long>): List<Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfDay = cal.timeInMillis

        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        val endOfDay = cal.timeInMillis

        return allDoseTimes.filter { it in startOfDay..endOfDay }
    }
}
