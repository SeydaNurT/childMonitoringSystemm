package com.example.childmonitoring.data.entitity

data class DaySummary(
    val date: String,
    val dayLabel: String,
    val totalMinutes: Long
)

data class WeeklyStats(
    val days: List<DaySummary> = emptyList(),
    val averageDailyMinutes: Long = 0,
    val totalWeeklyMinutes: Long = 0,
    val mostUsedAppName: String? = null,
    val mostUsedAppMinutes: Long = 0
)