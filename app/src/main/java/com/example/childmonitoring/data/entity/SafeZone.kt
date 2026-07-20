package com.example.childmonitoring.data.entitity
import com.google.firebase.Timestamp

object ZoneState {
    const val INSIDE = "inside"
    const val OUTSIDE = "outside"
}

object ZoneTransition {
    const val ENTERED = "entered"
    const val EXITED = "exited"
}

data class SafeZone(
    val id: String = "",
    val zoneName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radius: Float = 500f,
    val childUid: String = "",
    val createdAt: Long = 0L,
    val enabled: Boolean = true,
    val lastState: String? = null,        // "inside" | "outside" | null (never measured yet)
    val lastTransition: String? = null,   // "entered" | "exited" | null
    val lastUpdated: Timestamp? = null
)