package com.example.childmonitoring.ui.fragment.child

import android.location.Location
import com.example.childmonitoring.data.entitity.SafeZone
import com.example.childmonitoring.data.entitity.ZoneState

sealed class ZoneEvaluation {
    data class Baseline(val zone: SafeZone, val isInside: Boolean) : ZoneEvaluation()
    data class Entered(val zone: SafeZone, val latitude: Double, val longitude: Double) : ZoneEvaluation()
    data class Exited(val zone: SafeZone, val latitude: Double, val longitude: Double) : ZoneEvaluation()
    object NoChange : ZoneEvaluation()
}

class ChildLocationMonitor {

    fun evaluate(
        currentLat: Double,
        currentLng: Double,
        zone: SafeZone
    ): ZoneEvaluation {
        val distanceMeters = distanceBetween(currentLat, currentLng, zone.latitude, zone.longitude)
        val isCurrentlyInside = distanceMeters <= zone.radius

        return when (zone.lastState) {
            null -> ZoneEvaluation.Baseline(zone, isCurrentlyInside)

            ZoneState.INSIDE -> if (!isCurrentlyInside) {
                ZoneEvaluation.Exited(zone, currentLat, currentLng)
            } else {
                ZoneEvaluation.NoChange
            }

            ZoneState.OUTSIDE -> if (isCurrentlyInside) {
                ZoneEvaluation.Entered(zone, currentLat, currentLng)
            } else {
                ZoneEvaluation.NoChange
            }

            else -> ZoneEvaluation.NoChange
        }
    }

    private fun distanceBetween(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, results)
        return results[0]
    }
}