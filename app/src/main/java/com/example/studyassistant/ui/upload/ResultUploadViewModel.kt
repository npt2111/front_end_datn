package com.example.studyassistant.ui.upload

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import java.time.Duration
import java.time.OffsetDateTime
import java.time.ZoneOffset

data class ResultUploadUiState(
    val fileName: String = "Document",
    val readResultId: String = "",
    val wordCount: Int = 0,
    val createdAt: String = "",
    val timeAgo: String = "",
)

class ResultUploadViewModel : ViewModel() {
    private val _state = MutableLiveData(ResultUploadUiState())
    val state: LiveData<ResultUploadUiState> = _state

    fun setResultData(
        fileName: String?,
        readResultId: String?,
        wordCount: Int,
        createdAt: String?,
    ) {
        val safeCreatedAt = createdAt.orEmpty()
        _state.value = ResultUploadUiState(
            fileName = fileName?.takeIf { it.isNotBlank() } ?: "Document",
            readResultId = readResultId?.takeIf { it.isNotBlank() } ?: "",
            wordCount = wordCount.coerceAtLeast(0),
            createdAt = safeCreatedAt,
            timeAgo = safeCreatedAt.toTimeAgo(),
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
