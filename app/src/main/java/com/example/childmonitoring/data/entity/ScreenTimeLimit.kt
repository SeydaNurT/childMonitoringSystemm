package com.example.childmonitoring.data.entity

data class ScreenTimeLimit(
    val packageName: String = "",
    val appName: String = "",
    val dailyLimitMinutes: Long = 60,
    val blocked: Boolean = false,
    val lastExceededAt: Long = 0L,
    val isEnabled: Boolean = true
)