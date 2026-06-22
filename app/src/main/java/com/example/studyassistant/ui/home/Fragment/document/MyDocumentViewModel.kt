package com.example.studyassistant.ui.home.Fragment.document

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.AnalyticsApiService
import com.example.studyassistant.api.AuthApiService
import com.example.studyassistant.api.DocumentApiService
import com.example.studyassistant.api.PlanApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.AuthUser
import com.example.studyassistant.data.DocumentReadResult
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneOffset

data class MyDocumentUiState(
    val isLoading: Boolean = false,
    val user: AuthUser? = null,
    val documents: List<MyDocumentItem> = emptyList(),
    val streakDays: Int = 0,
    val todayTaskCount: Int = 0,
    val error: String? = null,
)

class MyDocumentViewModel : ViewModel() {

    private val _state = MutableLiveData(MyDocumentUiState())
    val state: LiveData<MyDocumentUiState> = _state
    private var loadedUserId: String? = null
    private var loadedTaskDate: String? = null
    private var hasLoadedData = false

    fun clearState() {
        loadedUserId = null
        loadedTaskDate = null
        hasLoadedData = false
        _state.value = MyDocumentUiState()
    }

    fun seedCachedUser(user: AuthUser?) {
        if (user == null || _state.value?.user != null) return
        _state.value = (_state.value ?: MyDocumentUiState()).copy(user = user)
    }

    fun loadMyDocumentData(userId: String, forceRefresh: Boolean = false) {
        if (userId.isBlank()) {
            _state.value = MyDocumentUiState(error = "Thieu user id.")
            return
        }

        val today = LocalDate.now().toString()
        val current = _state.value ?: MyDocumentUiState()
        val alreadyLoaded = loadedUserId == userId && loadedTaskDate == today && hasLoadedData
        if (!forceRefresh && (current.isLoading || alreadyLoaded)) return

        viewModelScope.launch {
            _state.value = (_state.value ?: MyDocumentUiState()).copy(isLoading = true, error = null)
            supervisorScope {
                val profileDeferred = async { AuthApiService.getUserProfile(userId) }
                val documentsDeferred = async { DocumentApiService.listReadResults(userId = userId, limit = 3) }
                val statsDeferred = async { AnalyticsApiService.getOverview(userId) }
                val tasksDeferred = async { PlanApiService.listTasks(userId, today) }

                val profileResult = profileDeferred.await()
                val documentsResult = documentsDeferred.await()
                val statsResult = statsDeferred.await()
                val tasksResult = tasksDeferred.await()

                loadedUserId = userId
                loadedTaskDate = today
                hasLoadedData = listOf(
                    profileResult.successOrNull(),
                    documentsResult.successOrNull(),
                    statsResult.successOrNull(),
                    tasksResult.successOrNull(),
                ).any { it != null }
                _state.value = (_state.value ?: MyDocumentUiState()).copy(
                    isLoading = false,
                    user = profileResult.successOrNull() ?: _state.value?.user,
                    documents = documentsResult.successOrNull()
                        ?.readResults
                        ?.mapNotNull { it.toItem() }
                        ?: _state.value?.documents
                        ?: emptyList(),
                    streakDays = statsResult.successOrNull()?.stats?.streakDays ?: _state.value?.streakDays ?: 0,
                    todayTaskCount = tasksResult.successOrNull()?.tasks?.size ?: _state.value?.todayTaskCount ?: 0,
                    error = listOfNotNull(
                        profileResult.errorMessageOrNull(),
                        documentsResult.errorMessageOrNull(),
                        statsResult.errorMessageOrNull(),
                        tasksResult.errorMessageOrNull(),
                    ).firstOrNull(),
                )
            }
        }
    }

    fun loadRecentDocuments(userId: String) {
        if (userId.isBlank()) {
            _state.value = MyDocumentUiState(error = "Thieu user id.")
            return
        }

        viewModelScope.launch {
            _state.value = (_state.value ?: MyDocumentUiState()).copy(isLoading = true, error = null)
            when (val result = DocumentApiService.listReadResults(userId = userId, limit = 3)) {
                is ApiResult.Success -> {
                    _state.value = (_state.value ?: MyDocumentUiState()).copy(
                        isLoading = false,
                        documents = result.data.readResults.mapNotNull { it.toItem() },
                        error = null,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: MyDocumentUiState()).copy(
                        isLoading = false,
                        error = result.message,
                    )
                }
            }
        }
    }

    fun loadDailySummary(userId: String) {
        if (userId.isBlank()) {
            _state.value = (_state.value ?: MyDocumentUiState()).copy(error = "Thieu user id.")
            return
        }

        viewModelScope.launch {
            supervisorScope {
                val statsDeferred = async { AnalyticsApiService.getOverview(userId) }
                val tasksDeferred = async { PlanApiService.listTasks(userId, LocalDate.now().toString()) }

                val statsResult = statsDeferred.await()
                val tasksResult = tasksDeferred.await()

                _state.value = (_state.value ?: MyDocumentUiState()).copy(
                    streakDays = statsResult.successOrNull()?.stats?.streakDays ?: _state.value?.streakDays ?: 0,
                    todayTaskCount = tasksResult.successOrNull()?.tasks?.size ?: _state.value?.todayTaskCount ?: 0,
                    error = listOfNotNull(
                        statsResult.errorMessageOrNull(),
                        tasksResult.errorMessageOrNull(),
                    ).firstOrNull(),
                )
            }
        }
    }

    fun deleteDocument(userId: String, readId: String, onDeleted: () -> Unit = {}) {
        if (userId.isBlank() || readId.isBlank()) {
            _state.value = (_state.value ?: MyDocumentUiState()).copy(error = "Thieu thong tin document.")
            return
        }

        viewModelScope.launch {
            when (val result = DocumentApiService.deleteReadResult(readId = readId, userId = userId)) {
                is ApiResult.Success -> {
                    val current = _state.value ?: MyDocumentUiState()
                    _state.value = current.copy(
                        documents = current.documents.filterNot { it.readId == readId },
                        error = null,
                    )
                    onDeleted()
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: MyDocumentUiState()).copy(error = result.message)
                }
            }
        }
    }

    private fun DocumentReadResult.toItem(): MyDocumentItem? {
        val id = readId?.takeIf { it.isNotBlank() } ?: return null
        return MyDocumentItem(
            readId = id,
            title = fileName?.takeIf { it.isNotBlank() } ?: "Document",
            wordCount = sourceWordCount,
            status = status.orEmpty(),
            timeAgo = createdAt.toTimeAgo(),
            createdAt = createdAt.orEmpty(),
        )
    }

    private fun String?.toTimeAgo(): String {
        if (isNullOrBlank()) return ""
        return try {
            val created = OffsetDateTime.parse(this)
            val now = OffsetDateTime.now(ZoneOffset.UTC)
            val duration = Duration.between(created, now)
            when {
                duration.toMinutes() < 1 -> "NOW"
                duration.toHours() < 1 -> "${duration.toMinutes()}m trước"
                duration.toDays() < 1 -> "${duration.toHours()}h trước"
                duration.toDays() < 7 -> "${duration.toDays()}d trước"
                else -> "${duration.toDays() / 7}w trước"
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun <T> ApiResult<T>.successOrNull(): T? {
        return (this as? ApiResult.Success<T>)?.data
    }

    private fun ApiResult<*>.errorMessageOrNull(): String? {
        return (this as? ApiResult.Error)?.message
    }
}
