package com.example.studyassistant.ui.quiz

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.QuizApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.QuizGenerateRequest
import com.example.studyassistant.data.QuizGeneration
import kotlinx.coroutines.launch

data class CreatQuizUiState(
    val quizType: String = "multiple_choice",
    val difficulty: String = "medium",
    val questionCount: Int = 10,
    val isGenerating: Boolean = false,
    val quiz: QuizGeneration? = null,
    val error: String? = null,
    val handledQuizId: String? = null,
)

class CreatQuizViewModel : ViewModel() {
    private val _state = MutableLiveData(CreatQuizUiState())
    val state: LiveData<CreatQuizUiState> = _state

    fun setQuizType(value: String) {
        _state.value = (_state.value ?: CreatQuizUiState()).copy(quizType = value)
    }

    fun setDifficulty(value: String) {
        _state.value = (_state.value ?: CreatQuizUiState()).copy(difficulty = value)
    }

    fun setQuestionCount(value: Int) {
        _state.value = (_state.value ?: CreatQuizUiState()).copy(questionCount = value)
    }

    fun generateQuiz(userId: String, readId: String) {
        val current = _state.value ?: CreatQuizUiState()
        if (userId.isBlank() || readId.isBlank()) {
            _state.value = current.copy(error = "Thieu thong tin tai lieu.")
            return
        }

        viewModelScope.launch {
            _state.value = current.copy(isGenerating = true, error = null, quiz = null)
            val request = QuizGenerateRequest(
                userId = userId,
                readId = readId,
                quizType = current.quizType,
                difficulty = current.difficulty,
                questionCount = current.questionCount,
            )
            when (val result = QuizApiService.generateQuiz(request)) {
                is ApiResult.Success -> {
                    _state.value = (_state.value ?: current).copy(
                        isGenerating = false,
                        quiz = result.data.quiz,
                        error = null,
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

    fun markQuizHandled(quizId: String?) {
        _state.value = (_state.value ?: CreatQuizUiState()).copy(handledQuizId = quizId)
    }
}
