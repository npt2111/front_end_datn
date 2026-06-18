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

    fun loadStats(userId: String) {
        if (_state.value?.stats != null) return

        if (userId.isBlank()) {
            _state.value = StatsUiState(error = "Bạn cần đăng nhập để xem thống kê.")
            return
        }

        _state.value = _state.value?.copy(isLoading = true, error = null) ?: StatsUiState(isLoading = true)
        viewModelScope.launch {
            when (val result = AnalyticsApiService.getOverview(userId)) {
                is ApiResult.Success -> {
                    _state.value = StatsUiState(stats = result.data.stats)
                }
                is ApiResult.Error -> {
                    _state.value = StatsUiState(error = result.message)
                }
            }
        }
    }
}
