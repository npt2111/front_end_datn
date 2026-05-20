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
    val jobId: String? = null,
    val summary: String? = null,
    val keyPoints: List<String> = emptyList(),
    val error: String? = null,
)

class UploadViewModel : ViewModel() {
    private val _state = MutableLiveData(UploadUiState())
    val state: LiveData<UploadUiState> = _state

    private var pollingJob: Job? = null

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
                    val job = result.data.job
                    val jobId = job?.jobId
                    if (jobId.isNullOrBlank()) {
                        _state.value = UploadUiState(error = "API thieu id_job.")
                        return@launch
                    }

                    _state.value = UploadUiState(
                        isUploading = false,
                        isPolling = true,
                        fileName = job.fileName ?: fileName,
                        status = job.status ?: "queued",
                        progress = job.progress.coerceIn(0, 100),
                        jobId = jobId,
                    )
                    startPolling(jobId = jobId, userId = userId)
                }
                is ApiResult.Error -> {
                    _state.value = UploadUiState(error = result.message)
                }
            }
        }
    }

    private fun startPolling(jobId: String, userId: String) {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            repeat(180) {
                when (val result = DocumentApiService.getJob(jobId = jobId, userId = userId)) {
                    is ApiResult.Success -> {
                        val job = result.data.job
                        if (job != null) {
                            val normalizedStatus = (job.status ?: "").lowercase()
                            _state.value = (_state.value ?: UploadUiState()).copy(
                                isUploading = false,
                                isPolling = normalizedStatus == "queued" || normalizedStatus == "processing",
                                fileName = job.fileName ?: _state.value?.fileName,
                                status = job.status ?: _state.value?.status,
                                progress = job.progress.coerceIn(0, 100),
                                jobId = job.jobId ?: _state.value?.jobId,
                                summary = job.resolvedSummary,
                                keyPoints = job.keyPoints,
                                error = if (normalizedStatus == "failed") {
                                    job.resolvedError ?: "Xu ly that bai."
                                } else {
                                    null
                                },
                            )

                            if (normalizedStatus == "done" || normalizedStatus == "failed") {
                                return@launch
                            }
                        }
                    }
                    is ApiResult.Error -> {
                        _state.value = (_state.value ?: UploadUiState()).copy(
                            error = result.message,
                        )
                    }
                }
                delay(2000)
            }

            _state.value = (_state.value ?: UploadUiState()).copy(
                isPolling = false,
                error = "Het thoi gian cho ket qua, vui long thu lai.",
            )
        }
    }

    override fun onCleared() {
        pollingJob?.cancel()
        super.onCleared()
    }
}
