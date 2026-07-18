package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.childmonitoring.data.entitity.SafeZoneAlert
import com.example.childmonitoring.data.repository.SafeZoneRepository
import com.google.firebase.firestore.ListenerRegistration

class SafeZoneAlertViewModel : ViewModel() {

    private val repository = SafeZoneRepository()
    private var registration: ListenerRegistration? = null

    private val _alerts = MutableLiveData<List<SafeZoneAlert>>(emptyList())
    val alerts: LiveData<List<SafeZoneAlert>> = _alerts

    fun startListening(childUid: String) {
        registration?.remove()
        registration = repository.listenAlerts(childUid) { list ->
            _alerts.value = list
        }
    }

    fun markAsRead(childUid: String, alertId: String) {
        repository.markAlertAsRead(childUid, alertId)
    }

    override fun onCleared() {
        super.onCleared()
        registration?.remove()
    }
}