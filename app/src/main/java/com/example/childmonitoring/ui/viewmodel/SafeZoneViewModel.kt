package com.example.childmonitoring.ui.viewmodel

import android.location.Address
import android.location.Geocoder
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.childmonitoring.data.entitity.SafeZone
import com.example.childmonitoring.data.repository.ChildLocation
import com.example.childmonitoring.data.repository.SafeZoneRepository
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class MapCenter(val latitude: Double, val longitude: Double)

data class SafeZoneUiState(
    val isLoadingLocation: Boolean = true,
    val childLocation: MapCenter? = null,
    val selectedCenter: MapCenter? = null,
    val zoneName: String = "",
    val radius: Float = 500f,
    val isSaveEnabled: Boolean = false,
    val errorMessage: String? = null,
    val noLocationAvailable: Boolean = false,
    val saveSuccess: Boolean = false,
    val moveCameraTo: MapCenter? = null
)

sealed class SearchResultState {
    object Idle : SearchResultState()
    object Loading : SearchResultState()
    data class Found(val center: MapCenter, val displayName: String) : SearchResultState()
    data class NotFound(val query: String) : SearchResultState()
    data class Error(val message: String) : SearchResultState()
}

class SafeZoneViewModel : ViewModel() {

    private val repository = SafeZoneRepository()
    private var zonesRegistration: ListenerRegistration? = null

    private val _uiState = MutableStateFlow(SafeZoneUiState())
    val uiState: StateFlow<SafeZoneUiState> = _uiState.asStateFlow()

    private val _searchResult = MutableStateFlow<SearchResultState>(SearchResultState.Idle)
    val searchResult: StateFlow<SearchResultState> = _searchResult.asStateFlow()

    private val _zones = MutableLiveData<List<SafeZone>>(emptyList())
    val zones: LiveData<List<SafeZone>> = _zones

    private var existingZoneId: String? = null


    fun startListeningZones(childUid: String) {
        zonesRegistration?.remove()
        zonesRegistration = repository.listenZones(childUid) { list ->
            _zones.value = list
        }
    }

    fun deleteZone(childUid: String, zoneId: String) {
        repository.deleteZone(
            childUid = childUid,
            zoneId = zoneId,
            onSuccess = {},
            onFailure = {}
        )
    }

    fun toggleZoneEnabled(childUid: String, zoneId: String, isEnabled: Boolean) {
        repository.setZoneEnabled(childUid, zoneId, isEnabled)
    }


    fun loadInitialLocation(childUid: String) {
        _uiState.value = _uiState.value.copy(isLoadingLocation = true, noLocationAvailable = false)

        viewModelScope.launch {
            val location = repository.getChildLastLocation(childUid)

            if (location != null) {
                val center = MapCenter(location.latitude, location.longitude)
                _uiState.value = _uiState.value.copy(
                    isLoadingLocation = false,
                    childLocation = center,
                    selectedCenter = center,
                    isSaveEnabled = true
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoadingLocation = false,
                    childLocation = null,
                    selectedCenter = null,
                    isSaveEnabled = false,
                    noLocationAvailable = true
                )
            }
        }
    }

    fun loadZoneForEdit(childUid: String, zoneId: String) {
        existingZoneId = zoneId

        viewModelScope.launch {
            try {
                val zone = repository.getZone(childUid, zoneId)

                if (zone != null) {
                    val center = MapCenter(zone.latitude, zone.longitude)

                    _uiState.value = _uiState.value.copy(
                        isLoadingLocation = false,
                        selectedCenter = center,
                        zoneName = zone.zoneName,
                        radius = zone.radius,
                        isSaveEnabled = true
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoadingLocation = false,
                        errorMessage = "Safe zone not found."
                    )
                }

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingLocation = false,
                    errorMessage = e.message ?: "Unknown error"
                )
            }
        }
    }

    fun updateSelectedCenter(center: MapCenter) {
        _uiState.value = _uiState.value.copy(
            selectedCenter = center,
            isSaveEnabled = true,
            noLocationAvailable = false
        )
    }

    fun useChildCurrentLocation() {
        val childLoc = _uiState.value.childLocation
        if (childLoc != null) {
            _uiState.value = _uiState.value.copy(
                selectedCenter = childLoc,
                moveCameraTo = childLoc,
                isSaveEnabled = true,
                noLocationAvailable = false
            )
        } else {
            _uiState.value = _uiState.value.copy(noLocationAvailable = true)
        }
    }

    fun updateRadius(radius: Float) {
        _uiState.value = _uiState.value.copy(radius = radius)
    }

    fun updateZoneName(name: String) {
        _uiState.value = _uiState.value.copy(zoneName = name)
    }

    fun search(context: android.content.Context, query: String) {
        if (query.isBlank()) return

        if (!Geocoder.isPresent()) {
            _searchResult.value = SearchResultState.Error("Search service not available on this device")
            return
        }

        _searchResult.value = SearchResultState.Loading

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    val geocoder = Geocoder(context, Locale.getDefault())
                    val addresses: List<Address>? = geocoder.getFromLocationName(query, 1)
                    addresses?.firstOrNull()
                } catch (e: Exception) {
                    null
                }
            }

            if (result != null) {
                val center = MapCenter(result.latitude, result.longitude)
                val displayName = result.getAddressLine(0) ?: query
                _searchResult.value = SearchResultState.Found(center, displayName)
            } else {
                _searchResult.value = SearchResultState.NotFound(query)
            }
        }
    }

    fun resetSearchResult() {
        _searchResult.value = SearchResultState.Idle
    }

    fun saveZone(childUid: String) {
        val state = _uiState.value
        val center = state.selectedCenter

        if (state.zoneName.isBlank()) {
            _uiState.value = state.copy(errorMessage = "Zone name cannot be empty")
            return
        }
        if (center == null) {
            _uiState.value = state.copy(errorMessage = "Please select a location")
            return
        }
        if (state.radius <= 0f) {
            _uiState.value = state.copy(errorMessage = "Please select a radius")
            return
        }

        val zone = SafeZone(
            id = existingZoneId ?: "",
            zoneName = state.zoneName.trim(),
            latitude = center.latitude,
            longitude = center.longitude,
            radius = state.radius,
            childUid = childUid,
            enabled = true
        )

        repository.saveZone(
            childUid = childUid,
            zone = zone,
            onSuccess = {
                _uiState.value = _uiState.value.copy(saveSuccess = true, errorMessage = null)
            },
            onFailure = {
                _uiState.value = _uiState.value.copy(errorMessage = it.message ?: "Unknown error")
            }
        )
    }

    fun consumeError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun consumeSaveSuccess() {
        _uiState.value = _uiState.value.copy(saveSuccess = false)
    }

    fun consumeNoLocationFlag() {
        _uiState.value = _uiState.value.copy(noLocationAvailable = false)
    }

    fun consumeCameraMove() {
        _uiState.value = _uiState.value.copy(
            moveCameraTo = null
        )
    }

    


    override fun onCleared() {
        super.onCleared()
        zonesRegistration?.remove()
    }
}