package com.japygo.shiftsleep.domain.usecase.schedule

import android.graphics.Color
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import kotlinx.coroutines.flow.first
import java.time.LocalTime
import javax.inject.Inject

class InitializeDefaultWorkTypesUseCase @Inject constructor(
    private val repository: ScheduleRepository
) {
    suspend operator fun invoke() {
        val existing = repository.getAllWorkTypes().first()
        if (existing.isEmpty()) {
            val defaults = listOf(
                WorkTypeEntity(
                    name = "Day",
                    icon = "🌅",
                    startTime = LocalTime.of(9, 0),
                    endTime = LocalTime.of(18, 0),
                    color = -0x48b3 // 0xFFFFB74D (Orange)
                ),
                WorkTypeEntity(
                    name = "Evening",
                    icon = "🌆",
                    startTime = LocalTime.of(14, 0),
                    endTime = LocalTime.of(23, 0),
                    color = -0x459738 // 0xFFBA68C8 (Purple)
                ),
                WorkTypeEntity(
                    name = "Night",
                    icon = "🌙",
                    startTime = LocalTime.of(22, 0),
                    endTime = LocalTime.of(7, 0),
                    color = -0xb03c09 // 0xFF4FC3F7 (Light Blue)
                ),
                WorkTypeEntity(
                    name = "Off",
                    icon = "🏖️",
                    startTime = LocalTime.of(0, 0),
                    endTime = LocalTime.of(0, 0),
                    color = -0x7e387c // 0xFF81C784 (Green)
                )
            )
            defaults.forEach { repository.insertWorkType(it) }
        }
    }
}
