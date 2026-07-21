package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.childmonitoring.data.entity.SosAlert
import com.example.childmonitoring.data.repository.SosRepository
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EmergencyAlertViewModel : ViewModel() {

    private val repository = SosRepository()
    private var registration: ListenerRegistration? = null

    private val _alert = MutableStateFlow<SosAlert?>(null)
    val alert: StateFlow<SosAlert?> = _alert.asStateFlow()

    fun observeAlert(alertId: String) {
        registration?.remove()
        registration = repository.listenAlert(alertId) { updated ->
            _alert.value = updated
        }
    }

    fun resolve() {
        val current = _alert.value ?: return
        viewModelScope.launch {
            repository.resolveSos(current.alertId, current.childUid)
        }
    }

    override fun onCleared() {
        super.onCleared()
        registration?.remove()
    }
}