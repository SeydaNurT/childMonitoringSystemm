package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.childmonitoring.data.entitity.ScreenTimeLimit
import com.example.childmonitoring.data.entitity.TimeRange
import com.example.childmonitoring.data.repository.ScreenTimeRepository
import kotlinx.coroutines.launch

sealed class SaveResult {
    object Idle : SaveResult()
    object Success : SaveResult()
    data class Error(val message: String) : SaveResult()
}

class SetLimitViewModel : ViewModel() {

    private val repository = ScreenTimeRepository()

    private val _limit = MutableLiveData<ScreenTimeLimit?>()
    val limit: LiveData<ScreenTimeLimit?> = _limit

    private val _timeRange = MutableLiveData<TimeRange?>()
    val timeRange: LiveData<TimeRange?> = _timeRange

    private val _saveResult = MutableLiveData<SaveResult>(SaveResult.Idle)
    val saveResult: LiveData<SaveResult> = _saveResult

    fun loadLimit(childUid: String, packageName: String) {
        viewModelScope.launch {
            _limit.value = repository.getDailyLimit(childUid, packageName)
            _timeRange.value = repository.getTimeRange(childUid, packageName)
        }
    }

    fun save(
        childUid: String,
        packageName: String,
        appName: String,
        dailyLimitMinutes: Long?,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int
    ) {
        if (dailyLimitMinutes == null || dailyLimitMinutes <= 0) {
            _saveResult.value = SaveResult.Error("Daily limit must be greater than 0")
            return
        }

        val startTotalMinutes = startHour * 60 + startMinute
        val endTotalMinutes = endHour * 60 + endMinute
        if (startTotalMinutes >= endTotalMinutes) {
            _saveResult.value = SaveResult.Error("Start time must be before end time")
            return
        }

        viewModelScope.launch {
            val limitOk = repository.saveDailyLimit(
                childUid,
                ScreenTimeLimit(
                    packageName = packageName,
                    appName = appName,
                    dailyLimitMinutes = dailyLimitMinutes,
                    isEnabled = true
                )
            )
            val rangeOk = repository.saveTimeRange(
                childUid,
                TimeRange(
                    packageName = packageName,
                    appName = appName,
                    startHour = startHour,
                    startMinute = startMinute,
                    endHour = endHour,
                    endMinute = endMinute,
                    enabled = true
                )
            )

            _saveResult.value = if (limitOk && rangeOk) {
                SaveResult.Success
            } else {
                SaveResult.Error("Failed to save")
            }
        }
    }

    fun resetSaveResult() {
        _saveResult.value = SaveResult.Idle
    }
}