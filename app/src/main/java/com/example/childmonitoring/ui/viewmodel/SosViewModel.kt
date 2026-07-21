package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.childmonitoring.data.entity.SosAlert
import com.example.childmonitoring.data.entity.SosStatus
import com.example.childmonitoring.data.repository.SosRepository
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class SosScreenState {
    object Idle : SosScreenState()
    object Countdown : SosScreenState()
    object Starting : SosScreenState()
    data class Active(val alertId: String) : SosScreenState()
    object Resolved : SosScreenState()
    data class Error(val message: String) : SosScreenState()
}

class SosViewModel : ViewModel() {

    private val repository = SosRepository()
    private var alertRegistration: ListenerRegistration? = null

    private val _screenState = MutableStateFlow<SosScreenState>(SosScreenState.Idle)
    val screenState: StateFlow<SosScreenState> = _screenState.asStateFlow()

    private var activeAlertId: String? = null

    fun onCountdownStarted() {
        _screenState.value = SosScreenState.Countdown
    }

    fun onCountdownCancelled() {
        _screenState.value = SosScreenState.Idle
    }

    fun triggerSos(
        childUid: String,
        parentUid: String,
        childName: String,
        latitude: Double,
        longitude: Double,
        accuracy: Float,
        batteryLevel: Int,
        batteryCharging: Boolean
    ) {
        _screenState.value = SosScreenState.Starting
        viewModelScope.launch {
            try {
                val id = repository.startOrContinueSos(
                    childUid, parentUid, childName,
                    latitude, longitude, accuracy,
                    batteryLevel, batteryCharging
                )
                activeAlertId = id
                observeAlert(id)
                _screenState.value = SosScreenState.Active(id)
            } catch (e: Exception) {
                _screenState.value = SosScreenState.Error(e.message ?: "Failed to start SOS")
            }
        }
    }

    private fun observeAlert(alertId: String) {
        alertRegistration?.remove()
        alertRegistration = repository.listenAlert(alertId) { alert: SosAlert? ->
            if (alert != null && alert.status == SosStatus.RESOLVED) {
                _screenState.value = SosScreenState.Resolved
            }
        }
    }

    fun stopSos(childUid: String) {
        val id = activeAlertId ?: return
        viewModelScope.launch {
            repository.resolveSos(id, childUid)
            _screenState.value = SosScreenState.Resolved
        }
    }

    override fun onCleared() {
        super.onCleared()
        alertRegistration?.remove()
    }
}