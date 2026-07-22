package com.example.childmonitoring.data.repository

import android.net.Uri
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await

data class UserProfile(
    val uid: String = "",
    val name: String = "",
    val surname: String = "",
    val email: String = "",
    val role: String = "",
    val createdAt: Long = 0L,
    val photoUrl: String? = null,
    val avatarId: String? = null
)

class ProfileRepository {

    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    suspend fun getProfile(uid: String): UserProfile? {
        return try {
            val doc = db.collection("users").document(uid).get().await()
            if (!doc.exists()) return null
            UserProfile(
                uid = uid,
                name = doc.getString("name") ?: "",
                surname = doc.getString("surname") ?: "",
                email = doc.getString("email") ?: "",
                role = doc.getString("role") ?: "",
                createdAt = doc.getLong("createdAt") ?: 0L,
                photoUrl = doc.getString("photoUrl"),
                avatarId = doc.getString("avatarId")
            )
        } catch (e: Exception) {
            null
        }
    }

    suspend fun setAvatarId(uid: String, avatarId: String): Boolean {
        return try {
            db.collection("users").document(uid)
                .update(mapOf("avatarId" to avatarId, "photoUrl" to null))
                .await()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun uploadProfilePhoto(uid: String, imageUri: Uri): String? {
        return try {
            val ref = storage.reference.child("profile_photos/$uid.jpg")
            ref.putFile(imageUri).await()
            val downloadUrl = ref.downloadUrl.await().toString()

            db.collection("users").document(uid)
                .update(mapOf("photoUrl" to downloadUrl, "avatarId" to null))
                .await()

            downloadUrl
        } catch (e: Exception) {
            android.util.Log.e("PROFILE_DEBUG", "uploadProfilePhoto FAILED: ${e.javaClass.simpleName}: ${e.message}", e)
            null
        }
    }
}