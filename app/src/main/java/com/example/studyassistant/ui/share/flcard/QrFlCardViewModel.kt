package com.example.studyassistant.ui.share.flcard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.FlashCardApiService
import com.example.studyassistant.data.ApiResult
import kotlinx.coroutines.launch

data class QrFlCardUiState(
    val isLoading: Boolean = false,
    val shareCode: String = "",
    val shareUrl: String = "",
    val error: String? = null,
)

class QrFlCardViewModel : ViewModel() {
    private val _state = MutableLiveData(QrFlCardUiState())
    val state: LiveData<QrFlCardUiState> = _state

    fun createShare(flashcardId: String, userId: String) {
        if (flashcardId.isBlank() || userId.isBlank()) {
            _state.value = QrFlCardUiState(error = "Thieu thong tin chia se.")
            return
        }

        viewModelScope.launch {
            _state.value = QrFlCardUiState(isLoading = true)
            when (val result = FlashCardApiService.createFlashCardShare(flashcardId = flashcardId, userId = userId)) {
                is ApiResult.Success -> {
                    _state.value = QrFlCardUiState(
                        shareCode = result.data.shareCode.orEmpty(),
                        shareUrl = result.data.shareUrl.orEmpty(),
                    )
                }
                is ApiResult.Error -> {
                    _state.value = QrFlCardUiState(error = result.message)
                }
            }
        }
    }
}
