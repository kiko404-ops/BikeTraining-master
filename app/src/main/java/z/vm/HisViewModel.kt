package z.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import z.Utils
import z.data.TrainInfo

class HisViewModel: ViewModel() {

    // UI状态管理
    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState

    // 加载数据
    fun start() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = UiState.Loading

            try {
                val result = Utils.apiService.getTrainList(
                    "1", "100",
                    Utils.ORG.id,
                    Utils.cache.getString("phone", "")!!,
                    "startTime", "desc"
                )

                withContext(Dispatchers.Main) {
                    if (result.success) {
                        _uiState.value = UiState.Success(result.data ?: emptyList())
                    } else {
                        _uiState.value = UiState.Error(result.message ?: "加载失败")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.value = UiState.Error("网络请求失败: ${e.message}")
                }
            }
        }
    }

    // 定义UI状态
    sealed class UiState {
        object Loading: UiState()
        data class Success(val data: List<TrainInfo>): UiState()
        data class Error(val message: String): UiState()
    }
}
