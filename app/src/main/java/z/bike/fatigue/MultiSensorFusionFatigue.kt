package z.bike.fatigue

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 多传感器融合疲劳评估系统
 * 贝叶斯加权 + 交叉验证 + 趋势预测
 */
class MultiSensorFusionFatigue {

    // 各维度分析器
    private val ecgAnalyzer = EcgFatigueAnalyzer()
    private val hrAnalyzer = HeartRateFatigueAnalyzer()
    private val powerAnalyzer = PowerFatigueAnalyzer()
    private val cadenceAnalyzer = CadenceFatigueAnalyzer()

    // 疲劳权重（动态调整）
    private var weights = FatigueWeights()

    // 历史窗口（用于趋势分析）
    private val historyWindow = mutableListOf<FatigueSnapshot>()
    private val windowSize = 60  // 60个采样点窗口

    // 风险阈值
    private val riskThresholds = mapOf(
        RiskLevel.SAFE to 30.0,
        RiskLevel.CAUTION to 50.0,
        RiskLevel.WARNING to 75.0,
        RiskLevel.DANGER to 100.0
    )

    /**
     * 核心融合算法
     * 
     * @param ecg 心电指标
     * @param hr 心率指标
     * @param power 功率指标
     * @param cadence 踏频指标
     * @param duration 训练时长 (秒)
     * @return 综合疲劳评估结果
     */
    fun calculateFusedFatigue(
        ecg: EcgMetrics,
        hr: HeartRateMetrics,
        power: PowerMetrics,
        cadence: CadenceMetrics,
        duration: Long
    ): FusionFatigueResult {

        // 1. 各维度独立评分
        val ecgScore = ecgAnalyzer.calculate(ecg)
        val hrScore = hrAnalyzer.calculate(hr)
        val powerScore = powerAnalyzer.calculate(power)
        val cadenceScore = cadenceAnalyzer.calculate(cadence)

        // 2. 交叉验证：检测数据一致性
        val crossValidation = performCrossValidation(ecg, hr, power, cadence)

        // 3. 动态权重调整（基于置信度）
        val adjustedWeights = adjustWeightsByConfidence(crossValidation)

        // 4. 加权融合
        val rawFatigue = (
            ecgScore * adjustedWeights.ecgWeight +
            hrScore * adjustedWeights.hrWeight +
            powerScore * adjustedWeights.powerWeight +
            cadenceScore * adjustedWeights.cadenceWeight
        )

        // 5. 趋势分析（指数平滑）
        val trendFatigue = applyExponentialSmoothing(rawFatigue)

        // 6. 风险等级判定
        val riskLevel = assessRiskLevel(trendFatigue, crossValidation)

        // 7. 智能建议
        val recommendation = generateRecommendation(riskLevel, crossValidation)

        return FusionFatigueResult(
            overallFatigue = trendFatigue.coerceIn(0.0, 100.0),
            ecgFatigue = ecgScore,
            hrFatigue = hrScore,
            powerFatigue = powerScore,
            cadenceFatigue = cadenceScore,
            confidence = crossValidation.overallConfidence,
            riskLevel = riskLevel,
            recommendedAction = recommendation,
            crossValidation = crossValidation
        )
    }

    /**
     * 交叉验证：检测多传感器数据一致性
     * 
     * 理论基础：
     * - 心率和功率应正相关（功率增加 → 心率增加）
     * - 心电HR应与HR传感器一致
     * - 踏频和功率应正相关（但非线性）
     */
    private fun performCrossValidation(
        ecg: EcgMetrics,
        hr: HeartRateMetrics,
        power: PowerMetrics,
        cadence: CadenceMetrics
    ): CrossValidationMetrics {

        // 心率-功率相关性
        val hrPowerCorr = calculateHrPowerCorrelation(hr, power)

        // 心电-心率一致性
        val ecgHrConsistency = calculateEcgHrConsistency(ecg, hr)

        // 踏频-功率耦合度
        val cadencePowerCoupling = calculateCadencePowerCoupling(cadence, power)

        // 综合置信度
        val overallConfidence = (hrPowerCorr + ecgHrConsistency + cadencePowerCoupling) / 3.0

        // 疲劳趋势判定
        val trend = analyzeTrend()

        return CrossValidationMetrics(
            hrPowerCorrelation = hrPowerCorr.coerceIn(0.0, 1.0),
            ecgHrConsistency = ecgHrConsistency.coerceIn(0.0, 1.0),
            cadencePowerCoupling = cadencePowerCoupling.coerceIn(0.0, 1.0),
            overallConfidence = overallConfidence.coerceIn(0.0, 1.0),
            fatigueTrend = trend
        )
    }

    /**
     * 心率-功率相关性分析
     * 正常情况下，功率增加应导致心率增加
     */
    private fun calculateHrPowerCorrelation(hr: HeartRateMetrics, power: PowerMetrics): Double {
        // 简化判断：心率储备和效率指数的关系
        val expectedHrForPower = power.currentPower * 1.5 + 60  // 简化公式
        val actualHr = hr.currentHr.toDouble()

        val deviation = abs(actualHr - expectedHrForPower) / expectedHrForPower
        return (1.0 - deviation).coerceIn(0.0, 1.0)
    }

    /**
     * 心电-心率一致性
     * ECG计算的心率应与传感器心率一致
     */
    private fun calculateEcgHrConsistency(ecg: EcgMetrics, hr: HeartRateMetrics): Double {
        if (ecg.heartRateFromEcg <= 0) return 0.8  // 默认置信度

        val deviation = abs(ecg.heartRateFromEcg - hr.currentHr).toDouble() / hr.currentHr
        return (1.0 - deviation).coerceIn(0.0, 1.0)
    }

    /**
     * 踏频-功率耦合度
     * 踏频和功率应存在一定的耦合关系
     */
    private fun calculateCadencePowerCoupling(cadence: CadenceMetrics, power: PowerMetrics): Double {
        if (cadence.currentCadence <= 0 || power.currentPower <= 0) return 0.5

        // 功率/踏频比值应在合理范围内
        val ratio = power.currentPower.toDouble() / cadence.currentCadence

        return when {
            ratio in 0.5..3.0 -> 0.9   // 正常范围
            ratio in 0.3..0.5 -> 0.7   // 偏低
            ratio in 3.0..5.0 -> 0.7   // 偏高
            ratio in 0.1..0.3 -> 0.4   // 异常偏低
            ratio > 5.0 -> 0.4         // 异常偏高
            else -> 0.3                // 严重异常
        }
    }

    /**
     * 动态权重调整
     * 当某传感器数据异常时，降低其权重
     */
    private fun adjustWeightsByConfidence(cv: CrossValidationMetrics): FatigueWeights {
        // 基础权重
        val base = FatigueWeights(0.30, 0.25, 0.25, 0.20)

        // 根据置信度调整权重
        val ecgConfidence = cv.ecgHrConsistency
        val powerConfidence = cv.cadencePowerCoupling

        val adjustedEcg = base.ecgWeight * ecgConfidence
        val adjustedPower = base.powerWeight * powerConfidence

        // 重新归一化
        val total = adjustedEcg + base.hrWeight + adjustedPower + base.cadenceWeight

        return FatigueWeights(
            ecgWeight = adjustedEcg / total,
            hrWeight = base.hrWeight / total,
            powerWeight = adjustedPower / total,
            cadenceWeight = base.cadenceWeight / total
        )
    }

    /**
     * 指数平滑趋势分析
     */
    private fun applyExponentialSmoothing(currentValue: Double): Double {
        val alpha = 0.3  // 平滑系数
        val lastValue = historyWindow.lastOrNull()?.fatigue ?: currentValue

        val smoothed = alpha * currentValue + (1 - alpha) * lastValue

        // 记录历史
        historyWindow.add(FatigueSnapshot(
            timestamp = System.currentTimeMillis(),
            fatigue = smoothed
        ))
        if (historyWindow.size > windowSize) {
            historyWindow.removeAt(0)
        }

        return smoothed
    }

    /**
     * 疲劳趋势分析
     */
    private fun analyzeTrend(): FatigueTrend {
        if (historyWindow.size < 10) return FatigueTrend.STABLE

        val recent10 = historyWindow.takeLast(10)
        val earlier10 = if (historyWindow.size >= 20) {
            historyWindow.subList(historyWindow.size - 20, historyWindow.size - 10)
        } else {
            historyWindow.take(10)
        }

        val recentAvg = recent10.map { it.fatigue }.average()
        val earlierAvg = earlier10.map { it.fatigue }.average()

        val change = recentAvg - earlierAvg

        return when {
            change > 15.0 -> FatigueTrend.RAPID_INCREASE  // 快速上升
            change > 5.0 -> FatigueTrend.INCREASING       // 上升
            change < -5.0 -> FatigueTrend.DECREASING      // 下降
            else -> FatigueTrend.STABLE                    // 稳定
        }
    }

    /**
     * 风险等级判定
     */
    private fun assessRiskLevel(fatigue: Double, cv: CrossValidationMetrics): RiskLevel {
        var risk = when {
            fatigue < 30 -> RiskLevel.SAFE
            fatigue < 50 -> RiskLevel.CAUTION
            fatigue < 75 -> RiskLevel.WARNING
            else -> RiskLevel.DANGER
        }

        // 如果疲劳快速上升，升级风险
        if (cv.fatigueTrend == FatigueTrend.RAPID_INCREASE && 
            risk.ordinal < RiskLevel.WARNING.ordinal) {
            risk = RiskLevel.values()[risk.ordinal + 1]
        }

        // 如果置信度低，升级风险
        if (cv.overallConfidence < 0.5 && 
            risk.ordinal < RiskLevel.WARNING.ordinal) {
            risk = RiskLevel.values()[risk.ordinal + 1]
        }

        return risk
    }

    /**
     * 智能建议生成
     */
    private fun generateRecommendation(risk: RiskLevel, cv: CrossValidationMetrics): String {
        val baseRecommendation = when (risk) {
            RiskLevel.SAFE -> "训练状态良好，继续保持当前强度"
            RiskLevel.CAUTION -> "注意休息，适当补水，考虑降低10%强度"
            RiskLevel.WARNING -> "建议降低训练强度，增加恢复时间，监测心率变化"
            RiskLevel.DANGER -> "立即停止训练！心率异常，请休息并就医检查"
        }

        // 根据趋势补充建议
        val trendRecommendation = when (cv.fatigueTrend) {
            FatigueTrend.RAPID_INCREASE -> " [疲劳快速上升，建议立即调整]"
            FatigueTrend.INCREASING -> " [疲劳持续上升，注意监控]"
            FatigueTrend.DECREASING -> " [正在恢复，保持当前状态]"
            FatigueTrend.STABLE -> ""
        }

        return baseRecommendation + trendRecommendation
    }

    /**
     * 清除历史数据
     */
    fun clearHistory() {
        historyWindow.clear()
        hrAnalyzer.clearHistory()
        powerAnalyzer.clearHistory()
        cadenceAnalyzer.clearHistory()
    }

    /**
     * 获取当前权重配置
     */
    fun getCurrentWeights(): FatigueWeights = weights

    /**
     * 获取历史窗口大小
     */
    fun getHistorySize(): Int = historyWindow.size
}
