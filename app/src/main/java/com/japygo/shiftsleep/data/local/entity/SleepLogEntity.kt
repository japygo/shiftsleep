package com.japygo.shiftsleep.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(
    tableName = "sleep_logs",
    foreignKeys = [
        ForeignKey(
            entity = SleepSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [androidx.room.Index(value = ["sessionId"])]
)
data class SleepLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sessionId: Long,
    val timestamp: LocalDateTime,
    val type: LogType, // AUDIO, MOVEMENT
    val value: Float, // dB for AUDIO, magnitude for MOVEMENT
    val label: String? = null // e.g., "Snoring"
)

enum class LogType {
    AUDIO, MOVEMENT
}
