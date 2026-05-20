package com.example.studyassistant.ui.profile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.AuthUser
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = false,
    val user: AuthUser? = null,
    val error: String? = null
)

class ProfileViewModel : ViewModel() {
    private val _state = MutableLiveData(ProfileUiState())
    val state: LiveData<ProfileUiState> = _state

    fun loadProfile(userId: String) {
        if (userId.isBlank()) {
            _state.value = ProfileUiState(error = "Khong tim thay id_user")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value?.copy(isLoading = true, error = null)
                ?: ProfileUiState(isLoading = true)
            when (val result = AuthApiService.getUserProfile(userId)) {
                is ApiResult.Success -> {
                    _state.value = ProfileUiState(user = result.data)
                }
                is ApiResult.Error -> {
                    _state.value = _state.value?.copy(isLoading = false, error = result.message)
                }
            }
        }
    }
}
