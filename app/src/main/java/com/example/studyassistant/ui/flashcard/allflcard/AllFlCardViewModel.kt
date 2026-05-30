package com.example.studyassistant.ui.flashcard.allflcard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.FlashCardApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.FlashCardGeneration
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneOffset

data class AllFlCardItem(
    val flashcardId: String,
    val title: String,
    val typeLabel: String,
    val difficulty: String,
    val cardCount: Int,
    val viewedCount: Int,
    val completionPercent: Double,
    val elapsedSeconds: Int,
    val timeLabel: String,
)

data class AllFlCardUiState(
    val isLoading: Boolean = false,
    val flashcards: List<AllFlCardItem> = emptyList(),
    val error: String? = null,
)

class AllFlCardViewModel : ViewModel() {
    private val _state = MutableLiveData(AllFlCardUiState())
    val state: LiveData<AllFlCardUiState> = _state

    fun loadFlashCards(userId: String) {
        if (userId.isBlank()) {
            _state.value = AllFlCardUiState(error = "Thieu user id.")
            return
        }

        viewModelScope.launch {
            _state.value = AllFlCardUiState(isLoading = true)
            when (val result = FlashCardApiService.listFlashCards(userId = userId, limit = 50)) {
                is ApiResult.Success -> {
                    _state.value = AllFlCardUiState(
                        flashcards = result.data.flashcards.mapNotNull { it.toItem() },
                    )
                }
                is ApiResult.Error -> {
                    _state.value = AllFlCardUiState(error = result.message)
                }
            }
        }
    }

    fun deleteFlashCard(userId: String, flashcardId: String, onDeleted: () -> Unit = {}) {
        if (userId.isBlank() || flashcardId.isBlank()) {
            _state.value = (_state.value ?: AllFlCardUiState()).copy(error = "Thieu thong tin flashcard.")
            return
        }

        viewModelScope.launch {
            when (val result = FlashCardApiService.deleteFlashCard(flashcardId = flashcardId, userId = userId)) {
                is ApiResult.Success -> {
                    val current = _state.value ?: AllFlCardUiState()
                    _state.value = current.copy(
                        flashcards = current.flashcards.filterNot { it.flashcardId == flashcardId },
                        error = null,
                    )
                    onDeleted()
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: AllFlCardUiState()).copy(error = result.message)
                }
            }
        }
    }

    private fun FlashCardGeneration.toItem(): AllFlCardItem? {
        val id = flashcardId?.takeIf { it.isNotBlank() } ?: return null
        val attempt = latestAttempt
        val elapsed = attempt?.elapsedSeconds ?: 0
        return AllFlCardItem(
            flashcardId = id,
            title = fileName?.takeIf { it.isNotBlank() } ?: "Flash Card",
            typeLabel = "Flash Card",
            difficulty = difficulty.orEmpty(),
            cardCount = cardCount,
            viewedCount = attempt?.viewedCount ?: 0,
            completionPercent = attempt?.completionPercent ?: 0.0,
            elapsedSeconds = elapsed,
            timeLabel = buildTimeLabel(elapsed, updatedAt ?: createdAt),
        )
    }

    private fun buildTimeLabel(elapsedSeconds: Int, dateText: String?): String {
        val duration = if (elapsedSeconds > 0) formatElapsed(elapsedSeconds) else ""
        val ago = dateText.toTimeAgo()
        return listOf(duration, ago).filter { it.isNotBlank() }.joinToString(" - ")
    }

    private fun formatElapsed(seconds: Int): String {
        val minutes = seconds / 60
        val remainSeconds = seconds % 60
        return when {
            minutes >= 60 -> "${minutes / 60}h ${minutes % 60}m"
            minutes > 0 -> "${minutes}m ${remainSeconds}s"
            else -> "${seconds}s"
        }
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
