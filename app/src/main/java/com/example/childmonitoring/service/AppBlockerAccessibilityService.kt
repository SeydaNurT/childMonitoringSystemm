package com.example.childmonitoring.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.childmonitoring.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AppBlockerAccessibilityService : AccessibilityService() {

    private var overlayView: View? = null
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val limitsCache = mutableMapOf<String, Long>()
    private val usageCache = mutableMapOf<String, Long>()

    override fun onServiceConnected() {
        super.onServiceConnected()
        loadLimitsFromFirestore()
    }

    private fun loadLimitsFromFirestore() {
        val childUid = auth.currentUser?.uid ?: return
        db.collection("users").document(childUid)
            .collection("screenTimeLimits")
            .addSnapshotListener { snapshot, _ ->
                snapshot?.documents?.forEach { doc ->
                    val pkg = doc.getString("packageName") ?: return@forEach
                    val limit = doc.getLong("dailyLimitMinutes") ?: return@forEach
                    val enabled = doc.getBoolean("isEnabled") ?: true
                    if (enabled) limitsCache[pkg] = limit else limitsCache.remove(pkg)
                }
            }

        db.collection("users").document(childUid)
            .collection("appUsage")
            .addSnapshotListener { snapshot, _ ->
                snapshot?.documents?.forEach { doc ->
                    val pkg = doc.getString("packageName") ?: return@forEach
                    val used = doc.getLong("usageMinutesToday") ?: 0
                    usageCache[pkg] = used
                }
            }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val packageName = event.packageName?.toString() ?: return
        val limit = limitsCache[packageName] ?: return
        val used = usageCache[packageName] ?: 0

        if (used >= limit) {
            showBlockOverlay()
        } else {
            removeBlockOverlay()
        }
    }

    private fun showBlockOverlay() {
        if (overlayView != null) return

        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val inflater = LayoutInflater.from(this)
        overlayView = inflater.inflate(R.layout.overlay_time_limit_reached, null)

        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_SYSTEM_ALERT

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )

        windowManager.addView(overlayView, params)
    }

    private fun removeBlockOverlay() {
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        overlayView?.let {
            windowManager.removeView(it)
            overlayView = null
        }
    }

    override fun onInterrupt() {}
}