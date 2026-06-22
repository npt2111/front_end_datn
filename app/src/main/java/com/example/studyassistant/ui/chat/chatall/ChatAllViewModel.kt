package com.example.studyassistant.ui.chat.chatall

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.ChatDocumentApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.ChatDocumentSession
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneOffset

data class ChatAllItem(
    val sessionId: String,
    val readId: String,
    val title: String,
    val timeLabel: String,
)

data class ChatAllUiState(
    val isLoading: Boolean = false,
    val chats: List<ChatAllItem> = emptyList(),
    val pageIndex: Int = 0,
    val hasNextPage: Boolean = false,
    val error: String? = null,
) {
    val pageLabel: String
        get() = "Trang ${pageIndex + 1}"
}

class ChatAllViewModel : ViewModel() {
    companion object {
        const val PAGE_SIZE = 10
    }

    private val _state = MutableLiveData(ChatAllUiState())
    val state: LiveData<ChatAllUiState> = _state

    fun loadChats(userId: String, pageIndex: Int = _state.value?.pageIndex ?: 0, forceRefresh: Boolean = false) {
        val current = _state.value ?: ChatAllUiState()
        val safePage = pageIndex.coerceAtLeast(0)
        if (!forceRefresh && current.isLoading) return
        if (!forceRefresh && current.chats.isNotEmpty() && current.pageIndex == safePage) return
        if (userId.isBlank()) {
            _state.value = current.copy(error = "Thieu user id.")
            return
        }

        viewModelScope.launch {
            _state.value = current.copy(isLoading = true, pageIndex = safePage, error = null)
            when (val result = ChatDocumentApiService.listSessions(
                userId = userId,
                limit = PAGE_SIZE + 1,
                offset = safePage * PAGE_SIZE,
            )) {
                is ApiResult.Success -> {
                    val items = result.data.sessions.mapNotNull { it.toItem() }
                    _state.value = ChatAllUiState(
                        chats = items.take(PAGE_SIZE),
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

    fun deleteChat(userId: String, sessionId: String, onDeleted: () -> Unit = {}) {
        if (userId.isBlank() || sessionId.isBlank()) {
            _state.value = (_state.value ?: ChatAllUiState()).copy(error = "Thieu thong tin phien chat.")
            return
        }

        viewModelScope.launch {
            when (val result = ChatDocumentApiService.deleteSession(sessionId = sessionId, userId = userId)) {
                is ApiResult.Success -> {
                    onDeleted()
                    val current = _state.value ?: ChatAllUiState()
                    val nextPage = if (current.chats.size == 1 && current.pageIndex > 0) {
                        current.pageIndex - 1
                    } else {
                        current.pageIndex
                    }
                    loadChats(userId = userId, pageIndex = nextPage, forceRefresh = true)
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: ChatAllUiState()).copy(error = result.message)
                }
            }
        }
    }

    private fun ChatDocumentSession.toItem(): ChatAllItem? {
        val id = sessionId?.takeIf { it.isNotBlank() } ?: return null
        return ChatAllItem(
            sessionId = id,
            readId = readId.orEmpty(),
            title = fileName?.takeIf { it.isNotBlank() } ?: "Chat tai lieu",
            timeLabel = (updatedAt ?: createdAt).toTimeAgo(),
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
                duration.toHours() < 1 -> "${duration.toMinutes()}m truoc"
                duration.toDays() < 1 -> "${duration.toHours()}h truoc"
                duration.toDays() < 7 -> "${duration.toDays()}d truoc"
                else -> "${duration.toDays() / 7}w truoc"
            }
        } catch (_: Exception) {
            ""
        }
    }
}
