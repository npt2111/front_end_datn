package com.example.studyassistant.ui.upload

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.DocumentApiService
import com.example.studyassistant.data.ApiResult
import kotlinx.coroutines.launch

data class UploadUiState(
    val isUploading: Boolean = false,
    val isPolling: Boolean = false,
    val fileName: String? = null,
    val status: String? = null,
    val progress: Int = 0,
    val readResultId: String? = null,
    val wordCount: Int = 0,
    val createdAt: String? = null,
    val error: String? = null,
)

class UploadViewModel : ViewModel() {
    private val _state = MutableLiveData(UploadUiState())
    val state: LiveData<UploadUiState> = _state

    fun uploadDocument(
        userId: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
    ) {
        if (userId.isBlank()) {
            _state.value = UploadUiState(error = "Thieu user id. Vui long dang nhap lai.")
            return
        }
        if (fileBytes.isEmpty()) {
            _state.value = UploadUiState(error = "File rong.")
            return
        }

        viewModelScope.launch {
            _state.value = UploadUiState(
                isUploading = true,
                fileName = fileName,
                status = "queued",
                progress = 0,
            )

            when (
                val result = DocumentApiService.uploadDocument(
                    userId = userId,
                    fileName = fileName,
                    mimeType = mimeType,
                    fileBytes = fileBytes,
                )
            ) {
                is ApiResult.Success -> {
                    val readResult = result.data.readResult
                    val readId = readResult?.readId
                    if (readId.isNullOrBlank()) {
                        _state.value = UploadUiState(error = "API thieu id_read.")
                        return@launch
                    }

                    _state.value = UploadUiState(
                        isUploading = false,
                        isPolling = false,
                        fileName = readResult.fileName ?: fileName,
                        status = readResult.status ?: "done",
                        progress = 100,
                        readResultId = readId,
                        wordCount = readResult.sourceWordCount,
                        createdAt = readResult.createdAt,
                        error = if (readResult.status == "failed") {
                            readResult.error ?: "Doc file that bai."
                        } else {
                            null
                        },
                    )
                }
                is ApiResult.Error -> {
                    _state.value = UploadUiState(error = result.message)
                }
            }
        }
    }
}
