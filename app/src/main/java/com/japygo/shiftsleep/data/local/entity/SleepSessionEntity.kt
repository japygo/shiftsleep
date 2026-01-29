package com.japygo.shiftsleep.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
import java.time.LocalDateTime

@Entity(tableName = "sleep_sessions")
data class SleepSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime,
    val sleepScore: Int, // 0-100
    val durationMinutes: Long,
    val targetSleepMinutes: Int = 480, // Added for Sleep Debt tracking
    val snoringMinutes: Int = 0,
    val noiseEvents: Int = 0,
    
    // Score Components (Stored for Analysis Report)
    @ColumnInfo(name = "score_quantity") val scoreQuantity: Int = 0,
    @ColumnInfo(name = "score_efficiency") val scoreEfficiency: Int = 0,
    @ColumnInfo(name = "score_deep") val scoreDeep: Int = 0,
    @ColumnInfo(name = "score_continuity") val scoreContinuity: Int = 0,
    @ColumnInfo(name = "score_penalty") val scorePenalty: Int = 0,
    val sleepType: String = "NORMAL", // NORMAL, NAP, INCOMPLETE
    val interruptionReason: String? = null
)
