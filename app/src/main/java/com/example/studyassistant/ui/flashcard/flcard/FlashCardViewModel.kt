package com.example.studyassistant.ui.flashcard.flcard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.FlashCardApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.FinishFlashCardAttemptRequest
import com.example.studyassistant.data.FlashCardAttempt
import com.example.studyassistant.data.FlashCardGeneration
import com.example.studyassistant.data.FlashCardProgressRequest
import com.example.studyassistant.data.StartFlashCardAttemptRequest
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class FlashCardUiState(
    val isLoading: Boolean = false,
    val flashcard: FlashCardGeneration? = null,
    val attempt: FlashCardAttempt? = null,
    val currentIndex: Int = 0,
    val maxViewedIndex: Int = 0,
    val isBackSide: Boolean = false,
    val elapsedSeconds: Int = 0,
    val isSaving: Boolean = false,
    val isFinished: Boolean = false,
    val error: String? = null,
)

class FlashCardViewModel : ViewModel() {
    private val _state = MutableLiveData(FlashCardUiState())
    val state: LiveData<FlashCardUiState> = _state

    private var timerJob: Job? = null

    fun loadFlashcard(userId: String, flashcardId: String) {
        if (userId.isBlank() || flashcardId.isBlank()) {
            _state.value = FlashCardUiState(error = "Thieu thong tin flashcard.")
            return
        }
        viewModelScope.launch {
            _state.value = FlashCardUiState(isLoading = true)
            when (val result = FlashCardApiService.getFlashCard(flashcardId = flashcardId, userId = userId)) {
                is ApiResult.Success -> {
                    val flashcard = result.data.flashcard
                    when (
                        val attemptResult = FlashCardApiService.startAttempt(
                            StartFlashCardAttemptRequest(userId = userId, flashcardId = flashcardId),
                        )
                    ) {
                        is ApiResult.Success -> {
                            _state.value = FlashCardUiState(
                                flashcard = flashcard,
                                attempt = attemptResult.data.attempt,
                            )
                            startTimer()
                        }
                        is ApiResult.Error -> {
                            _state.value = FlashCardUiState(error = attemptResult.message)
                        }
                    }
                }
                is ApiResult.Error -> {
                    _state.value = FlashCardUiState(error = result.message)
                }
            }
        }
    }

    fun toggleSide() {
        val current = _state.value ?: return
        if (current.isFinished) return
        _state.value = current.copy(isBackSide = !current.isBackSide)
    }

    fun previousCard() {
        val current = _state.value ?: return
        if (current.currentIndex <= 0 || current.isFinished) return
        _state.value = current.copy(
            currentIndex = current.currentIndex - 1,
            isBackSide = false,
        )
    }

    fun nextCard(userId: String) {
        val current = _state.value ?: return
        val total = current.flashcard?.cards?.size ?: 0
        if (current.currentIndex < total - 1) {
            val nextIndex = current.currentIndex + 1
            val nextMaxViewed = maxOf(current.maxViewedIndex, nextIndex)
            _state.value = current.copy(
                currentIndex = nextIndex,
                maxViewedIndex = nextMaxViewed,
                isBackSide = false,
            )
            saveProgress(userId = userId, currentIndex = nextIndex, viewedCount = nextMaxViewed + 1)
        } else {
            finishAttempt(userId)
        }
    }

    private fun saveProgress(userId: String, currentIndex: Int, viewedCount: Int) {
        val current = _state.value ?: return
        val attemptId = current.attempt?.attemptId.orEmpty()
        if (attemptId.isBlank()) return
        viewModelScope.launch {
            val result = FlashCardApiService.updateAttempt(
                attemptId = attemptId,
                request = FlashCardProgressRequest(
                    userId = userId,
                    currentIndex = currentIndex,
                    viewedCount = viewedCount,
                    elapsedSeconds = _state.value?.elapsedSeconds ?: current.elapsedSeconds,
                ),
            )
            when (result) {
                is ApiResult.Success -> {
                    _state.value = (_state.value ?: current).copy(attempt = result.data.attempt ?: current.attempt)
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: current).copy(error = result.message)
                }
            }
        }
    }

    private fun finishAttempt(userId: String) {
        val current = _state.value ?: return
        val attemptId = current.attempt?.attemptId.orEmpty()
        if (attemptId.isBlank() || current.isSaving) return
        viewModelScope.launch {
            _state.value = current.copy(isSaving = true, error = null)
            val result = FlashCardApiService.finishAttempt(
                attemptId = attemptId,
                request = FinishFlashCardAttemptRequest(
                    userId = userId,
                    elapsedSeconds = current.elapsedSeconds,
                ),
            )
            timerJob?.cancel()
            when (result) {
                is ApiResult.Success -> {
                    _state.value = (_state.value ?: current).copy(
                        attempt = result.data.attempt ?: current.attempt,
                        isSaving = false,
                        isFinished = true,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: current).copy(
                        isSaving = false,
                        error = result.message,
                    )
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                val current = _state.value ?: continue
                if (current.isFinished) break
                _state.value = current.copy(elapsedSeconds = current.elapsedSeconds + 1)
            }
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
