package com.example.studyassistant.ui.share.quiz

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.QuizApiService
import com.example.studyassistant.data.ApiResult
import kotlinx.coroutines.launch

data class QrShareUiState(
    val isLoading: Boolean = false,
    val shareCode: String = "",
    val shareUrl: String = "",
    val error: String? = null,
)

class QrShareViewModel : ViewModel() {
    private val _state = MutableLiveData(QrShareUiState())
    val state: LiveData<QrShareUiState> = _state

    fun createShare(quizId: String, userId: String) {
        if (quizId.isBlank() || userId.isBlank()) {
            _state.value = QrShareUiState(error = "Thieu thong tin chia se.")
            return
        }

        viewModelScope.launch {
            _state.value = QrShareUiState(isLoading = true)
            when (val result = QuizApiService.createQuizShare(quizId = quizId, userId = userId)) {
                is ApiResult.Success -> {
                    _state.value = QrShareUiState(
                        shareCode = result.data.shareCode.orEmpty(),
                        shareUrl = result.data.shareUrl.orEmpty(),
                    )
                }
                is ApiResult.Error -> {
                    _state.value = QrShareUiState(error = result.message)
                }
            }
        }
    }
}
