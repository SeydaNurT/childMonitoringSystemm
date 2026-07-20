package com.example.childmonitoring.data.repository

import com.example.childmonitoring.data.entitity.SafeZone
import com.example.childmonitoring.data.entitity.SafeZoneAlert
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

data class ChildLocation(val latitude: Double, val longitude: Double)

class SafeZoneRepository {

    private val db = FirebaseFirestore.getInstance()
    private val realtimeDb = FirebaseDatabase.getInstance()

    private fun zonesCollection(childUid: String) =
        db.collection("users").document(childUid).collection("safeZones")

    private fun alertsCollection(parentUid: String) =
        db.collection("users").document(parentUid).collection("alerts")

    suspend fun getChildLastLocation(childUid: String): ChildLocation? {
        return try {
            val snapshot = realtimeDb.getReference("children")
                .child(childUid)
                .child("location")
                .get()
                .await()

            val lat = snapshot.child("lat").getValue(Double::class.java)
            val lng = snapshot.child("lng").getValue(Double::class.java)

            if (lat != null && lng != null) ChildLocation(lat, lng) else null
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getParentUidForChild(childUid: String): String? {
        return try {
            val doc = db.collection("users").document(childUid).get().await()
            doc.getString("parentUid")
        } catch (e: Exception) {
            null
        }
    }

    fun listenZones(childUid: String, onUpdate: (List<SafeZone>) -> Unit): ListenerRegistration {
        return zonesCollection(childUid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val zones = snapshot.documents.mapNotNull { it.toObject(SafeZone::class.java) }
                onUpdate(zones)
            }
    }

    suspend fun getZone(childUid: String, zoneId: String): SafeZone? {
        return try {
            val doc = zonesCollection(childUid).document(zoneId).get().await()
            if (doc.exists()) doc.toObject(SafeZone::class.java) else null
        } catch (e: Exception) {
            null
        }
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
            childUid = childUid,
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

    fun setZoneEnabled(childUid: String, zoneId: String, isEnabled: Boolean) {
        zonesCollection(childUid).document(zoneId).update("enabled", isEnabled)
    }

    fun listenZonesForMonitoring(childUid: String, onUpdate: (List<SafeZone>) -> Unit): ListenerRegistration {
        return zonesCollection(childUid)
            .whereEqualTo("enabled", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val zones = snapshot.documents.mapNotNull { it.toObject(SafeZone::class.java) }
                onUpdate(zones)
            }
    }

    suspend fun getSafeZones(childUid: String): List<SafeZone> {
        return try {
            val snapshot = zonesCollection(childUid)
                .whereEqualTo("enabled", true)
                .get()
                .await()
            snapshot.documents.mapNotNull { it.toObject(SafeZone::class.java) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getLastState(childUid: String, zoneId: String): String? {
        return try {
            val doc = zonesCollection(childUid).document(zoneId).get().await()
            doc.getString("lastState")
        } catch (e: Exception) {
            null
        }
    }

    suspend fun saveLastState(
        childUid: String,
        zoneId: String,
        state: String,
        transition: String?
    ): Boolean {
        return try {
            zonesCollection(childUid).document(zoneId)
                .update(
                    mapOf(
                        "lastState" to state,
                        "lastTransition" to transition,
                        "lastUpdated" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun updateTransition(childUid: String, zoneId: String, state: String, transition: String): Boolean {
        return saveLastState(childUid, zoneId, state, transition)
    }

    suspend fun createAlert(parentUid: String, alert: SafeZoneAlert): Boolean {
        return try {
            val docRef = alertsCollection(parentUid).document()
            val finalAlert = alert.copy(id = docRef.id)
            docRef.set(finalAlert).await()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun listenAlerts(parentUid: String, onUpdate: (List<SafeZoneAlert>) -> Unit): ListenerRegistration {
        return alertsCollection(parentUid)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val alerts = snapshot.documents.mapNotNull { it.toObject(SafeZoneAlert::class.java) }
                onUpdate(alerts)
            }
    }

    fun markAlertAsRead(parentUid: String, alertId: String) {
        alertsCollection(parentUid).document(alertId).update("isRead", true)
    }
}