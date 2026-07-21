package com.example.childmonitoring.data.repository

import com.example.childmonitoring.data.entity.SosAlert
import com.example.childmonitoring.data.entity.SosStatus
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class SosRepository {

    private val db = FirebaseFirestore.getInstance()
    private val alertsCollection = db.collection("alerts")
    private fun userDoc(uid: String) = db.collection("users").document(uid)

    suspend fun startOrContinueSos(
        childUid: String,
        parentUid: String,
        childName: String,
        latitude: Double,
        longitude: Double,
        accuracy: Float,
        batteryLevel: Int,
        batteryCharging: Boolean
    ): String {
        val userSnapshot = userDoc(childUid).get().await()
        val existingActiveId = userSnapshot.getString("activeSosId")

        if (!existingActiveId.isNullOrEmpty()) {
            val existingAlert = alertsCollection.document(existingActiveId).get().await()
            if (existingAlert.exists() && existingAlert.getString("status") == SosStatus.ACTIVE) {
                updateLocation(existingActiveId, latitude, longitude, accuracy, batteryLevel, batteryCharging)
                return existingActiveId
            }
        }

        val newDocRef = alertsCollection.document()
        val now = System.currentTimeMillis()
        val alert = SosAlert(
            alertId = newDocRef.id,
            childUid = childUid,
            parentUid = parentUid,
            childName = childName,
            latitude = latitude,
            longitude = longitude,
            accuracy = accuracy,
            timestamp = now,
            startedAt = now,
            resolvedAt = 0L,
            status = SosStatus.ACTIVE,
            batteryLevel = batteryLevel,
            batteryCharging = batteryCharging,
            deviceOnline = true
        )

        newDocRef.set(alert).await()
        userDoc(childUid).update("activeSosId", newDocRef.id).await()

        return newDocRef.id
    }

    suspend fun updateLocation(
        alertId: String,
        latitude: Double,
        longitude: Double,
        accuracy: Float,
        batteryLevel: Int,
        batteryCharging: Boolean
    ) {
        try {
            alertsCollection.document(alertId).update(
                mapOf(
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "accuracy" to accuracy,
                    "timestamp" to System.currentTimeMillis(),
                    "batteryLevel" to batteryLevel,
                    "batteryCharging" to batteryCharging,
                    "deviceOnline" to true
                )
            ).await()
        } catch (e: Exception) {

        }
    }

    suspend fun resolveSos(alertId: String, childUid: String) {
        alertsCollection.document(alertId).update(
            mapOf(
                "status" to SosStatus.RESOLVED,
                "resolvedAt" to System.currentTimeMillis()
            )
        ).await()

        userDoc(childUid).update("activeSosId", FieldValue.delete()).await()
    }

    fun listenAlert(alertId: String, onUpdate: (SosAlert?) -> Unit): ListenerRegistration {
        return alertsCollection.document(alertId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                onUpdate(snapshot?.toObject(SosAlert::class.java))
            }
    }

    fun listenActiveAlertsForParent(parentUid: String, onUpdate: (List<SosAlert>) -> Unit): ListenerRegistration {
        return alertsCollection
            .whereEqualTo("parentUid", parentUid)
            .whereEqualTo("status", SosStatus.ACTIVE)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                onUpdate(snapshot.documents.mapNotNull { it.toObject(SosAlert::class.java) })
            }
    }

    suspend fun getActiveSosId(childUid: String): String? {
        return try {
            userDoc(childUid).get().await().getString("activeSosId")
        } catch (e: Exception) {
            null
        }
    }
}