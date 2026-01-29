package com.japygo.shiftsleep.data.local

import androidx.room.TypeConverter
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class Converters {
    private val formatter = DateTimeFormatter.ISO_LOCAL_TIME

    @TypeConverter
    fun fromLocalTime(value: LocalTime?): String? {
        return value?.format(formatter)
    }

    @TypeConverter
    fun toLocalTime(value: String?): LocalTime? {
        return value?.let { LocalTime.parse(it, formatter) }
    }

    @TypeConverter
    fun fromLocalDateTime(value: java.time.LocalDateTime?): String? {
        return value?.format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME)
    }

    @TypeConverter
    fun toLocalDateTime(value: String?): java.time.LocalDateTime? {
        return value?.let { java.time.LocalDateTime.parse(it, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
    }

    @TypeConverter
    fun fromLogType(value: com.japygo.shiftsleep.data.local.entity.LogType): String {
        return value.name
    }

    @TypeConverter
    fun toLogType(value: String): com.japygo.shiftsleep.data.local.entity.LogType {
        return com.japygo.shiftsleep.data.local.entity.LogType.valueOf(value)
    }

    @TypeConverter
    fun fromLocalDate(value: java.time.LocalDate?): String? {
        return value?.format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE)
    }

    @TypeConverter
    fun toLocalDate(value: String?): java.time.LocalDate? {
        return value?.let { java.time.LocalDate.parse(it, java.time.format.DateTimeFormatter.ISO_LOCAL_DATE) }
    }
}
