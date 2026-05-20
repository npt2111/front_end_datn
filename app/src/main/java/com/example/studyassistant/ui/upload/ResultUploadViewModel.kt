package com.example.studyassistant.ui.upload

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

data class ResultUploadUiState(
    val fileName: String = "Document",
    val fileMeta: String = "AI summary ready",
    val summary: String = "",
    val keyPoints: List<String> = emptyList(),
)

class ResultUploadViewModel : ViewModel() {
    private val _state = MutableLiveData(ResultUploadUiState())
    val state: LiveData<ResultUploadUiState> = _state

    fun setResultData(
        fileName: String?,
        summary: String?,
        keyPoints: List<String>,
    ) {
        _state.value = ResultUploadUiState(
            fileName = fileName?.takeIf { it.isNotBlank() } ?: "Document",
            fileMeta = "AI summary ready",
            summary = summary?.takeIf { it.isNotBlank() } ?: "No summary available.",
            keyPoints = keyPoints.filter { it.isNotBlank() },
        )
    }
}
