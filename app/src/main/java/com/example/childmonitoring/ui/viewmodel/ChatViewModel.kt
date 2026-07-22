package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.childmonitoring.data.entity.ChatMessage
import com.example.childmonitoring.data.entity.MessageStatus
import com.example.childmonitoring.data.entity.MessageType
import com.example.childmonitoring.data.entity.Presence
import com.example.childmonitoring.data.repository.ChatRepository
import com.example.childmonitoring.data.repository.PresenceRepository
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Date
import com.example.childmonitoring.data.repository.ProfileRepository

data class AvatarInfo(val photoUrl: String?, val avatarId: String?)

class ChatViewModel : ViewModel() {

    private val profileRepository = ProfileRepository()
    private val chatRepository = ChatRepository()
    private val presenceRepository = PresenceRepository()

    private var messagesRegistration: ListenerRegistration? = null
    private var presenceListener: ValueEventListener? = null
    private var typingListener: ValueEventListener? = null
    private var typingResetJob: Job? = null

    private var chatId: String = ""
    private var currentUid: String = ""
    private var otherUid: String = ""
    private var parentUid: String = ""
    private var childUid: String = ""
    private var isCurrentUserParent: Boolean = false

    private var hasMoreOlderMessages = true
    private var oldestLoadedTimestamp: Date? = null
    private val olderMessagesBuffer = mutableListOf<ChatMessage>()
    private var latestFromListener: List<ChatMessage> = emptyList()

    private val _currentUserAvatar = MutableStateFlow<AvatarInfo?>(null)
    val currentUserAvatar: StateFlow<AvatarInfo?> = _currentUserAvatar.asStateFlow()

    private val _otherUserAvatar = MutableStateFlow<AvatarInfo?>(null)
    val otherUserAvatar: StateFlow<AvatarInfo?> = _otherUserAvatar.asStateFlow()

    private val _otherUserDisplayName = MutableStateFlow("")
    val otherUserDisplayName: StateFlow<String> = _otherUserDisplayName.asStateFlow()


    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _otherPresence = MutableStateFlow(Presence())
    val otherPresence: StateFlow<Presence> = _otherPresence.asStateFlow()

    private val _otherTyping = MutableStateFlow(false)
    val otherTyping: StateFlow<Boolean> = _otherTyping.asStateFlow()

    private val _isLoadingOlder = MutableStateFlow(false)
    val isLoadingOlder: StateFlow<Boolean> = _isLoadingOlder.asStateFlow()

    private val _searchResults = MutableStateFlow<List<ChatMessage>?>(null)
    val searchResults: StateFlow<List<ChatMessage>?> = _searchResults.asStateFlow()

    fun initialize(
        parentUid: String,
        childUid: String,
        currentUid: String,
        childName: String
    ) {
        android.util.Log.d(
             "CHAT_DEBUG",
            "initialize called | parentUid=$parentUid childUid=$childUid currentUid=$currentUid isParent=${currentUid == parentUid}"
        )
        this.parentUid = parentUid
        this.childUid = childUid
        this.currentUid = currentUid
        this.isCurrentUserParent = currentUid == parentUid
        this.otherUid = if (isCurrentUserParent) childUid else parentUid
        this.chatId = chatRepository.buildChatId(parentUid, childUid)

        viewModelScope.launch {
            chatRepository.ensureChatExists(chatId, parentUid, childUid, childName)
            android.util.Log.d(
                 "CHAT_DEBUG",
                "ensureChatExists finished (may have failed internally, see CHAT_RULES logs), proceeding to startListening | chatId=$chatId"
            )
            startListening()
        }
        viewModelScope.launch {
            loadParticipantAvatars()
        }
    }

    private suspend fun loadParticipantAvatars() {
        val current = profileRepository.getProfile(currentUid)
        val other = profileRepository.getProfile(otherUid)

        _currentUserAvatar.value = AvatarInfo(current?.photoUrl, current?.avatarId)
        _otherUserAvatar.value = AvatarInfo(other?.photoUrl, other?.avatarId)

        other?.let {
            val fullName = "${it.name} ${it.surname}".trim()
            val formattedName = fullName
                .split(" ")
                .filter { word -> word.isNotBlank() }
                .joinToString(" ") { word -> word.replaceFirstChar { char -> char.uppercase() } }

            _otherUserDisplayName.value = formattedName.ifEmpty { "User" }
        }
    }

    private fun startListening() {
        android.util.Log.d(
            "CHAT_LISTENER",
            "startListening | chatId=$chatId currentUid=$currentUid otherUid=$otherUid"
        )
        messagesRegistration?.remove()
        messagesRegistration = chatRepository.listenLatestMessages(chatId) { latest ->
            android.util.Log.d(
                "CHAT_LISTENER",
                "onUpdate received | chatId=$chatId messageCount=${latest.size} senders=${latest.map { it.senderUid }.distinct()}"
            )
            latestFromListener = latest
            recomputeMergedMessages()

            val toMarkDelivered = latest.filter {
                it.receiverUid == currentUid && it.status == MessageStatus.SENT
            }.map { it.messageId }

            android.util.Log.d(
                "CHAT_STATUS",
               "toMarkDelivered computed | chatId=$chatId currentUid=$currentUid count=${toMarkDelivered.size}"
            )

            if (toMarkDelivered.isNotEmpty()) {
                viewModelScope.launch { chatRepository.markDelivered(chatId, toMarkDelivered) }
            }
        }

        presenceListener = presenceRepository.listenPresence(otherUid) { presence ->
            _otherPresence.value = presence
        }

        typingListener = presenceRepository.listenTyping(chatId, otherUid) { isTyping ->
            _otherTyping.value = isTyping
        }
    }

    private fun recomputeMergedMessages() {
        val merged = (latestFromListener + olderMessagesBuffer)
            .distinctBy { it.messageId }
            .sortedByDescending { it.timestamp?.time ?: 0L }
        _messages.value = merged
        oldestLoadedTimestamp = merged.lastOrNull()?.timestamp
    }

    fun onScreenVisible() {
        presenceRepository.setActiveChat(currentUid, chatId)
        markAsRead()
    }

    fun onScreenHidden() {
        presenceRepository.setActiveChat(currentUid, null)
        setTyping(false)
    }

    fun markAsRead() {
        viewModelScope.launch {
            chatRepository.markMessagesAsRead(chatId, currentUid, isCurrentUserParent)
        }
    }

    fun sendMessage(text: String, messageType: String = MessageType.TEXT) {
        if (text.isBlank()) return
        viewModelScope.launch {
            chatRepository.sendMessage(
                chatId = chatId,
                parentUid = parentUid,
                childUid = childUid,
                senderUid = currentUid,
                receiverUid = otherUid,
                text = text.trim(),
                messageType = messageType
            )
        }
        setTyping(false)
    }

    fun onInputTextChanged(text: String) {
        typingResetJob?.cancel()
        if (text.isNotBlank()) {
            setTyping(true)
            typingResetJob = viewModelScope.launch {
                delay(3000)
                setTyping(false)
            }
        } else {
            setTyping(false)
        }
    }

    private fun setTyping(isTyping: Boolean) {
        presenceRepository.setTyping(chatId, currentUid, isTyping)
    }

    fun loadOlderMessages() {
        if (!hasMoreOlderMessages || _isLoadingOlder.value) return
        val before = oldestLoadedTimestamp ?: return

        _isLoadingOlder.value = true
        viewModelScope.launch {
            val older = chatRepository.loadOlderMessages(chatId, before)
            if (older.size < 30) hasMoreOlderMessages = false
            olderMessagesBuffer.addAll(older)
            recomputeMergedMessages()
            _isLoadingOlder.value = false
        }
    }

    fun searchByKeyword(keyword: String) {
        if (keyword.isBlank()) {
            _searchResults.value = null
            return
        }
        _searchResults.value = chatRepository.searchLoadedMessages(_messages.value, keyword)
    }

    fun searchByDate(startOfDay: Date, endOfDay: Date) {
        viewModelScope.launch {
            _searchResults.value = chatRepository.searchByDate(chatId, startOfDay, endOfDay)
        }
    }

    fun clearSearch() {
        _searchResults.value = null
    }

    override fun onCleared() {
        super.onCleared()
        messagesRegistration?.remove()
        presenceListener?.let { presenceRepository.removePresenceListener(otherUid, it) }
        typingListener?.let { presenceRepository.removeTypingListener(chatId, otherUid, it) }
        setTyping(false)
    }
}