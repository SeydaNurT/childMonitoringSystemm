package com.example.childmonitoring.data.entitity

data class SafeZone(
    val id: String = "",
    val zoneName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radius: Float = 100f,
    val createdAt: Long = 0L,
    val isEnabled: Boolean = true
)