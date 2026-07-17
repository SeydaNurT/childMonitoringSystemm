package com.example.childmonitoring.data.entitity

data class ScreenTimeLimit(
    val packageName: String = "",
    val appName: String = "",
    val dailyLimitMinutes: Long = 60,
    val allowedStartHour: Int = 9,
    val allowedStartMinute: Int = 0,
    val allowedEndHour: Int = 20,
    val allowedEndMinute: Int = 0,
    val isEnabled: Boolean = true
)