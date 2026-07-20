package com.example.childmonitoring.data.entitity

data class DailyAppUsage(
    val packageName: String = "",
    val appName: String = "",
    val usageMinutes: Long = 0,
    val launchCount: Long = 0,
    val firstUsed: Long = 0L,
    val lastUsed: Long = 0L
)

data class DayUsageDocument(
    val date: String = "",
    val totalMinutes: Long = 0,
    val apps: Map<String, DailyAppUsage> = emptyMap()
)