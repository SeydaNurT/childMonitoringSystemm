package com.example.childmonitoring.data.entitity

data class SafeZoneAlert(
    val id: String = "",
    val zoneId: String = "",
    val zoneName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestamp: Long = 0L,
    val isRead: Boolean = false
)