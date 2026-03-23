package z.bike

import kotlin.math.abs
import kotlin.math.exp
import z.bike.fatigue.EcgMetrics
import z.bike.fatigue.HeartRateMetrics
import z.bike.fatigue.PowerMetrics
import z.bike.fatigue.CadenceMetrics
import z.bike.fatigue.FusionFatigueResult
import z.bike.fatigue.MultiSensorFusionFatigue
import z.bike.acsm.AcsmLoadCalculator
import z.bike.fhs.FhsFatigueModel

/**
 * 非侵入式并轨升级：基于 ACSM (美国运动医学会) 和 FHS (佛明翰心脏研究) 的医疗级控制引擎
 * 
 * 核心升级点：
 * 1. 采用卡氏公式 (Karvonen) 的心率储备 (HRR) 计算真实运动负荷区间。
 * 2. 采用 FHS (Framingham Heart Study) 非线性指数疲劳崩盘与强制阻断保护模型。
 * 3. 支持 HRR1 (停止后一分钟心率下降) 的真实心肺评价测试。
 * 4. PID控制器实现精准心率/功率控制。
 * 5. 多传感器融合疲劳评估系统。
 * 1. 采用卡氏公式 (Karvonen) 的心率储备 (HRR) 计算真实运动负荷区间。
 * 2. 采用 FHS (Framingham Heart Study) 非线性指数疲劳崩盘与强制阻断保护模型。
 * 3. 支持 HRR1 (停止后一分钟心率下降) 的真实心肺评价测试。
 */
class AcsmFhsHeartRateAlgorithm {

    // ============================================
    // 1. ACSM 运动模式重定义 (严格基于 HRR 强度映射)
    // ============================================
    enum class TrainingMode(
        val displayName: String,
        val description: String,
        val hrrRange: Pair<Double, Double>,             // ACSM 标准：HRR (心率储备) 强度区间
        val warmUpDuration: Int,                        // 热身时长（秒）
        val warmUpTargetHrr: Double,                    // 热身阶段 HRR 目标
        val adjustConservativeness: Double,             // 调整保守度（越大越保守）
        val fhsFatigueSensitivity: Double               // 佛明翰疲劳突刺敏感系数
    ) {
        FAT_LOSS("减脂模式", "ACSM 脂质氧化最佳极化区间 (30-45% HRR)",
            Pair(0.30, 0.45), 300, 0.25, 1.2, 0.3),

        CARDIO("有氧模式", "ACSM 心肺功能提升中等强度区间 (46-64% HRR)",
            Pair(0.46, 0.64), 240, 0.35, 1.0, 0.5),

        HIIT("HIIT模式", "ACSM 高强度无氧乳酸阈值区间 (76-96% HRR)",
            Pair(0.76, 0.96), 180, 0.45, 0.6, 1.0),

        ENDURANCE("耐力模式", "ACSM 高级稳态输出区间 (65-75% HRR)",
            Pair(0.65, 0.75), 360, 0.40, 1.3, 0.7),

        RECOVERY("康复模式", "ACSM 低等级修复区间 (<30% HRR)",
            Pair(0.20, 0.30), 420, 0.20, 1.5, 0.2),

        CUSTOM("自定义模式", "依据界面用户设定的绝对数值",
            Pair(0.5, 0.8), 300, 0.4, 1.0, 0.5)
    }

    enum class TrainingPhase(val displayName: String) {
        WARMUP("热身阶段"),
        RAMP_UP("快速提升阶段"),
        FINE_TUNE("精细调整阶段"),
        MAINTAIN("维持阶段"),
        COOL_DOWN("冷身与评价阶段"),              // HRR1 测试期
        FHS_INTERVENTION("医疗强制干预阶段")      // FHS 紧急阻断期
    }

    data class TrainingSnapshot(
        val timestamp: Long,
        val duration: Long,
        val heartRate: Int,
        val resistance: Int,
        val phase: TrainingPhase,
        val fhsFatigueScore: Double,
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
        val restingHr: Int,
        var customTargetHrLower: Int,
        var customTargetHrUpper: Int,
        val snapshots: MutableList<TrainingSnapshot> = mutableListOf(),
        var totalAdjustments: Int = 0,
        var avgHeartRate: Double = 0.0,
        var timeInTargetZone: Long = 0L,
        var maxFatigueLevel: Double = 0.0,
        var hrr1Score: Int? = null           // 停蹬一分钟心率回落数 (FHS 核心评奖指标)
    )

    data class FhsFatigueMetrics(
        var exponentialCardiacStress: Double = 0.0,     // 呈指数剧增的心脏压迫指数
        var timeBelowThreshold: Long = 0L,              // 在安全区的时间(秒)
        var recoveryRate: Double = 1.0,                 // 恢复补偿效率
        var overallRiskScore: Double = 0.0              // 绝对风险系数 (0.0-1.0)
    )

    private var currentMode: TrainingMode = TrainingMode.CARDIO
    private var currentPhase: TrainingPhase = TrainingPhase.WARMUP
    private val fatigueMetrics = FhsFatigueMetrics()
    private var currentSession: TrainingSession? = null

    // 多传感器融合疲劳系统
    private val fusionFatigueSystem = MultiSensorFusionFatigue()
    private var latestFusionResult: FusionFatigueResult? = null
    private var currentPower: Int = 0
    private var currentCadence: Int = 0

    // 优化版PID控制器
    private val optimizedHrController = OptimizedHeartRateController()
    private val optimizedPowerController = OptimizedPowerController()

    // 核心人体生理参数
    private var maxHr: Int = 200
    private var restingHr: Int = 60
    private var hrReserve: Int = 140
    
    // 动态靶心率 (随阶段与干预实时浮动)
    private var dynamicTargetHrLower: Int = 100
    private var dynamicTargetHrUpper: Int = 120

    // 控制与历史流
    private val hrHistory = mutableListOf<Pair<Long, Int>>()
    private var lastAdjustmentTime: Long = 0
    private var coolDownStartTime: Long = 0
    private var peakHrBeforeCoolDown: Int = 0

    companion object {
        private const val FHS_CRITICAL_RISK_THRESHOLD = 0.85
        private const val MIN_ADJUST_INTERVAL = 5L
    }

    fun initialize(
        mode: TrainingMode,
        maxHr: Int,
        targetHrLower: Int,
        targetHrUpper: Int,
        restingHr: Int = 60
    ) {
        this.currentMode = mode
        this.maxHr = maxHr.coerceAtLeast(100)
        this.restingHr = restingHr.coerceIn(40, 100)
        this.hrReserve = this.maxHr - this.restingHr
        
        // 生成真正的心率靶向 (ACSM 卡氏公式推导)
        if (mode == TrainingMode.CUSTOM) {
            this.dynamicTargetHrLower = targetHrLower
            this.dynamicTargetHrUpper = targetHrUpper
        } else {
            this.dynamicTargetHrLower = (this.restingHr + this.hrReserve * mode.hrrRange.first).toInt()
            this.dynamicTargetHrUpper = (this.restingHr + this.hrReserve * mode.hrrRange.second).toInt()
        }

        currentSession = TrainingSession(
            sessionId = "acsm_fhs_${System.currentTimeMillis()}",
            startTime = System.currentTimeMillis(),
            mode = mode,
            maxHr = this.maxHr,
            restingHr = this.restingHr,
            customTargetHrLower = this.dynamicTargetHrLower,
            customTargetHrUpper = this.dynamicTargetHrUpper
        )

        hrHistory.clear()
        fatigueMetrics.exponentialCardiacStress = 0.0
        fatigueMetrics.overallRiskScore = 0.0
        currentPhase = TrainingPhase.WARMUP
    }

    fun processHeartRate(
        currentTime: Long,
        heartRate: Int,
        currentResistance: Int
    ): Int? {
        if (currentSession == null) return null

        val durationSec = (currentTime - currentSession!!.startTime) / 1000

        hrHistory.add(Pair(currentTime, heartRate))
        if(hrHistory.size > 100) hrHistory.removeAt(0)

        // 核心1：FHS 指数疲劳评价体系
        updateFhsFatigueMetrics(heartRate, durationSec)

        // 核心1.5：多传感器融合疲劳评估
        updateFusionFatigue(heartRate, durationSec)

        // 核心2：判定当前状态
        updateTrainingPhase(heartRate, durationSec)

        // 生成记录快照
        val snapshot = TrainingSnapshot(
            currentTime, durationSec, heartRate, currentResistance, 
            currentPhase, fatigueMetrics.overallRiskScore, 
            dynamicTargetHrLower, dynamicTargetHrUpper, currentMode
        )
        currentSession?.snapshots?.add(snapshot)
        if (currentSession!!.snapshots.size > 2000) currentSession!!.snapshots.removeAt(0)

        // 限流下发指令
        val adjustInterval = if (currentPhase == TrainingPhase.FHS_INTERVENTION) 5L else 15L
        if (currentTime - lastAdjustmentTime < adjustInterval * 1000) {
            return null
        }
        lastAdjustmentTime = currentTime

        // 核心3：驱动控制器产生最新阻力
        val newResistance = when (currentPhase) {
            TrainingPhase.WARMUP -> acsmWarmUpControl(heartRate, currentResistance, durationSec)
            TrainingPhase.FHS_INTERVENTION -> fhsInterventionControl(heartRate, currentResistance)
            TrainingPhase.COOL_DOWN -> fhsHrRecoveryEvaluation(heartRate, currentResistance, durationSec)
            TrainingPhase.RAMP_UP -> rampUpControl(heartRate, currentResistance)
            TrainingPhase.FINE_TUNE -> fineTuneControl(heartRate, currentResistance)
            TrainingPhase.MAINTAIN -> maintainControl(heartRate, currentResistance)
        }

        if (newResistance != currentResistance) {
            currentSession!!.totalAdjustments++
        }

        return newResistance.coerceIn(1, 32)
    }

    /**
     * 更新额外传感器数据（功率、踏频）
     * 当有额外数据时，融合疲劳评估会更准确
     */
    fun updateSensorData(power: Int, cadence: Int) {
        this.currentPower = power
        this.currentCadence = cadence
    }

    /**
     * 多传感器融合疲劳评估
     * 使用心率、功率、踏频进行交叉验证
     */
    private fun updateFusionFatigue(hr: Int, duration: Long) {
        // 构建心率指标
        val hrMetrics = HeartRateMetrics(
            currentHr = hr,
            hrReserve = ((hr - restingHr).toDouble() / hrReserve).coerceIn(0.0, 1.0),
            hrRecovery = 0.0,  // 需要历史数据计算
            hrAsymmetry = 0.0,
            heartRateDrift = 0.0,  // 需要历史数据计算
            chronotropicIndex = 1.0,
            hrZoneRatio = calculateHrZoneRatio(hr)
        )

        // 构建功率指标（如果有数据）
        val powerMetrics = PowerMetrics(
            currentPower = currentPower,
            normalizedPower = currentPower.toDouble(),
            powerDecayRate = 0.0,
            powerVariability = 0.0,
            efficiencyIndex = if (currentCadence > 0) currentPower.toDouble() / currentCadence else 1.0,
            torqueEffectiveness = 0.0,
            intensityFactor = 0.0,
            trainingStressScore = 0.0
        )

        // 构建踏频指标（如果有数据）
        val cadenceMetrics = CadenceMetrics(
            currentCadence = currentCadence,
            cadenceStability = 1.0,
            cadenceAsymmetry = 0.0,
            pedalSmoothness = 1.0,
            torqueEffectiveness = 0.0,
            legFatigueIndex = 0.0,
            cadenceVariability = 0.0
        )

        // 简化的ECG指标（需要ECG传感器数据时扩展）
        val ecgMetrics = EcgMetrics(
            hrv = 0.0,
            sdnn = 0.0,
            rmssd = 0.0,
            lfHfRatio = 1.0,
            stSegment = 0.0,
            qrsWidth = 0.0,
            tWaveAmplitude = 0.0,
            pnn50 = 0.0,
            heartRateFromEcg = hr
        )

        // 调用融合算法
        latestFusionResult = fusionFatigueSystem.calculateFusedFatigue(
            ecg = ecgMetrics,
            hr = hrMetrics,
            power = powerMetrics,
            cadence = cadenceMetrics,
            duration = duration
        )
    }

    /**
     * 计算心率在靶区内的比例
     */
    private fun calculateHrZoneRatio(hr: Int): Double {
        if (hrHistory.isEmpty()) return 1.0

        val inZoneCount = hrHistory.count { it.second in dynamicTargetHrLower..dynamicTargetHrUpper }
        return inZoneCount.toDouble() / hrHistory.size
    }

    private fun updateFhsFatigueMetrics(hr: Int, duration: Long) {
        // FHS 危险累积模型：非线性剥削
        val hrRatio = (hr - restingHr).toDouble() / hrReserve
        
        // 使用 FHS 公式计算心脏应激增量
        val stressIncrement = FhsFatigueModel.calculateCardiacStressIncrement(
            hrRatio = hrRatio,
            sensitivity = currentMode.fhsFatigueSensitivity,
            alpha = 1.5,
            beta = 2.0,
            dt = 5.0
        )
        fatigueMetrics.exponentialCardiacStress += stressIncrement
        
        // 使用 FHS 阶梯风险评估
        val riskAssessment = FhsFatigueModel.calculateRiskLevel(
            cumulativeStress = fatigueMetrics.exponentialCardiacStress
        )
        
        // 使用 FHS 阶梯干预
        if (riskAssessment.level >= FhsFatigueModel.RiskLevel.HIGH) {
            val intervention = FhsFatigueModel.calculateIntervention(
                riskLevel = riskAssessment.level,
                targetHrLower = dynamicTargetHrLower,
                targetHrUpper = dynamicTargetHrUpper,
                currentResistance = 0
            )
            // 可以在这里应用干预措施
        }

        if (hr > dynamicTargetHrUpper) {
            val exceedRatio = (hrRatio - currentMode.hrrRange.second).coerceAtLeast(0.01)
            // 指数级突增疲劳
            val stressSpike = exp(exceedRatio * 15.0 * currentMode.fhsFatigueSensitivity) - 1.0
            fatigueMetrics.exponentialCardiacStress += stressSpike
            fatigueMetrics.timeBelowThreshold = 0
        } else if (hr < dynamicTargetHrLower) {
            fatigueMetrics.timeBelowThreshold += 5
            fatigueMetrics.exponentialCardiacStress = (fatigueMetrics.exponentialCardiacStress - 0.3 * fatigueMetrics.recoveryRate).coerceAtLeast(0.0)
        }

        // 映射为危险系数 (0.0-1.0)
        val baseRisk = (fatigueMetrics.exponentialCardiacStress / 100.0).coerceIn(0.0, 1.0)
        fatigueMetrics.overallRiskScore = baseRisk
        
        currentSession?.let {
            it.maxFatigueLevel = maxOf(it.maxFatigueLevel, fatigueMetrics.overallRiskScore)
        }
    }

    private fun updateTrainingPhase(hr: Int, duration: Long) {
        val warmUpDuration = currentMode.warmUpDuration

        // 获取 FHS 风险评估
        val riskAssessment = FhsFatigueModel.calculateRiskLevel(
            cumulativeStress = fatigueMetrics.exponentialCardiacStress
        )

        // FHS 阶梯干预：根据风险等级自动调整靶区
        if (riskAssessment.level >= FhsFatigueModel.RiskLevel.HIGH) {
            val intervention = FhsFatigueModel.calculateIntervention(
                riskLevel = riskAssessment.level,
                targetHrLower = dynamicTargetHrLower,
                targetHrUpper = dynamicTargetHrUpper,
                currentResistance = 0
            )
            // 应用干预：降低靶心率
            if (intervention.adjustedHrLower > 0) {
                dynamicTargetHrLower = intervention.adjustedHrLower
                dynamicTargetHrUpper = intervention.adjustedHrUpper
            }
        }

        currentPhase = when {
            // FHS 风险临界：强制干预
            riskAssessment.level >= FhsFatigueModel.RiskLevel.CRITICAL -> 
                TrainingPhase.FHS_INTERVENTION
            
            // 仍属于热身期
            duration < warmUpDuration -> TrainingPhase.WARMUP
            
            // 热身完毕，快速爬升区间
            hr < dynamicTargetHrLower - 15 -> TrainingPhase.RAMP_UP
            
            // 到达靶向边缘
            hr !in (dynamicTargetHrLower - 5)..(dynamicTargetHrUpper + 5) -> TrainingPhase.FINE_TUNE
            
            // 精准维持区
            else -> TrainingPhase.MAINTAIN
        }
    }

    private fun acsmWarmUpControl(hr: Int, resistance: Int, duration: Long): Int {
        val progress = (duration.toDouble() / currentMode.warmUpDuration).coerceIn(0.0, 1.0)
        val hrrTarget = currentMode.warmUpTargetHrr * progress
        val currentTargetHr = (restingHr + hrReserve * hrrTarget).toInt()
        
        val targetResistance = 5 + (12 * progress)
        return when {
            hr < currentTargetHr - 5 -> (targetResistance + 1).toInt().coerceAtMost(20)
            hr > currentTargetHr + 5 -> (targetResistance - 1).toInt().coerceAtLeast(1)
            else -> targetResistance.toInt()
        }
    }

    private fun fhsInterventionControl(hr: Int, resistance: Int): Int {
        // 心脏重压夺权：强制清空阻力负荷
        dynamicTargetHrUpper = (restingHr + hrReserve * 0.4).toInt() // 强刷回极弱有氧态
        dynamicTargetHrLower = (restingHr + hrReserve * 0.2).toInt()
        
        return if (hr > dynamicTargetHrUpper) {
            (resistance * 0.5).toInt().coerceAtLeast(1) // 爆降阻力
        } else {
            resistance
        }
    }

    private fun fhsHrRecoveryEvaluation(hr: Int, resistance: Int, duration: Long): Int {
        if (coolDownStartTime == 0L) {
            coolDownStartTime = duration
            peakHrBeforeCoolDown = hrHistory.maxOfOrNull { it.second } ?: hr
        }
        
        // 满一分钟检测 FHS 核心指标 (HRR1 = Peak HR - HR after 1 minute)
        if (duration - coolDownStartTime >= 60 && currentSession?.hrr1Score == null) {
            currentSession?.hrr1Score = peakHrBeforeCoolDown - hr
        }
        
        return 1.coerceAtLeast((resistance * 0.8).toInt())
    }

    private fun rampUpControl(hr: Int, resistance: Int): Int {
        // 使用PID控制器进行快速提升
        val adjustment = optimizedHrController.compute(
            dynamicTargetHrLower, dynamicTargetHrUpper, hr,
            fatigueMetrics.overallRiskScore
        )
        return (resistance + adjustment.toInt() + 1).coerceIn(1, 32)  // 稍微积极一点
    }

    private fun fineTuneControl(hr: Int, resistance: Int): Int {
        // 使用PID控制器进行精细调整
        val adjustment = optimizedHrController.compute(
            dynamicTargetHrLower, dynamicTargetHrUpper, hr,
            fatigueMetrics.overallRiskScore
        )
        return (resistance + adjustment.toInt()).coerceIn(1, 32)
    }

    private fun maintainControl(hr: Int, resistance: Int): Int {
        // 使用PID控制器进行稳定维持
        val adjustment = optimizedHrController.compute(
            dynamicTargetHrLower, dynamicTargetHrUpper, hr,
            fatigueMetrics.overallRiskScore
        )
        return (resistance + adjustment.toInt()).coerceIn(1, 32)
    }

    /**
     * 使用 ACSM 公式估算当前心率对应的功率
     * 
     * 公式：Power = (HR - HRrest) / HRR × 对应FTP比例 × FTP
     */
    fun estimateTargetPower(userFtp: Int, powerMode: AcsmLoadCalculator.AcssPowerMode): Int {
        val currentHr = hrHistory.lastOrNull()?.second ?: 0
        if (currentHr <= 0 || userFtp <= 0) return 0
        
        // 使用 ACSM 心率→功率映射
        val estimate = AcsmLoadCalculator.estimatePowerFromHeartRate(
            currentHr = currentHr,
            targetHrLower = dynamicTargetHrLower,
            targetHrUpper = dynamicTargetHrUpper,
            userFtp = userFtp,
            powerMode = powerMode
        )
        return estimate.targetPower
    }

    /**
     * 获取 FHS 风险评估
     */
    fun getFhsRiskAssessment(): FhsFatigueModel.RiskAssessment {
        return FhsFatigueModel.calculateRiskLevel(
            cumulativeStress = fatigueMetrics.exponentialCardiacStress
        )
    }

    /**
     * 获取HRR1心肺功能评估
     */
    fun getHrr1Assessment(): FhsFatigueModel.Hrr1Assessment? {
        val hrr1 = currentSession?.hrr1Score ?: return null
        val peakHr = peakHrBeforeCoolDown
        return if (peakHr > 0 && hrr1 > 0) {
            FhsFatigueModel.assessHrr1(peakHr, hrr1)
        } else null
    }

    /**
     * 获取PID控制器状态（调试用）
     */
    fun getControllerStatus(): OptimizedHeartRateController.PidInfo {
        return optimizedHrController.getPidParameters()
    }

    fun getCurrentPhase(): TrainingPhase = currentPhase
    fun getFatigueLevel(): Double = fatigueMetrics.overallRiskScore
    
    /**
     * 获取融合疲劳度（优先使用多传感器融合结果）
     */
    fun getFusedFatigueLevel(): Double {
        return latestFusionResult?.overallFatigue?.div(100.0) ?: fatigueMetrics.overallRiskScore
    }
    
    /**
     * 获取详细的融合疲劳结果
     */
    fun getFusionResult(): FusionFatigueResult? = latestFusionResult
    
    /**
     * 获取各维度疲劳指标
     */
    fun getFatigueBreakdown(): FatigueBreakdown? {
        return latestFusionResult?.let {
            FatigueBreakdown(
                ecgFatigue = it.ecgFatigue,
                hrFatigue = it.hrFatigue,
                powerFatigue = it.powerFatigue,
                cadenceFatigue = it.cadenceFatigue,
                confidence = it.confidence,
                riskLevel = it.riskLevel.name
            )
        }
    }
    
    data class FatigueBreakdown(
        val ecgFatigue: Double,
        val hrFatigue: Double,
        val powerFatigue: Double,
        val cadenceFatigue: Double,
        val confidence: Double,
        val riskLevel: String
    )
    fun endSession() {
        currentSession?.let { it.endTime = System.currentTimeMillis() }
    }
}
