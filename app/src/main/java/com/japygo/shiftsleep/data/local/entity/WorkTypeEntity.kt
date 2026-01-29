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
    val isSystemDefault: Boolean = false, // Day, Evening, Night
    val is24Hour: Boolean = false // New in Phase 2: Support for 24h duty
)
