package com.example.childmonitoring.data.entity

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class ChatMessage(
    val messageId: String = "",
    val chatId: String = "",
    val senderUid: String = "",
    val receiverUid: String = "",
    val message: String = "",
    val messageType: String = MessageType.TEXT,
    @ServerTimestamp val timestamp: Date? = null,
    val status: String = MessageStatus.SENT,
    val deleted: Boolean = false
)