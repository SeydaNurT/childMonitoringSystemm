package com.example.childmonitoring.util

import android.content.Context
import android.content.Intent
import com.example.childmonitoring.data.repository.SosRepository
import com.example.childmonitoring.service.SosFcmService
import com.example.childmonitoring.activity.EmergencyAlertActivity
import com.google.firebase.firestore.ListenerRegistration

object SosActiveAlertObserver {

    private val repository = SosRepository()
    private var registration: ListenerRegistration? = null
    private var lastLaunchedAlertId: String? = null

    fun start(context: Context, parentUid: String) {
        if (registration != null) return

        registration = repository.listenActiveAlertsForParent(parentUid) { alerts ->
            val alert = alerts.firstOrNull() ?: return@listenActiveAlertsForParent
            if (alert.alertId == lastLaunchedAlertId) return@listenActiveAlertsForParent

            lastLaunchedAlertId = alert.alertId

            val intent = Intent(context, EmergencyAlertActivity::class.java).apply {
                putExtra(SosFcmService.EXTRA_ALERT_ID, alert.alertId)
                putExtra(SosFcmService.EXTRA_CHILD_NAME, alert.childName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    fun stop() {
        registration?.remove()
        registration = null
        lastLaunchedAlertId = null
    }
}