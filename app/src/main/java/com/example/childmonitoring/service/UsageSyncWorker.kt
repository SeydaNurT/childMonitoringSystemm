package com.example.childmonitoring.service

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.util.Calendar

class UsageSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val childUid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.failure()

        val usageStatsManager = applicationContext
            .getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val usageStatsList = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, startTime, endTime
        )

        if (usageStatsList.isNullOrEmpty()) return Result.success()

        val db = FirebaseFirestore.getInstance()
        val pm = applicationContext.packageManager

        usageStatsList
            .filter { it.totalTimeInForeground > 0 }
            .forEach { stats ->
                val appName = try {
                    val appInfo = pm.getApplicationInfo(stats.packageName, 0)
                    pm.getApplicationLabel(appInfo).toString()
                } catch (e: PackageManager.NameNotFoundException) {
                    stats.packageName
                }

                val usageData = mapOf(
                    "packageName" to stats.packageName,
                    "appName" to appName,
                    "usageMinutesToday" to (stats.totalTimeInForeground / 60000),
                    "lastUsedTimestamp" to stats.lastTimeUsed
                )

                db.collection("users").document(childUid)
                    .collection("appUsage").document(stats.packageName)
                    .set(usageData, SetOptions.merge()) .addOnSuccessListener {
                        android.util.Log.d("USAGE_SYNC", "Yazıldı: ${stats.packageName}")
                    }
                    .addOnFailureListener {
                        android.util.Log.e("USAGE_SYNC", "HATA: ${it.message}")
                    }
            }

        return Result.success()
    }
}