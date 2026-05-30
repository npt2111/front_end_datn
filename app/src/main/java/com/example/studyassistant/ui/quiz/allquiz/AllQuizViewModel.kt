package com.example.studyassistant.ui.quiz.allquiz

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.QuizApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.QuizGeneration
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneOffset

data class AllQuizItem(
    val quizId: String,
    val attemptId: String,
    val title: String,
    val quizType: String,
    val typeLabel: String,
    val difficulty: String,
    val questionCount: Int,
    val correctCount: Int,
    val totalQuestions: Int,
    val completionPercent: Double,
    val elapsedSeconds: Int,
    val timeLabel: String,
)

data class AllQuizUiState(
    val isLoading: Boolean = false,
    val quizzes: List<AllQuizItem> = emptyList(),
    val error: String? = null,
)

class AllQuizViewModel : ViewModel() {
    private val _state = MutableLiveData(AllQuizUiState())
    val state: LiveData<AllQuizUiState> = _state

    fun loadQuizzes(userId: String) {
        if (userId.isBlank()) {
            _state.value = AllQuizUiState(error = "Thieu user id.")
            return
        }

        viewModelScope.launch {
            _state.value = AllQuizUiState(isLoading = true)
            when (val result = QuizApiService.listQuizzes(userId = userId, limit = 50)) {
                is ApiResult.Success -> {
                    _state.value = AllQuizUiState(
                        quizzes = result.data.quizzes.mapNotNull { it.toItem() },
                    )
                }
                is ApiResult.Error -> {
                    _state.value = AllQuizUiState(error = result.message)
                }
            }
        }
    }

    fun deleteQuiz(userId: String, quizId: String, onDeleted: () -> Unit = {}) {
        if (userId.isBlank() || quizId.isBlank()) {
            _state.value = (_state.value ?: AllQuizUiState()).copy(error = "Thieu thong tin quiz.")
            return
        }

        viewModelScope.launch {
            when (val result = QuizApiService.deleteQuiz(quizId = quizId, userId = userId)) {
                is ApiResult.Success -> {
                    val current = _state.value ?: AllQuizUiState()
                    _state.value = current.copy(
                        quizzes = current.quizzes.filterNot { it.quizId == quizId },
                        error = null,
                    )
                    onDeleted()
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: AllQuizUiState()).copy(error = result.message)
                }
            }
        }
    }

    private fun QuizGeneration.toItem(): AllQuizItem? {
        val id = quizId?.takeIf { it.isNotBlank() } ?: return null
        val attempt = latestAttempt
        val percent = attempt?.completionPercent ?: 0.0
        val elapsed = attempt?.elapsedSeconds ?: 0
        val total = attempt?.totalQuestions?.takeIf { it > 0 } ?: questionCount
        val type = quizType.orEmpty()
        return AllQuizItem(
            quizId = id,
            attemptId = attempt?.attemptId.orEmpty(),
            title = fileName?.takeIf { it.isNotBlank() } ?: "Quiz",
            quizType = type,
            typeLabel = type.toQuizTypeLabel(),
            difficulty = difficulty.orEmpty(),
            questionCount = questionCount,
            correctCount = attempt?.correctCount ?: 0,
            totalQuestions = total,
            completionPercent = percent,
            elapsedSeconds = elapsed,
            timeLabel = buildTimeLabel(elapsed, updatedAt ?: createdAt),
        )
    }

    private fun String.toQuizTypeLabel(): String {
        return when (this) {
            "multiple_choice" -> "Nhieu dap an"
            "true_false" -> "Dung/Sai"
            else -> this
        }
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
