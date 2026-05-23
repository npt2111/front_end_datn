package com.example.studyassistant.ui.mindmap

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.MindMapApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.MindMapGenerateRequest
import kotlinx.coroutines.launch

data class MindMapUiState(
    val isLoading: Boolean = false,
    val fileName: String = "Document",
    val markdown: String = "",
    val error: String? = null,
    val cached: Boolean = false,
)

class MindMapViewModel : ViewModel() {
    private val _state = MutableLiveData(MindMapUiState())
    val state: LiveData<MindMapUiState> = _state

    fun loadMindMap(userId: String, readId: String, fileName: String) {
        val current = _state.value ?: MindMapUiState()
        if (current.isLoading) return
        if (userId.isBlank() || readId.isBlank()) {
            _state.value = current.copy(fileName = fileName, error = "Thieu thong tin tao mindmap.")
            return
        }

        viewModelScope.launch {
            _state.value = current.copy(isLoading = true, fileName = fileName, error = null)
            when (val cachedResult = MindMapApiService.getMindMapByRead(readId = readId, userId = userId)) {
                is ApiResult.Success -> {
                    val cachedMindMap = cachedResult.data.mindmap
                    if (cachedMindMap?.status == "done" && cachedMindMap.markdown.isNotBlank()) {
                        applySuccessState(cachedResult.data, current, fileName)
                        return@launch
                    }
                }
                is ApiResult.Error -> {
                    if (cachedResult.code != 404) {
                        _state.value = (_state.value ?: current).copy(
                            isLoading = false,
                            fileName = fileName,
                            error = cachedResult.message,
                        )
                        return@launch
                    }
                }
            }

            when (val result = MindMapApiService.generateMindMap(MindMapGenerateRequest(userId, readId))) {
                is ApiResult.Success -> {
                    applySuccessState(result.data, current, fileName)
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: current).copy(
                        isLoading = false,
                        fileName = fileName,
                        error = result.message,
                    )
                }
            }
        }
    }

    private fun applySuccessState(
        response: com.example.studyassistant.data.MindMapResponse,
        fallback: MindMapUiState,
        fallbackFileName: String,
    ) {
        val mindmap = response.mindmap
        _state.value = (_state.value ?: fallback).copy(
            isLoading = false,
            fileName = mindmap?.fileName?.takeIf { it.isNotBlank() } ?: fallbackFileName,
            markdown = mindmap?.markdown.orEmpty(),
            error = mindmap?.error,
            cached = response.cached,
        )
    }
}
