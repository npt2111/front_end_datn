package com.example.studyassistant.ui.quiz.resultquiz

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.QuizApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.LearningRecommendation
import com.example.studyassistant.data.WrongQuestionInsight
import kotlinx.coroutines.launch

class ResultQuizViewModel : ViewModel() {
    private val _retakeState = MutableLiveData<RetakeState>(RetakeState.Idle)
    val retakeState: LiveData<RetakeState> = _retakeState
    private val _insightState = MutableLiveData<ResultInsightState>(ResultInsightState.Idle)
    val insightState: LiveData<ResultInsightState> = _insightState

    private var loadedAttemptId: String? = null

    fun loadAttemptInsights(userId: String, attemptId: String) {
        if (userId.isBlank() || attemptId.isBlank()) return
        if (loadedAttemptId == attemptId && _insightState.value is ResultInsightState.Loaded) return

        viewModelScope.launch {
            loadedAttemptId = attemptId
            _insightState.value = ResultInsightState.Loading
            when (val result = QuizApiService.getAttempt(attemptId = attemptId, userId = userId)) {
                is ApiResult.Success -> {
                    _insightState.value = ResultInsightState.Loaded(
                        attemptId = attemptId,
                        recommendations = result.data.recommendations,
                        wrongQuestions = result.data.wrongQuestions,
                        aiGenerated = result.data.aiGenerated,
                    )
                }
                is ApiResult.Error -> {
                    _insightState.value = ResultInsightState.Error(result.message)
                }
            }
        }
    }

    fun deleteAttemptForRetake(userId: String, attemptId: String) {
        if (userId.isBlank() || attemptId.isBlank()) {
            _retakeState.value = RetakeState.Error("Thieu thong tin attempt.")
            return
        }
        viewModelScope.launch {
            _retakeState.value = RetakeState.Loading
            when (val result = QuizApiService.deleteAttempt(attemptId = attemptId, userId = userId)) {
                is ApiResult.Success -> _retakeState.value = RetakeState.Deleted
                is ApiResult.Error -> _retakeState.value = RetakeState.Error(result.message)
            }
        }
    }
}

sealed class ResultInsightState {
    object Idle : ResultInsightState()
    object Loading : ResultInsightState()
    data class Loaded(
        val attemptId: String,
        val recommendations: List<LearningRecommendation>,
        val wrongQuestions: List<WrongQuestionInsight>,
        val aiGenerated: Boolean,
    ) : ResultInsightState()
    data class Error(val message: String) : ResultInsightState()
}

sealed class RetakeState {
    object Idle : RetakeState()
    object Loading : RetakeState()
    object Deleted : RetakeState()
    data class Error(val message: String) : RetakeState()
}
