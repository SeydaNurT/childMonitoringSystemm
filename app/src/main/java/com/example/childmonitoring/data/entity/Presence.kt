package com.example.childmonitoring.data.entity

data class Presence(
    val online: Boolean = false,
    val lastSeen: Long = 0L,
    val batteryLevel: Int = -1,
    val batteryCharging: Boolean = false,
    val activeChatId: String? = null
)