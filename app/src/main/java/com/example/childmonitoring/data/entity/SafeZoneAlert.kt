package com.example.childmonitoring.data.entitity

object AlertType {
    const val SAFE_ZONE_EXIT = "SAFE_ZONE_EXIT"
    const val SAFE_ZONE_ENTER = "SAFE_ZONE_ENTER"
}

data class SafeZoneAlert(
    val id: String = "",
    val type: String = AlertType.SAFE_ZONE_EXIT,
    val childUid: String = "",
    val zoneId: String = "",
    val zoneName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestamp: Long = 0L,
    val isRead: Boolean = false
)