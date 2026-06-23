package com.example.studyassistant.ui.chat.chatdoc

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.ChatDocumentApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.ChatDocumentMessage
import com.example.studyassistant.data.ChatDocumentSession
import com.example.studyassistant.data.SendChatDocumentMessageRequest
import com.example.studyassistant.data.StartChatDocumentRequest
import kotlinx.coroutines.launch

data class ChatDocumentUiState(
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val fileName: String = "Document",
    val session: ChatDocumentSession? = null,
    val messages: List<ChatDocumentMessage> = emptyList(),
    val error: String? = null,
)

class ChatDocumentViewModel : ViewModel() {
    private val _state = MutableLiveData(ChatDocumentUiState())
    val state: LiveData<ChatDocumentUiState> = _state

    fun startChat(userId: String, readId: String, fileName: String) {
        val current = _state.value ?: ChatDocumentUiState()
        if (current.isLoading) return
        if (userId.isBlank() || readId.isBlank()) {
            _state.value = current.copy(fileName = fileName, error = "Thieu thong tin chat voi tai lieu.")
            return
        }
        viewModelScope.launch {
            _state.value = current.copy(
                isLoading = true,
                isSending = false,
                fileName = fileName,
                session = null,
                messages = emptyList(),
                error = null,
            )
            when (val result = ChatDocumentApiService.startChat(StartChatDocumentRequest(userId, readId))) {
                is ApiResult.Success -> {
                    val session = result.data.session
                    _state.value = (_state.value ?: current).copy(
                        isLoading = false,
                        fileName = session?.fileName?.takeIf { it.isNotBlank() } ?: fileName,
                        session = session,
                        messages = result.data.messages,
                        error = null,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: current).copy(
                        isLoading = false,
                        fileName = fileName,
                        session = null,
                        messages = emptyList(),
                        error = result.message,
                    )
                }
            }
        }
    }

    fun loadSession(
        userId: String,
        sessionId: String,
        fallbackFileName: String,
        preserveCurrent: Boolean = false,
    ) {
        val current = _state.value ?: ChatDocumentUiState()
        if (current.isLoading || current.isSending) return
        if (userId.isBlank() || sessionId.isBlank()) {
            _state.value = current.copy(fileName = fallbackFileName, error = "Thieu thong tin phien chat.")
            return
        }

        viewModelScope.launch {
            _state.value = current.copy(
                isLoading = true,
                isSending = false,
                fileName = fallbackFileName,
                session = if (preserveCurrent) current.session else null,
                messages = if (preserveCurrent) current.messages else emptyList(),
                error = null,
            )
            when (val result = ChatDocumentApiService.getSession(sessionId = sessionId, userId = userId)) {
                is ApiResult.Success -> {
                    val session = result.data.session
                    _state.value = (_state.value ?: current).copy(
                        isLoading = false,
                        fileName = session?.fileName?.takeIf { it.isNotBlank() } ?: fallbackFileName,
                        session = session,
                        messages = result.data.messages,
                        error = null,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: current).copy(
                        isLoading = false,
                        fileName = fallbackFileName,
                        session = if (preserveCurrent) current.session else null,
                        messages = if (preserveCurrent) current.messages else emptyList(),
                        error = result.message,
                    )
                }
            }
        }
    }

    fun sendMessage(userId: String, message: String) {
        val current = _state.value ?: ChatDocumentUiState()
        val sessionId = current.session?.sessionId.orEmpty()
        val trimmed = message.trim()
        if (current.isSending || trimmed.isBlank()) return
        if (userId.isBlank() || sessionId.isBlank()) {
            _state.value = current.copy(error = "Chua mo duoc phien chat.")
            return
        }

        val pendingUserMessage = ChatDocumentMessage(
            id = "local-user-${System.currentTimeMillis()}",
            role = "user",
            content = trimmed,
        )
        val typingMessage = ChatDocumentMessage(
            id = "typing",
            role = "typing",
            content = "",
        )
        val pendingMessages = current.messages + pendingUserMessage + typingMessage
        _state.value = current.copy(isSending = true, messages = pendingMessages, error = null)

        viewModelScope.launch {
            val request = SendChatDocumentMessageRequest(
                userId = userId,
                sessionId = sessionId,
                message = trimmed,
            )
            when (val result = ChatDocumentApiService.sendMessage(request)) {
                is ApiResult.Success -> {
                    val savedUser = result.data.userMessage ?: pendingUserMessage
                    val assistant = result.data.assistantMessage
                    val baseMessages = current.messages + savedUser
                    _state.value = (_state.value ?: current).copy(
                        isSending = false,
                        session = result.data.session ?: current.session,
                        messages = if (assistant != null) baseMessages + assistant else baseMessages,
                        error = null,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: current).copy(
                        isSending = false,
                        messages = current.messages,
                        error = result.message,
                    )
                }
            }
        }
    }
}
