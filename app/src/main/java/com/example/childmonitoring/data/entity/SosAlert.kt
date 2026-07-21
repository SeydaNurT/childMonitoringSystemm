package com.example.childmonitoring.data.entity

object SosStatus {
    const val ACTIVE = "ACTIVE"
    const val RESOLVED = "RESOLVED"
}

object AlertType {
    const val SOS = "SOS"
}

data class SosAlert(
    val alertId: String = "",
    val childUid: String = "",
    val parentUid: String = "",
    val childName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracy: Float = 0f,
    val timestamp: Long = 0L,
    val startedAt: Long = 0L,
    val resolvedAt: Long = 0L,
    val status: String = SosStatus.ACTIVE,
    val type: String = AlertType.SOS,
    val batteryLevel: Int = -1,
    val batteryCharging: Boolean = false,
    val deviceOnline: Boolean = true
)