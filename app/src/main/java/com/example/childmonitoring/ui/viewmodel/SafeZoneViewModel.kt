package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.childmonitoring.data.entitity.SafeZone
import com.example.childmonitoring.data.repository.SafeZoneRepository
import com.google.firebase.firestore.ListenerRegistration

sealed class SafeZoneSaveResult {
    object Idle : SafeZoneSaveResult()
    object Success : SafeZoneSaveResult()
    data class Error(val message: String) : SafeZoneSaveResult()
}

class SafeZoneViewModel : ViewModel() {

    private val repository = SafeZoneRepository()
    private var zonesRegistration: ListenerRegistration? = null

    private val _zones = MutableLiveData<List<SafeZone>>(emptyList())
    val zones: LiveData<List<SafeZone>> = _zones

    private val _selectedZone = MutableLiveData<SafeZone?>()
    val selectedZone: LiveData<SafeZone?> = _selectedZone

    private val _saveResult = MutableLiveData<SafeZoneSaveResult>(SafeZoneSaveResult.Idle)
    val saveResult: LiveData<SafeZoneSaveResult> = _saveResult

    fun startListeningZones(childUid: String) {
        zonesRegistration?.remove()
        zonesRegistration = repository.listenZones(childUid) { list ->
            _zones.value = list
        }
    }

    fun loadZoneForEdit(childUid: String, zoneId: String) {
        repository.getZone(
            childUid = childUid,
            zoneId = zoneId,
            onSuccess = { _selectedZone.value = it },
            onFailure = { _selectedZone.value = null }
        )
    }

    fun clearSelectedZone() {
        _selectedZone.value = null
    }

    fun saveZone(
        childUid: String,
        existingId: String?,
        zoneName: String,
        latitude: Double?,
        longitude: Double?,
        radius: Float
    ) {
        if (zoneName.isBlank()) {
            _saveResult.value = SafeZoneSaveResult.Error("Zone name cannot be empty")
            return
        }
        if (latitude == null || longitude == null) {
            _saveResult.value = SafeZoneSaveResult.Error("Please select a location on the map")
            return
        }
        if (radius <= 0f) {
            _saveResult.value = SafeZoneSaveResult.Error("Please select a radius")
            return
        }

        val zone = SafeZone(
            id = existingId ?: "",
            zoneName = zoneName.trim(),
            latitude = latitude,
            longitude = longitude,
            radius = radius,
            isEnabled = true
        )

        repository.saveZone(
            childUid = childUid,
            zone = zone,
            onSuccess = { _saveResult.value = SafeZoneSaveResult.Success },
            onFailure = { _saveResult.value = SafeZoneSaveResult.Error(it.message ?: "Unknown error") }
        )
    }

    fun deleteZone(childUid: String, zoneId: String) {
        repository.deleteZone(childUid, zoneId, onSuccess = {}, onFailure = {})
    }

    fun toggleZoneEnabled(childUid: String, zoneId: String, isEnabled: Boolean) {
        repository.setZoneEnabled(childUid, zoneId, isEnabled)
    }

    fun resetSaveResult() {
        _saveResult.value = SafeZoneSaveResult.Idle
    }

    override fun onCleared() {
        super.onCleared()
        zonesRegistration?.remove()
    }
}