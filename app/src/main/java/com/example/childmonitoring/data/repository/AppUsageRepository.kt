package com.example.childmonitoring.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class AppUsageRepository {

    private val db = FirebaseFirestore.getInstance()
    private var registration: ListenerRegistration? = null

    private val cache = mutableMapOf<String, Long>()

    fun startListening(childUid: String, onUpdate: (Map<String, Long>) -> Unit) {
        stopListening()

        registration = db.collection("users").document(childUid)
            .collection("appUsage")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener

                cache.clear()
                snapshot.documents.forEach { doc ->
                    val packageName = doc.getString("packageName") ?: return@forEach
                    val minutes = doc.getLong("usageMinutesToday") ?: 0
                    cache[packageName] = minutes
                }
                onUpdate(cache.toMap())
            }
    }

    fun stopListening() {
        registration?.remove()
        registration = null
    }
}