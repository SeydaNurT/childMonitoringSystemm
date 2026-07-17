package com.example.childmonitoring.ui.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.childmonitoring.data.entitity.ScreenTimeLimit
import com.example.childmonitoring.data.repository.ScreenTimeRepository

sealed class SaveResult {
    object Idle : SaveResult()
    object Success : SaveResult()
    data class Error(val message: String) : SaveResult()
}

class SetTimeLimitViewModel : ViewModel() {

    private val repository = ScreenTimeRepository()

    private val _existingLimit = MutableLiveData<ScreenTimeLimit?>()
    val existingLimit: LiveData<ScreenTimeLimit?> = _existingLimit

    private val _saveResult = MutableLiveData<SaveResult>(SaveResult.Idle)
    val saveResult: LiveData<SaveResult> = _saveResult

    fun loadExistingLimit(childUid: String, packageName: String) {
        repository.getLimit(
            childUid = childUid,
            packageName = packageName,
            onSuccess = { limit -> _existingLimit.value = limit },
            onFailure = { _existingLimit.value = null }
        )
    }

    fun saveLimit(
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

        val limit = ScreenTimeLimit(
            packageName = packageName,
            appName = appName,
            dailyLimitMinutes = dailyLimitMinutes,
            allowedStartHour = startHour,
            allowedStartMinute = startMinute,
            allowedEndHour = endHour,
            allowedEndMinute = endMinute,
            isEnabled = true
        )

        repository.saveLimit(
            childUid = childUid,
            limit = limit,
            onSuccess = { _saveResult.value = SaveResult.Success },
            onFailure = { _saveResult.value = SaveResult.Error(it.message ?: "Unknown error") }
        )
    }

    fun resetSaveResult() {
        _saveResult.value = SaveResult.Idle
    }
}