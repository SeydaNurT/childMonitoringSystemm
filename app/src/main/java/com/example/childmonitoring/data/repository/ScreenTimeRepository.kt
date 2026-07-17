package com.example.childmonitoring.data.repository

import com.example.childmonitoring.data.entitity.ScreenTimeLimit
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class ScreenTimeRepository {

    private val db = FirebaseFirestore.getInstance()

    fun getLimit(
        childUid: String,
        packageName: String,
        onSuccess: (ScreenTimeLimit?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection("users").document(childUid)
            .collection("screenTimeLimits").document(packageName)
            .get()
            .addOnSuccessListener { doc ->
                val limit = if (doc.exists()) doc.toObject(ScreenTimeLimit::class.java) else null
                onSuccess(limit)
            }
            .addOnFailureListener { onFailure(it) }
    }

    fun saveLimit(
        childUid: String,
        limit: ScreenTimeLimit,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        val data = mapOf(
            "packageName" to limit.packageName,
            "appName" to limit.appName,
            "dailyLimitMinutes" to limit.dailyLimitMinutes,
            "allowedStartHour" to limit.allowedStartHour,
            "allowedStartMinute" to limit.allowedStartMinute,
            "allowedEndHour" to limit.allowedEndHour,
            "allowedEndMinute" to limit.allowedEndMinute,
            "isEnabled" to limit.isEnabled
        )

        db.collection("users").document(childUid)
            .collection("screenTimeLimits").document(limit.packageName)
            .set(data, SetOptions.merge())
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }
}