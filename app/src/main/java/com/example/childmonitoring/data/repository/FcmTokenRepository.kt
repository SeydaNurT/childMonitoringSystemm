package com.example.childmonitoring.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

class FcmTokenRepository {

    private val db = FirebaseFirestore.getInstance()

    suspend fun saveToken(uid: String, token: String) {
        try {
            db.collection("users").document(uid)
                .update("fcmToken", token)
                .await()
            android.util.Log.d("TOKEN_DEBUG", "Token saved for uid=$uid")
        } catch (e: Exception) {
            android.util.Log.e("TOKEN_DEBUG", "Token save FAILED for uid=$uid: ${e.message}")
        }
    }

    suspend fun syncCurrentToken(uid: String) {
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            android.util.Log.d("TOKEN_DEBUG", "syncCurrentToken fetched token for uid=$uid: ${token.take(12)}...")
            saveToken(uid, token)
        } catch (e: Exception) {
            android.util.Log.e("TOKEN_DEBUG", "syncCurrentToken FAILED for uid=$uid: ${e.message}")
        }
    }
}