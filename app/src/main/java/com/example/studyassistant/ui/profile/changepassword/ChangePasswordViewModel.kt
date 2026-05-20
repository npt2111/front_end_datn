package com.example.studyassistant.ui.profile.changepassword

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.ChangePasswordRequest
import kotlinx.coroutines.launch

data class ChangePasswordUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false
)

class ChangePasswordViewModel : ViewModel() {
    private val _state = MutableLiveData(ChangePasswordUiState())
    val state: LiveData<ChangePasswordUiState> = _state

    fun changePassword(
        userId: String,
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ) {
        if (userId.isBlank()) {
            _state.value = ChangePasswordUiState(error = "Khong tim thay id_user")
            return
        }

        viewModelScope.launch {
            _state.value = ChangePasswordUiState(isLoading = true)
            val request = ChangePasswordRequest(
                currentPassword = currentPassword,
                newPassword = newPassword,
                confirmPassword = confirmPassword
            )
            when (val result = AuthApiService.changePassword(userId, request)) {
                is ApiResult.Success -> _state.value = ChangePasswordUiState(success = true)
                is ApiResult.Error -> _state.value = ChangePasswordUiState(error = result.message)
            }
        }
    }
}
