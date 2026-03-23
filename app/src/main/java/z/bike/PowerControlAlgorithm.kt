package z.bike

/**
 * 恒功率控制算法
 *
 * 功能特性：
 * 1. 恒功率控制 - 以功率（瓦特）为控制目标
 * 2. 功率-阻力转换模型 - 智能估算所需阻力
 * 3. 功率趋势预测 - 提前调整维持稳定
 * 4. 功率区间训练 - 支持分段功率训练
 * 5. 与心率控制双模式 - 可切换或同时监控
 *
 * @Author Enhanced
 * @Date 2025
 */

// 数学辅助函数
private fun pow(base: Double, exp: Double): Double = java.lang.Math.pow(base, exp)
private fun abs(value: Double): Double = kotlin.math.abs(value)
private fun abs(value: Int): Int = kotlin.math.abs(value)
class PowerControlAlgorithm {

    // ============================================
    // 1. 控制模式定义
    // ============================================
    enum class ControlMode(val displayName: String) {
        HEART_RATE("恒心率模式"),
        POWER("恒功率模式"),
        DUAL("双模式监控")
    }

    // ============================================
    // 2. 功率训练模式
    // ============================================
    enum class PowerMode(
        val displayName: String,
        val description: String,
        val powerRange: Pair<Int, Int>,           // 功率范围（瓦特）
        val cadenceRange: Pair<Int, Int>,         // 踏频范围（rpm）
        val warmUpDuration: Int,                  // 热身时长（秒）
        val warmUpPowerRatio: Double,             // 热身功率比例
        val adjustSensitivity: Double             // 调整敏感度
    ) {
        ENDURANCE("耐力功率", "长时间稳定功率输出",
            Pair(100, 200), Pair(80, 100), 300, 0.5, 1.0),

        SWEET_SPOT("甜区功率", "阈值附近训练",
            Pair(180, 280), Pair(85, 95), 240, 0.6, 1.2),

        THRESHOLD("阈值功率", "接近功能性阈值功率",
            Pair(220, 320), Pair(90, 100), 180, 0.7, 1.5),

        VO2_MAX("VO2max", "最大摄氧量训练",
            Pair(300, 450), Pair(95, 110), 120, 0.8, 2.0),

        SPRINT("冲刺功率", "短时间爆发",
            Pair(400, 800), Pair(100, 130), 90, 0.9, 2.5),

        RECOVERY_POWER("恢复功率", "主动恢复",
            Pair(50, 100), Pair(70, 90), 360, 0.4, 0.8),

        CUSTOM_POWER("自定义功率", "自定义功率参数",
            Pair(100, 300), Pair(80, 100), 300, 0.5, 1.0)
    }

    // ============================================
    // 3. 训练数据类
    // ============================================
    data class PowerSnapshot(
        val timestamp: Long,
        val duration: Long,
        val heartRate: Int,
        val power: Int,                    // 当前功率（瓦特）
        val cadence: Int,                  // 踏频（rpm）
        val resistance: Int,
        val phase: TrainingPhase,
        val targetPower: Int,              // 目标功率
        val powerDeviation: Double,        // 功率偏差百分比
        val mode: PowerMode
    )

    data class PowerTrainingSession(
        val sessionId: String,
        val startTime: Long,
        var endTime: Long = 0,
        val controlMode: ControlMode,
        val powerMode: PowerMode,
        val targetPower: Int,
        val powerTolerance: Int,           // 功率容差（±瓦特）
        val maxHr: Int = 200,
        val targetHrLower: Int = 0,
        val targetHrUpper: Int = 0,
        val snapshots: MutableList<PowerSnapshot> = mutableListOf(),
        var totalAdjustments: Int = 0,
        var avgPower: Double = 0.0,
        var avgHeartRate: Double = 0.0,
        var avgCadence: Double = 0.0,
        var timeInPowerZone: Long = 0L,
        var normalizedPower: Double = 0.0, // 标准化功率
        var trainingStressScore: Double = 0.0 // 训练压力评分（TSS）
    ) {
        fun exportToJson(): String {
            val sb = StringBuilder()
            sb.append("{\n")
            sb.append("  \"sessionId\": \"$sessionId\",\n")
            sb.append("  \"startTime\": $startTime,\n")
            sb.append("  \"endTime\": $endTime,\n")
            sb.append("  \"controlMode\": \"${controlMode.displayName}\",\n")
            sb.append("  \"powerMode\": \"${powerMode.displayName}\",\n")
            sb.append("  \"targetPower\": $targetPower,\n")
            sb.append("  \"powerTolerance\": $powerTolerance,\n")
            sb.append("  \"totalAdjustments\": $totalAdjustments,\n")
            sb.append("  \"avgPower\": ${"%.1f".format(avgPower)},\n")
            sb.append("  \"avgHeartRate\": ${"%.1f".format(avgHeartRate)},\n")
            sb.append("  \"avgCadence\": ${"%.1f".format(avgCadence)},\n")
            sb.append("  \"timeInPowerZone\": $timeInPowerZone,\n")
            sb.append("  \"normalizedPower\": ${"%.1f".format(normalizedPower)},\n")
            sb.append("  \"trainingStressScore\": ${"%.1f".format(trainingStressScore)},\n")
            sb.append("  \"snapshots\": [\n")
            snapshots.forEachIndexed { index, snapshot ->
                sb.append("    {\n")
                sb.append("      \"timestamp\": ${snapshot.timestamp},\n")
                sb.append("      \"duration\": ${snapshot.duration},\n")
                sb.append("      \"heartRate\": ${snapshot.heartRate},\n")
                sb.append("      \"power\": ${snapshot.power},\n")
                sb.append("      \"cadence\": ${snapshot.cadence},\n")
                sb.append("      \"resistance\": ${snapshot.resistance},\n")
                sb.append("      \"phase\": \"${snapshot.phase.displayName}\",\n")
                sb.append("      \"targetPower\": ${snapshot.targetPower},\n")
                sb.append("      \"powerDeviation\": ${"%.2f".format(snapshot.powerDeviation)}\n")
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
            sb.append("timestamp,duration,heartRate,power,cadence,resistance,phase,targetPower,powerDeviation,mode\n")
            snapshots.forEach { snapshot ->
                sb.append("${snapshot.timestamp},${snapshot.duration},${snapshot.heartRate},")
                sb.append("${snapshot.power},${snapshot.cadence},${snapshot.resistance},")
                sb.append("${snapshot.phase.displayName},${snapshot.targetPower},")
                sb.append("${"%.2f".format(snapshot.powerDeviation)},${snapshot.mode.displayName}\n")
            }
            return sb.toString()
        }
    }

    // ============================================
    // 4. 训练阶段
    // ============================================
    enum class TrainingPhase(val displayName: String) {
        WARMUP("热身阶段"),
        RAMP_UP("功率提升阶段"),
        STABILIZE("稳定阶段"),
        MAINTAIN("维持阶段"),
        INTERVAL_HIGH("间歇高强度"),
        INTERVAL_LOW("间歇低强度"),
        COOL_DOWN("放松阶段")
    }

    // ============================================
    // 5. 功率-阻力转换模型
    // ============================================
    data class PowerResistanceModel(
        var cadenceFactor: Double = 1.0,       // 踏频影响系数
        var fitnessFactor: Double = 1.0,        // 体能影响系数
        var driftFactor: Double = 1.0           // 功率漂移系数
    ) {
        /**
         * 根据目标功率和踏频估算所需阻力
         * 公式：功率 = 阻力 × 踏频 × 系数
         */
        fun estimateResistance(targetPower: Int, cadence: Int): Int {
            // 基础计算
            val baseResistance = targetPower.toDouble() / (cadence * cadenceFactor)

            // 应用体能系数
            val adjustedResistance = baseResistance / fitnessFactor

            // 转换为阻力等级（1-32）
            val resistanceLevel = (adjustedResistance / 10).coerceIn(1.0, 32.0)

            return resistanceLevel.toInt()
        }

        /**
         * 根据当前阻力和踏频估算功率
         */
        fun estimatePower(resistance: Int, cadence: Int): Int {
            val power = resistance * 10 * cadence * cadenceFactor * fitnessFactor
            return power.toInt().coerceAtLeast(0)
        }

        /**
         * 学习和更新模型参数
         */
        fun learnFromData(actualPower: Int, resistance: Int, cadence: Int) {
            if (cadence <= 0) return

            // 计算实际系数
            val actualFactor = actualPower.toDouble() / (resistance * cadence)

            // 指数加权移动平均更新
            val learningRate = 0.1
            cadenceFactor = cadenceFactor * (1 - learningRate) + actualFactor * learningRate
        }
    }

    // ============================================
    // 6. 成员变量
    // ============================================
    private var controlMode: ControlMode = ControlMode.POWER
    private var powerMode: PowerMode = PowerMode.ENDURANCE
    private var currentPhase: TrainingPhase = TrainingPhase.WARMUP
    private val powerModel = PowerResistanceModel()

    private var currentSession: PowerTrainingSession? = null

    // 目标参数
    private var targetPower: Int = 150
    private var powerTolerance: Int = 10      // ±10瓦特
    private var targetHrLower: Int = 0
    private var targetHrUpper: Int = 0
    private var maxHr: Int = 200

    // 历史数据
    private val powerHistory = mutableListOf<Pair<Long, Int>>()     // (时间, 功率)
    private val cadenceHistory = mutableListOf<Pair<Long, Int>>()   // (时间, 踏频)
    private val hrHistory = mutableListOf<Pair<Long, Int>>()        // (时间, 心率)
    private val resistanceHistory = mutableListOf<Pair<Long, Int>>() // (时间, 阻力)

    // 功率计算相关
    private var accumulatedPower = 0.0         // 累积功率（用于计算标准化功率）
    private var power4thPower = 0.0            // 功率的4次方累积

    // 控制状态
    private var lastAdjustmentTime: Long = 0
    private var intervalStartTime: Long = 0
    private var currentInterval = 0
    private val intervalPattern = mutableListOf<Int>() // 间歇模式（功率序列）

    // 常量配置
    companion object {
        private const val HISTORY_SIZE = 50
        private const val MIN_ADJUST_INTERVAL = 5L
        private const val MAX_ADJUST_INTERVAL = 30L
        private const val NP_SAMPLE_SIZE = 30     // 标准化功率采样窗口（秒）
    }

    // ============================================
    // 1. 初始化
    // ============================================
    fun initialize(
        controlMode: ControlMode,
        powerMode: PowerMode,
        targetPower: Int,
        powerTolerance: Int = 10,
        maxHr: Int = 200,
        targetHrLower: Int = 0,
        targetHrUpper: Int = 0
    ) {
        this.controlMode = controlMode
        this.powerMode = powerMode
        this.targetPower = targetPower.coerceIn(powerMode.powerRange.first, powerMode.powerRange.second)
        this.powerTolerance = powerTolerance
        this.maxHr = maxHr
        this.targetHrLower = targetHrLower
        this.targetHrUpper = targetHrUpper

        // 创建新训练会话
        currentSession = PowerTrainingSession(
            sessionId = "power_session_${System.currentTimeMillis()}",
            startTime = System.currentTimeMillis(),
            controlMode = controlMode,
            powerMode = powerMode,
            targetPower = this.targetPower,
            powerTolerance = this.powerTolerance,
            maxHr = maxHr,
            targetHrLower = targetHrLower,
            targetHrUpper = targetHrUpper
        )

        // 重置状态
        resetState()
    }

    /**
     * 设置间歇训练模式
     * @param pattern 功率序列（瓦特），例如 [200, 100, 200, 100] 表示2分钟高强度+1分钟低强度
     * @param intervalDuration 每个间歇的时长（秒）
     */
    fun setIntervals(pattern: List<Int>, intervalDuration: Int = 60) {
        intervalPattern.clear()
        intervalPattern.addAll(pattern)
        this.currentInterval = 0
        this.intervalStartTime = 0
    }

    private fun resetState() {
        powerHistory.clear()
        cadenceHistory.clear()
        hrHistory.clear()
        resistanceHistory.clear()
        accumulatedPower = 0.0
        power4thPower = 0.0
        lastAdjustmentTime = 0
        intervalStartTime = 0
        currentInterval = 0
        currentPhase = TrainingPhase.WARMUP
    }

    // ============================================
    // 2. 主处理函数
    // ============================================
    fun processTrainingData(
        currentTime: Long,
        heartRate: Int,
        power: Int,
        cadence: Int,
        currentResistance: Int
    ): Int? {
        if (currentSession == null) return null

        val duration = (currentTime - currentSession!!.startTime) / 1000

        // 记录历史数据
        updateHistory(currentTime, heartRate, power, cadence, currentResistance)

        // 学习功率-阻力模型
        powerModel.learnFromData(power, currentResistance, cadence)

        // 更新训练阶段
        updateTrainingPhase(duration, heartRate, power)

        // 记录快照
        recordSnapshot(currentTime, duration, heartRate, power, cadence, currentResistance)

        // 计算调整间隔
        val adjustInterval = calculateAdjustInterval()

        // 检查是否需要调整
        if (currentTime - lastAdjustmentTime < adjustInterval * 1000) {
            return null
        }

        lastAdjustmentTime = currentTime

        // 根据控制模式和阶段计算阻力调整
        val newResistance = when (controlMode) {
            ControlMode.POWER -> powerModeControl(power, cadence, currentResistance, duration)
            ControlMode.HEART_RATE -> heartRateModeControl(heartRate, currentResistance)
            ControlMode.DUAL -> dualModeControl(heartRate, power, cadence, currentResistance)
        }

        if (newResistance != currentResistance) {
            currentSession!!.totalAdjustments++
        }

        return newResistance.coerceIn(1, 32)
    }

    // ============================================
    // 3. 恒功率控制
    // ============================================
    private fun powerModeControl(
        power: Int,
        cadence: Int,
        resistance: Int,
        duration: Long
    ): Int {
        // 获取当前目标功率（考虑间歇训练）
        val currentTarget = getCurrentTargetPower(duration)

        // 计算功率偏差
        val powerError = power - currentTarget
        val powerDeviation = powerError.toDouble() / currentTarget

        // 功率趋势预测
        val powerTrend = calculatePowerTrend()
        val predictedPower = power + (powerTrend * 10).toInt() // 预测10秒后功率

        return when (currentPhase) {
            TrainingPhase.WARMUP -> warmUpPowerControl(power, cadence, resistance, duration)
            TrainingPhase.RAMP_UP -> rampUpPowerControl(power, resistance, currentTarget, predictedPower)
            TrainingPhase.STABILIZE -> stabilizePowerControl(power, resistance, currentTarget, predictedPower)
            TrainingPhase.MAINTAIN -> maintainPowerControl(power, resistance, currentTarget, predictedPower)
            TrainingPhase.INTERVAL_HIGH -> intervalHighControl(power, resistance)
            TrainingPhase.INTERVAL_LOW -> intervalLowControl(power, resistance)
            TrainingPhase.COOL_DOWN -> coolDownPowerControl(power, resistance)
        }
    }

    private fun warmUpPowerControl(power: Int, cadence: Int, resistance: Int, duration: Long): Int {
        val warmUpDuration = powerMode.warmUpDuration
        val progress = (duration.toDouble() / warmUpDuration).coerceIn(0.0, 1.0)

        // 渐进式功率提升
        val warmUpStartPower = 50
        val warmUpEndPower = (targetPower * powerMode.warmUpPowerRatio).toInt()
        val currentTargetPower = warmUpStartPower + (warmUpEndPower - warmUpStartPower) * progress

        // 根据踏频调整阻力
        val targetResistance = powerModel.estimateResistance(currentTargetPower.toInt(), cadence)

        return when {
            power < currentTargetPower - 20 -> targetResistance + 2
            power < currentTargetPower - 10 -> targetResistance + 1
            power > currentTargetPower + 20 -> (targetResistance * 0.9).toInt()
            power > currentTargetPower + 10 -> targetResistance - 1
            else -> targetResistance
        }.coerceIn(1, 32)
    }

    private fun rampUpPowerControl(power: Int, resistance: Int, target: Int, predicted: Int): Int {
        val powerTrend = calculatePowerTrend()

        return when {
            // 功率上升过快，减缓阻力增加
            powerTrend > 20 -> resistance + 1

            // 预测将超过目标
            predicted > target + 10 -> resistance

            // 低于目标，增加阻力
            power < target - 30 -> resistance + 3
            power < target - 20 -> resistance + 2
            power < target - 10 -> resistance + 1

            // 接近目标，微调
            else -> resistance
        }.coerceIn(1, 32)
    }

    private fun stabilizePowerControl(power: Int, resistance: Int, target: Int, predicted: Int): Int {
        val powerTrend = calculatePowerTrend()

        return when {
            // 预测超调，提前调整
            predicted > target + 5 -> resistance - 1
            predicted < target - 5 -> resistance + 1

            // 当前偏差调整
            power > target + powerTolerance -> resistance - 1
            power < target - powerTolerance -> resistance + 1

            // 趋势调整
            powerTrend > 10 && power > target -> resistance - 1
            powerTrend < -10 && power < target -> resistance + 1

            else -> resistance
        }.coerceIn(1, 32)
    }

    private fun maintainPowerControl(power: Int, resistance: Int, target: Int, predicted: Int): Int {
        val powerTrend = calculatePowerTrend()
        val deviationPercent = abs((power - target).toDouble()) / target

        return when {
            // 大偏差，快速调整
            deviationPercent > 0.15 -> {
                if (power > target) resistance - 2 else resistance + 2
            }

            // 中等偏差，正常调整
            deviationPercent > 0.05 -> {
                if (power > target) resistance - 1 else resistance + 1
            }

            // 小偏差，趋势调整
            else -> {
                when {
                    powerTrend > 8 && power > target -> resistance - 1
                    powerTrend < -8 && power < target -> resistance + 1
                    else -> resistance
                }
            }
        }.coerceIn(1, 32)
    }

    private fun intervalHighControl(power: Int, resistance: Int): Int {
        val highPowerTarget = intervalPattern.getOrNull(0) ?: targetPower

        return when {
            power < highPowerTarget - 20 -> resistance + 2
            power < highPowerTarget - 10 -> resistance + 1
            power > highPowerTarget + 15 -> resistance - 1
            else -> resistance
        }.coerceIn(1, 32)
    }

    private fun intervalLowControl(power: Int, resistance: Int): Int {
        val lowPowerTarget = intervalPattern.getOrNull(1) ?: (targetPower * 0.6).toInt()

        return when {
            power < lowPowerTarget - 15 -> resistance + 1
            power > lowPowerTarget + 10 -> resistance - 1
            power > lowPowerTarget + 20 -> resistance - 2
            else -> resistance
        }.coerceIn(1, 32)
    }

    private fun coolDownPowerControl(power: Int, resistance: Int): Int {
        val targetPower = (this.targetPower * 0.4).toInt()

        return when {
            power > targetPower + 20 -> (resistance * 0.85).toInt()
            power > targetPower + 10 -> resistance - 1
            power < targetPower - 10 -> resistance + 1
            else -> resistance
        }.coerceAtLeast(3).coerceAtMost(20)
    }

    // ============================================
    // 4. 心率控制模式（兼容）
    // ============================================
    private fun heartRateModeControl(hr: Int, resistance: Int): Int {
        if (targetHrLower == 0 || targetHrUpper == 0) return resistance

        return when {
            hr > targetHrUpper + 10 -> (resistance * 0.85).toInt()
            hr > targetHrUpper -> resistance - 1
            hr < targetHrLower - 10 -> resistance + 2
            hr < targetHrLower -> resistance + 1
            else -> resistance
        }.coerceIn(1, 32)
    }

    // ============================================
    // 5. 双模式控制（功率优先，心率监控）
    // ============================================
    private fun dualModeControl(
        hr: Int,
        power: Int,
        cadence: Int,
        resistance: Int
    ): Int {
        val powerResistance = powerModeControl(power, cadence, resistance, 0)
        val hrResistance = heartRateModeControl(hr, resistance)

        // 心率过高时，心率优先
        return if (hr > targetHrUpper && targetHrUpper > 0) {
            minOf(powerResistance, hrResistance)
        } else {
            powerResistance
        }
    }

    // ============================================
    // 6. 阶段更新
    // ============================================
    private fun updateTrainingPhase(duration: Long, hr: Int, power: Int) {
        val warmUpDuration = powerMode.warmUpDuration

        currentPhase = when {
            // 热身阶段
            duration < warmUpDuration -> TrainingPhase.WARMUP

            // 间歇训练模式
            intervalPattern.isNotEmpty() -> updateIntervalPhase(duration)

            // 常规训练阶段
            power < targetPower - 30 -> TrainingPhase.RAMP_UP
            abs((power - targetPower).toDouble()) / targetPower > 0.1 -> TrainingPhase.STABILIZE
            else -> TrainingPhase.MAINTAIN
        }
    }

    private fun updateIntervalPhase(duration: Long): TrainingPhase {
        if (intervalPattern.isEmpty()) return TrainingPhase.MAINTAIN

        val intervalDuration = 60 // 默认60秒一个间歇
        val currentIntervalIndex = ((duration - powerMode.warmUpDuration) / intervalDuration).toInt() % intervalPattern.size

        return if (currentIntervalIndex % 2 == 0) {
            TrainingPhase.INTERVAL_HIGH
        } else {
            TrainingPhase.INTERVAL_LOW
        }
    }

    private fun getCurrentTargetPower(duration: Long): Int {
        if (intervalPattern.isEmpty()) return targetPower

        val intervalDuration = 60
        val warmUpDuration = powerMode.warmUpDuration

        if (duration < warmUpDuration) {
            // 热身期
            val progress = duration.toDouble() / warmUpDuration
            return (targetPower * powerMode.warmUpPowerRatio * progress).toInt()
        }

        val trainingDuration = duration - warmUpDuration
        val intervalIndex = (trainingDuration / intervalDuration).toInt() % intervalPattern.size

        return intervalPattern.getOrElse(intervalIndex) { targetPower }
    }

    // ============================================
    // 7. 功率趋势计算
    // ============================================
    private fun calculatePowerTrend(): Double {
        if (powerHistory.size < 3) return 0.0

        val recent = powerHistory.takeLast(minOf(10, powerHistory.size))
        if (recent.size < 3) return 0.0

        // 加权线性回归
        var sumX = 0.0
        var sumY = 0.0
        var sumXY = 0.0
        var sumX2 = 0.0
        var sumWeights = 0.0

        recent.forEachIndexed { index, (time, powerValue) ->
            val weight = pow(1.3, index.toDouble())
            val timeInSeconds = time / 1000.0
            sumX += timeInSeconds * weight
            sumY += powerValue.toDouble() * weight
            sumXY += timeInSeconds * powerValue.toDouble() * weight
            sumX2 += timeInSeconds * timeInSeconds * weight
            sumWeights += weight
        }

        val n = sumWeights
        val denominator = n * sumX2 - sumX * sumX
        val slope = if (abs(denominator) > 0.0001) {
            (sumXY * n - sumX * sumY) / denominator
        } else {
            0.0
        }

        // 返回瓦特/秒
        return slope.coerceIn(-50.0, 50.0)
    }

    // ============================================
    // 8. 辅助函数
    // ============================================
    private fun updateHistory(
        time: Long,
        hr: Int,
        power: Int,
        cadence: Int,
        resistance: Int
    ) {
        val maxAge = System.currentTimeMillis() - HISTORY_SIZE * 1000

        powerHistory.add(Pair(time, power))
        cadenceHistory.add(Pair(time, cadence))
        hrHistory.add(Pair(time, hr))
        resistanceHistory.add(Pair(time, resistance))

        // 清理过期数据
        powerHistory.removeIf { it.first < maxAge }
        cadenceHistory.removeIf { it.first < maxAge }
        hrHistory.removeIf { it.first < maxAge }
        resistanceHistory.removeIf { it.first < maxAge }

        // 计算标准化功率相关
        accumulatedPower += power
        power4thPower += pow(power.toDouble(), 4.0)
    }

    private fun recordSnapshot(
        time: Long,
        duration: Long,
        hr: Int,
        power: Int,
        cadence: Int,
        resistance: Int
    ) {
        val currentTarget = getCurrentTargetPower(duration)
        val deviation = (power - currentTarget).toDouble() / currentTarget

        val snapshot = PowerSnapshot(
            timestamp = time,
            duration = duration,
            heartRate = hr,
            power = power,
            cadence = cadence,
            resistance = resistance,
            phase = currentPhase,
            targetPower = currentTarget,
            powerDeviation = deviation,
            mode = powerMode
        )

        currentSession?.snapshots?.add(snapshot)

        // 限制快照数量
        if (currentSession?.snapshots?.size ?: 0 > 1000) {
            currentSession?.snapshots?.removeAt(0)
        }
    }

    private fun calculateAdjustInterval(): Long {
        return when (currentPhase) {
            TrainingPhase.WARMUP -> 10L
            TrainingPhase.RAMP_UP -> 8L
            TrainingPhase.STABILIZE -> 12L
            TrainingPhase.MAINTAIN -> 15L
            TrainingPhase.INTERVAL_HIGH -> 5L
            TrainingPhase.INTERVAL_LOW -> 10L
            TrainingPhase.COOL_DOWN -> 15L
        }
    }

    // ============================================
    // 9. 数据导出和状态查询
    // ============================================
    fun getCurrentSession(): PowerTrainingSession? = currentSession

    fun getSessionDataJson(): String? {
        return currentSession?.exportToJson()
    }

    fun getSessionDataCsv(): String? {
        return currentSession?.exportToCsv()
    }

    fun getCurrentPhase(): TrainingPhase = currentPhase

    fun getPowerModel(): PowerResistanceModel = powerModel

    fun endSession() {
        currentSession?.let { session ->
            session.endTime = System.currentTimeMillis()

            // 计算统计数据
            if (session.snapshots.isNotEmpty()) {
                session.avgPower = session.snapshots.map { it.power }.average()
                session.avgHeartRate = session.snapshots.map { it.heartRate }.average()
                session.avgCadence = session.snapshots.map { it.cadence }.average()

                // 在功率区间的时间
                session.timeInPowerZone = session.snapshots.count { snapshot ->
                    abs(snapshot.power - session.targetPower) <= session.powerTolerance
                } * 5L

                // 计算标准化功率（NP）
                session.normalizedPower = calculateNormalizedPower()

                // 计算训练压力评分（TSS）
                session.trainingStressScore = calculateTSS(session)
            }
        }
    }

    /**
     * 计算标准化功率（Normalized Power）
     * NP = (平均(30秒窗口功率的4次方))^(1/4)
     */
    private fun calculateNormalizedPower(): Double {
        if (powerHistory.size < 30) return currentSession?.avgPower ?: 0.0

        val samples = powerHistory.takeLast(30).map { it.second.toDouble() }
        val avg4thPower = samples.map { pow(it, 4.0) }.average()
        return pow(avg4thPower, 0.25)
    }

    /**
     * 计算训练压力评分（Training Stress Score）
     * TSS = (duration × NP × IF) / (FTP × 3600) × 100
     * 其中 IF = NP / FTP（强度因子）
     */
    private fun calculateTSS(session: PowerTrainingSession): Double {
        val duration = (session.endTime - session.startTime) / 1000  // 秒
        val np = session.normalizedPower
        val ftp = 200.0  // 假设功能性阈值功率为200瓦（可配置）

        val intensityFactor = np / ftp
        val tss = (duration * np * intensityFactor) / (ftp * 3600) * 100

        return tss.coerceIn(0.0, 1000.0)
    }

    fun abs(value: Double): Double = if (value < 0) -value else value
}
