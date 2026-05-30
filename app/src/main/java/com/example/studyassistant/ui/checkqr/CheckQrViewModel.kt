package com.example.studyassistant.ui.checkqr

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.FlashCardApiService
import com.example.studyassistant.api.QuizApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.FlashCardGeneration
import com.example.studyassistant.data.QuizGeneration
import kotlinx.coroutines.launch

data class CheckQrUiState(
    val isLoading: Boolean = false,
    val quiz: QuizGeneration? = null,
    val flashcard: FlashCardGeneration? = null,
    val saved: Boolean = false,
    val owner: Boolean = false,
    val error: String? = null,
)

class CheckQrViewModel : ViewModel() {
    private val _state = MutableLiveData(CheckQrUiState())
    val state: LiveData<CheckQrUiState> = _state

    fun saveSharedQuiz(shareCode: String, userId: String) {
        if (shareCode.isBlank() || userId.isBlank()) {
            _state.value = CheckQrUiState(error = "Thieu thong tin QR.")
            return
        }

        viewModelScope.launch {
            _state.value = CheckQrUiState(isLoading = true)
            when (val result = QuizApiService.saveSharedQuiz(shareCode = shareCode, userId = userId)) {
                is ApiResult.Success -> {
                    val quiz = result.data.quiz
                    _state.value = CheckQrUiState(
                        quiz = quiz,
                        saved = result.data.saved,
                        owner = result.data.owner,
                        error = if (quiz == null) "QR khong co quiz." else null,
                    )
                }
                is ApiResult.Error -> {
                    if (result.code == 404) {
                        saveSharedFlashCard(shareCode = shareCode, userId = userId)
                    } else {
                        _state.value = CheckQrUiState(error = result.message)
                    }
                }
            }
        }
    }

    private suspend fun saveSharedFlashCard(shareCode: String, userId: String) {
        when (val result = FlashCardApiService.saveSharedFlashCard(shareCode = shareCode, userId = userId)) {
            is ApiResult.Success -> {
                val flashcard = result.data.flashcard
                _state.value = CheckQrUiState(
                    flashcard = flashcard,
                    saved = result.data.saved,
                    owner = result.data.owner,
                    error = if (flashcard == null) "QR khong co flashcard." else null,
                )
            }
            is ApiResult.Error -> {
                _state.value = CheckQrUiState(error = result.message)
            }
        }
    }

    fun clearScannedContent() {
        _state.value = (_state.value ?: CheckQrUiState()).copy(quiz = null, flashcard = null)
    }
}
