package z.bike.fatigue

import kotlin.math.abs

/**
 * 自适应PID控制器
 * 根据疲劳度动态调整控制参数
 * 
 * 特性：
 * - 基于疲劳度的动态参数调整
 * - 前馈补偿
 * - 抗积分饱和
 * - 微分滤波
 */
class AdaptivePIDController(
    private val baseKp: Double = 1.0,   // 比例系数
    private val baseKi: Double = 0.1,   // 积分系数
    private val baseKd: Double = 0.05   // 微分系数
) {
    // PID状态
    private var integral = 0.0
    private var lastError = 0.0
    private var lastOutput = 0.0
    private var lastTime = System.currentTimeMillis()

    // 微分滤波系数
    private val derivativeFilterAlpha = 0.3
    private var filteredDerivative = 0.0

    // 输出限制
    private var outputMin = -10.0
    private var outputMax = 10.0

    // 积分限制（抗饱和）
    private var integralMin = -50.0
    private var integralMax = 50.0

    /**
     * 计算PID输出
     * 
     * @param setpoint 目标值（目标心率/功率）
     * @param measured 实际值
     * @param fatigue 当前疲劳度 (0-1)
     * @return PID输出值（阻力调整量）
     */
    fun compute(
        setpoint: Double,
        measured: Double,
        fatigue: Double = 0.0
    ): Double {
        val currentTime = System.currentTimeMillis()
        val dt = (currentTime - lastTime) / 1000.0  // 转换为秒

        if (dt <= 0.01) return lastOutput  // 防止过小时间间隔

        val error = setpoint - measured

        // 动态调整PID参数（基于疲劳度）
        // 疲劳时降低响应速度，避免过度调节
        val adaptiveFactor = 1.0 - fatigue * 0.6  // 疲劳度60%时降低40%响应
        val Kp = baseKp * adaptiveFactor
        val Ki = baseKi * adaptiveFactor * 0.7  // 积分项更保守
        val Kd = baseKd * adaptiveFactor * 0.5  // 微分项更保守

        // 比例项
        val proportional = Kp * error

        // 积分项（带抗饱和）
        integral += error * dt
        integral = integral.coerceIn(integralMin, integralMax)
        val integralTerm = Ki * integral

        // 微分项（带滤波）
        val rawDerivative = (error - lastError) / dt
        filteredDerivative = derivativeFilterAlpha * rawDerivative + 
                            (1 - derivativeFilterAlpha) * filteredDerivative
        val derivativeTerm = Kd * filteredDerivative

        // PID总输出
        var output = proportional + integralTerm + derivativeTerm

        // 输出限制
        output = output.coerceIn(outputMin, outputMax)

        // 更新状态
        lastError = error
        lastOutput = output
        lastTime = currentTime

        return output
    }

    /**
     * 前馈补偿
     * 基于当前训练阶段预判调整
     * 
     * @param phase 训练阶段
     * @param fatigue 疲劳度 (0-1)
     * @return 前馈补偿系数
     */
    fun feedforwardCompensation(
        phase: TrainingPhase,
        fatigue: Double = 0.0
    ): Double {
        val phaseFactor = when (phase) {
            TrainingPhase.WARMUP -> 0.6      // 热身期：温和响应
            TrainingPhase.RAMP_UP -> 1.0     // 渐进期：正常响应
            TrainingPhase.MAINTAIN -> 0.8    // 维持期：保守响应
            TrainingPhase.INTERVAL_HIGH -> 1.2  // 高间歇：快速响应
            TrainingPhase.INTERVAL_LOW -> 0.5   // 低间歇：缓慢响应
            TrainingPhase.COOL_DOWN -> 0.3      // 冷却期：极慢响应
            TrainingPhase.FHS_INTERVENTION -> 0.2  // 医疗干预期：安全响应
        }

        // 根据疲劳度进一步调整
        return phaseFactor * (1.0 - fatigue * 0.3)
    }

    /**
     * 设置输出限制
     */
    fun setOutputLimits(min: Double, max: Double) {
        outputMin = min
        outputMax = max
    }

    /**
     * 设置积分限制
     */
    fun setIntegralLimits(min: Double, max: Double) {
        integralMin = min
        integralMax = max
    }

    /**
     * 重置PID状态
     */
    fun reset() {
        integral = 0.0
        lastError = 0.0
        lastOutput = 0.0
        filteredDerivative = 0.0
        lastTime = System.currentTimeMillis()
    }

    /**
     * 获取当前PID参数（用于调试）
     */
    fun getCurrentParameters(fatigue: Double = 0.0): PidParameters {
        val adaptiveFactor = 1.0 - fatigue * 0.6
        return PidParameters(
            Kp = baseKp * adaptiveFactor,
            Ki = baseKi * adaptiveFactor * 0.7,
            Kd = baseKd * adaptiveFactor * 0.5,
            integral = integral,
            lastError = lastError,
            filteredDerivative = filteredDerivative
        )
    }

    data class PidParameters(
        val Kp: Double,
        val Ki: Double,
        val Kd: Double,
        val integral: Double,
        val lastError: Double,
        val filteredDerivative: Double
    )

    enum class TrainingPhase {
        WARMUP,
        RAMP_UP,
        MAINTAIN,
        INTERVAL_HIGH,
        INTERVAL_LOW,
        COOL_DOWN,
        FHS_INTERVENTION
    }
}

/**
 * 智能阻力调节器
 * 结合PID控制和前馈补偿
 */
class SmartResistanceController {

    private val pidController = AdaptivePIDController()

    /**
     * 计算目标阻力
     * 
     * @param currentHr 当前心率
     * @param targetHrLower 目标心率下限
     * @param targetHrUpper 目标心率上限
     * @param currentResistance 当前阻力
     * @param fatigue 疲劳度 (0-1)
     * @param phase 训练阶段
     * @return 新的阻力值
     */
    fun calculateTargetResistance(
        currentHr: Int,
        targetHrLower: Int,
        targetHrUpper: Int,
        currentResistance: Int,
        fatigue: Double = 0.0,
        phase: AdaptivePIDController.TrainingPhase = AdaptivePIDController.TrainingPhase.MAINTAIN
    ): Int {
        // 目标心率取区间中点
        val targetHr = (targetHrLower + targetHrUpper) / 2.0

        // PID计算
        val pidOutput = pidController.compute(
            setpoint = targetHr,
            measured = currentHr.toDouble(),
            fatigue = fatigue
        )

        // 前馈补偿
        val feedforward = pidController.feedforwardCompensation(phase, fatigue)

        // 综合调整量
        val adjustment = pidOutput * feedforward

        // 计算新阻力
        var newResistance = currentResistance + adjustment.toInt()

        // 限制范围
        newResistance = newResistance.coerceIn(1, 32)

        // 安全检查：如果心率超过上限，强制降低阻力
        if (currentHr > targetHrUpper + 5) {
            newResistance = (currentResistance * 0.8).toInt().coerceAtLeast(1)
        }

        return newResistance
    }

    /**
     * 重置控制器
     */
    fun reset() {
        pidController.reset()
    }
}
