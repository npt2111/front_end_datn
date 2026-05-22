package com.example.studyassistant.ui.home.alldocument

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.DocumentApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.DocumentReadResult
import com.example.studyassistant.ui.home.Fragment.document.MyDocumentItem
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneOffset

data class AllDocumentUiState(
    val isLoading: Boolean = false,
    val documents: List<MyDocumentItem> = emptyList(),
    val error: String? = null,
)

class AllDocumentViewModel : ViewModel() {
    private val _state = MutableLiveData(AllDocumentUiState())
    val state: LiveData<AllDocumentUiState> = _state

    fun loadDocuments(userId: String) {
        if (userId.isBlank()) {
            _state.value = AllDocumentUiState(error = "Thieu user id.")
            return
        }

        viewModelScope.launch {
            _state.value = AllDocumentUiState(isLoading = true)
            when (val result = DocumentApiService.listReadResults(userId = userId, limit = 50)) {
                is ApiResult.Success -> {
                    _state.value = AllDocumentUiState(
                        documents = result.data.readResults.mapNotNull { it.toItem() },
                    )
                }
                is ApiResult.Error -> {
                    _state.value = AllDocumentUiState(error = result.message)
                }
            }
        }
    }

    fun deleteDocument(userId: String, readId: String, onDeleted: () -> Unit = {}) {
        if (userId.isBlank() || readId.isBlank()) {
            _state.value = (_state.value ?: AllDocumentUiState()).copy(error = "Thieu thong tin document.")
            return
        }

        viewModelScope.launch {
            when (val result = DocumentApiService.deleteReadResult(readId = readId, userId = userId)) {
                is ApiResult.Success -> {
                    val current = _state.value ?: AllDocumentUiState()
                    _state.value = current.copy(
                        documents = current.documents.filterNot { it.readId == readId },
                        error = null,
                    )
                    onDeleted()
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: AllDocumentUiState()).copy(error = result.message)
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
}
