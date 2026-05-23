package com.example.studyassistant.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.AuthUser
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = false,
    val user: AuthUser? = null,
    val error: String? = null,
)

class HomeViewModel : ViewModel() {
    private val _state = MutableLiveData(HomeUiState())
    val state: LiveData<HomeUiState> = _state

    fun loadProfile(userId: String) {
        if (userId.isBlank()) {
            _state.value = HomeUiState(error = "Khong tim thay id_user")
            return
        }
        viewModelScope.launch {
            _state.value = (_state.value ?: HomeUiState()).copy(isLoading = true, error = null)
            when (val result = AuthApiService.getUserProfile(userId)) {
                is ApiResult.Success -> {
                    _state.value = HomeUiState(user = result.data)
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: HomeUiState()).copy(
                        isLoading = false,
                        error = result.message,
                    )
                }
            }
        }
    }
}
