package z.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import z.Utils
import z.data.TrainInfo
import z.data.extensions.averageHeartRate
import z.data.extensions.heartRateList
import z.data.extensions.maxHeartRate
import z.data.extensions.maxPowerOutput
import z.data.extensions.powerList

/**
 * 数据看板ViewModel
 * 负责加载和统计训练数据
 */
class DashboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        loadDashboardData()
    }

    /**
     * 加载看板数据
     */
    fun loadDashboardData() {
        viewModelScope.launch {
            _uiState.value = DashboardUiState.Loading

            try {
                val phone = Utils.cache.getString("phone", "")
                if (phone.isNullOrEmpty()) {
                    _uiState.value = DashboardUiState.Error("未登录")
                    return@launch
                }

                val result = Utils.apiService.getTrainList(
                    pageNum = "1",
                    pageSize = "30",  // 获取最近30次训练
                    organId = Utils.ORG.id,
                    phone = phone,
                    orderByColumn = "startTime",
                    isAsc = "false"
                )

                if (result.success && result.data != null) {
                    val trainings = result.data
                    val dashboardData = analyzeTrainingData(trainings)
                    _uiState.value = DashboardUiState.Success(dashboardData)
                } else {
                    _uiState.value = DashboardUiState.Error(result.message ?: "加载失败")
                }
            } catch (e: Exception) {
                _uiState.value = DashboardUiState.Error(e.message ?: "未知错误")
            }
        }
    }

    /**
     * 分析训练数据
     */
    private suspend fun analyzeTrainingData(trainings: List<TrainInfo>): DashboardData {
        return withContext(Dispatchers.Default) {
            if (trainings.isEmpty()) {
                return@withContext DashboardData(
                    totalTrainings = 0,
                    weekTrainingDays = 0,
                    weekTotalMinutes = 0,
                    weekAvgHeartRate = 0,
                    heartRateTrend = emptyList(),
                    trainingScore = 0.0,
                    improvement = 0.0,
                    currentMetrics = null,
                    historicalAvg = null
                )
            }

            // 1. 本周训练统计
            val now = System.currentTimeMillis()
            val weekAgo = now - 7 * 24 * 60 * 60 * 1000L
            val weekTrainings = trainings.filter { it.startTime >= weekAgo }

            val weekTrainingDays = weekTrainings.map {
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
                    .format(java.util.Date(it.startTime))
            }.distinct().size

            val weekTotalMinutes = weekTrainings.sumOf {
                ((it.endTime - it.startTime) / 1000 / 60).toInt()
            }

            val weekAvgHeartRate = if (weekTrainings.isNotEmpty()) {
                weekTrainings.mapNotNull { it.maxHeartRate }.average().toInt()
            } else 0

            // 2. 心率趋势（最近10次训练）
            val recent10 = trainings.take(10)
            val heartRateTrend = recent10.mapNotNull { it.maxHeartRate }

            // 3. 训练评分
            val trainingScore = calculateTrainingScore(trainings)

            // 4. 进步幅度（与上月对比）
            val improvement = calculateImprovement(trainings)

            // 5. 当前指标 vs 历史平均
            val currentMetrics = if (trainings.isNotEmpty()) {
                TrainingMetrics(
                    maxHeartRate = trainings.first().maxHeartRate ?: 0,
                    avgHeartRate = trainings.first().averageHeartRate ?: 0,
                    maxPower = trainings.first().maxPowerOutput ?: 0,
                    trainingDuration = ((trainings.first().endTime - trainings.first().startTime) / 1000 / 60).toInt()
                )
            } else null

            val historicalAvg = if (trainings.size > 1) {
                TrainingMetrics(
                    maxHeartRate = trainings.mapNotNull { it.maxHeartRate }.average().toInt(),
                    avgHeartRate = trainings.mapNotNull { it.averageHeartRate }.average().toInt(),
                    maxPower = trainings.mapNotNull { it.maxPowerOutput }.average().toInt(),
                    trainingDuration = trainings.map { ((it.endTime - it.startTime) / 1000 / 60).toInt() }.average().toInt()
                )
            } else null

            DashboardData(
                totalTrainings = trainings.size,
                weekTrainingDays = weekTrainingDays,
                weekTotalMinutes = weekTotalMinutes,
                weekAvgHeartRate = weekAvgHeartRate,
                heartRateTrend = heartRateTrend,
                trainingScore = trainingScore,
                improvement = improvement,
                currentMetrics = currentMetrics,
                historicalAvg = historicalAvg
            )
        }
    }

    /**
     * 计算训练评分
     * 评分标准：训练频率、强度、时长、心率控制
     */
    private fun calculateTrainingScore(trainings: List<TrainInfo>): Double {
        if (trainings.isEmpty()) return 0.0

        val now = System.currentTimeMillis()
        val monthAgo = now - 30L * 24 * 60 * 60 * 1000
        val monthTrainings = trainings.filter { it.startTime >= monthAgo }

        if (monthTrainings.isEmpty()) return 0.0

        var score = 0.0

        // 1. 训练频率（30分）
        val frequency = monthTrainings.size
        score += when {
            frequency >= 12 -> 30.0  // 每周3次以上
            frequency >= 8 -> 24.0
            frequency >= 4 -> 18.0
            else -> frequency * 4.5
        }

        // 2. 训练强度（25分）- 基于心率
        val avgHeartRate = monthTrainings.mapNotNull { it.averageHeartRate }.average()
        val targetHeartRate = 140.0  // 假设目标心率
        val intensityScore = 25.0 * (1 - kotlin.math.abs(avgHeartRate - targetHeartRate) / targetHeartRate)
        score += maxOf(0.0, intensityScore)

        // 3. 训练时长（25分）
        val totalMinutes = monthTrainings.sumOf { ((it.endTime - it.startTime) / 1000 / 60).toInt() }
        val durationScore = minOf(25.0, totalMinutes / 60.0)  // 每60分钟得1分，最高25分
        score += durationScore

        // 4. 心率控制（20分）- 心率在目标区间的比例
        var inZoneCount = 0
        var totalHeartRatePoints = 0
        monthTrainings.forEach { training ->
            training.heartRateList?.let { hrList ->
                val inZone = hrList.count { it in 120..160 }  // 假设目标区间120-160
                inZoneCount += inZone
                totalHeartRatePoints += hrList.size
            }
        }
        val zoneScore = if (totalHeartRatePoints > 0) {
            20.0 * inZoneCount / totalHeartRatePoints
        } else 0.0
        score += zoneScore

        return score.let {
            // 归一化到0-100
            minOf(100.0, it)
        }
    }

    /**
     * 计算进步幅度
     * 对比最近4周和之前的4周
     */
    private fun calculateImprovement(trainings: List<TrainInfo>): Double {
        if (trainings.size < 8) return 0.0

        val now = System.currentTimeMillis()
        val week4 = now - 4L * 7 * 24 * 60 * 60 * 1000
        val week8 = now - 8L * 7 * 24 * 60 * 60 * 1000

        val recent4 = trainings.filter { it.startTime >= week4 }
        val previous4 = trainings.filter { it.startTime in week8..week4 }

        if (recent4.isEmpty() || previous4.isEmpty()) return 0.0

        // 对比平均心率
        val recentAvg = recent4.mapNotNull { it.averageHeartRate }.average()
        val previousAvg = previous4.mapNotNull { it.averageHeartRate }.average()

        return ((recentAvg - previousAvg) / previousAvg * 100).let {
            // 限制在-50%到+50%之间
            it.coerceIn(-50.0, 50.0)
        }
    }
}

/**
 * 看板UI状态
 */
sealed class DashboardUiState {
    object Loading : DashboardUiState()
    data class Success(val data: DashboardData) : DashboardUiState()
    data class Error(val message: String) : DashboardUiState()
}

/**
 * 看板数据
 */
data class DashboardData(
    val totalTrainings: Int,                    // 总训练次数
    val weekTrainingDays: Int,                  // 本周训练天数
    val weekTotalMinutes: Int,                 // 本周总训练时长（分钟）
    val weekAvgHeartRate: Int,                 // 本周平均心率
    val heartRateTrend: List<Int>,             // 心率趋势
    val trainingScore: Double,                 // 训练评分
    val improvement: Double,                   // 进步幅度（%）
    val currentMetrics: TrainingMetrics?,      // 当前训练指标
    val historicalAvg: TrainingMetrics?        // 历史平均
)

/**
 * 训练指标
 */
data class TrainingMetrics(
    val maxHeartRate: Int,
    val avgHeartRate: Int,
    val maxPower: Int,
    val trainingDuration: Int
)
