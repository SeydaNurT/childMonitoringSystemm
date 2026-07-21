package com.example.childmonitoring.data.entity

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class ChatConversation(
    val chatId: String = "",
    val parentUid: String = "",
    val childUid: String = "",
    val participants: List<String> = emptyList(),
    val childName: String = "",
    val lastMessage: String = "",
    val lastMessageType: String = MessageType.TEXT,
    @ServerTimestamp val lastMessageTime: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null,
    val unreadCountParent: Long = 0,
    val unreadCountChild: Long = 0
)