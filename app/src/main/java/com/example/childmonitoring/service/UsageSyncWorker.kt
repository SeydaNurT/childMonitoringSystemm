package com.example.childmonitoring.service

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.childmonitoring.data.entity.DailyAppUsage
import com.example.childmonitoring.data.repository.ScreenTimeRepository
import com.example.childmonitoring.util.AppFilterUtils
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar

class UsageSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val repository = ScreenTimeRepository()

    override suspend fun doWork(): Result {
        val childUid = FirebaseAuth.getInstance().currentUser?.uid ?: return Result.failure()

        val usageStatsManager = applicationContext
            .getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val usageStatsList = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY, startTime, endTime
        )

        if (usageStatsList.isNullOrEmpty()) return Result.success()

        val pm = applicationContext.packageManager

        usageStatsList
            .filter { it.totalTimeInForeground > 0 }
            .filter { AppFilterUtils.isUserApp(applicationContext, it.packageName) } // ← eklenen tek satır
            .forEach { stats ->
                val appName = try {
                    val appInfo = pm.getApplicationInfo(stats.packageName, 0)
                    pm.getApplicationLabel(appInfo).toString()
                } catch (e: PackageManager.NameNotFoundException) {
                    stats.packageName
                }

                val usage = DailyAppUsage(
                    packageName = stats.packageName,
                    appName = appName,
                    usageMinutes = stats.totalTimeInForeground / 60000,
                    launchCount = 0L,
                    firstUsed = stats.firstTimeStamp,
                    lastUsed = stats.lastTimeUsed
                )

                repository.saveUsage(childUid, usage)
            }

        return Result.success()
    }

    companion object {
        const val WORK_NAME = "usage_sync_work"
    }
}