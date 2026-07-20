package com.example.childmonitoring.data.repository

import com.example.childmonitoring.data.entitity.DailyAppUsage
import com.example.childmonitoring.data.entitity.DaySummary
import com.example.childmonitoring.data.entitity.ScreenTimeLimit
import com.example.childmonitoring.data.entitity.TimeRange
import com.example.childmonitoring.data.entitity.WeeklyStats
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.google.firebase.firestore.FieldPath

class ScreenTimeRepository {

    private val db = FirebaseFirestore.getInstance()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val dayLabelFormat = SimpleDateFormat("EEE", Locale.US)

    fun todayDateString(): String = dateFormat.format(Date())

    private fun usageDocRef(childUid: String, date: String) =
        db.collection("users").document(childUid)
            .collection("appUsage").document(date)

    private fun limitsCollection(childUid: String) =
        db.collection("users").document(childUid).collection("screenTimeLimits")

    private fun timeRangesCollection(childUid: String) =
        db.collection("users").document(childUid).collection("timeRanges")


    suspend fun saveUsage(childUid: String, usage: DailyAppUsage): Boolean {
        val date = todayDateString()
        val docRef = usageDocRef(childUid, date)

        return try {
            val snapshot = docRef.get().await()
            val documentExists = snapshot.exists()

            val existingFirstUsed = snapshot.get(
                FieldPath.of("apps", usage.packageName, "firstUsed")
            ) as? Long
            val firstUsedValue = existingFirstUsed ?: usage.firstUsed

            if (documentExists) {
                docRef.update(
                    FieldPath.of("apps", usage.packageName, "packageName"), usage.packageName,
                    FieldPath.of("apps", usage.packageName, "appName"), usage.appName,
                    FieldPath.of("apps", usage.packageName, "usageMinutes"), usage.usageMinutes,
                    FieldPath.of("apps", usage.packageName, "launchCount"), usage.launchCount,
                    FieldPath.of("apps", usage.packageName, "firstUsed"), firstUsedValue,
                    FieldPath.of("apps", usage.packageName, "lastUsed"), usage.lastUsed,
                    FieldPath.of("date"), date
                ).await()
            } else {
                val nestedApp = mapOf(
                    "packageName" to usage.packageName,
                    "appName" to usage.appName,
                    "usageMinutes" to usage.usageMinutes,
                    "launchCount" to usage.launchCount,
                    "firstUsed" to usage.firstUsed,
                    "lastUsed" to usage.lastUsed
                )
                docRef.set(
                    mapOf(
                        "date" to date,
                        "apps" to mapOf(usage.packageName to nestedApp)
                    )
                ).await()
            }

            recalculateTotal(childUid, date)
            true
        } catch (e: Exception) {
            false
        }
    }

    private suspend fun recalculateTotal(childUid: String, date: String) {
        try {
            val doc = usageDocRef(childUid, date).get().await()
            val appsMap = doc.get("apps") as? Map<*, *> ?: return
            var total = 0L
            appsMap.values.forEach { appData ->
                val minutes = (appData as? Map<*, *>)?.get("usageMinutes") as? Long ?: 0L
                total += minutes
            }
            usageDocRef(childUid, date).update("totalMinutes", total).await()
        } catch (e: Exception) {

        }
    }

    suspend fun getTodayUsage(childUid: String): List<DailyAppUsage> {
        return getUsageForDate(childUid, todayDateString())
    }

    suspend fun getUsageForDate(childUid: String, date: String): List<DailyAppUsage> {
        return try {
            val doc = usageDocRef(childUid, date).get().await()
            parseAppsMap(doc.get("apps"))
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun listenTodayUsage(childUid: String, onUpdate: (List<DailyAppUsage>, Long) -> Unit): ListenerRegistration {
        return usageDocRef(childUid, todayDateString())
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val apps = parseAppsMap(snapshot.get("apps"))
                val total = snapshot.getLong("totalMinutes") ?: 0L
                onUpdate(apps, total)
            }
    }

    @Suppress("UNCHECKED_CAST")
    private fun parseAppsMap(raw: Any?): List<DailyAppUsage> {
        val map = raw as? Map<String, Map<String, Any?>> ?: return emptyList()
        return map.values.mapNotNull { appData ->
            DailyAppUsage(
                packageName = appData["packageName"] as? String ?: return@mapNotNull null,
                appName = appData["appName"] as? String ?: "",
                usageMinutes = (appData["usageMinutes"] as? Long) ?: 0L,
                launchCount = (appData["launchCount"] as? Long) ?: 0L,
                firstUsed = (appData["firstUsed"] as? Long) ?: 0L,
                lastUsed = (appData["lastUsed"] as? Long) ?: 0L
            )
        }.sortedByDescending { it.usageMinutes }
    }

    suspend fun getWeeklyUsage(childUid: String): WeeklyStats {
        val calendar = Calendar.getInstance()
        val dates = mutableListOf<Pair<String, String>>()

        for (i in 6 downTo 0) {
            val cal = calendar.clone() as Calendar
            cal.add(Calendar.DAY_OF_YEAR, -i)
            dates.add(dateFormat.format(cal.time) to dayLabelFormat.format(cal.time))
        }

        val daySummaries = mutableListOf<DaySummary>()
        val appTotals = mutableMapOf<String, Long>()

        for ((date, label) in dates) {
            val apps = getUsageForDate(childUid, date)
            val dayTotal = apps.sumOf { it.usageMinutes }
            daySummaries.add(DaySummary(date, label, dayTotal))

            apps.forEach { app ->
                appTotals[app.appName] = (appTotals[app.appName] ?: 0L) + app.usageMinutes
            }
        }

        val totalWeekly = daySummaries.sumOf { it.totalMinutes }
        val average = if (daySummaries.isNotEmpty()) totalWeekly / daySummaries.size else 0L
        val mostUsed = appTotals.maxByOrNull { it.value }

        return WeeklyStats(
            days = daySummaries,
            averageDailyMinutes = average,
            totalWeeklyMinutes = totalWeekly,
            mostUsedAppName = mostUsed?.key,
            mostUsedAppMinutes = mostUsed?.value ?: 0L
        )
    }

    suspend fun saveDailyLimit(childUid: String, limit: ScreenTimeLimit): Boolean {
        return try {
            limitsCollection(childUid).document(limit.packageName)
                .set(limit, com.google.firebase.firestore.SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getDailyLimit(childUid: String, packageName: String): ScreenTimeLimit? {
        return try {
            val doc = limitsCollection(childUid).document(packageName).get().await()
            if (doc.exists()) doc.toObject(ScreenTimeLimit::class.java) else null
        } catch (e: Exception) {
            null
        }
    }

    fun listenDailyLimits(childUid: String, onUpdate: (Map<String, ScreenTimeLimit>) -> Unit): ListenerRegistration {
        return limitsCollection(childUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val map = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ScreenTimeLimit::class.java)?.let { it.packageName to it }
                }.toMap()
                onUpdate(map)
            }
    }

    suspend fun checkDailyLimit(childUid: String, packageName: String, usedMinutes: Long): Boolean {
        val limit = getDailyLimit(childUid, packageName) ?: return false
        if (!limit.isEnabled) return false

        val isExceeded = usedMinutes >= limit.dailyLimitMinutes

        return when {
            isExceeded && !limit.blocked -> {
                limitsCollection(childUid).document(packageName)
                    .update(
                        mapOf(
                            "blocked" to true,
                            "lastExceededAt" to System.currentTimeMillis()
                        )
                    ).await()
                true
            }
            !isExceeded && limit.blocked -> {

                limitsCollection(childUid).document(packageName)
                    .update("blocked", false)
                    .await()
                false
            }
            else -> false
        }
    }

    suspend fun resetAllDailyLimitBlocks(childUid: String) {
        try {
            val snapshot = limitsCollection(childUid).get().await()
            snapshot.documents.forEach { doc ->
                doc.reference.update("blocked", false)
            }
        } catch (e: Exception) {

        }
    }

    suspend fun saveTimeRange(childUid: String, range: TimeRange): Boolean {
        return try {
            timeRangesCollection(childUid).document(range.packageName)
                .set(range, com.google.firebase.firestore.SetOptions.merge())
                .await()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getTimeRange(childUid: String, packageName: String): TimeRange? {
        return try {
            val doc = timeRangesCollection(childUid).document(packageName).get().await()
            if (doc.exists()) doc.toObject(TimeRange::class.java) else null
        } catch (e: Exception) {
            null
        }
    }

    fun listenTimeRanges(childUid: String, onUpdate: (Map<String, TimeRange>) -> Unit): ListenerRegistration {
        return timeRangesCollection(childUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                val map = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(TimeRange::class.java)?.let { it.packageName to it }
                }.toMap()
                onUpdate(map)
            }
    }
    fun isWithinAllowedRange(range: TimeRange, calendar: Calendar = Calendar.getInstance()): Boolean {
        if (!range.enabled) return true 

        val today = calendar.get(Calendar.DAY_OF_WEEK)
        if (today !in range.daysOfWeek) return true

        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val startMinutes = range.startHour * 60 + range.startMinute
        val endMinutes = range.endHour * 60 + range.endMinute

        return if (startMinutes <= endMinutes) {
            nowMinutes in startMinutes until endMinutes
        } else {
            nowMinutes >= startMinutes || nowMinutes < endMinutes
        }
    }

    fun isWithinBlockedRange(range: TimeRange, calendar: Calendar = Calendar.getInstance()): Boolean {
        if (!range.enabled) return false

        val today = calendar.get(Calendar.DAY_OF_WEEK)
        if (today !in range.daysOfWeek) return false

        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val startMinutes = range.startHour * 60 + range.startMinute
        val endMinutes = range.endHour * 60 + range.endMinute

        return if (startMinutes <= endMinutes) {
            nowMinutes in startMinutes until endMinutes
        } else {

            nowMinutes >= startMinutes || nowMinutes < endMinutes
        }
    }
}