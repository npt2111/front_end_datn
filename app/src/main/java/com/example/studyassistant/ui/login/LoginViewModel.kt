package com.example.studyassistant.ui.login

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.AuthResponse
import com.example.studyassistant.data.AuthUser
import com.example.studyassistant.data.GoogleLoginRequest
import com.example.studyassistant.data.LoginRequest
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class LoginUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val user: AuthUser? = null,
    val isNewUser: Boolean = false
)

class LoginViewModel : ViewModel() {
    private val _state = MutableLiveData(LoginUiState())
    val state: LiveData<LoginUiState> = _state
    private val json = Json { ignoreUnknownKeys = true }

    fun clearState() {
        _state.value = LoginUiState()
    }

    fun login(email: String, password: String) {
        val emailValue = email.trim()
        val passwordValue = password.trim()

        if (emailValue.isBlank() || passwordValue.isBlank()) {
            _state.value = LoginUiState(error = "Vui long nhap email va mat khau")
            return
        }

        viewModelScope.launch {
            _state.value = LoginUiState(isLoading = true)
            when (val result = AuthApiService.login(LoginRequest(emailValue, passwordValue))) {
                is ApiResult.Success -> {
                    val user = resolveUserFromLogin(result)
                    if (user == null || user.userId.isNullOrBlank()) {
                        val apiMessage = result.data.message?.trim().orEmpty()
                        val message = if (
                            apiMessage.contains("khong dung", ignoreCase = true) ||
                            apiMessage.contains("that bai", ignoreCase = true)
                        ) {
                            apiMessage
                        } else if (apiMessage.isNotBlank()) {
                            "$apiMessage (API thieu id_user)"
                        } else {
                            "API tra ve thieu user/id_user"
                        }
                        _state.value = LoginUiState(error = message)
                    } else {
                        _state.value = LoginUiState(user = user)
                    }
                }
                is ApiResult.Error -> {
                    _state.value = LoginUiState(error = result.message)
                }
            }
        }
    }

    fun loginWithGoogle(idToken: String) {
        if (idToken.isBlank()) {
            _state.value = LoginUiState(error = "Khong lay duoc Google ID token")
            return
        }

        viewModelScope.launch {
            _state.value = LoginUiState(isLoading = true)
            when (val result = AuthApiService.googleLogin(GoogleLoginRequest(idToken))) {
                is ApiResult.Success -> {
                    val user = resolveUserFromLogin(result)
                    if (user == null || user.userId.isNullOrBlank()) {
                        _state.value = LoginUiState(error = "Dang nhap Google thanh cong nhung API thieu id_user")
                    } else {
                        _state.value = LoginUiState(user = user, isNewUser = result.data.isNewUser)
                    }
                }
                is ApiResult.Error -> {
                    _state.value = LoginUiState(error = result.message)
                }
            }
        }
    }

    private suspend fun resolveUserFromLogin(result: ApiResult.Success<AuthResponse>): AuthUser? {
        val directUser = result.data.resolvedUser
        if (directUser != null && !directUser.userId.isNullOrBlank()) {
            return loadFullProfile(directUser) ?: directUser
        }

        val accessToken = result.data.tokens?.access
        if (!accessToken.isNullOrBlank()) {
            when (val meResult = AuthApiService.me(accessToken)) {
                is ApiResult.Success -> {
                    if (!meResult.data.userId.isNullOrBlank()) {
                        return loadFullProfile(meResult.data) ?: meResult.data
                    }
                }
                is ApiResult.Error -> {
                    // Khong chan luong login; fallback tiep bang cach tach sub tu JWT.
                }
            }
        }

        return buildUserFromAccessToken(accessToken)
    }

    private suspend fun loadFullProfile(user: AuthUser): AuthUser? {
        val userId = user.userId ?: return null
        return when (val profileResult = AuthApiService.getUserProfile(userId)) {
            is ApiResult.Success -> profileResult.data
            is ApiResult.Error -> null
        }
    }

    private fun buildUserFromAccessToken(accessToken: String?): AuthUser? {
        val userId = extractUserIdFromJwt(accessToken) ?: return null
        return AuthUser(id = userId)
    }

    private fun extractUserIdFromJwt(token: String?): String? {
        if (token.isNullOrBlank()) return null
        val parts = token.split(".")
        if (parts.size < 2) return null

        return try {
            val payloadBytes = android.util.Base64.decode(
                parts[1],
                android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
            )
            val payload = payloadBytes.toString(Charsets.UTF_8)
            json.parseToJsonElement(payload)
                .jsonObject["sub"]
                ?.jsonPrimitive
                ?.contentOrNull
        } catch (_: Exception) {
            null
        }
    }
}
