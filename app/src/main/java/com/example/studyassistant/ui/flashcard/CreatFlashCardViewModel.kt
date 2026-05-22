package com.example.studyassistant.ui.flashcard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.FlashCardApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.FlashCardGenerateRequest
import com.example.studyassistant.data.FlashCardGeneration
import kotlinx.coroutines.launch

data class CreatFlashCardUiState(
    val difficulty: String = "medium",
    val cardCount: Int = 10,
    val isGenerating: Boolean = false,
    val flashcard: FlashCardGeneration? = null,
    val error: String? = null,
)

class CreatFlashCardViewModel : ViewModel() {
    private val _state = MutableLiveData(CreatFlashCardUiState())
    val state: LiveData<CreatFlashCardUiState> = _state

    fun selectDifficulty(value: String) {
        _state.value = (_state.value ?: CreatFlashCardUiState()).copy(difficulty = value, error = null)
    }

    fun selectCardCount(value: Int) {
        _state.value = (_state.value ?: CreatFlashCardUiState()).copy(cardCount = value, error = null)
    }

    fun generate(userId: String, readId: String) {
        val current = _state.value ?: CreatFlashCardUiState()
        if (current.isGenerating) return
        if (userId.isBlank() || readId.isBlank()) {
            _state.value = current.copy(error = "Thieu thong tin tao flashcard.")
            return
        }

        viewModelScope.launch {
            _state.value = current.copy(isGenerating = true, error = null, flashcard = null)
            val request = FlashCardGenerateRequest(
                userId = userId,
                readId = readId,
                difficulty = current.difficulty,
                cardCount = current.cardCount,
            )
            when (val result = FlashCardApiService.generateFlashCards(request)) {
                is ApiResult.Success -> {
                    _state.value = (_state.value ?: current).copy(
                        isGenerating = false,
                        flashcard = result.data.flashcard,
                        error = result.data.flashcard?.error,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: current).copy(
                        isGenerating = false,
                        error = result.message,
                    )
                }
            }
        }
    }
}
