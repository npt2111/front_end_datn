package com.example.studyassistant.ui.upload

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

data class ResultUploadUiState(
    val fileName: String = "Document",
    val readResultId: String = "",
    val wordCount: Int = 0,
)

class ResultUploadViewModel : ViewModel() {
    private val _state = MutableLiveData(ResultUploadUiState())
    val state: LiveData<ResultUploadUiState> = _state

    fun setResultData(
        fileName: String?,
        readResultId: String?,
        wordCount: Int,
    ) {
        _state.value = ResultUploadUiState(
            fileName = fileName?.takeIf { it.isNotBlank() } ?: "Document",
            readResultId = readResultId?.takeIf { it.isNotBlank() } ?: "",
            wordCount = wordCount.coerceAtLeast(0),
        )
    }
}
