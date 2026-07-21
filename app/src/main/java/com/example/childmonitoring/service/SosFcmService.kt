package com.example.childmonitoring.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.os.bundleOf
import androidx.navigation.NavDeepLinkBuilder
import com.example.childmonitoring.R
import com.example.childmonitoring.activity.EmergencyAlertActivity
import com.example.childmonitoring.data.repository.FcmTokenRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SosFcmService : FirebaseMessagingService() {

    private val tokenRepository = FcmTokenRepository()
    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        private const val SOS_CHANNEL_ID = "sos_emergency_channel"
        private const val CHAT_CHANNEL_ID = "chat_message_channel"
        private const val SOS_NOTIFICATION_ID = 9001
        const val EXTRA_ALERT_ID = "alertId"
        const val EXTRA_CHILD_NAME = "childName"
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        scope.launch { tokenRepository.saveToken(uid, token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        when (message.data["type"]) {
            "SOS_ALERT" -> handleSosAlert(message)
            "CHAT_MESSAGE" -> handleChatMessage(message)
        }
    }

    private fun handleSosAlert(message: RemoteMessage) {
        val alertId = message.data["alertId"] ?: return
        val childName = message.data["childName"] ?: "Your child"
        showEmergencyNotification(alertId, childName)
    }

    private fun showEmergencyNotification(alertId: String, childName: String) {
        createSosChannelIfNeeded()

        val fullScreenIntent = Intent(this, EmergencyAlertActivity::class.java).apply {
            putExtra(EXTRA_ALERT_ID, alertId)
            putExtra(EXTRA_CHILD_NAME, childName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            this, 0, fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, SOS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_arrow_right)
            .setContentTitle("\uD83D\uDEA8 Emergency Alert")
            .setContentText("$childName needs help.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(false)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(SOS_NOTIFICATION_ID, notification)
        startActivity(fullScreenIntent)
    }

    private fun createSosChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                SOS_CHANNEL_ID, "Emergency SOS", NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Critical emergency alerts from your child"
                enableVibration(true)
                setBypassDnd(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun handleChatMessage(message: RemoteMessage) {
        val chatId = message.data["chatId"] ?: return
        val parentUid = message.data["parentUid"] ?: return
        val childUid = message.data["childUid"] ?: return
        val senderName = message.data["senderName"] ?: "New message"
        val text = message.data["text"] ?: ""

        showChatNotification(chatId, parentUid, childUid, senderName, text)
    }

    private fun showChatNotification(
        chatId: String,
        parentUid: String,
        childUid: String,
        senderName: String,
        text: String
    ) {
        createChatChannelIfNeeded()

        val pendingIntent = NavDeepLinkBuilder(this)
            .setGraph(R.navigation.nav_graph)
            .setDestination(R.id.chatFragment)
            .setArguments(
                bundleOf(
                    "parentUid" to parentUid,
                    "childUid" to childUid,
                    "otherUserName" to senderName
                )
            )
            .createPendingIntent()

        val notification = NotificationCompat.Builder(this, CHAT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_arrow_right)
            .setStyle(
                NotificationCompat.MessagingStyle(
                    androidx.core.app.Person.Builder().setName("You").build()
                ).addMessage(
                    text, System.currentTimeMillis(),
                    androidx.core.app.Person.Builder().setName(senderName).build()
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(chatId.hashCode(), notification)
    }

    private fun createChatChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHAT_CHANNEL_ID, "Chat Messages", NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "New messages between parent and child"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}