package com.example.childmonitoring.data.entitity

data class AppUsageInfo(
    val packageName: String = "",
    val appName: String = "",
    val usageMinutesToday: Long = 0,
    val lastUsedTimestamp: Long = 0
)