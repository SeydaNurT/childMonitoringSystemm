package com.example.childmonitoring.data.entity

data class AppUsageInfo(
    val packageName: String = "",
    val appName: String = "",
    val usageMinutesToday: Long = 0,
    val lastUsedTimestamp: Long = 0
)