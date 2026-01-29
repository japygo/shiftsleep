package com.japygo.shiftsleep.data.local.entity

import androidx.room.*
import java.time.LocalDateTime

@Entity(
    tableName = "schedules",
    indices = [Index(value = ["date"])]
)
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val workTypeId: Long,
    // Cached values to avoid frequent joins if simple display is needed
    val workTypeName: String,
    val workTypeColor: Int,
    
    // Optional overrides for target sleep
    val targetBedtime: LocalDateTime? = null,
    val targetWaketime: LocalDateTime? = null
)
