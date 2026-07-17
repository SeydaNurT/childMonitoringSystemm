package com.example.childmonitoring.data.repository

import com.example.childmonitoring.data.entitity.ScreenTimeLimit
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class ScreenTimeLimitRepository {

    private val db = FirebaseFirestore.getInstance()
    private var registration: ListenerRegistration? = null

    private val cache = mutableMapOf<String, ScreenTimeLimit>()

    fun startListening(childUid: String, onUpdate: (Map<String, ScreenTimeLimit>) -> Unit) {
        stopListening()

        registration = db.collection("users").document(childUid)
            .collection("screenTimeLimits")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener

                cache.clear()
                snapshot.documents.forEach { doc ->
                    doc.toObject(ScreenTimeLimit::class.java)?.let { limit ->
                        cache[limit.packageName] = limit
                    }
                }
                onUpdate(cache.toMap())
            }
    }

    fun stopListening() {
        registration?.remove()
        registration = null
    }
}