package com.example.childmonitoring.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.example.childmonitoring.data.entitity.ScreenTimeLimit
import com.example.childmonitoring.data.repository.AppUsageRepository
import com.example.childmonitoring.data.repository.ScreenTimeLimitRepository
import com.google.firebase.auth.FirebaseAuth

class AppBlockerAccessibilityService : AccessibilityService() {

    private val limitRepository = ScreenTimeLimitRepository()
    private val usageRepository = AppUsageRepository()
    private val enforcer = TimeLimitEnforcer()
    private lateinit var overlayController: OverlayController

    private var limitsCache: Map<String, ScreenTimeLimit> = emptyMap()
    private var usageCache: Map<String, Long> = emptyMap()

    private val exemptPackages = setOf(
        "com.example.childmonitoring",
        "com.android.settings",
        "com.android.systemui"
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlayController = OverlayController(applicationContext)

        val childUid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        limitRepository.startListening(childUid) { limits ->
            limitsCache = limits
        }
        usageRepository.startListening(childUid) { usage ->
            usageCache = usage
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        if (packageName in exemptPackages) {
            overlayController.hide()
            return
        }

        val limit = limitsCache[packageName]
        if (limit == null) {
            overlayController.hide()
            return
        }

        val usedMinutes = usageCache[packageName] ?: 0
        val result = enforcer.evaluate(limit, usedMinutes)

        when (result) {
            is EnforcementResult.Allowed -> overlayController.hide()

            is EnforcementResult.BlockedDailyLimitReached -> overlayController.show(
                "Daily limit reached for ${limit.appName}.\nTry again tomorrow."
            )

            is EnforcementResult.BlockedOutsideWindow -> overlayController.show(
                "${limit.appName} is only allowed between " +
                        "%02d:%02d and %02d:%02d.".format(
                            limit.allowedStartHour, limit.allowedStartMinute,
                            limit.allowedEndHour, limit.allowedEndMinute
                        )
            )
        }
    }

    override fun onInterrupt() {
        overlayController.hide()
    }

    override fun onDestroy() {
        super.onDestroy()
        limitRepository.stopListening()
        usageRepository.stopListening()
        overlayController.hide()
    }
}