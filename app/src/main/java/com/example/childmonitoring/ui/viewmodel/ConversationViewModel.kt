package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.childmonitoring.data.entity.ChatConversation
import com.example.childmonitoring.data.repository.ChatRepository
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ConversationListViewModel : ViewModel() {

    private val repository = ChatRepository()
    private var registration: ListenerRegistration? = null

    private val _conversations = MutableStateFlow<List<ChatConversation>>(emptyList())
    val conversations: StateFlow<List<ChatConversation>> = _conversations.asStateFlow()

    fun startListening(parentUid: String) {
        registration?.remove()
        registration = repository.listenConversationsForParent(parentUid) { list ->
            _conversations.value = list
        }
    }

    override fun onCleared() {
        super.onCleared()
        registration?.remove()
    }
}