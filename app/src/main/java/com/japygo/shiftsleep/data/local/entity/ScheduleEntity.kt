package com.japygo.shiftsleep.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "schedules")
data class ScheduleEntity(
    @PrimaryKey val date: String, // YYYY-MM-DD
    val workTypeId: Long,
    // Cached values to avoid frequent joins if simple display is needed
    val workTypeName: String,
    val workTypeColor: Int,
    
    // Optional overrides for target sleep
    val targetBedtime: LocalDateTime? = null,
    val targetWaketime: LocalDateTime? = null
)
