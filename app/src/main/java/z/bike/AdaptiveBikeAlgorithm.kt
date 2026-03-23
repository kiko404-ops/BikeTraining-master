package z.bike


import kotlin.math.*

/**
 * 智能自适应动感单车心率控制算法
 *
 * 功能特性：
 * 1. 自适应延迟补偿 - 通过学习用户心率响应模式预测趋势
 * 2. 分阶段控制策略 - 根据距离目标远近采用不同调整策略
 * 3. 智能调整间隔 - 根据心率变化速度动态调整控制频率
 *
 * @Author fangyi (enhanced)
 * @Date 2023/8/9 (updated)
 */
class AdaptiveBikeAlgorithm {

    // 心率参数
    private var targetHrLower: Int = 0
    private var targetHrUpper: Int = 0
    private var maxHr: Int = 200
    private var restingHr: Int = 60

    // 历史数据用于学习用户响应模式
    private val heartRateHistory = mutableListOf<HeartRateRecord>()
    private val resistanceHistory = mutableListOf<ResistanceRecord>()

    // 用户响应模式参数
    private var avgResponseDelay: Double = 15.0  // 平均响应延迟（秒）
    private var avgResponseRate: Double = 1.0    // 平均响应速率（bpm/阻力级别）
    private var userFitnessLevel: Double = 1.0   // 用户体能水平系数

    // 控制状态
    private var lastAdjustmentTime: Long = 0
    private var currentPhase: ControlPhase = ControlPhase.APPROACHING
    private var consecutiveStableCount: Int = 0

    // 常量配置
    companion object {
        private const val MAX_HISTORY_SIZE = 100
        private const val MIN_LEARNING_SAMPLES = 10
        private const val PREDICTION_WINDOW = 30 // 预测窗口（秒）

        // 分阶段控制阈值
        private const val FAST_APPROACH_THRESHOLD = 20  // 快速接近阈值
        private const val FINE_TUNE_THRESHOLD = 5       // 精细调整阈值
        private const val STABLE_COUNT_THRESHOLD = 3    // 稳定状态判定次数
    }

    enum class ControlPhase {
        APPROACHING,    // 快速接近阶段
        FINE_TUNING,   // 精细调整阶段
        MAINTAINING    // 维持阶段
    }

    data class HeartRateRecord(
        val timestamp: Long,
        val heartRate: Int,
        val resistance: Int
    )

    data class ResistanceRecord(
        val timestamp: Long,
        val resistance: Int,
        val previousHr: Int,
        val responseHr: Int? = null,
        val responseTime: Long? = null
    )

    data class ControlDecision(
        val newResistance: Int?,
        val adjustmentInterval: Long,
        val phase: ControlPhase,
        val confidence: Double,
        val reason: String
    )

    /**
     * 设置心率参数
     */
    fun setHeartRateParameters(
        targetLower: Int,
        targetUpper: Int,
        maxHr: Int,
        restingHr: Int = 60
    ) {
        this.targetHrLower = targetLower
        this.targetHrUpper = targetUpper
        this.maxHr = maxHr
        this.restingHr = restingHr
    }

    /**
     * 主处理函数 - 智能心率控制
     */
    fun processHeartRate(
        currentTime: Long,
        heartRate: Int,
        currentResistance: Int
    ): ControlDecision {

        // 记录历史数据
        recordHeartRate(currentTime, heartRate, currentResistance)

        // 更新用户响应模式
        updateUserResponsePattern()

        // 预测心率趋势
        val predictedHr = predictHeartRateTrend(currentTime, heartRate)

        // 计算目标偏差
        val targetCenter = (targetHrLower + targetHrUpper) / 2
        val currentDeviation = heartRate - targetCenter
        val predictedDeviation = predictedHr - targetCenter

        // 确定控制阶段
        currentPhase = determineControlPhase(currentDeviation, predictedDeviation)

        // 计算调整间隔
        val adjustmentInterval = calculateAdjustmentInterval(heartRate, currentPhase)

        // 检查是否需要调整
        if (currentTime - lastAdjustmentTime < adjustmentInterval) {
            return ControlDecision(
                null,
                adjustmentInterval,
                currentPhase,
                0.0,
                "等待调整间隔"
            )
        }

        // 计算阻力调整
        val resistanceAdjustment = calculateResistanceAdjustment(
            currentDeviation,
            predictedDeviation,
            currentPhase,
            heartRate
        )

        val newResistance = if (resistanceAdjustment != 0) {
            val adjusted = currentResistance + resistanceAdjustment
            adjusted.coerceIn(1, 32) // 限制阻力范围
        } else null

        // 记录阻力调整
        if (newResistance != null) {
            recordResistanceAdjustment(currentTime, newResistance, heartRate)
            lastAdjustmentTime = currentTime
        }

        // 计算决策置信度
        val confidence = calculateConfidence(currentDeviation, currentPhase)

        return ControlDecision(
            newResistance,
            adjustmentInterval,
            currentPhase,
            confidence,
            generateReasonString(currentDeviation, predictedDeviation, currentPhase)
        )
    }

    /**
     * 预测心率趋势 - 自适应延迟补偿
     */
    private fun predictHeartRateTrend(currentTime: Long, currentHr: Int): Int {
        if (heartRateHistory.size < 3) return currentHr

        // 计算最近的心率变化趋势
        val recentRecords = heartRateHistory.takeLast(5)
        val timeDiffs = mutableListOf<Long>()
        val hrDiffs = mutableListOf<Int>()

        for (i in 1 until recentRecords.size) {
            timeDiffs.add(recentRecords[i].timestamp - recentRecords[i-1].timestamp)
            hrDiffs.add(recentRecords[i].heartRate - recentRecords[i-1].heartRate)
        }

        // 计算平均变化率
        val avgTimeInterval = timeDiffs.average()
        val avgHrChange = hrDiffs.average()
        val changeRate = if (avgTimeInterval > 0) avgHrChange / avgTimeInterval else 0.0

        // 考虑用户响应延迟进行预测
        val predictionTime = avgResponseDelay + PREDICTION_WINDOW
        val predictedChange = (changeRate * predictionTime).roundToInt()

        return (currentHr + predictedChange).coerceIn(restingHr, maxHr)
    }

    /**
     * 确定控制阶段
     */
    private fun determineControlPhase(
        currentDeviation: Int,
        predictedDeviation: Int
    ): ControlPhase {
        val absCurrentDev = abs(currentDeviation)
        val absPredictedDev = abs(predictedDeviation)
        val maxDeviation = max(absCurrentDev, absPredictedDev)

        return when {
            maxDeviation > FAST_APPROACH_THRESHOLD -> {
                consecutiveStableCount = 0
                ControlPhase.APPROACHING
            }
            maxDeviation > FINE_TUNE_THRESHOLD -> {
                consecutiveStableCount = 0
                ControlPhase.FINE_TUNING
            }
            else -> {
                consecutiveStableCount++
                if (consecutiveStableCount >= STABLE_COUNT_THRESHOLD) {
                    ControlPhase.MAINTAINING
                } else {
                    ControlPhase.FINE_TUNING
                }
            }
        }
    }

    /**
     * 计算智能调整间隔
     */
    private fun calculateAdjustmentInterval(heartRate: Int, phase: ControlPhase): Long {
        // 基础间隔（毫秒）
        val baseInterval = when (phase) {
            ControlPhase.APPROACHING -> 8000L   // 8秒 - 快速响应
            ControlPhase.FINE_TUNING -> 12000L  // 12秒 - 中等响应
            ControlPhase.MAINTAINING -> 20000L  // 20秒 - 缓慢响应
        }

        // 根据心率变化速度调整
        val hrChangeRate = calculateHeartRateChangeRate()
        val speedFactor = when {
            hrChangeRate > 2.0 -> 0.7  // 快速变化，缩短间隔
            hrChangeRate > 1.0 -> 0.85 // 中等变化
            hrChangeRate > 0.5 -> 1.0  // 正常变化
            else -> 1.3               // 缓慢变化，延长间隔
        }

        // 根据用户体能水平调整
        val fitnessAdjustment = (2.0 - userFitnessLevel).coerceIn(0.5, 1.5)

        return (baseInterval * speedFactor * fitnessAdjustment).toLong()
    }

    /**
     * 计算阻力调整量
     */
    private fun calculateResistanceAdjustment(
        currentDeviation: Int,
        predictedDeviation: Int,
        phase: ControlPhase,
        currentHr: Int
    ): Int {

        // 安全检查 - 心率过高时强制降低阻力
        if (currentHr > maxHr * 0.95) {
            return -3
        }

        // 使用预测偏差作为主要调整依据
        val targetDeviation = predictedDeviation
        val absDeviation = abs(targetDeviation)

        if (absDeviation <= 2) return 0 // 在可接受范围内

        // 基础调整量
        val baseAdjustment = when (phase) {
            ControlPhase.APPROACHING -> {
                when {
                    absDeviation > 30 -> 4
                    absDeviation > 20 -> 3
                    absDeviation > 10 -> 2
                    else -> 1
                }
            }
            ControlPhase.FINE_TUNING -> {
                when {
                    absDeviation > 15 -> 2
                    absDeviation > 8 -> 1
                    else -> 0
                }
            }
            ControlPhase.MAINTAINING -> {
                when {
                    absDeviation > 10 -> 1
                    else -> 0
                }
            }
        }

        // 根据用户响应率调整
        val responseAdjustment = (baseAdjustment / avgResponseRate).roundToInt()
            .coerceIn(0, baseAdjustment + 1)

        // 确定调整方向
        return if (targetDeviation > 0) -responseAdjustment else responseAdjustment
    }

    /**
     * 计算心率变化率
     */
    private fun calculateHeartRateChangeRate(): Double {
        if (heartRateHistory.size < 2) return 0.0

        val recent = heartRateHistory.takeLast(5)
        val changes = mutableListOf<Double>()

        for (i in 1 until recent.size) {
            val timeDiff = (recent[i].timestamp - recent[i-1].timestamp) / 1000.0
            val hrDiff = abs(recent[i].heartRate - recent[i-1].heartRate)
            if (timeDiff > 0) {
                changes.add(hrDiff / timeDiff)
            }
        }

        return if (changes.isNotEmpty()) changes.average() else 0.0
    }

    /**
     * 更新用户响应模式
     */
    private fun updateUserResponsePattern() {
        if (resistanceHistory.size < MIN_LEARNING_SAMPLES) return

        // 分析阻力调整后的心率响应
        val responses = resistanceHistory.mapNotNull { record ->
            record.responseTime?.let { responseTime ->
                record.responseHr?.let { responseHr ->
                    val hrChange = abs(responseHr - record.previousHr)
                    val timeDelay = responseTime / 1000.0
                    Pair(timeDelay, hrChange)
                }
            }
        }

        if (responses.isNotEmpty()) {
            avgResponseDelay = responses.map { it.first }.average()

            // 计算用户体能水平（基于心率恢复速度）
            val recoveryRates = responses.filter { it.second > 0 }
                .map { it.second / it.first }

            if (recoveryRates.isNotEmpty()) {
                val avgRecoveryRate = recoveryRates.average()
                userFitnessLevel = (avgRecoveryRate / 2.0).coerceIn(0.5, 2.0)
            }
        }
    }

    /**
     * 计算决策置信度
     */
    private fun calculateConfidence(deviation: Int, phase: ControlPhase): Double {
        val absDeviation = abs(deviation)
        val historySize = heartRateHistory.size

        // 基于历史数据量的置信度
        val historyConfidence = (historySize.toDouble() / MAX_HISTORY_SIZE).coerceAtMost(1.0)

        // 基于偏差程度的置信度
        val deviationConfidence = when (phase) {
            ControlPhase.APPROACHING -> if (absDeviation > 15) 0.9 else 0.7
            ControlPhase.FINE_TUNING -> if (absDeviation in 5..15) 0.8 else 0.6
            ControlPhase.MAINTAINING -> if (absDeviation < 5) 0.9 else 0.5
        }

        return (historyConfidence * 0.3 + deviationConfidence * 0.7)
    }

    /**
     * 记录心率数据
     */
    private fun recordHeartRate(timestamp: Long, heartRate: Int, resistance: Int) {
        heartRateHistory.add(HeartRateRecord(timestamp, heartRate, resistance))

        // 限制历史数据大小
        if (heartRateHistory.size > MAX_HISTORY_SIZE) {
            heartRateHistory.removeAt(0)
        }

        // 更新阻力调整的响应数据
        updateResistanceResponse(timestamp, heartRate)
    }

    /**
     * 记录阻力调整
     */
    private fun recordResistanceAdjustment(timestamp: Long, resistance: Int, previousHr: Int) {
        resistanceHistory.add(ResistanceRecord(timestamp, resistance, previousHr))

        if (resistanceHistory.size > MAX_HISTORY_SIZE) {
            resistanceHistory.removeAt(0)
        }
    }

    /**
     * 更新阻力调整的响应数据
     */
    private fun updateResistanceResponse(timestamp: Long, currentHr: Int) {
        // 查找最近未完成响应记录的阻力调整
        val recentAdjustment = resistanceHistory.findLast {
            it.responseHr == null && timestamp - it.timestamp < 60000 // 60秒内
        }

        recentAdjustment?.let { adjustment ->
            val index = resistanceHistory.indexOf(adjustment)
            if (index >= 0) {
                resistanceHistory[index] = adjustment.copy(
                    responseHr = currentHr,
                    responseTime = timestamp - adjustment.timestamp
                )
            }
        }
    }

    /**
     * 生成决策原因说明
     */
    private fun generateReasonString(
        currentDeviation: Int,
        predictedDeviation: Int,
        phase: ControlPhase
    ): String {
        val phaseStr = when (phase) {
            ControlPhase.APPROACHING -> "快速接近"
            ControlPhase.FINE_TUNING -> "精细调整"
            ControlPhase.MAINTAINING -> "维持稳定"
        }

        return "阶段: $phaseStr, 当前偏差: $currentDeviation, 预测偏差: $predictedDeviation"
    }

    /**
     * 获取算法状态信息
     */
    fun getAlgorithmStatus(): Map<String, Any> {
        return mapOf(
            "currentPhase" to currentPhase,
            "avgResponseDelay" to avgResponseDelay,
            "userFitnessLevel" to userFitnessLevel,
            "historySize" to heartRateHistory.size,
            "consecutiveStableCount" to consecutiveStableCount
        )
    }
}