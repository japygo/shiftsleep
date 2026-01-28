package com.japygo.shiftsleep.domain.model

enum class ShiftCategory {
    DAY,     // Start 05:00 - 11:59
    EVENING, // Start 12:00 - 17:59
    NIGHT,   // Start 18:00 - 04:59
    OFF      // No work
}
