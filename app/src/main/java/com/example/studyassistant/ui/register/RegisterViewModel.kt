package com.example.studyassistant.ui.register

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.AuthUser
import com.example.studyassistant.data.GoogleLoginRequest
import com.example.studyassistant.data.RegisterRequest
import kotlinx.coroutines.launch


data class RegisterUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val user: AuthUser? = null,
    val isNewUser: Boolean = false
)

class RegisterViewModel : ViewModel() {
    private val _state = MutableLiveData(RegisterUiState())
    val state: LiveData<RegisterUiState> = _state

    fun clearState() {
        _state.value = RegisterUiState()
    }

    fun register(fullName: String, email: String, password: String) {
        val fullNameValue = fullName.trim()
        val emailValue = email.trim()
        val passwordValue = password.trim()

        if (fullNameValue.isBlank() || emailValue.isBlank() || passwordValue.isBlank()) {
            _state.value = RegisterUiState(error = "Vui long nhap day du thong tin")
            return
        }

        viewModelScope.launch {
            _state.value = RegisterUiState(isLoading = true)
            when (
                val result = AuthApiService.register(
                    RegisterRequest(
                        email = emailValue,
                        password = passwordValue,
                        fullName = fullNameValue
                    )
                )
            ) {
                is ApiResult.Success -> {
                    val user = result.data.resolvedUser
                    if (user == null || user.userId.isNullOrBlank()) {
                        _state.value = RegisterUiState(error = "Dang ky thanh cong nhung thieu user")
                    } else {
                        _state.value = RegisterUiState(
                            user = user,
                            isNewUser = true
                        )
                    }
                }
                is ApiResult.Error -> {
                    _state.value = RegisterUiState(error = result.message)
                }
            }
        }
    }

    fun registerWithGoogle(idToken: String) {
        if (idToken.isBlank()) {
            _state.value = RegisterUiState(error = "Khong lay duoc Google ID token")
            return
        }

        viewModelScope.launch {
            _state.value = RegisterUiState(isLoading = true)
            when (val result = AuthApiService.googleLogin(GoogleLoginRequest(idToken))) {
                is ApiResult.Success -> {
                    val user = result.data.resolvedUser
                    if (user == null || user.userId.isNullOrBlank()) {
                        _state.value = RegisterUiState(error = "Dang ky Google thanh cong nhung API thieu id_user")
                    } else {
                        _state.value = RegisterUiState(
                            user = user,
                            isNewUser = result.data.isNewUser
                        )
                    }
                }
                is ApiResult.Error -> {
                    _state.value = RegisterUiState(error = result.message)
                }
            }
        }
    }
}
