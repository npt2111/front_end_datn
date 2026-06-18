package com.example.studyassistant.ui.home

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.AnalyticsApiService
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.api.DocumentApiService
import com.example.studyassistant.api.FlashCardApiService
import com.example.studyassistant.api.QuizApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.AuthUser
import com.example.studyassistant.data.DocumentReadResult
import com.example.studyassistant.data.FlashCardGeneration
import com.example.studyassistant.data.QuizGeneration
import com.example.studyassistant.data.StatsOverview
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

data class HomeUiState(
    val isLoading: Boolean = false,
    val user: AuthUser? = null,
    val recentDocuments: List<DocumentReadResult> = emptyList(),
    val recentQuizzes: List<QuizGeneration> = emptyList(),
    val recentFlashCards: List<FlashCardGeneration> = emptyList(),
    val stats: StatsOverview? = null,
    val error: String? = null,
)

class HomeViewModel : ViewModel() {
    private val _state = MutableLiveData(HomeUiState())
    val state: LiveData<HomeUiState> = _state

    fun loadHomeData(userId: String) {
        if (_state.value?.isLoading == true) return

        if (userId.isBlank()) {
            _state.value = HomeUiState(error = "Khong tim thay id_user")
            return
        }

        viewModelScope.launch {
            _state.value = (_state.value ?: HomeUiState()).copy(isLoading = true, error = null)

            supervisorScope {
                val profileDeferred = async { AuthApiService.getUserProfile(userId) }
                val documentsDeferred = async { DocumentApiService.listReadResults(userId = userId, limit = 3) }
                val quizzesDeferred = async { QuizApiService.listQuizzes(userId = userId, limit = 3) }
                val flashCardsDeferred = async { FlashCardApiService.listFlashCards(userId = userId, limit = 3) }
                val statsDeferred = async { AnalyticsApiService.getOverview(userId) }

                when (val result = profileDeferred.await()) {
                    is ApiResult.Success -> updateState { copy(user = result.data, error = null) }
                    is ApiResult.Error -> updateState { copy(error = result.message) }
                }

                val documentsResult = documentsDeferred.await()
                val quizzesResult = quizzesDeferred.await()
                val flashCardsResult = flashCardsDeferred.await()
                val statsResult = statsDeferred.await()

                updateState {
                    copy(
                        isLoading = false,
                        recentDocuments = documentsResult.successOrNull()?.readResults ?: recentDocuments,
                        recentQuizzes = quizzesResult.successOrNull()?.quizzes ?: recentQuizzes,
                        recentFlashCards = flashCardsResult.successOrNull()?.flashcards ?: recentFlashCards,
                        stats = statsResult.successOrNull()?.stats ?: stats,
                        error = listOfNotNull(
                            documentsResult.errorMessageOrNull(),
                            quizzesResult.errorMessageOrNull(),
                            flashCardsResult.errorMessageOrNull(),
                            statsResult.errorMessageOrNull(),
                            error,
                        ).firstOrNull(),
                    )
                }
            }
        }
    }

    fun loadProfile(userId: String) {
        if (userId.isBlank()) {
            _state.value = HomeUiState(error = "Khong tim thay id_user")
            return
        }
        viewModelScope.launch {
            _state.value = (_state.value ?: HomeUiState()).copy(isLoading = true, error = null)
            when (val result = AuthApiService.getUserProfile(userId)) {
                is ApiResult.Success -> {
                    _state.value = HomeUiState(user = result.data)
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: HomeUiState()).copy(
                        isLoading = false,
                        error = result.message,
                    )
                }
            }
        }
    }

    private fun updateState(transform: HomeUiState.() -> HomeUiState) {
        _state.value = (_state.value ?: HomeUiState()).transform()
    }

    private fun <T> ApiResult<T>.successOrNull(): T? {
        return (this as? ApiResult.Success<T>)?.data
    }

    private fun ApiResult<*>.errorMessageOrNull(): String? {
        return (this as? ApiResult.Error)?.message
    }
}
