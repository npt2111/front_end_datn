package com.example.studyassistant.ui.profile.editprofile

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.AuthUser
import com.example.studyassistant.data.UpdateProfileRequest
import kotlinx.coroutines.launch

data class EditProfileUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isUploadingAvatar: Boolean = false,
    val user: AuthUser? = null,
    val error: String? = null,
    val saved: Boolean = false
)

class EditProfileViewModel : ViewModel() {
    private val _state = MutableLiveData(EditProfileUiState())
    val state: LiveData<EditProfileUiState> = _state

    fun clearState() {
        _state.value = EditProfileUiState()
    }

    fun loadProfile(userId: String) {
        if (userId.isBlank()) {
            _state.value = EditProfileUiState(error = "Khong tim thay id_user")
            return
        }

        viewModelScope.launch {
            _state.value = EditProfileUiState(isLoading = true)
            when (val result = AuthApiService.getUserProfile(userId)) {
                is ApiResult.Success -> _state.value = EditProfileUiState(user = result.data)
                is ApiResult.Error -> _state.value = EditProfileUiState(error = result.message)
            }
        }
    }

    fun saveProfile(
        userId: String,
        fullName: String,
        email: String,
        phone: String,
        address: String,
        birthday: String,
        avatarFileName: String? = null,
        avatarMimeType: String? = null,
        avatarBytes: ByteArray? = null
    ) {
        val fullNameValue = fullName.trim()
        val emailValue = email.trim()
        val phoneValue = phone.trim()
        val addressValue = address.trim()
        val birthdayValue = birthday.trim()

        if (userId.isBlank()) {
            _state.value = _state.value?.copy(error = "Khong tim thay id_user")
            return
        }
        if (fullNameValue.isBlank() || emailValue.isBlank()) {
            _state.value = _state.value?.copy(error = "Vui long nhap ho ten va email")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value?.copy(isSaving = true, error = null, saved = false)
                ?: EditProfileUiState(isSaving = true)

            var latestAvatarUrl = _state.value?.user?.userAvatarUrl
            if (
                avatarBytes != null &&
                avatarBytes.isNotEmpty() &&
                !avatarFileName.isNullOrBlank() &&
                !avatarMimeType.isNullOrBlank()
            ) {
                when (
                    val avatarResult = AuthApiService.uploadAvatar(
                        userId = userId,
                        fileName = avatarFileName,
                        mimeType = avatarMimeType,
                        fileBytes = avatarBytes
                    )
                ) {
                    is ApiResult.Success -> {
                        val updatedUser = avatarResult.data.user
                            ?: _state.value?.user?.copy(avatarUrl = avatarResult.data.resolvedAvatarUrl)
                        latestAvatarUrl = avatarResult.data.resolvedAvatarUrl
                            ?: updatedUser?.userAvatarUrl
                            ?: latestAvatarUrl
                        _state.value = _state.value?.copy(user = updatedUser)
                    }
                    is ApiResult.Error -> {
                        _state.value = _state.value?.copy(
                            isSaving = false,
                            error = avatarResult.message,
                            saved = false
                        )
                        return@launch
                    }
                }
            }

            val request = UpdateProfileRequest(
                fullName = fullNameValue,
                email = emailValue,
                phone = phoneValue,
                address = addressValue,
                birthday = birthdayValue
            )
            when (val result = AuthApiService.updateUserProfile(userId, request)) {
                is ApiResult.Success -> {
                    val finalUser = latestAvatarUrl
                        ?.takeIf { it.isNotBlank() }
                        ?.let { avatarUrl ->
                            if (result.data.userAvatarUrl == avatarUrl) {
                                result.data
                            } else {
                                result.data.copy(avatarUrl = avatarUrl)
                            }
                        }
                        ?: result.data
                    _state.value = EditProfileUiState(user = finalUser, saved = true)
                }
                is ApiResult.Error -> {
                    _state.value = _state.value?.copy(
                        isSaving = false,
                        error = result.message,
                        saved = false
                    )
                }
            }
        }
    }

    fun uploadAvatar(
        userId: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray
    ) {
        if (userId.isBlank()) {
            _state.value = _state.value?.copy(error = "Khong tim thay id_user")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value?.copy(isUploadingAvatar = true, error = null)
                ?: EditProfileUiState(isUploadingAvatar = true)
            when (
                val result = AuthApiService.uploadAvatar(
                    userId = userId,
                    fileName = fileName,
                    mimeType = mimeType,
                    fileBytes = fileBytes
                )
            ) {
                is ApiResult.Success -> {
                    val updatedUser = result.data.user
                        ?: _state.value?.user?.copy(avatarUrl = result.data.resolvedAvatarUrl)
                    _state.value = _state.value?.copy(
                        isUploadingAvatar = false,
                        user = updatedUser,
                        error = null
                    ) ?: EditProfileUiState(user = updatedUser)
                }
                is ApiResult.Error -> {
                    _state.value = _state.value?.copy(
                        isUploadingAvatar = false,
                        error = result.message
                    )
                }
            }
        }
    }

}
