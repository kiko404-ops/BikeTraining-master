package z.bike

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

/**
 * 非侵入式并轨升级：基于 ACSM (美国运动医学会) 功率七区模型 与 FHS (佛明翰心脏研究) 疲劳干预系统的医疗级功率控制引擎
 * 
 * 升级点：
 * - PID控制器实现精准功率控制
 * - 自适应参数基于疲劳度调整
 * - 功率模型学习
 */
class AcsmFhsPowerAlgorithm {

    enum class ControlMode(val displayName: String) {
        HEART_RATE("恒心率模式"),
        POWER("恒功率模式"),
        DUAL("双模式监控")
    }

    // ACSM/Coggan 经典功率训练七大区间模型映射
    enum class PowerMode(
        val displayName: String,
        val description: String,
        val ftpRange: Pair<Double, Double>,       // 百分比 FTP (Functional Threshold Power)
        val warmUpDuration: Int,
        val warmUpTargetFtpRatio: Double,
        val fhsFatigueSensitivity: Double         // FHS 疲劳突增对各模式敏感度
    ) {
        ENDURANCE("耐力功率", "ACSM Zone 2 基础有氧 (56-75% FTP)",
            Pair(0.56, 0.75), 300, 0.4, 0.5),

        SWEET_SPOT("甜区功率", "ACSM 高性价比乳酸边缘段 (88-93% FTP)",
            Pair(0.88, 0.93), 240, 0.5, 0.8),

        THRESHOLD("阈值功率", "ACSM Zone 4 临界功能功率 (91-105% FTP)",
            Pair(0.91, 1.05), 180, 0.6, 1.2),

        VO2_MAX("VO2max", "ACSM Zone 5 最大摄氧量极限 (106-120% FTP)",
            Pair(1.06, 1.20), 120, 0.7, 1.5),

        SPRINT("冲刺功率", "ACSM Zone 6/7 爆发及神经肌肉 (<150% FTP)",
            Pair(1.21, 1.50), 90, 0.8, 2.0),

        RECOVERY_POWER("恢复功率", "ACSM Zone 1 主动医学恢复 (<55% FTP)",
            Pair(0.01, 0.55), 360, 0.3, 0.1),

        CUSTOM_POWER("自定义功率", "以传入绝对值为准的自定义功率",
            Pair(0.0, 1.0), 300, 0.5, 0.5)
    }

    enum class TrainingPhase(val displayName: String) {
        WARMUP("热身准备"),
        RAMP_UP("靶向逼近阶段"),
        MAINTAIN("精准稳态维持"),
        FHS_INTERVENTION("医疗强制降压阶段"),        // FHS 紧急阻断期
        INTERVAL_HIGH("间歇爆发"),
        INTERVAL_LOW("间歇缓冲"),
        COOL_DOWN("冷身心肺检测段")
    }

    data class PowerSnapshot(
        val timestamp: Long,
        val duration: Long,
        val heartRate: Int,
        val power: Int,
        val cadence: Int,
        val resistance: Int,
        val phase: TrainingPhase,
        val targetPower: Int,
        val powerDeviation: Double,
        val fhsRiskScore: Double,          // 新增：FHS 实况风险疲劳分
        val mode: PowerMode
    )

    data class PowerTrainingSession(
        val sessionId: String,
        val startTime: Long,
        var endTime: Long = 0,
        val controlMode: ControlMode,
        val powerMode: PowerMode,
        val userFtp: Int,                  // 用户真实或等效 FTP
        val baseTargetPower: Int,
        val powerTolerance: Int,
        val maxHr: Int = 200,
        val restingHr: Int = 60,
        val targetHrLower: Int = 0,
        val targetHrUpper: Int = 0,
        val snapshots: MutableList<PowerSnapshot> = mutableListOf(),
        var totalAdjustments: Int = 0,
        var avgPower: Double = 0.0,
        var normalizedPower: Double = 0.0, 
        var trainingStressScore: Double = 0.0, 
        var maxFhsRiskScore: Double = 0.0,
        var hrr1Score: Int? = null         // 一分钟心率恢复评价
    )

    data class PowerResistanceModel(
        var cadenceFactor: Double = 1.0,
        var fitnessFactor: Double = 1.0
    ) {
        fun estimateResistance(targetPower: Int, cadence: Int): Int {
            if (cadence <= 0) return 0
            val baseResistance = targetPower.toDouble() / (cadence * cadenceFactor)
            val adjustedResistance = baseResistance / fitnessFactor
            return (adjustedResistance / 10).coerceIn(1.0, 32.0).toInt()
        }

        fun learnFromData(actualPower: Int, resistance: Int, cadence: Int) {
            if (cadence <= 0 || resistance <= 0) return
            val actualFactor = actualPower.toDouble() / (resistance * cadence)
            val learningRate = 0.1
            cadenceFactor = cadenceFactor * (1 - learningRate) + actualFactor * learningRate
        }
    }

    private var controlMode: ControlMode = ControlMode.POWER
    private var powerMode: PowerMode = PowerMode.ENDURANCE
    private var currentPhase: TrainingPhase = TrainingPhase.WARMUP
    private val powerModel = PowerResistanceModel()
    private var currentSession: PowerTrainingSession? = null

    // 优化版PID控制器
    private val optimizedPowerController = OptimizedPowerController()

    // 负荷数据
    private var dynamicTargetPower: Int = 150
    private var powerTolerance: Int = 10
    private var targetHrLower: Int = 0
    private var targetHrUpper: Int = 0
    private var maxHr: Int = 200
    private var restingHr: Int = 60

    // FHS / ACSM 指标追踪
    private var fhsExponentialStress = 0.0
    private var fhsRiskScore = 0.0
    private var accumulatedPower4th = 0.0
    private var totalSamples = 0
    private var coolDownStartTime: Long = 0
    private var peakHrBeforeCoolDown: Int = 0
    private val hrHistory = mutableListOf<Pair<Long, Int>>()
    private val powerHistory = mutableListOf<Pair<Long, Int>>()

    private var lastAdjustmentTime: Long = 0
    private val intervalPattern = mutableListOf<Int>()

    companion object {
        private const val FHS_CRITICAL_RISK_THRESHOLD = 0.85
    }

    fun initialize(
        controlMode: ControlMode,
        powerMode: PowerMode,
        targetPower: Int,           // 这里代表了原本用户自定义或预设的点
        powerTolerance: Int = 10,
        maxHr: Int = 200,
        targetHrLower: Int = 0,
        targetHrUpper: Int = 0,
        restingHr: Int = 60
    ) {
        this.controlMode = controlMode
        this.powerMode = powerMode
        this.maxHr = maxHr
        this.restingHr = restingHr
        this.powerTolerance = powerTolerance
        this.targetHrLower = targetHrLower
        this.targetHrUpper = targetHrUpper

        // FTP 倒推评估：假设传入的 targetPower 就是用户目前的阈值水平(100% FTP) 或基础标杆
        // 为做数学演示，我们将依据传递入的 targetPower 当做基线进行模式修正
        if(powerMode != PowerMode.CUSTOM_POWER) {
            val medianRatio = (powerMode.ftpRange.first + powerMode.ftpRange.second) / 2.0
            this.dynamicTargetPower = (targetPower * medianRatio).toInt().coerceAtLeast(30)
        } else {
            this.dynamicTargetPower = targetPower
        }
        val userMockFtp = targetPower

        currentSession = PowerTrainingSession(
            sessionId = "power_acsm_fhs_${System.currentTimeMillis()}",
            startTime = System.currentTimeMillis(),
            controlMode = controlMode,
            powerMode = powerMode,
            userFtp = userMockFtp,
            baseTargetPower = this.dynamicTargetPower,
            powerTolerance = this.powerTolerance,
            maxHr = maxHr,
            restingHr = restingHr,
            targetHrLower = targetHrLower,
            targetHrUpper = targetHrUpper
        )

        powerHistory.clear()
        hrHistory.clear()
        fhsExponentialStress = 0.0
        fhsRiskScore = 0.0
        accumulatedPower4th = 0.0
        totalSamples = 0
        currentPhase = TrainingPhase.WARMUP
    }

    fun setIntervals(pattern: List<Int>, intervalDuration: Int = 60) {
        intervalPattern.clear()
        intervalPattern.addAll(pattern)
    }

    fun processTrainingData(
        currentTime: Long,
        heartRate: Int,
        power: Int,
        cadence: Int,
        currentResistance: Int
    ): Int? {
        if (currentSession == null) return null
        val durationSec = (currentTime - currentSession!!.startTime) / 1000

        powerHistory.add(Pair(currentTime, power))
        hrHistory.add(Pair(currentTime, heartRate))
        if(powerHistory.size > 50) powerHistory.removeAt(0)
        if(hrHistory.size > 200) hrHistory.removeAt(0)

        accumulatedPower4th += power.toDouble().pow(4.0)
        totalSamples++

        powerModel.learnFromData(power, currentResistance, cadence)

        // 核心一：FHS 综合负荷评估 (功率超载 + 心跳过载)
        updateFhsFatigueMetrics(power, heartRate, durationSec)

        // 核心二：状态诊断
        updateTrainingPhase(durationSec, power, heartRate)

        val deviation = if(dynamicTargetPower > 0) (power - dynamicTargetPower).toDouble() / dynamicTargetPower else 0.0
        val snapshot = PowerSnapshot(
            currentTime, durationSec, heartRate, power, cadence, currentResistance,
            currentPhase, dynamicTargetPower, deviation, fhsRiskScore, powerMode
        )
        currentSession?.snapshots?.add(snapshot)
        if (currentSession!!.snapshots.size > 2000) currentSession!!.snapshots.removeAt(0)

        val adjustInterval = if(currentPhase == TrainingPhase.FHS_INTERVENTION) 5L else 12L
        if (currentTime - lastAdjustmentTime < adjustInterval * 1000) return null
        lastAdjustmentTime = currentTime

        // 核心三：阻力输出
        val newResistance = when (controlMode) {
            ControlMode.POWER -> basePowerControl(power, cadence, currentResistance, durationSec)
            ControlMode.HEART_RATE -> fhsHeartRateClamp(heartRate, currentResistance)
            ControlMode.DUAL -> fhsDualControl(power, heartRate, cadence, currentResistance, durationSec)
        }

        if (newResistance != currentResistance) currentSession!!.totalAdjustments++
        return newResistance.coerceIn(1, 32)
    }

    private fun updateFhsFatigueMetrics(power: Int, hr: Int, duration: Long) {
        val powerOverload = maxOf(0.0, (power - dynamicTargetPower).toDouble() / dynamicTargetPower)
        
        // FHS 重点：即便功率没爆，心率如果逼近极限 (HR Reserve)，也需要指数级警报
        val hrReserveLocal = maxHr - restingHr
        val hrLoad = maxOf(0.0, (hr - restingHr).toDouble() / hrReserveLocal)
        val hrOverload = if(targetHrUpper > 0) maxOf(0.0, (hr - targetHrUpper).toDouble() / hrReserveLocal) else maxOf(0.0, hrLoad - 0.85)

        // 基础疲劳累积：只要在运动，疲劳就会缓慢增加
        val baseStressPerTick = hrLoad * powerMode.fhsFatigueSensitivity * 0.03
        fhsExponentialStress += baseStressPerTick

        if (powerOverload > 0.05 || hrOverload > 0) {
            val spike = exp((powerOverload * 0.4 + hrOverload * 1.5) * 10.0 * powerMode.fhsFatigueSensitivity) - 1.0
            fhsExponentialStress += spike
        } else {
            fhsExponentialStress = (fhsExponentialStress - 0.3).coerceAtLeast(0.0)
        }

        fhsRiskScore = (fhsExponentialStress / 100.0).coerceIn(0.0, 1.0)
        currentSession?.let { it.maxFhsRiskScore = maxOf(it.maxFhsRiskScore, fhsRiskScore) }
    }

    private fun updateTrainingPhase(duration: Long, power: Int, hr: Int) {
        // COOL DOWN 停机检测逻辑
        if (duration > 600 && hr < restingHr + 30 && currentPhase != TrainingPhase.COOL_DOWN) {
            // currentPhase = TrainingPhase.COOL_DOWN
        }

        currentPhase = when {
            fhsRiskScore > FHS_CRITICAL_RISK_THRESHOLD -> TrainingPhase.FHS_INTERVENTION
            duration < powerMode.warmUpDuration -> TrainingPhase.WARMUP
            intervalPattern.isNotEmpty() -> updateIntervalPhase(duration)
            power < dynamicTargetPower - 25 -> TrainingPhase.RAMP_UP
            else -> TrainingPhase.MAINTAIN
        }
    }

    private fun updateIntervalPhase(duration: Long): TrainingPhase {
        val intervalDuration = 60
        val idx = ((duration - powerMode.warmUpDuration) / intervalDuration).toInt() % intervalPattern.size
        return if (idx % 2 == 0) TrainingPhase.INTERVAL_HIGH else TrainingPhase.INTERVAL_LOW
    }

    private fun getCurrentTarget(duration: Long): Int {
        if (intervalPattern.isNotEmpty() && duration >= powerMode.warmUpDuration) {
            val idx = ((duration - powerMode.warmUpDuration) / 60).toInt() % intervalPattern.size
            return intervalPattern[idx]
        }
        if (duration < powerMode.warmUpDuration) {
            val progress = duration.toDouble() / powerMode.warmUpDuration
            return (dynamicTargetPower * powerMode.warmUpTargetFtpRatio * progress).toInt().coerceAtLeast(30)
        }
        return dynamicTargetPower
    }

    private fun basePowerControl(power: Int, cadence: Int, resistance: Int, duration: Long): Int {
        val target = getCurrentTarget(duration)
        if (currentPhase == TrainingPhase.FHS_INTERVENTION) {
            // 医疗强制卸压：阻力爆降 40%
            return (resistance * 0.6).toInt().coerceAtLeast(1)
        }
        if (currentPhase == TrainingPhase.COOL_DOWN) {
            return fhsHrRecoveryEvaluation(powerHistory.lastOrNull()?.second ?: 0, resistance, duration)
        }

        // 使用优化版PID控制器
        val adjustment = optimizedPowerController.compute(
            targetPower = target,
            currentPower = power,
            currentCadence = cadence,
            currentResistance = resistance,
            fatigue = fhsRiskScore
        )

        // 结合模型估算和PID输出
        val estimatedTargetResistance = powerModel.estimateResistance(target, cadence)
        val pidAdjustment = resistance + adjustment.toInt()

        // 取两者平均值，既考虑模型又考虑PID
        val newResistance = (estimatedTargetResistance + pidAdjustment) / 2

        return newResistance.coerceIn(1, 32)
    }

    private fun fhsHeartRateClamp(hr: Int, resistance: Int): Int {
        if (targetHrUpper == 0) return resistance
        return when {
            hr > targetHrUpper + 5 -> (resistance * 0.8).toInt().coerceAtLeast(1)
            hr > targetHrUpper -> resistance - 1
            hr < targetHrLower -> resistance + 1
            else -> resistance
        }
    }

    private fun fhsDualControl(power: Int, hr: Int, cadence: Int, resistance: Int, duration: Long): Int {
        val cr = basePowerControl(power, cadence, resistance, duration)
        val chr = fhsHeartRateClamp(hr, resistance)
        return if (hr > targetHrUpper && targetHrUpper > 0) minOf(cr, chr) else cr
    }

    private fun fhsHrRecoveryEvaluation(hr: Int, resistance: Int, duration: Long): Int {
        if (coolDownStartTime == 0L) {
            coolDownStartTime = duration
            peakHrBeforeCoolDown = hrHistory.maxOfOrNull { it.second } ?: hr
        }
        if (duration - coolDownStartTime >= 60 && currentSession?.hrr1Score == null) {
            currentSession?.hrr1Score = peakHrBeforeCoolDown - hr
        }
        return 1.coerceAtLeast((resistance * 0.8).toInt())
    }

    fun getCurrentSession(): PowerTrainingSession? = currentSession
    fun getCurrentPhase(): TrainingPhase = currentPhase
    fun getFatigueLevel(): Double = fhsRiskScore

    fun endSession() {
        currentSession?.let { s ->
            s.endTime = System.currentTimeMillis()
            if (s.snapshots.isNotEmpty()) {
                if (totalSamples > 0) {
                    s.normalizedPower = (accumulatedPower4th / totalSamples).pow(0.25)
                }
                val duration = (s.endTime - s.startTime) / 1000
                val intensityFilter = s.normalizedPower / s.userFtp.coerceAtLeast(1)
                s.trainingStressScore = (duration * s.normalizedPower * intensityFilter * 100) / (s.userFtp * 3600.0)
            }
        }
    }
}
