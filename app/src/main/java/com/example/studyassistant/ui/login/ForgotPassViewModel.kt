package com.example.studyassistant.ui.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.ForgotPasswordRequest
import kotlinx.coroutines.launch

data class ForgotPassUiState(
    val isLoading: Boolean = false,
    val successMessage: String? = null,
    val error: String? = null
)

class ForgotPassViewModel : ViewModel() {
    private val _state = MutableLiveData(ForgotPassUiState())
    val state: LiveData<ForgotPassUiState> = _state

    fun clearState() {
        _state.value = ForgotPassUiState()
    }

    fun sendResetLink(email: String) {
        val emailValue = email.trim()
        if (emailValue.isBlank()) {
            _state.value = ForgotPassUiState(error = "Vui long nhap email.")
            return
        }

        viewModelScope.launch {
            _state.value = ForgotPassUiState(isLoading = true)
            when (val result = AuthApiService.forgotPassword(ForgotPasswordRequest(emailValue))) {
                is ApiResult.Success -> _state.value = ForgotPassUiState(
                    successMessage = result.data.message
                        ?: "Neu email ton tai, lien ket dat lai mat khau da duoc gui."
                )
                is ApiResult.Error -> _state.value = ForgotPassUiState(error = result.message)
            }
        }
    }
}
