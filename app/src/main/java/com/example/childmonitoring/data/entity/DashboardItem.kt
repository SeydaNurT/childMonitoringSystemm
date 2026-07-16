package com.example.childmonitoring.data.entitity

data class DashboardItem(
    val title: String,
    val description: String,
    val icon: Int,
    val type: DashboardType
)

enum class DashboardType {
    LOCATION,
    CALL_LOGS,
    MESSAGES,
    SCREEN_TIME,
    APP_USAGE,
    SAFE_ZONE
}