package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.childmonitoring.data.entitity.DailyAppUsage
import com.example.childmonitoring.data.repository.ScreenTimeRepository
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DailyScreenTimeUiState(
    val isLoading: Boolean = true,
    val apps: List<DailyAppUsage> = emptyList(),
    val totalMinutes: Long = 0
)

class DailyScreenTimeViewModel : ViewModel() {

    private val repository = ScreenTimeRepository()
    private var registration: ListenerRegistration? = null

    private val _uiState = MutableStateFlow(DailyScreenTimeUiState())
    val uiState: StateFlow<DailyScreenTimeUiState> = _uiState.asStateFlow()

    fun startListening(childUid: String) {
        registration?.remove()
        registration = repository.listenTodayUsage(childUid) { apps, total ->
            _uiState.value = DailyScreenTimeUiState(
                isLoading = false,
                apps = apps,
                totalMinutes = total
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        registration?.remove()
    }
}