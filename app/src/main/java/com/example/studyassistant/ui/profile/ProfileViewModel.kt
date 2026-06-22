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
    private var loadedUserId: String? = null
    private var hasLoadedData = false

    fun seedCachedUser(user: AuthUser?) {
        val cachedUserId = user?.userId
        if (user == null || cachedUserId.isNullOrBlank()) return
        loadedUserId = cachedUserId
        _state.value = (_state.value ?: ProfileUiState()).copy(
            user = user,
            error = null
        )
    }

    fun loadProfile(userId: String, forceRefresh: Boolean = false) {
        if (userId.isBlank()) {
            _state.value = (_state.value ?: ProfileUiState()).copy(
                isLoading = false,
                error = "Không tìm thấy id_user"
            )
            return
        }

        val current = _state.value ?: ProfileUiState()
        val alreadyLoaded = loadedUserId == userId && hasLoadedData
        if (!forceRefresh && (current.isLoading || alreadyLoaded)) return

        viewModelScope.launch {
            _state.value = current.copy(isLoading = true, error = null)
            when (val result = AuthApiService.getUserProfile(userId)) {
                is ApiResult.Success -> {
                    loadedUserId = userId
                    hasLoadedData = true
                    _state.value = (_state.value ?: ProfileUiState()).copy(
                        isLoading = false,
                        user = result.data,
                        error = null
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: ProfileUiState()).copy(
                        isLoading = false,
                        error = result.message
                    )
                }
            }
        }
    }

    fun clearState() {
        loadedUserId = null
        hasLoadedData = false
        _state.value = ProfileUiState()
    }
}
