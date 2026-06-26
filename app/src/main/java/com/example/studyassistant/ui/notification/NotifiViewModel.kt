package com.example.studyassistant.ui.notification

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.NotificationApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.StudyNotification
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

data class NotifiUiState(
    val isLoading: Boolean = false,
    val notifications: List<StudyNotification> = emptyList(),
    val unreadCount: Int = 0,
    val error: String? = null,
) {
    val hasUnread: Boolean
        get() = unreadCount > 0
}

class NotifiViewModel : ViewModel() {
    companion object {
        private const val LIMIT = 30
    }

    private val _state = MutableLiveData(NotifiUiState())
    val state: LiveData<NotifiUiState> = _state

    private var loadJob: Job? = null

    fun loadNotifications(userId: String, forceRefresh: Boolean = false) {
        val current = _state.value ?: NotifiUiState()
        if (userId.isBlank()) {
            _state.value = current.copy(error = "Thiếu thông tin người dùng.")
            return
        }
        if (!forceRefresh && current.notifications.isNotEmpty()) return
        if (current.isLoading) return

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.value = current.copy(isLoading = true, error = null)
            when (val result = NotificationApiService.listNotifications(userId, LIMIT)) {
                is ApiResult.Success -> {
                    _state.value = NotifiUiState(
                        notifications = result.data.notifications,
                        unreadCount = result.data.unreadCount,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = current.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    fun markRead(userId: String, notificationId: String) {
        val current = _state.value ?: NotifiUiState()
        if (userId.isBlank() || notificationId.isBlank()) return
        val selected = current.notifications.firstOrNull { it.id == notificationId } ?: return
        if (selected.isRead) return

        val optimisticItems = current.notifications.map {
            if (it.id == notificationId) it.copy(isRead = true) else it
        }
        val optimisticUnreadCount = optimisticItems.count { !it.isRead }
        _state.value = current.copy(
            notifications = optimisticItems,
            unreadCount = optimisticUnreadCount,
            error = null,
        )

        viewModelScope.launch {
            when (val result = NotificationApiService.markRead(userId, notificationId)) {
                is ApiResult.Success -> {
                    _state.value = NotifiUiState(
                        notifications = result.data.notifications,
                        unreadCount = result.data.unreadCount,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = current.copy(error = result.message)
                }
            }
        }
    }

    fun markAllRead(userId: String) {
        val current = _state.value ?: NotifiUiState()
        if (userId.isBlank() || current.notifications.none { !it.isRead }) return

        val optimisticItems = current.notifications.map { it.copy(isRead = true) }
        _state.value = current.copy(
            notifications = optimisticItems,
            unreadCount = 0,
            error = null,
        )

        viewModelScope.launch {
            when (val result = NotificationApiService.markAllRead(userId, LIMIT)) {
                is ApiResult.Success -> {
                    _state.value = NotifiUiState(
                        notifications = result.data.notifications,
                        unreadCount = result.data.unreadCount,
                    )
                }
                is ApiResult.Error -> {
                    _state.value = current.copy(error = result.message)
                }
            }
        }
    }
}
