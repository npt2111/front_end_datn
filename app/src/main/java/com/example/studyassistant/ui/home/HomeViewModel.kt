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
import java.time.LocalDate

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
    private var loadedUserId: String? = null
    private var hasLoadedData = false
    private var checkedInUserId: String? = null
    private var checkedInDate: String? = null

    fun clearState() {
        loadedUserId = null
        hasLoadedData = false
        checkedInUserId = null
        checkedInDate = null
        _state.value = HomeUiState()
    }

    fun loadHomeData(userId: String, forceRefresh: Boolean = false) {
        if (_state.value?.isLoading == true) return

        if (userId.isBlank()) {
            _state.value = HomeUiState(error = "Khong tim thay id_user")
            return
        }

        val current = _state.value ?: HomeUiState()
        val alreadyLoaded = loadedUserId == userId && hasLoadedData
        if (!forceRefresh && alreadyLoaded) return

        viewModelScope.launch {
            _state.value = current.copy(isLoading = true, error = null)

            supervisorScope {
                val profileDeferred = async { AuthApiService.getUserProfile(userId) }
                val documentsDeferred = async { DocumentApiService.listReadResults(userId = userId, limit = 3) }
                val quizzesDeferred = async { QuizApiService.listQuizzes(userId = userId, limit = 3) }
                val flashCardsDeferred = async { FlashCardApiService.listFlashCards(userId = userId, limit = 3) }
                val statsDeferred = async { AnalyticsApiService.getOverview(userId) }

                val profileResult = profileDeferred.await()
                val documentsResult = documentsDeferred.await()
                val quizzesResult = quizzesDeferred.await()
                val flashCardsResult = flashCardsDeferred.await()
                val statsResult = statsDeferred.await()

                loadedUserId = userId
                hasLoadedData = listOf(
                    profileResult.successOrNull(),
                    documentsResult.successOrNull(),
                    quizzesResult.successOrNull(),
                    flashCardsResult.successOrNull(),
                    statsResult.successOrNull(),
                ).any { it != null }
                _state.value = (_state.value ?: HomeUiState()).copy(
                    isLoading = false,
                    user = profileResult.successOrNull() ?: _state.value?.user,
                    recentDocuments = documentsResult.successOrNull()?.readResults ?: _state.value?.recentDocuments ?: emptyList(),
                    recentQuizzes = quizzesResult.successOrNull()?.quizzes ?: _state.value?.recentQuizzes ?: emptyList(),
                    recentFlashCards = flashCardsResult.successOrNull()?.flashcards ?: _state.value?.recentFlashCards ?: emptyList(),
                    stats = statsResult.successOrNull()?.stats ?: _state.value?.stats,
                    error = listOfNotNull(
                        profileResult.errorMessageOrNull(),
                        documentsResult.errorMessageOrNull(),
                        quizzesResult.errorMessageOrNull(),
                        flashCardsResult.errorMessageOrNull(),
                        statsResult.errorMessageOrNull(),
                    ).firstOrNull(),
                )
            }
        }
    }

    fun checkInToday(userId: String) {
        if (userId.isBlank()) return
        val today = LocalDate.now().toString()
        if (checkedInUserId == userId && checkedInDate == today) return
        checkedInUserId = userId
        checkedInDate = today
        viewModelScope.launch {
            runCatching { AnalyticsApiService.checkIn(userId) }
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

    private fun <T> ApiResult<T>.successOrNull(): T? {
        return (this as? ApiResult.Success<T>)?.data
    }

    private fun ApiResult<*>.errorMessageOrNull(): String? {
        return (this as? ApiResult.Error)?.message
    }
}
