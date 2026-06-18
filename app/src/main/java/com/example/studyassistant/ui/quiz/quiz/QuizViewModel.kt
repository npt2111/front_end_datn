package com.example.studyassistant.ui.quiz.quiz

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.QuizApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.FinishAttemptRequest
import com.example.studyassistant.data.LearningRecommendation
import com.example.studyassistant.data.QuizAttempt
import com.example.studyassistant.data.QuizAttemptAnswer
import com.example.studyassistant.data.QuizGeneration
import com.example.studyassistant.data.SubmitAnswerRequest
import com.example.studyassistant.data.StartAttemptRequest
import com.example.studyassistant.data.WrongQuestionInsight
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class QuizUiState(
    val isLoading: Boolean = false,
    val quiz: QuizGeneration? = null,
    val attempt: QuizAttempt? = null,
    val currentIndex: Int = 0,
    val elapsedSeconds: Int = 0,
    val selectedAnswer: QuizAttemptAnswer? = null,
    val recommendations: List<LearningRecommendation> = emptyList(),
    val wrongQuestions: List<WrongQuestionInsight> = emptyList(),
    val accuracyPercent: Double = 0.0,
    val isSubmitting: Boolean = false,
    val isFinished: Boolean = false,
    val error: String? = null,
)

class QuizViewModel : ViewModel() {
    private val _state = MutableLiveData(QuizUiState())
    val state: LiveData<QuizUiState> = _state

    private var timerJob: Job? = null

    fun loadQuiz(userId: String, quizId: String) {
        if (userId.isBlank() || quizId.isBlank()) {
            _state.value = QuizUiState(error = "Thieu thong tin quiz.")
            return
        }
        viewModelScope.launch {
            _state.value = QuizUiState(isLoading = true)
            when (val quizResult = QuizApiService.getQuiz(quizId = quizId, userId = userId)) {
                is ApiResult.Success -> {
                    val quiz = quizResult.data.quiz
                    if (quiz == null) {
                        _state.value = QuizUiState(error = "API thieu quiz.")
                        return@launch
                    }
                    when (
                        val attemptResult = QuizApiService.startAttempt(
                            StartAttemptRequest(userId = userId, quizId = quizId),
                        )
                    ) {
                        is ApiResult.Success -> {
                            _state.value = QuizUiState(
                                quiz = quiz,
                                attempt = attemptResult.data.attempt,
                            )
                            startTimer()
                        }
                        is ApiResult.Error -> {
                            _state.value = QuizUiState(error = attemptResult.message)
                        }
                    }
                }
                is ApiResult.Error -> {
                    _state.value = QuizUiState(error = quizResult.message)
                }
            }
        }
    }

    fun submitAnswer(userId: String, selectedKey: String) {
        val current = _state.value ?: return
        val attemptId = current.attempt?.attemptId.orEmpty()
        if (attemptId.isBlank() || current.selectedAnswer != null || current.isSubmitting) return

        viewModelScope.launch {
            _state.value = current.copy(isSubmitting = true, error = null)
            val result = QuizApiService.submitAnswer(
                attemptId = attemptId,
                request = SubmitAnswerRequest(
                    userId = userId,
                    questionIndex = current.currentIndex,
                    selectedAnswer = selectedKey,
                    elapsedSeconds = current.elapsedSeconds,
                ),
            )
            when (result) {
                is ApiResult.Success -> {
                    _state.value = (_state.value ?: current).copy(
                        attempt = result.data.attempt ?: current.attempt,
                        selectedAnswer = result.data.answer,
                        isSubmitting = false,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: current).copy(
                        isSubmitting = false,
                        error = result.message,
                    )
                }
            }
        }
    }

    fun nextQuestion(userId: String) {
        val current = _state.value ?: return
        if (current.selectedAnswer == null || current.isSubmitting || current.isFinished) return
        val total = current.quiz?.questions?.size ?: 0
        if (current.currentIndex < total - 1) {
            _state.value = current.copy(
                currentIndex = current.currentIndex + 1,
                selectedAnswer = null,
            )
        } else {
            finishAttempt(userId)
        }
    }

    private fun finishAttempt(userId: String) {
        val current = _state.value ?: return
        val attemptId = current.attempt?.attemptId.orEmpty()
        if (attemptId.isBlank()) return
        viewModelScope.launch {
            _state.value = current.copy(isSubmitting = true, error = null)
            val result = QuizApiService.finishAttempt(
                attemptId = attemptId,
                request = FinishAttemptRequest(
                    userId = userId,
                    elapsedSeconds = current.elapsedSeconds,
                ),
            )
            timerJob?.cancel()
            when (result) {
                is ApiResult.Success -> {
                    _state.value = (_state.value ?: current).copy(
                        attempt = result.data.attempt ?: current.attempt,
                        recommendations = result.data.recommendations,
                        wrongQuestions = result.data.wrongQuestions,
                        accuracyPercent = result.data.accuracyPercent,
                        isSubmitting = false,
                        isFinished = true,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: current).copy(
                        isSubmitting = false,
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
