package com.example.studyassistant.ui.plan

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.PlanApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.PlanTask
import kotlinx.coroutines.launch

data class PlanUiState(
    val isLoading: Boolean = false,
    val userId: String? = null,
    val taskDate: String? = null,
    val tasks: List<PlanTask> = emptyList(),
    val error: String? = null
)

class PlanViewModel : ViewModel() {
    private val _state = MutableLiveData(PlanUiState())
    val state: LiveData<PlanUiState> = _state
    private var cacheInvalidated = false

    fun loadTasks(userId: String, taskDate: String, forceRefresh: Boolean = false) {
        if (userId.isBlank()) {
            _state.value = (_state.value ?: PlanUiState()).copy(
                isLoading = false,
                userId = userId,
                taskDate = taskDate,
                tasks = emptyList(),
                error = null
            )
            return
        }

        val current = _state.value ?: PlanUiState()
        val alreadyLoaded = current.userId == userId && current.taskDate == taskDate
        if (!forceRefresh && !cacheInvalidated && (current.isLoading || alreadyLoaded)) return

        viewModelScope.launch {
            _state.value = current.copy(
                isLoading = true,
                userId = userId,
                taskDate = taskDate,
                error = null
            )
            when (val result = PlanApiService.listTasks(userId, taskDate)) {
                is ApiResult.Success -> {
                    cacheInvalidated = false
                    _state.value = (_state.value ?: PlanUiState()).copy(
                        isLoading = false,
                        userId = userId,
                        taskDate = taskDate,
                        tasks = result.data.tasks,
                        error = null
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: PlanUiState()).copy(
                        isLoading = false,
                        error = result.message
                    )
                }
            }
        }
    }

    fun invalidateCache() {
        cacheInvalidated = true
    }
}
