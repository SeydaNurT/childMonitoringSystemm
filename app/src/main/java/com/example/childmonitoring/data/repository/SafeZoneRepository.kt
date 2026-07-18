package com.example.childmonitoring.data.repository

import com.example.childmonitoring.data.entitity.SafeZone
import com.example.childmonitoring.data.entitity.SafeZoneAlert
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

class SafeZoneRepository {

    private val db = FirebaseFirestore.getInstance()

    private fun zonesCollection(childUid: String) =
        db.collection("users").document(childUid).collection("safeZones")

    private fun alertsCollection(childUid: String) =
        db.collection("users").document(childUid).collection("alerts")

    fun listenZones(childUid: String, onUpdate: (List<SafeZone>) -> Unit): ListenerRegistration {
        return zonesCollection(childUid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val zones = snapshot.documents.mapNotNull { it.toObject(SafeZone::class.java) }
                onUpdate(zones)
            }
    }

    fun getZone(
        childUid: String,
        zoneId: String,
        onSuccess: (SafeZone?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        zonesCollection(childUid).document(zoneId).get()
            .addOnSuccessListener { doc ->
                onSuccess(if (doc.exists()) doc.toObject(SafeZone::class.java) else null)
            }
            .addOnFailureListener { onFailure(it) }
    }

    fun saveZone(
        childUid: String,
        zone: SafeZone,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val docRef = if (zone.id.isEmpty())
            zonesCollection(childUid).document()
        else
            zonesCollection(childUid).document(zone.id)

        val finalZone = zone.copy(
            id = docRef.id,
            createdAt = if (zone.createdAt == 0L) System.currentTimeMillis() else zone.createdAt
        )

        docRef.set(finalZone)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    fun deleteZone(
        childUid: String,
        zoneId: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        zonesCollection(childUid).document(zoneId).delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    fun setZoneEnabled(
        childUid: String,
        zoneId: String,
        isEnabled: Boolean
    ) {
        zonesCollection(childUid).document(zoneId)
            .update("isEnabled", isEnabled)
    }

    fun listenZonesForMonitoring(childUid: String, onUpdate: (List<SafeZone>) -> Unit): ListenerRegistration {
        return zonesCollection(childUid)
            .whereEqualTo("isEnabled", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val zones = snapshot.documents.mapNotNull { it.toObject(SafeZone::class.java) }
                onUpdate(zones)
            }
    }

    fun createAlert(
        childUid: String,
        alert: SafeZoneAlert,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val docRef = alertsCollection(childUid).document()
        val finalAlert = alert.copy(id = docRef.id)

        docRef.set(finalAlert)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    fun listenAlerts(childUid: String, onUpdate: (List<SafeZoneAlert>) -> Unit): ListenerRegistration {
        return alertsCollection(childUid)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val alerts = snapshot.documents.mapNotNull { it.toObject(SafeZoneAlert::class.java) }
                onUpdate(alerts)
            }
    }

    fun markAlertAsRead(childUid: String, alertId: String) {
        alertsCollection(childUid).document(alertId).update("isRead", true)
    }
}