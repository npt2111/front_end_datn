package com.example.studyassistant.ui.quiz.resultquiz

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.QuizApiService
import com.example.studyassistant.data.ApiResult
import kotlinx.coroutines.launch

class ResultQuizViewModel : ViewModel() {
    private val _retakeState = MutableLiveData<RetakeState>(RetakeState.Idle)
    val retakeState: LiveData<RetakeState> = _retakeState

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

sealed class RetakeState {
    object Idle : RetakeState()
    object Loading : RetakeState()
    object Deleted : RetakeState()
    data class Error(val message: String) : RetakeState()
}
