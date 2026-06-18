package com.example.studyassistant.ui.stats

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studyassistant.api.AnalyticsApiService
import com.example.studyassistant.data.ApiResult
import com.example.studyassistant.data.StatsOverview
import kotlinx.coroutines.launch

data class StatsUiState(
    val isLoading: Boolean = false,
    val stats: StatsOverview? = null,
    val error: String? = null
)

class StatsViewModel : ViewModel() {
    private val _state = MutableLiveData(StatsUiState())
    val state: LiveData<StatsUiState> = _state
    private var loadedUserId: String? = null
    private var hasLoadedData = false

    fun loadStats(userId: String, forceRefresh: Boolean = false) {
        if (userId.isBlank()) {
            _state.value = (_state.value ?: StatsUiState()).copy(
                isLoading = false,
                error = "Bạn cần đăng nhập để xem thống kê."
            )
            return
        }

        val current = _state.value ?: StatsUiState()
        val alreadyLoaded = loadedUserId == userId && hasLoadedData
        if (!forceRefresh && (current.isLoading || alreadyLoaded)) return

        _state.value = current.copy(isLoading = true, error = null)
        viewModelScope.launch {
            when (val result = AnalyticsApiService.getOverview(userId)) {
                is ApiResult.Success -> {
                    loadedUserId = userId
                    hasLoadedData = result.data.stats != null
                    _state.value = (_state.value ?: StatsUiState()).copy(
                        isLoading = false,
                        stats = result.data.stats ?: _state.value?.stats,
                        error = null
                    )
                }
                is ApiResult.Error -> {
                    _state.value = (_state.value ?: StatsUiState()).copy(
                        isLoading = false,
                        error = result.message
                    )
                }
            }
        }
    }
}
