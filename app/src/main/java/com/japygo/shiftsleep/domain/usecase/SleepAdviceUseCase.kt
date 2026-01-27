package com.japygo.shiftsleep.domain.usecase

import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import java.time.LocalDateTime
import javax.inject.Inject

class SleepAdviceUseCase @Inject constructor() {
    
    operator fun invoke(lastSession: SleepSessionEntity?): SleepAdvice {
        if (lastSession == null) {
            return SleepAdvice(
                message = "No sleep data yet.",
                action = "Start your first sleep tracking tonight!"
            )
        }
        
        val score = lastSession.sleepScore
        return when {
            score >= 80 -> SleepAdvice(
                message = "Great sleep! You're fully charged.",
                action = "Maintain this rhythm."
            )
            score >= 60 -> SleepAdvice(
                message = "Decent rest, but could be better.",
                action = "Watch your caffeine intake today."
            )
            else -> SleepAdvice(
                message = "Low energy detected.",
                action = "Consider a 20-minute nap around 2 PM."
            )
        }
    }
}

data class SleepAdvice(
    val message: String,
    val action: String
)
