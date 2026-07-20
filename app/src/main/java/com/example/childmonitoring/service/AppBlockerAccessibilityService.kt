package com.example.childmonitoring.service

import android.accessibilityservice.AccessibilityService
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import com.example.childmonitoring.data.entitity.ScreenTimeLimit
import com.example.childmonitoring.data.entitity.TimeRange
import com.example.childmonitoring.data.repository.ScreenTimeRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AppBlockerAccessibilityService : AccessibilityService() {

    private val repository = ScreenTimeRepository()
    private val enforcer = TimeLimitEnforcer(repository)
    private lateinit var overlayController: OverlayController
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var limitsCache: Map<String, ScreenTimeLimit> = emptyMap()
    private var rangesCache: Map<String, TimeRange> = emptyMap()
    private var usageCache: Map<String, Long> = emptyMap()

    private var currentForegroundPackage: String? = null
    private val periodicHandler = Handler(Looper.getMainLooper())

    private val recheckIntervalMs = 30_000L

    private var lastKickedPackage: String? = null
    private var justKickedToHome = false

    private val periodicRecheckRunnable = object : Runnable {
        override fun run() {

            val actuallyForeground = getActualForegroundPackage()
            if (actuallyForeground != null && actuallyForeground != currentForegroundPackage) {
                android.util.Log.d("ENFORCE_DEBUG", "Periodic recheck: real foreground=$actuallyForeground, cache=$currentForegroundPackage — updating")
                currentForegroundPackage = actuallyForeground
            }
            currentForegroundPackage?.let { evaluateAndEnforce(it) }
            periodicHandler.postDelayed(this, recheckIntervalMs)
        }
    }

    private val exemptPackages = setOf(
        "com.example.childmonitoring",
        "com.android.settings",
        "com.android.systemui"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlayController = OverlayController(applicationContext)

        val childUid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        repository.listenDailyLimits(childUid) { limits -> limitsCache = limits }
        repository.listenTimeRanges(childUid) { ranges -> rangesCache = ranges }
        repository.listenTodayUsage(childUid) { apps, _ ->
            usageCache = apps.associate { it.packageName to it.usageMinutes }
        }

        periodicHandler.post(periodicRecheckRunnable)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        currentForegroundPackage = packageName
        evaluateAndEnforce(packageName)
    }

    private fun getActualForegroundPackage(): String? {
        return try {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val endTime = System.currentTimeMillis()
            val startTime = endTime - 10_000

            val events = usageStatsManager.queryEvents(startTime, endTime)
            var lastForegroundPackage: String? = null
            val event = android.app.usage.UsageEvents.Event()

            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == android.app.usage.UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    lastForegroundPackage = event.packageName
                }
            }
            lastForegroundPackage
        } catch (e: Exception) {
            null
        }
    }

    private fun evaluateAndEnforce(packageName: String) {
        if (packageName in exemptPackages) {
            overlayController.hide()
            return
        }

        val limit = limitsCache[packageName]
        val range = rangesCache[packageName]
        val usedMinutes = usageCache[packageName] ?: 0

        val result = enforcer.evaluate(limit, range, usedMinutes)

        when (result) {
            is EnforcementResult.Allowed -> {
                if (!justKickedToHome) {
                    overlayController.hide()
                }
                lastKickedPackage = null
            }

            is EnforcementResult.BlockedDailyLimitReached -> {
                justKickedToHome = false
                handleBlocked(
                    packageName,
                    "Daily limit reached for ${result.limit.appName}.\nTry again tomorrow.",
                    durationMs = 5000L
                )
                notifyLimitExceededIfNeeded(packageName, usedMinutes)
            }

            is EnforcementResult.BlockedOutsideWindow -> {
                justKickedToHome = false
                handleBlocked(
                    packageName,
                    "${result.range.appName} is only allowed between " +
                            "%02d:%02d and %02d:%02d.".format(
                                result.range.startHour, result.range.startMinute,
                                result.range.endHour, result.range.endMinute
                            ),
                    durationMs = 5000L
                )
            }
        }
    }

    private fun handleBlocked(packageName: String, message: String, durationMs: Long = 5000L) {
        overlayController.show(message, durationMs)

        if (lastKickedPackage != packageName) {
            justKickedToHome = true
            performGlobalAction(GLOBAL_ACTION_HOME)
            lastKickedPackage = packageName
            android.util.Log.d("ENFORCE_DEBUG", "GLOBAL_ACTION_HOME triggered: $packageName")
        }
    }

    private fun notifyLimitExceededIfNeeded(packageName: String, usedMinutes: Long) {
        val childUid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        scope.launch {
            val isNewBlockEvent = repository.checkDailyLimit(childUid, packageName, usedMinutes)
            if (isNewBlockEvent) {
                val parentUid = com.example.childmonitoring.data.repository.SafeZoneRepository()
                    .getParentUidForChild(childUid)
                if (parentUid != null) {
                    createLimitAlert(parentUid, childUid, packageName)
                }
            }
        }
    }

    private fun createLimitAlert(parentUid: String, childUid: String, packageName: String) {
        val limit = limitsCache[packageName] ?: return
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        val alertData = mapOf(
            "type" to "SCREEN_TIME_LIMIT_REACHED",
            "childUid" to childUid,
            "packageName" to packageName,
            "appName" to limit.appName,
            "timestamp" to System.currentTimeMillis(),
            "isRead" to false
        )
        db.collection("users").document(parentUid).collection("alerts")
            .add(alertData)
    }

    override fun onInterrupt() {
        overlayController.hide()
    }

    override fun onDestroy() {
        super.onDestroy()
        periodicHandler.removeCallbacks(periodicRecheckRunnable)
        scope.cancel()
        overlayController.hide()
    }
}