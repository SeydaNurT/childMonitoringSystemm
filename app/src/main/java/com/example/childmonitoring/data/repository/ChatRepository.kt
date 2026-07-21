package com.example.childmonitoring.data.repository

import android.annotation.SuppressLint
import com.example.childmonitoring.data.entity.ChatConversation
import com.example.childmonitoring.data.entity.ChatMessage
import com.example.childmonitoring.data.entity.MessageStatus
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.util.Date
import com.google.firebase.firestore.FirebaseFirestoreException

class ChatRepository {

    private val db = FirebaseFirestore.getInstance()
    private fun chatsCollection() = db.collection("chats")
    private fun messagesCollection(chatId: String) =
        chatsCollection().document(chatId).collection("messages")

    private fun logFirestoreFailure(tag: String, context: String, e: Exception) {
        val code = (e as? FirebaseFirestoreException)?.code
        android.util.Log.e(
            tag,
            "$context | exceptionClass=${e::class.simpleName} code=$code message=${e.message}"
        )
    }

    fun buildChatId(parentUid: String, childUid: String): String {
                val id = if (parentUid < childUid) "${parentUid}_$childUid" else "${childUid}_$parentUid"
                android.util.Log.d(
                        "CHAT_DEBUG",
                        "buildChatId | parentUid=$parentUid childUid=$childUid -> chatId=$id"
                            )
                return id
    }

    @SuppressLint("SuspiciousIndentation")
    suspend fun ensureChatExists(
        chatId: String,
        parentUid: String,
        childUid: String,
        childName: String
    ) {
                android.util.Log.d(
                        "CHAT_FIRESTORE",
                        "ensureChatExists called | chatId=$chatId parentUid=$parentUid childUid=$childUid path=chats/$chatId"
                            )
        try {
            val doc = chatsCollection().document(chatId).get().await()
                        android.util.Log.d(
                                "CHAT_FIRESTORE",
                                "ensureChatExists get() succeeded | chatId=$chatId exists=${doc.exists()}"
                                    )
            if (!doc.exists()) {
                val conversation = ChatConversation(
                    chatId = chatId,
                    parentUid = parentUid,
                    childUid = childUid,
                    participants = listOf(parentUid, childUid),
                    childName = childName
                )
                chatsCollection().document(chatId).set(conversation).await()
                                android.util.Log.d(
                                        "CHAT_FIRESTORE",
                                        "ensureChatExists set() succeeded | chatId=$chatId parentUid=$parentUid childUid=$childUid"
                                            )
            }
        } catch (e: Exception) {
                        logFirestoreFailure("CHAT_RULES", "ensureChatExists FAILED for chatId=$chatId", e)
        }
    }

    suspend fun sendMessage(
        chatId: String,
        parentUid: String,
        childUid: String,
        senderUid: String,
        receiverUid: String,
        text: String,
        messageType: String
    ): Boolean {
        android.util.Log.d(
                        "CHAT_DEBUG",
                       "sendMessage called | chatId=$chatId senderUid=$senderUid receiverUid=$receiverUid type=$messageType"
                            )
        return try {
            val docRef = messagesCollection(chatId).document()
            val message = ChatMessage(
                messageId = docRef.id,
                chatId = chatId,
                senderUid = senderUid,
                receiverUid = receiverUid,
                message = text,
                messageType = messageType,
                status = MessageStatus.SENT
            )
            docRef.set(message).await()
            android.util.Log.d(
                                "CHAT_FIRESTORE",
                                "sendMessage write succeeded | path=chats/$chatId/messages/${docRef.id} senderUid=$senderUid"
                                    )

            val unreadField = if (receiverUid == parentUid) "unreadCountParent" else "unreadCountChild"

            chatsCollection().document(chatId).update(
                mapOf(
                    "lastMessage" to text,
                    "lastMessageType" to messageType,
                    "lastMessageTime" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    unreadField to FieldValue.increment(1)
                )
            ).await()

            true
        } catch (e: Exception) {
            logFirestoreFailure("CHAT_RULES", "sendMessage FAILED for chatId=$chatId senderUid=$senderUid", e)
            false
        }
    }

    fun listenLatestMessages(
        chatId: String,
        pageSize: Long = 30,
        onUpdate: (List<ChatMessage>) -> Unit
    ): ListenerRegistration {
        android.util.Log.d(
                        "CHAT_LISTENER",
                        "listenLatestMessages attaching | path=chats/$chatId/messages pageSize=$pageSize"
                            )
        return messagesCollection(chatId)
            .whereEqualTo("deleted", false)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(pageSize)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                                        logFirestoreFailure(
                                                "CHAT_LISTENER",
                                               "listenLatestMessages snapshot ERROR | path=chats/$chatId/messages",
                                                error
                                                   )
                                        return@addSnapshotListener
                                    }
                                if (snapshot == null) return@addSnapshotListener
                               android.util.Log.d(
                                       "CHAT_LISTENER",
                                       "listenLatestMessages snapshot OK | path=chats/$chatId/messages count=${snapshot.documents.size} fromCache=${snapshot.metadata.isFromCache} hasPendingWrites=${snapshot.metadata.hasPendingWrites()}"
                               )
                onUpdate(snapshot.documents.mapNotNull { it.toObject(ChatMessage::class.java) })
            }
    }
    suspend fun loadOlderMessages(
        chatId: String,
        before: Date,
        pageSize: Long = 30
    ): List<ChatMessage> {
        return try {
            val snapshot = messagesCollection(chatId)
                .whereEqualTo("deleted", false)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .startAfter(before)
                .limit(pageSize)
                .get()
                .await()
            snapshot.documents.mapNotNull { it.toObject(ChatMessage::class.java) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun markDelivered(chatId: String, messageIds: List<String>) {
        if (messageIds.isEmpty()) return
        android.util.Log.d(
                        "CHAT_STATUS",
                       "markDelivered called | chatId=$chatId messageIds=$messageIds"
                           )
        try {
            val batch = db.batch()
            messageIds.forEach { id ->
                batch.update(messagesCollection(chatId).document(id), "status", MessageStatus.DELIVERED)
            }
            batch.commit().await()
            android.util.Log.d(
                                "CHAT_STATUS",
                                "markDelivered succeeded | chatId=$chatId updatedCount=${messageIds.size}"
                                    )
        } catch (e: Exception) {
                        logFirestoreFailure("CHAT_STATUS", "markDelivered FAILED for chatId=$chatId", e)

        }
    }

    suspend fun markMessagesAsRead(chatId: String, currentUid: String, isCurrentUserParent: Boolean) {
        try {
            val unreadDocs = messagesCollection(chatId)
                .whereEqualTo("receiverUid", currentUid)
                .whereNotEqualTo("status", MessageStatus.READ)
                .get()
                .await()

            if (unreadDocs.isEmpty) return

            val batch = db.batch()
            unreadDocs.documents.forEach { doc ->
                batch.update(doc.reference, "status", MessageStatus.READ)
            }
            val unreadField = if (isCurrentUserParent) "unreadCountParent" else "unreadCountChild"
            batch.update(chatsCollection().document(chatId), unreadField, 0L)
            batch.commit().await()
        } catch (e: Exception) {

        }
    }

    fun searchLoadedMessages(messages: List<ChatMessage>, keyword: String): List<ChatMessage> {
        if (keyword.isBlank()) return messages
        return messages.filter { it.message.contains(keyword, ignoreCase = true) }
    }

    suspend fun searchByDate(chatId: String, startOfDay: Date, endOfDay: Date): List<ChatMessage> {
        return try {
            val snapshot = messagesCollection(chatId)
                .whereGreaterThanOrEqualTo("timestamp", startOfDay)
                .whereLessThan("timestamp", endOfDay)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .await()
            snapshot.documents.mapNotNull { it.toObject(ChatMessage::class.java) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun listenConversationsForParent(
        parentUid: String,
        onUpdate: (List<ChatConversation>) -> Unit
    ): ListenerRegistration {
        return chatsCollection()
            .whereEqualTo("parentUid", parentUid)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                onUpdate(snapshot.documents.mapNotNull { it.toObject(ChatConversation::class.java) })
            }
    }
}