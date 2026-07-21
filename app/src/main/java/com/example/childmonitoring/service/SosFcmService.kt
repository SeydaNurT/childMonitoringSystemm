package com.example.childmonitoring.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.navigation.NavDeepLinkBuilder
import com.example.childmonitoring.R
import com.example.childmonitoring.data.repository.FcmTokenRepository
import com.example.childmonitoring.activity.EmergencyAlertActivity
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
        android.util.Log.d("TOKEN_DEBUG", "onNewToken fired: ${token.take(12)}...")
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            android.util.Log.e(
                "TOKEN_DEBUG",
                "onNewToken: no logged in user, token NOT saved here. " +
                        "Relying on syncCurrentToken() from dashboard to capture it later."
            )
            return
        }
        scope.launch { tokenRepository.saveToken(uid, token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        android.util.Log.d(
            "FCM_DEBUG",
            "onMessageReceived | data=${message.data} from=${message.from} messageId=${message.messageId}"
        )

        val type = message.data["type"]
        if (type == null) {
            android.util.Log.e("FCM_DEBUG", "onMessageReceived: 'type' field missing in payload, dropping message")
            return
        }

        when (type) {
            "SOS_ALERT" -> handleSosAlert(message)
            "CHAT_MESSAGE" -> handleChatMessage(message)
            else -> android.util.Log.e("FCM_DEBUG", "onMessageReceived: unknown type=$type")
        }
    }

    private fun handleSosAlert(message: RemoteMessage) {
        val alertId = message.data["alertId"]
        val childName = message.data["childName"] ?: "Your child"
        android.util.Log.d("SOS_DEBUG", "handleSosAlert | alertId=$alertId childName=$childName")

        if (alertId == null) {
            android.util.Log.e("SOS_DEBUG", "handleSosAlert: alertId missing, cannot show notification")
            return
        }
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

        postNotification(SOS_NOTIFICATION_ID, notification, "SOS_DEBUG")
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
            android.util.Log.d("NOTIFICATION_DEBUG", "SOS channel ensured: $SOS_CHANNEL_ID")
        }
    }

    private fun handleChatMessage(message: RemoteMessage) {
        val chatId = message.data["chatId"]
        val parentUid = message.data["parentUid"]
        val childUid = message.data["childUid"]
        val senderName = message.data["senderName"] ?: "New message"
        val text = message.data["text"] ?: ""

        android.util.Log.d(
            "CHAT_NOTIFICATION",
            "handleChatMessage | chatId=$chatId parentUid=$parentUid childUid=$childUid sender=$senderName"
        )

        if (chatId == null || parentUid == null || childUid == null) {
            android.util.Log.e("CHAT_NOTIFICATION", "handleChatMessage: missing required fields, dropping")
            return
        }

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

        val pendingIntent = try {
            NavDeepLinkBuilder(this)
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
        } catch (e: Exception) {
            android.util.Log.e("CHAT_NOTIFICATION", "NavDeepLinkBuilder failed: ${e.message}")
            null
        }

        val notification = NotificationCompat.Builder(this, CHAT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_arrow_right)
            .setStyle(
                NotificationCompat.MessagingStyle(Person.Builder().setName("You").build())
                    .addMessage(text, System.currentTimeMillis(), Person.Builder().setName(senderName).build())
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .apply { pendingIntent?.let { setContentIntent(it) } }
            .build()

        postNotification(chatId.hashCode(), notification, "CHAT_NOTIFICATION")
    }

    private fun createChatChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHAT_CHANNEL_ID, "Chat Messages", NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "New messages between parent and child"
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
            android.util.Log.d("NOTIFICATION_DEBUG", "Chat channel ensured: $CHAT_CHANNEL_ID")
        }
    }

    private fun postNotification(id: Int, notification: android.app.Notification, tag: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasPermission = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasPermission) {
                android.util.Log.e(
                    tag,
                    "postNotification ABORTED: POST_NOTIFICATIONS permission NOT granted."
                )
                return
            }
        }

        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(id, notification)
            android.util.Log.d(tag, "Notification posted successfully | id=$id")
        } catch (e: SecurityException) {
            android.util.Log.e(tag, "notify() SecurityException: ${e.message}")
        }
    }
}