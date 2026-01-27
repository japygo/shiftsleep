package com.japygo.shiftsleep.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalTime

@Entity(tableName = "work_types")
data class WorkTypeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String, // Emoji or icon resource name
    val startTime: LocalTime,
    val endTime: LocalTime,
    val color: Int, // Color int
    val isSystemDefault: Boolean = false // Day, Evening, Night
)

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey val date: String, // YYYY-MM-DD
    val workTypeId: Long,
    // Cached values to avoid frequent joins if simple display is needed
    val workTypeName: String,
    val workTypeColor: Int
)

@Entity(tableName = "sleep_sessions")
data class SleepSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long, // Epoch Millis
    val endTime: Long,   // Epoch Millis
    
    // Core Metrics
    val actualSleepMinutes: Int,
    val targetSleepMinutes: Int,
    val totalBedTimeMinutes: Int,
    
    // Stages (estimated)
    val lightSleepMinutes: Int,
    val deepSleepMinutes: Int,
    val remSleepMinutes: Int,
    
    // Disturbances
    val wakeUpCount: Int,
    val snoringMinutes: Int,
    val environmentalNoiseEvents: Int,
    
    // Score
    val sleepScore: Int,
    val scoreBreakdown: String // JSON
)
