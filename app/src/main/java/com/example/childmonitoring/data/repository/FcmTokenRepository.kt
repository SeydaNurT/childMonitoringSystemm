package com.example.childmonitoring.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FcmTokenRepository {

    private val db = FirebaseFirestore.getInstance()

    suspend fun saveToken(uid: String, token: String) {
        try {
            db.collection("users").document(uid)
                .update("fcmToken", token)
                .await()
        } catch (e: Exception) {

        }
    }
}