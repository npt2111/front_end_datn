package com.example.studyassistant.ui.upload

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.DocumentApiService
import com.example.studyassistant.data.ApiResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    private var progressJob: Job? = null

    fun prepareForNewUpload() {
        val current = _state.value ?: UploadUiState()
        if (current.isUploading || current.isPolling) return
        if (current != UploadUiState()) {
            progressJob?.cancel()
            _state.value = UploadUiState()
        }
    }

    fun uploadDocument(
        userId: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
    ) {
        if (userId.isBlank()) {
            _state.value = UploadUiState(error = "Thiếu user id. Vui lòng đăng nhập lại.")
            return
        }
        if (fileBytes.isEmpty()) {
            _state.value = UploadUiState(error = "File rỗng.")
            return
        }

        viewModelScope.launch {
            _state.value = UploadUiState(
                isUploading = true,
                fileName = fileName,
                status = "uploading",
                progress = 5,
            )
            startReadingProgress(fileName)

            when (
                val result = DocumentApiService.uploadDocument(
                    userId = userId,
                    fileName = fileName,
                    mimeType = mimeType,
                    fileBytes = fileBytes,
                )
            ) {
                is ApiResult.Success -> {
                    progressJob?.cancel()
                    val readResult = result.data.readResult
                    val readId = readResult?.readId
                    if (readId.isNullOrBlank()) {
                        _state.value = UploadUiState(error = "API thiếu id_read.")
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
                            readResult.error ?: "Đọc file thất bại."
                        } else {
                            null
                        },
                    )
                }
                is ApiResult.Error -> {
                    progressJob?.cancel()
                    _state.value = UploadUiState(error = result.message)
                }
            }
        }
    }

    private fun startReadingProgress(fileName: String) {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            val stages = listOf(
                12 to "uploading",
                24 to "processing",
                38 to "processing",
                52 to "processing",
                65 to "processing",
                78 to "processing",
                88 to "processing",
                94 to "processing",
                99 to "processing",
            )

            for ((progress, status) in stages) {
                delay(450)
                val current = _state.value ?: return@launch
                if (!current.isUploading) return@launch
                _state.value = current.copy(
                    fileName = fileName,
                    status = status,
                    progress = progress,
                )
            }
        }
    }

    override fun onCleared() {
        progressJob?.cancel()
        super.onCleared()
    }
}
