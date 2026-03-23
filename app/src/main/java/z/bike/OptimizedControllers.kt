package z.bike

import kotlin.math.abs

/**
 * 优化版心率控制算法
 * 使用PID控制器实现精准心率控制
 */
class OptimizedHeartRateController {

    // PID 参数
    private var kp = 0.15        // 比例系数 - 响应误差大小
    private var ki = 0.008       // 积分系数 - 消除稳态误差
    private var kd = 0.05        // 微分系数 - 预判变化趋势

    // PID 状态
    private var integral = 0.0
    private var lastError = 0.0
    private var lastTime = System.currentTimeMillis()

    // 抗饱和限制
    private val maxIntegral = 50.0
    private val minIntegral = -50.0

    // 输出限制
    private val maxOutput = 10.0   // 最大阻力调整量
    private val minOutput = -10.0  // 最小阻力调整量

    // 平滑滤波
    private var filteredOutput = 0.0
    private val filterAlpha = 0.3

    // 心率历史（用于趋势分析）
    private val hrHistory = mutableListOf<HrPoint>()
    private val maxHistorySize = 30

    data class HrPoint(val timestamp: Long, val hr: Int)

    /**
     * 计算阻力调整量
     * 
     * @param targetHrLower 目标心率下限
     * @param targetHrUpper 目标心率上限
     * @param currentHr 当前心率
     * @param fatigue 疲劳度 (0-1)
     * @return 阻力调整量（正数增加，负数减少）
     */
    fun compute(
        targetHrLower: Int,
        targetHrUpper: Int,
        currentHr: Int,
        fatigue: Double = 0.0
    ): Double {
        val currentTime = System.currentTimeMillis()
        val dt = (currentTime - lastTime) / 1000.0

        if (dt < 1.0) return filteredOutput  // 防止过小时间间隔

        // 目标值取区间中点
        val targetHr = (targetHrLower + targetHrUpper) / 2.0

        // 计算误差（考虑方向）
        val error = targetHr - currentHr

        // 根据疲劳度调整PID参数
        val fatigueFactor = 1.0 - fatigue * 0.5  // 疲劳时降低响应速度
        val adjustedKp = kp * fatigueFactor
        val adjustedKi = ki * fatigueFactor * 0.7  // 积分项更保守
        val adjustedKd = kd * fatigueFactor

        // 比例项 - 当前误差的响应
        val proportional = adjustedKp * error

        // 积分项 - 累积误差的响应（抗饱和）
        integral += error * dt
        integral = integral.coerceIn(minIntegral, maxIntegral)
        val integralTerm = adjustedKi * integral

        // 微分项 - 误差变化率的响应
        val derivative = if (dt > 0) (error - lastError) / dt else 0.0
        val derivativeTerm = adjustedKd * derivative

        // 计算总输出
        var output = proportional + integralTerm + derivativeTerm

        // 根据心率趋势预判调整
        val trendAdjustment = calculateTrendAdjustment(currentHr)
        output += trendAdjustment

        // 输出限制
        output = output.coerceIn(minOutput, maxOutput)

        // 平滑滤波（减少振荡）
        filteredOutput = filterAlpha * output + (1 - filterAlpha) * filteredOutput

        // 更新状态
        lastError = error
        lastTime = currentTime

        // 记录心率历史
        hrHistory.add(HrPoint(currentTime, currentHr))
        if (hrHistory.size > maxHistorySize) hrHistory.removeAt(0)

        return filteredOutput
    }

    /**
     * 趋势分析 - 预判心率变化
     */
    private fun calculateTrendAdjustment(currentHr: Int): Double {
        if (hrHistory.size < 5) return 0.0

        // 计算最近5个点的平均变化率
        val recent = hrHistory.takeLast(5)
        val avgRate = (recent.last().hr - recent.first().hr).toDouble() / 
                      (recent.last().timestamp - recent.first().timestamp) * 1000

        // 如果心率快速上升，提前调整
        return when {
            avgRate > 2.0 -> -1.0   // 快速上升，提前减少阻力
            avgRate > 1.0 -> -0.5   // 上升趋势，略微减少
            avgRate < -2.0 -> 1.0   // 快速下降，提前增加阻力
            avgRate < -1.0 -> 0.5   // 下降趋势，略微增加
            else -> 0.0
        }
    }

    /**
     * 判断是否需要调整
     */
    fun needsAdjustment(currentHr: Int, targetHrLower: Int, targetHrUpper: Int): Boolean {
        val center = (targetHrLower + targetHrUpper) / 2.0
        val error = abs(currentHr - center)
        return error > 3.0  // 误差超过3bpm时调整
    }

    /**
     * 获取当前PID参数（调试用）
     */
    fun getPidParameters(): PidInfo {
        return PidInfo(
            kp = kp,
            ki = ki,
            kd = kd,
            integral = integral,
            lastError = lastError,
            filteredOutput = filteredOutput
        )
    }

    /**
     * 重置控制器
     */
    fun reset() {
        integral = 0.0
        lastError = 0.0
        filteredOutput = 0.0
        hrHistory.clear()
        lastTime = System.currentTimeMillis()
    }

    data class PidInfo(
        val kp: Double,
        val ki: Double,
        val kd: Double,
        val integral: Double,
        val lastError: Double,
        val filteredOutput: Double
    )
}

/**
 * 优化版功率控制算法
 * 使用自适应PID实现精准功率控制
 */
class OptimizedPowerController {

    // PID 参数
    private var kp = 0.08        // 比例系数
    private var ki = 0.005       // 积分系数
    private var kd = 0.03        // 微分系数

    // PID 状态
    private var integral = 0.0
    private var lastError = 0.0
    private var lastTime = System.currentTimeMillis()

    // 抗饱和限制
    private val maxIntegral = 30.0
    private val minIntegral = -30.0

    // 输出限制
    private val maxOutput = 5.0
    private val minOutput = -5.0

    // 功率历史
    private val powerHistory = mutableListOf<PowerPoint>()
    private val maxHistorySize = 60

    // 功率模型学习
    private var resistancePowerModel = 1.0  // 每级阻力对应的功率
    private val learningRate = 0.1

    data class PowerPoint(val timestamp: Long, val power: Int, val resistance: Int)

    /**
     * 计算阻力调整量
     * 
     * @param targetPower 目标功率
     * @param currentPower 当前功率
     * @param currentCadence 当前踏频
     * @param currentResistance 当前阻力
     * @param fatigue 疲劳度 (0-1)
     * @return 阻力调整量
     */
    fun compute(
        targetPower: Int,
        currentPower: Int,
        currentCadence: Int,
        currentResistance: Int,
        fatigue: Double = 0.0
    ): Double {
        val currentTime = System.currentTimeMillis()
        val dt = (currentTime - lastTime) / 1000.0

        if (dt < 1.0) return 0.0

        // 计算误差
        val error = (targetPower - currentPower).toDouble()

        // 根据疲劳度调整参数
        val fatigueFactor = 1.0 - fatigue * 0.4
        val adjustedKp = kp * fatigueFactor
        val adjustedKi = ki * fatigueFactor * 0.6
        val adjustedKd = kd * fatigueFactor

        // 比例项
        val proportional = adjustedKp * error

        // 积分项（抗饱和）
        integral += error * dt
        integral = integral.coerceIn(minIntegral, maxIntegral)
        val integralTerm = adjustedKi * integral

        // 微分项
        val derivative = if (dt > 0) (error - lastError) / dt else 0.0
        val derivativeTerm = adjustedKd * derivative

        // 功率模型预测调整
        val modelAdjustment = calculateModelAdjustment(
            targetPower, currentPower, currentCadence, currentResistance
        )

        // 总输出
        var output = proportional + integralTerm + derivativeTerm + modelAdjustment

        // 输出限制
        output = output.coerceIn(minOutput, maxOutput)

        // 更新状态
        lastError = error
        lastTime = currentTime

        // 记录历史并学习模型
        powerHistory.add(PowerPoint(currentTime, currentPower, currentResistance))
        if (powerHistory.size > maxHistorySize) powerHistory.removeAt(0)
        learnPowerModel(currentPower, currentResistance, currentCadence)

        return output
    }

    /**
     * 基于功率模型预测调整
     */
    private fun calculateModelAdjustment(
        targetPower: Int,
        currentPower: Int,
        currentCadence: Int,
        currentResistance: Int
    ): Double {
        if (currentCadence <= 0 || currentResistance <= 0) return 0.0

        // 估算达到目标功率需要的阻力调整
        val powerDiff = targetPower - currentPower
        val resistanceChange = powerDiff / resistancePowerModel

        // 返回模型预测的调整量（小幅度）
        return (resistanceChange * 0.3).coerceIn(-2.0, 2.0)
    }

    /**
     * 学习功率-阻力模型
     */
    private fun learnPowerModel(power: Int, resistance: Int, cadence: Int) {
        if (powerHistory.size < 2) return

        val prev = powerHistory[powerHistory.size - 2]
        val powerDiff = power - prev.power
        val resistanceDiff = resistance - prev.resistance

        if (resistanceDiff != 0) {
            val model = abs(powerDiff.toDouble() / resistanceDiff)
            // 指数移动平均更新模型
            resistancePowerModel = (1 - learningRate) * resistancePowerModel + 
                                   learningRate * model
        }
    }

    /**
     * 判断是否需要调整
     */
    fun needsAdjustment(currentPower: Int, targetPower: Int, tolerance: Int): Boolean {
        return abs(currentPower - targetPower) > tolerance
    }

    /**
     * 计算功率稳定性
     */
    fun calculatePowerStability(): Double {
        if (powerHistory.size < 10) return 1.0

        val recent = powerHistory.takeLast(10)
        val powers = recent.map { it.power.toDouble() }

        val mean = powers.average()
        if (mean <= 0) return 1.0

        val variance = powers.map { (it - mean) * (it - mean) }.average()
        val stdDev = kotlin.math.sqrt(variance)
        val cv = stdDev / mean

        return (1.0 - cv).coerceIn(0.0, 1.0)
    }

    /**
     * 重置控制器
     */
    fun reset() {
        integral = 0.0
        lastError = 0.0
        powerHistory.clear()
        lastTime = System.currentTimeMillis()
    }
}
