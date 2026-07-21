package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.childmonitoring.data.entity.DailyAppUsage
import com.example.childmonitoring.data.repository.ScreenTimeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DayDetailUiState(
    val isLoading: Boolean = true,
    val apps: List<DailyAppUsage> = emptyList(),
    val totalMinutes: Long = 0,
    val appCount: Int = 0
)

class DayDetailViewModel : ViewModel() {

    private val repository = ScreenTimeRepository()

    private val _uiState = MutableStateFlow(DayDetailUiState())
    val uiState: StateFlow<DayDetailUiState> = _uiState.asStateFlow()

    fun loadDay(childUid: String, date: String) {
        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            val apps = repository.getUsageForDate(childUid, date)
            _uiState.value = DayDetailUiState(
                isLoading = false,
                apps = apps,
                totalMinutes = apps.sumOf { it.usageMinutes },
                appCount = apps.size
            )
        }
    }
}