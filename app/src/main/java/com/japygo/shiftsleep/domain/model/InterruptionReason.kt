package com.japygo.shiftsleep.domain.model

sealed class InterruptionReason(val code: String) {
    object USER_WOKE_UP : InterruptionReason("USER_WOKE_UP")
    object USER_ACCIDENTAL : InterruptionReason("USER_ACCIDENTAL")
    object USER_EMERGENCY : InterruptionReason("USER_EMERGENCY")
    object SYSTEM_KILLED : InterruptionReason("SYSTEM_KILLED")
    object LOW_BATTERY : InterruptionReason("LOW_BATTERY")
    object ALARM_AUTO_STOP : InterruptionReason("ALARM_AUTO_STOP")
    object APP_CRASH : InterruptionReason("APP_CRASH")
    object PERMISSION_REVOKED : InterruptionReason("PERMISSION_REVOKED")
    object UNKNOWN : InterruptionReason("UNKNOWN")

    companion object {
        fun fromCode(code: String?): InterruptionReason {
            return when (code) {
                "USER_WOKE_UP" -> USER_WOKE_UP
                "USER_ACCIDENTAL" -> USER_ACCIDENTAL
                "USER_EMERGENCY" -> USER_EMERGENCY
                "SYSTEM_KILLED" -> SYSTEM_KILLED
                "LOW_BATTERY" -> LOW_BATTERY
                "ALARM_AUTO_STOP" -> ALARM_AUTO_STOP
                "APP_CRASH" -> APP_CRASH
                "PERMISSION_REVOKED" -> PERMISSION_REVOKED
                else -> UNKNOWN
            }
        }
    }
}
