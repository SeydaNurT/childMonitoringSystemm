package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.childmonitoring.data.entitity.WeeklyStats
import com.example.childmonitoring.data.repository.ScreenTimeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class WeeklyScreenTimeUiState(
    val isLoading: Boolean = true,
    val stats: WeeklyStats = WeeklyStats()
)

class WeeklyScreenTimeViewModel : ViewModel() {

    private val repository = ScreenTimeRepository()

    private val _uiState = MutableStateFlow(WeeklyScreenTimeUiState())
    val uiState: StateFlow<WeeklyScreenTimeUiState> = _uiState.asStateFlow()

    fun loadWeeklyStats(childUid: String) {
        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            val stats = repository.getWeeklyUsage(childUid)
            _uiState.value = WeeklyScreenTimeUiState(isLoading = false, stats = stats)
        }
    }
}