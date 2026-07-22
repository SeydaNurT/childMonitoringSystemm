package com.example.childmonitoring.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.childmonitoring.data.repository.ProfileRepository
import com.example.childmonitoring.data.repository.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AvatarUpdateResult {
    object Idle : AvatarUpdateResult()
    object Success : AvatarUpdateResult()
    data class Error(val message: String) : AvatarUpdateResult()
}

class ProfileViewModel : ViewModel() {

    private val repository = ProfileRepository()

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _avatarUpdateResult = MutableStateFlow<AvatarUpdateResult>(AvatarUpdateResult.Idle)
    val avatarUpdateResult: StateFlow<AvatarUpdateResult> = _avatarUpdateResult.asStateFlow()

    fun loadProfile(uid: String) {
        _isLoading.value = true
        viewModelScope.launch {
            _profile.value = repository.getProfile(uid)
            _isLoading.value = false
        }
    }

    fun selectPresetAvatar(uid: String, avatarId: String) {
        viewModelScope.launch {
            val ok = repository.setAvatarId(uid, avatarId)
            if (ok) {
                _profile.value = _profile.value?.copy(avatarId = avatarId, photoUrl = null)
                _avatarUpdateResult.value = AvatarUpdateResult.Success
            } else {
                _avatarUpdateResult.value = AvatarUpdateResult.Error("Failed to update avatar")
            }
        }
    }

    fun uploadPhoto(uid: String, uri: Uri) {
        viewModelScope.launch {
            val url = repository.uploadProfilePhoto(uid, uri)
            if (url != null) {
                _profile.value = _profile.value?.copy(photoUrl = url, avatarId = null)
                _avatarUpdateResult.value = AvatarUpdateResult.Success
            } else {
                _avatarUpdateResult.value = AvatarUpdateResult.Error("Failed to upload photo")
            }
        }
    }

    fun resetAvatarUpdateResult() {
        _avatarUpdateResult.value = AvatarUpdateResult.Idle
    }
}