package z.bike

/**
 * 增强版心率控制算法
 *
 * 新增功能：
 * 1. 热身阶段优化 - 渐进式热身
 * 2. 疲劳度检测 - 实时计算并调整目标
 * 3. 多种运动模式 - 减脂/有氧/HIIT/耐力/康复
 * 4. 训练数据导出 - 完整的训练过程记录
 * 5. 改进的用户学习机制 - 更快速、更准确的个性化
 *
 * @Author Enhanced
 * @Date 2025
 */
class EnhancedBikeAlgorithm {

    // ============================================
    // 1. 运动模式定义
    // ============================================
    enum class TrainingMode(
        val displayName: String,
        val description: String,
        val defaultTargetRange: Pair<Double, Double>,  // 默认目标心率范围（相对于最大心率）
        val warmUpDuration: Int,                        // 热身时长（秒）
        val warmUpTargetRatio: Double,                  // 热身目标心率比例
        val adjustConservativeness: Double,             // 调整保守度（越大越保守）
        val fatigueSensitivity: Double                  // 疲劳敏感度（0-1）
    ) {
        FAT_LOSS("减脂模式", "长时间低强度，最佳燃脂区间",
            Pair(0.6, 0.7), 300, 0.5, 1.2, 0.3),

        CARDIO("有氧模式", "提升心肺功能，中等强度",
            Pair(0.7, 0.8), 240, 0.6, 1.0, 0.4),

        HIIT("HIIT模式", "高强度间歇，快速燃脂",
            Pair(0.8, 0.9), 180, 0.7, 0.6, 0.6),

        ENDURANCE("耐力模式", "长距离稳定输出",
            Pair(0.65, 0.75), 360, 0.55, 1.3, 0.5),

        RECOVERY("康复模式", "低强度恢复训练",
            Pair(0.5, 0.6), 420, 0.45, 1.5, 0.2),

        CUSTOM("自定义模式", "自定义参数",
            Pair(0.6, 0.8), 300, 0.5, 1.0, 0.4)
    }

    // ============================================
    // 2. 训练阶段定义
    // ============================================
    enum class TrainingPhase(val displayName: String) {
        WARMUP("热身阶段"),
        RAMP_UP("快速提升阶段"),
        FINE_TUNE("精细调整阶段"),
        MAINTAIN("维持阶段"),
        COOL_DOWN("放松阶段"),
        FATIGUE_COMPENSATION("疲劳补偿阶段")
    }

    // ============================================
    // 3. 训练数据记录类
    // ============================================
    data class TrainingSnapshot(
        val timestamp: Long,
        val duration: Long,
        val heartRate: Int,
        val resistance: Int,
        val phase: TrainingPhase,
        val fatigueLevel: Double,
        val targetHrLower: Int,
        val targetHrUpper: Int,
        val mode: TrainingMode
    )

    data class TrainingSession(
        val sessionId: String,
        val startTime: Long,
        var endTime: Long = 0,
        val mode: TrainingMode,
        val maxHr: Int,
        val targetHrLower: Int,
        val targetHrUpper: Int,
        val snapshots: MutableList<TrainingSnapshot> = mutableListOf(),
        var totalAdjustments: Int = 0,
        var avgHeartRate: Double = 0.0,
        var timeInTargetZone: Long = 0L,
        var maxFatigueLevel: Double = 0.0
    ) {
        fun exportToJson(): String {
            val sb = StringBuilder()
            sb.append("{\n")
            sb.append("  \"sessionId\": \"$sessionId\",\n")
            sb.append("  \"startTime\": $startTime,\n")
            sb.append("  \"endTime\": $endTime,\n")
            sb.append("  \"mode\": \"${mode.displayName}\",\n")
            sb.append("  \"maxHr\": $maxHr,\n")
            sb.append("  \"targetHrLower\": $targetHrLower,\n")
            sb.append("  \"targetHrUpper\": $targetHrUpper,\n")
            sb.append("  \"totalAdjustments\": $totalAdjustments,\n")
            sb.append("  \"avgHeartRate\": ${"%.1f".format(avgHeartRate)},\n")
            sb.append("  \"timeInTargetZone\": $timeInTargetZone,\n")
            sb.append("  \"maxFatigueLevel\": ${"%.2f".format(maxFatigueLevel)},\n")
            sb.append("  \"snapshots\": [\n")
            snapshots.forEachIndexed { index, snapshot ->
                sb.append("    {\n")
                sb.append("      \"timestamp\": ${snapshot.timestamp},\n")
                sb.append("      \"duration\": ${snapshot.duration},\n")
                sb.append("      \"heartRate\": ${snapshot.heartRate},\n")
                sb.append("      \"resistance\": ${snapshot.resistance},\n")
                sb.append("      \"phase\": \"${snapshot.phase.displayName}\",\n")
                sb.append("      \"fatigueLevel\": ${"%.2f".format(snapshot.fatigueLevel)},\n")
                sb.append("      \"targetHrLower\": ${snapshot.targetHrLower},\n")
                sb.append("      \"targetHrUpper\": ${snapshot.targetHrUpper}\n")
                sb.append("    }")
                if (index < snapshots.size - 1) sb.append(",")
                sb.append("\n")
            }
            sb.append("  ]\n")
            sb.append("}\n")
            return sb.toString()
        }

        fun exportToCsv(): String {
            val sb = StringBuilder()
            sb.append("timestamp,duration,heartRate,resistance,phase,fatigueLevel,targetHrLower,targetHrUpper,mode\n")
            snapshots.forEach { snapshot ->
                sb.append("${snapshot.timestamp},${snapshot.duration},${snapshot.heartRate},")
                sb.append("${snapshot.resistance},${snapshot.phase.displayName},")
                sb.append("${"%.2f".format(snapshot.fatigueLevel)},${snapshot.targetHrLower},")
                sb.append("${snapshot.targetHrUpper},${snapshot.mode.displayName}\n")
            }
            return sb.toString()
        }
    }

    // ============================================
    // 4. 疲劳度计算类
    // ============================================
    data class FatigueMetrics(
        var cumulativeHeartRateStress: Double = 0.0,  // 累积心率压力
        var timeAboveThreshold: Long = 0L,              // 超出阈值的时间（秒）
        var hrVariabilityDecrease: Double = 0.0,        // 心率变异性下降
        var recoveryRate: Double = 1.0,                 // 恢复速率
        var overallFatigue: Double = 0.0                // 综合疲劳度 (0-1)
    )

    // ============================================
    // 5. 改进的用户响应模型
    // ============================================
    data class EnhancedUserProfile(
        // 基础响应参数
        var responseDelay: Double = 20.0,         // 响应延迟（秒）
        var responseSensitivity: Double = 1.0,    // 响应敏感度
        var stabilizationTime: Double = 45.0,     // 稳定时间（秒）

        // 新增：快速学习参数
        var learningSamples: Int = 0,             // 学习样本数
        var confidenceLevel: Double = 0.0,        // 置信度 (0-1)
        var lastCalibrationTime: Long = 0L,       // 上次校准时间

        // 新增：体能相关参数
        var fitnessLevel: Double = 1.0,           // 体能水平 (0.5-2.0)
        var recoveryAbility: Double = 1.0,        // 恢复能力 (0.5-2.0)
        var enduranceRating: Double = 1.0,        // 耐力评级 (0.5-2.0)

        // 新增：个性化心率特征
        var restingHr: Int = 60,                  // 静息心率
        var maxHr: Int = 200,                     // 最大心率
        var hrReserve: Int = 0,                   // 心率储备

        // 新增：历史表现
        var totalTrainingTime: Long = 0L,         // 总训练时间（秒）
        var sessionsCompleted: Int = 0,           // 完成训练次数
        var avgTargetHitRate: Double = 0.0        // 平均目标达成率
    ) {
        fun calculateConfidence(): Double {
            // 样本数越多，置信度越高
            val sampleConfidence = (learningSamples.toDouble() / 50.0).coerceIn(0.0, 1.0)

            // 训练次数越多，置信度越高
            val sessionConfidence = (sessionsCompleted.toDouble() / 20.0).coerceIn(0.0, 1.0)

            // 综合置信度
            return (sampleConfidence * 0.7 + sessionConfidence * 0.3).coerceIn(0.0, 1.0)
        }
    }

    // ============================================
    // 成员变量
    // ============================================
    private var currentMode: TrainingMode = TrainingMode.CARDIO
    private var currentPhase: TrainingPhase = TrainingPhase.WARMUP
    private val userProfile = EnhancedUserProfile()
    private val fatigueMetrics = FatigueMetrics()
    private var currentSession: TrainingSession? = null

    // 心率参数
    private var maxHr: Int = 200
    private var targetHrLower: Int = 140
    private var targetHrUpper: Int = 160
    private var restingHr: Int = 60

    // 历史数据
    private val hrHistory = mutableListOf<Pair<Long, Int>>()
    private val resistanceHistory = mutableListOf<Pair<Long, Int>>()
    private val phaseHistory = mutableListOf<Pair<Long, TrainingPhase>>()

    // 控制状态
    private var lastAdjustmentTime: Long = 0
    private var phaseStartTime: Long = 0
    private var consecutiveInZoneCount: Int = 0
    private var lastPhaseChangeTime: Long = 0

    // 常量配置
    companion object {
        private const val HISTORY_SIZE = 50
        private const val MIN_ADJUST_INTERVAL = 5L
        private const val MAX_ADJUST_INTERVAL = 60L
        private const val WARMUP_RESISTANCE_START = 5
        private const val FATIGUE_THRESHOLD = 0.6
        private const val FATIGUE_COMPENSATION_RATIO = 0.85
    }

    // ============================================
    // 1. 初始化和参数设置
    // ============================================
    fun initialize(
        mode: TrainingMode,
        maxHr: Int,
        targetHrLower: Int,
        targetHrUpper: Int,
        restingHr: Int = 60
    ) {
        this.currentMode = mode
        this.maxHr = maxHr
        this.targetHrLower = targetHrLower
        this.targetHrUpper = targetHrUpper
        this.restingHr = restingHr

        // 更新用户档案
        userProfile.maxHr = maxHr
        userProfile.restingHr = restingHr
        userProfile.hrReserve = maxHr - restingHr

        // 创建新训练会话
        currentSession = TrainingSession(
            sessionId = "session_${System.currentTimeMillis()}",
            startTime = System.currentTimeMillis(),
            mode = mode,
            maxHr = maxHr,
            targetHrLower = targetHrLower,
            targetHrUpper = targetHrUpper
        )

        // 重置状态
        resetState()
    }

    private fun resetState() {
        hrHistory.clear()
        resistanceHistory.clear()
        phaseHistory.clear()
        fatigueMetrics.cumulativeHeartRateStress = 0.0
        fatigueMetrics.timeAboveThreshold = 0L
        fatigueMetrics.hrVariabilityDecrease = 0.0
        fatigueMetrics.recoveryRate = 1.0
        fatigueMetrics.overallFatigue = 0.0
        lastAdjustmentTime = 0
        phaseStartTime = 0
        consecutiveInZoneCount = 0
        lastPhaseChangeTime = 0
        currentPhase = TrainingPhase.WARMUP
    }

    // ============================================
    // 2. 主处理函数
    // ============================================
    fun processHeartRate(
        currentTime: Long,
        heartRate: Int,
        currentResistance: Int
    ): Int? {
        if (currentSession == null) return null

        val duration = (currentTime - currentSession!!.startTime) / 1000

        // 记录历史数据
        updateHistory(currentTime, heartRate, currentResistance)

        // 更新疲劳度
        updateFatigueMetrics(heartRate, duration)

        // 确定当前阶段
        updateTrainingPhase(heartRate, duration)

        // 记录快照
        recordSnapshot(currentTime, duration, heartRate, currentResistance)

        // 计算调整间隔
        val adjustInterval = calculateAdjustInterval()

        // 检查是否需要调整
        if (currentTime - lastAdjustmentTime < adjustInterval * 1000) {
            return null
        }

        lastAdjustmentTime = currentTime

        // 应用疲劳度补偿
        val adjustedTargets = applyFatigueCompensation()

        // 根据阶段计算阻力调整
        val newResistance = when (currentPhase) {
            TrainingPhase.WARMUP -> warmUpPhaseControl(heartRate, currentResistance, duration)
            TrainingPhase.RAMP_UP -> rampUpPhaseControl(heartRate, currentResistance, adjustedTargets)
            TrainingPhase.FINE_TUNE -> fineTunePhaseControl(heartRate, currentResistance, adjustedTargets)
            TrainingPhase.MAINTAIN -> maintainPhaseControl(heartRate, currentResistance, adjustedTargets)
            TrainingPhase.COOL_DOWN -> coolDownPhaseControl(heartRate, currentResistance)
            TrainingPhase.FATIGUE_COMPENSATION -> fatigueCompensationControl(heartRate, currentResistance, adjustedTargets)
        }

        if (newResistance != currentResistance) {
            currentSession!!.totalAdjustments++
        }

        return newResistance.coerceIn(1, 32)
    }

    // ============================================
    // 3. 热身阶段控制
    // ============================================
    private fun warmUpPhaseControl(hr: Int, resistance: Int, duration: Long): Int {
        val warmUpDuration = currentMode.warmUpDuration
        val progress = (duration.toDouble() / warmUpDuration).coerceIn(0.0, 1.0)

        // 计算热身阶段的目标心率（渐进式提升）
        val warmUpStartHr = restingHr + 20
        val warmUpEndHr = (targetHrLower * currentMode.warmUpTargetRatio).toInt()
        val currentTargetHr = warmUpStartHr + (warmUpEndHr - warmUpStartHr) * progress

        // 渐进式阻力增加
        val targetResistance = WARMUP_RESISTANCE_START + (15 - WARMUP_RESISTANCE_START) * progress

        return when {
            hr < currentTargetHr - 10 -> (targetResistance + 1).toInt().coerceAtMost(20)
            hr > currentTargetHr + 10 -> (targetResistance - 1).toInt().coerceAtLeast(3)
            else -> targetResistance.toInt()
        }
    }

    // ============================================
    // 4. 疲劳度计算和补偿
    // ============================================
    private fun updateFatigueMetrics(hr: Int, duration: Long) {
        // 计算心率压力（基于心率储备）
        val hrStress = (hr - restingHr).toDouble() / userProfile.hrReserve
        fatigueMetrics.cumulativeHeartRateStress += hrStress

        // 计算超出阈值的时间
        if (hr > targetHrUpper) {
            fatigueMetrics.timeAboveThreshold += 5  // 假设每5秒调用一次
        }

        // 计算综合疲劳度 (0-1)
        val stressFactor = (fatigueMetrics.cumulativeHeartRateStress / (duration / 60.0 + 1) / 100).coerceIn(0.0, 1.0)
        val timeFactor = (fatigueMetrics.timeAboveThreshold.toDouble() / (duration + 1) * 10).coerceIn(0.0, 1.0)
        val recoveryFactor = userProfile.recoveryAbility

        fatigueMetrics.overallFatigue = (stressFactor * 0.6 + timeFactor * 0.4) / recoveryFactor
        fatigueMetrics.overallFatigue = fatigueMetrics.overallFatigue.coerceIn(0.0, 1.0)

        // 更新会话最大疲劳度
        currentSession?.let {
            it.maxFatigueLevel = maxOf(it.maxFatigueLevel, fatigueMetrics.overallFatigue)
        }
    }

    private fun applyFatigueCompensation(): Pair<Int, Int> {
        var lower = targetHrLower
        var upper = targetHrUpper

        if (fatigueMetrics.overallFatigue > FATIGUE_THRESHOLD) {
            // 根据疲劳度降低目标
            val compensation = 1 - (fatigueMetrics.overallFatigue - FATIGUE_THRESHOLD) *
                (1 - FATIGUE_COMPENSATION_RATIO) * currentMode.fatigueSensitivity

            val range = upper - lower
            val center = (lower + upper) / 2

            // 缩小区间但保持中心
            lower = (center - range / 2 * compensation).toInt()
            upper = (center + range / 2 * compensation).toInt()
        }

        return Pair(lower, upper)
    }

    private fun fatigueCompensationControl(
        hr: Int,
        resistance: Int,
        targets: Pair<Int, Int>
    ): Int {
        val (lower, upper) = targets

        return when {
            hr > upper -> (resistance * 0.85).toInt().coerceAtLeast(1)
            hr < lower -> (resistance * 1.05).toInt().coerceAtMost(32)
            else -> resistance
        }
    }

    // ============================================
    // 5. 训练阶段更新
    // ============================================
    private fun updateTrainingPhase(hr: Int, duration: Long) {
        val warmUpDuration = currentMode.warmUpDuration

        currentPhase = when {
            // 热身阶段
            duration < warmUpDuration -> TrainingPhase.WARMUP

            // 疲劳补偿优先
            fatigueMetrics.overallFatigue > FATIGUE_THRESHOLD -> TrainingPhase.FATIGUE_COMPENSATION

            // 快速接近阶段
            hr < targetHrLower - 15 -> TrainingPhase.RAMP_UP

            // 精细调整阶段
            hr !in (targetHrLower - 5)..(targetHrUpper + 5) -> TrainingPhase.FINE_TUNE

            // 维持阶段
            else -> TrainingPhase.MAINTAIN
        }

        // 记录阶段变化
        if (phaseHistory.isEmpty() || phaseHistory.last().second != currentPhase) {
            phaseStartTime = duration
            phaseHistory.add(Pair(duration, currentPhase))
            lastPhaseChangeTime = duration
        }
    }

    // ============================================
    // 6. 阶段控制函数
    // ============================================
    private fun rampUpPhaseControl(
        hr: Int,
        resistance: Int,
        targets: Pair<Int, Int>
    ): Int {
        val (lower, upper) = targets
        val hrTrend = calculateHrTrend()

        return when {
            // 心率上升过快，减缓阻力增加
            hrTrend > 10 -> resistance + 1

            // 心率上升正常，按模式调整
            hr < lower - 30 -> (resistance + 3 * currentMode.adjustConservativeness).toInt()
            hr < lower - 20 -> (resistance + 2 * currentMode.adjustConservativeness).toInt()
            hr < lower - 10 -> resistance + 1

            // 接近目标，减缓
            else -> resistance
        }.coerceIn(1, 32)
    }

    private fun fineTunePhaseControl(
        hr: Int,
        resistance: Int,
        targets: Pair<Int, Int>
    ): Int {
        val (lower, upper) = targets
        val hrTrend = calculateHrTrend()

        return when {
            hr > upper + 5 -> (resistance - 2).coerceAtLeast(1)
            hr > upper -> resistance - 1
            hr < lower - 5 -> resistance + 1
            hr < lower - 10 -> resistance + 2
            else -> {
                // 在区间内，根据趋势微调
                when {
                    hrTrend > 5 && hr > (lower + upper) / 2 -> resistance - 1
                    hrTrend < -5 && hr < (lower + upper) / 2 -> resistance + 1
                    else -> resistance
                }
            }
        }.coerceIn(1, 32)
    }

    private fun maintainPhaseControl(
        hr: Int,
        resistance: Int,
        targets: Pair<Int, Int>
    ): Int {
        val (lower, upper) = targets
        val hrTrend = calculateHrTrend()
        val center = (lower + upper) / 2

        return when {
            // 接近上限
            hr > upper - 5 -> {
                when {
                    hrTrend > 3 -> resistance - 2
                    hrTrend > 0 -> resistance - 1
                    else -> resistance
                }
            }

            // 接近下限
            hr < lower + 5 -> {
                when {
                    hrTrend < -3 -> resistance + 2
                    hrTrend < 0 -> resistance + 1
                    else -> resistance
                }
            }

            // 在区间中部，根据趋势微调
            else -> {
                when {
                    hr > center && hrTrend > 2 -> resistance - 1
                    hr < center && hrTrend < -2 -> resistance + 1
                    else -> resistance
                }
            }
        }.coerceIn(1, 32)
    }

    private fun coolDownPhaseControl(hr: Int, resistance: Int): Int {
        // 放松阶段，逐渐降低阻力
        return (resistance * 0.9).toInt().coerceAtLeast(3)
    }

    // ============================================
    // 7. 改进的用户学习机制
    // ============================================
    private fun updateUserProfile() {
        if (hrHistory.size < 5 || resistanceHistory.size < 5) return

        // 计算响应延迟
        val responseDelays = mutableListOf<Long>()
        for (i in 1 until hrHistory.size) {
            val hrChange = hrHistory[i].second - hrHistory[i - 1].second
            val timeDiff = hrHistory[i].first - hrHistory[i - 1].first

            // 查找对应的阻力变化
            val resistanceChange = findResistanceChangeAfter(hrHistory[i - 1].first)
            if (resistanceChange != null && hrChange != 0) {
                val delay = resistanceChange.first - hrHistory[i - 1].first
                responseDelays.add(delay / 1000)  // 转换为秒
            }
        }

        if (responseDelays.isNotEmpty()) {
            val avgDelay = responseDelays.average()
            // 指数加权移动平均
            userProfile.responseDelay = userProfile.responseDelay * 0.7 + avgDelay * 0.3
        }

        // 计算响应敏感度
        val sensitivities = mutableListOf<Double>()
        for (i in 1 until resistanceHistory.size) {
            val resChange = resistanceHistory[i].second - resistanceHistory[i - 1].second
            if (resChange != 0) {
                val hrAfterResistance = findHrAfter(resistanceHistory[i].first)
                val hrBeforeResistance = findHrAt(resistanceHistory[i].first - 2000)  // 2秒前
                if (hrAfterResistance != null && hrBeforeResistance != null) {
                    val hrChange = (hrAfterResistance - hrBeforeResistance).toDouble()
                    sensitivities.add(hrChange / resChange)
                }
            }
        }

        if (sensitivities.isNotEmpty()) {
            val avgSensitivity = sensitivities.average()
            userProfile.responseSensitivity = userProfile.responseSensitivity * 0.8 + avgSensitivity * 0.2
        }

        // 更新学习样本数
        userProfile.learningSamples++
        userProfile.confidenceLevel = userProfile.calculateConfidence()
    }

    private fun findResistanceChangeAfter(time: Long): Pair<Long, Int>? {
        return resistanceHistory.firstOrNull { it.first > time }
    }

    private fun findHrAfter(time: Long): Int? {
        return hrHistory.firstOrNull { it.first > time }?.second
    }

    private fun findHrAt(time: Long): Int? {
        return hrHistory.firstOrNull { abs(it.first - time) < 1000 }?.second
    }

    private fun abs(value: Long): Long = if (value < 0) -value else value

    // ============================================
    // 8. 辅助函数
    // ============================================
    private fun updateHistory(time: Long, hr: Int, resistance: Int) {
        hrHistory.add(Pair(time, hr))
        resistanceHistory.add(Pair(time, resistance))

        if (hrHistory.size > HISTORY_SIZE) {
            hrHistory.removeAt(0)
        }
        if (resistanceHistory.size > HISTORY_SIZE) {
            resistanceHistory.removeAt(0)
        }

        // 定期更新用户档案
        if (hrHistory.size % 10 == 0) {
            updateUserProfile()
        }
    }

    private fun recordSnapshot(time: Long, duration: Long, hr: Int, resistance: Int) {
        val snapshot = TrainingSnapshot(
            timestamp = time,
            duration = duration,
            heartRate = hr,
            resistance = resistance,
            phase = currentPhase,
            fatigueLevel = fatigueMetrics.overallFatigue,
            targetHrLower = targetHrLower,
            targetHrUpper = targetHrUpper,
            mode = currentMode
        )

        currentSession?.snapshots?.add(snapshot)

        // 限制快照数量
        if (currentSession?.snapshots?.size ?: 0 > 1000) {
            currentSession?.snapshots?.removeAt(0)
        }
    }

    private fun calculateHrTrend(): Double {
        if (hrHistory.size < 3) return 0.0

        val recent = hrHistory.takeLast(minOf(10, hrHistory.size))
        if (recent.size < 3) return 0.0

        // 计算线性回归斜率
        var sumX = 0.0
        var sumY = 0.0
        var sumXY = 0.0
        var sumX2 = 0.0

        recent.forEach { (time, hrValue) ->
            val timeInMinutes = time / 60000.0
            sumX += timeInMinutes
            sumY += hrValue.toDouble()
            sumXY += timeInMinutes * hrValue.toDouble()
            sumX2 += timeInMinutes * timeInMinutes
        }

        val n = recent.size.toDouble()
        val denominator = n * sumX2 - sumX * sumX
        val slope = if (kotlin.math.abs(denominator) > 0.0001) {
            (n * sumXY - sumX * sumY) / denominator
        } else {
            0.0
        }

        return slope.coerceIn(-30.0, 30.0)
    }

    private fun calculateAdjustInterval(): Long {
        return when (currentPhase) {
            TrainingPhase.WARMUP -> 15L
            TrainingPhase.RAMP_UP -> 10L
            TrainingPhase.FINE_TUNE -> 20L
            TrainingPhase.MAINTAIN -> 30L
            TrainingPhase.COOL_DOWN -> 20L
            TrainingPhase.FATIGUE_COMPENSATION -> 15L
        }
    }

    // ============================================
    // 9. 数据导出和状态查询
    // ============================================
    fun getCurrentSession(): TrainingSession? = currentSession

    fun getSessionDataJson(): String? {
        return currentSession?.exportToJson()
    }

    fun getSessionDataCsv(): String? {
        return currentSession?.exportToCsv()
    }

    fun getCurrentPhase(): TrainingPhase = currentPhase

    fun getFatigueLevel(): Double = fatigueMetrics.overallFatigue

    fun getUserProfile(): EnhancedUserProfile = userProfile

    fun endSession() {
        currentSession?.let { session ->
            session.endTime = System.currentTimeMillis()

            // 计算统计数据
            if (session.snapshots.isNotEmpty()) {
                session.avgHeartRate = session.snapshots.map { it.heartRate }.average()

                session.timeInTargetZone = session.snapshots.count { snapshot ->
                    snapshot.heartRate in session.targetHrLower..session.targetHrUpper
                } * 5L  // 假设每5秒一个快照

                // 保存用户历史
                userProfile.totalTrainingTime += (session.endTime - session.startTime) / 1000
                userProfile.sessionsCompleted++
            }
        }
    }

    // 快速学习：从历史会话中学习
    fun learnFromHistory(sessions: List<TrainingSession>) {
        if (sessions.isEmpty()) return

        // 计算平均表现
        val avgHitRate = sessions.map { session ->
            val inZone = session.snapshots.count { snapshot ->
                snapshot.heartRate in session.targetHrLower..session.targetHrUpper
            }
            inZone.toDouble() / session.snapshots.size
        }.average()

        userProfile.avgTargetHitRate = avgHitRate

        // 根据表现调整敏感度
        userProfile.responseSensitivity = when {
            avgHitRate > 0.8 -> userProfile.responseSensitivity * 1.1  // 表现好，增加敏感度
            avgHitRate < 0.6 -> userProfile.responseSensitivity * 0.9  // 表现差，降低敏感度
            else -> userProfile.responseSensitivity
        }.coerceIn(0.5, 2.0)

        // 更新置信度
        userProfile.confidenceLevel = userProfile.calculateConfidence()
    }
}
