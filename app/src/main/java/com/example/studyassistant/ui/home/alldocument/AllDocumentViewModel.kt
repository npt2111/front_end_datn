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
    val pageIndex: Int = 0,
    val hasNextPage: Boolean = false,
    val error: String? = null,
) {
    val pageLabel: String
        get() = "Trang ${pageIndex + 1}"
}

class AllDocumentViewModel : ViewModel() {
    companion object {
        const val PAGE_SIZE = 10
    }

    private val _state = MutableLiveData(AllDocumentUiState())
    val state: LiveData<AllDocumentUiState> = _state

    fun loadDocuments(userId: String, pageIndex: Int = _state.value?.pageIndex ?: 0, forceRefresh: Boolean = false) {
        val current = _state.value ?: AllDocumentUiState()
        val safePage = pageIndex.coerceAtLeast(0)
        if (!forceRefresh && current.isLoading) return
        if (!forceRefresh && current.documents.isNotEmpty() && current.pageIndex == safePage) return
        if (userId.isBlank()) {
            _state.value = current.copy(error = "Thieu user id.")
            return
        }

        viewModelScope.launch {
            _state.value = current.copy(isLoading = true, pageIndex = safePage, error = null)
            when (val result = DocumentApiService.listReadResults(
                userId = userId,
                limit = PAGE_SIZE + 1,
                offset = safePage * PAGE_SIZE,
            )) {
                is ApiResult.Success -> {
                    val items = result.data.readResults.mapNotNull { it.toItem() }
                    _state.value = AllDocumentUiState(
                        documents = items.take(PAGE_SIZE),
                        pageIndex = safePage,
                        hasNextPage = items.size > PAGE_SIZE,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = current.copy(isLoading = false, error = result.message)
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
                    onDeleted()
                    val nextPage = if (current.documents.size == 1 && current.pageIndex > 0) {
                        current.pageIndex - 1
                    } else {
                        current.pageIndex
                    }
                    loadDocuments(userId = userId, pageIndex = nextPage, forceRefresh = true)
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
            title = fileName?.takeIf { it.isNotBlank() } ?: "Tài liệu",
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
