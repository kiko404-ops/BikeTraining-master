package z.bike.fhs

import kotlin.math.exp
import kotlin.math.ln

/**
 * FHS (Framingham Heart Study) 心血管疲劳干预模型
 * 
 * 基于佛明翰心脏研究的非线性风险评估：
 * 1. 心脏应激累积指数（指数级增长）
 * 2. 阶梯式干预阈值
 * 3. 心血管事件风险预测
 * 4. 自主神经功能评估
 */
object FhsFatigueModel {

    // ============================================
    // FHS 风险阶梯阈值
    // ============================================
    const val RISK_LOW = 0.30       // 低风险
    const val RISK_MODERATE = 0.50  // 中等风险
    const val RISK_HIGH = 0.75      // 高风险
    const val RISK_CRITICAL = 0.85  // 临界风险 - 触发干预
    const val RISK_DANGER = 0.95    // 危险 - 强制阻断

    /**
     * ============================================
     * 公式 1: FHS 心脏应激累积公式
     * ============================================
     * 
     * 基于心率储备比值的指数增长模型：
     * 
     * dStress/dt = HR_ratio^α × S × exp(β × HR_ratio)
     * 
     * 离散化：
     * Stress(t+1) = Stress(t) + HR_ratio^α × S × exp(β × HR_ratio) × Δt
     * 
     * 其中：
     * - HR_ratio = (HR - HRrest) / HRR  (心率储备使用率)
     * - S = 模式敏感系数 (0.1-2.0)
     * - α = 累积指数 (通常 1.5)
     * - β = 非线性系数 (通常 2.0)
     * - Δt = 时间步长 (通常 5秒)
     */
    fun calculateCardiacStressIncrement(
        hrRatio: Double,           // 当前心率储备使用率 (0-1)
        sensitivity: Double = 0.5, // 模式敏感系数
        alpha: Double = 1.5,       // 累积指数
        beta: Double = 2.0,        // 非线性系数
        dt: Double = 5.0           // 时间步长（秒）
    ): Double {
        // 保护：只在心率高于静息心率时累积
        if (hrRatio <= 0) return 0.0
        
        // 指数级增长公式
        val stressRate = hrRatio.pow(alpha) * sensitivity * exp(beta * hrRatio)
        return stressRate * dt / 60.0  // 归一化为每分钟
    }

    /**
     * ============================================
     * 公式 2: FHS 阶梯风险评估
     * ============================================
     * 
     * 基于累积应激的分级风险：
     * 
     * Risk = 1 - exp(-λ × Stress)
     * 
     * 离散阶梯：
     * - Risk < 0.30: 安全区 (无干预)
     * - Risk 0.30-0.50: 监控区 (记录)
     * - Risk 0.50-0.75: 警告区 (建议调整)
     * - Risk 0.75-0.85: 干预区 (自动降低强度)
     * - Risk > 0.85: 阻断区 (强制停止)
     */
    fun calculateRiskLevel(cumulativeStress: Double): RiskAssessment {
        // FHS 风险转换函数
        val risk = 1.0 - exp(-0.5 * cumulativeStress)
        
        val level = when {
            risk >= RISK_DANGER -> RiskLevel.DANGER
            risk >= RISK_CRITICAL -> RiskLevel.CRITICAL
            risk >= RISK_HIGH -> RiskLevel.HIGH
            risk >= RISK_MODERATE -> RiskLevel.MODERATE
            else -> RiskLevel.LOW
        }
        
        val action = when (level) {
            RiskLevel.LOW -> RiskAction.NONE
            RiskLevel.MODERATE -> RiskAction.RECORD
            RiskLevel.HIGH -> RiskAction.SUGGEST_REDUCTION
            RiskLevel.CRITICAL -> RiskAction.AUTO_REDUCE
            RiskLevel.DANGER -> RiskAction.FORCE_STOP
        }
        
        return RiskAssessment(
            riskScore = risk.coerceIn(0.0, 1.0),
            level = level,
            recommendedAction = action,
            canContinue = level.ordinal < RiskLevel.CRITICAL.ordinal
        )
    }

    /**
     * ============================================
     * 公式 3: FHS 阶梯干预算法
     * ============================================
     * 
     * 根据风险等级自动调整训练：
     * 
     * Level 1 (HIGH): TargetHR × 0.95
     * Level 2 (CRITICAL): TargetHR × 0.85, 降阻力 20%
     * Level 3 (DANGER): 立即停止，阻力归1
     */
    fun calculateIntervention(
        riskLevel: RiskLevel,
        targetHrLower: Int,
        targetHrUpper: Int,
        currentResistance: Int
    ): Intervention {
        return when (riskLevel) {
            RiskLevel.LOW, RiskLevel.MODERATE -> Intervention(
                adjustedHrLower = targetHrLower,
                adjustedHrUpper = targetHrUpper,
                resistanceMultiplier = 1.0,
                message = "训练状态正常"
            )
            
            RiskLevel.HIGH -> Intervention(
                adjustedHrLower = (targetHrLower * 0.95).toInt(),
                adjustedHrUpper = (targetHrUpper * 0.95).toInt(),
                resistanceMultiplier = 0.9,
                message = "⚠️ 疲劳度较高，建议降低训练强度"
            )
            
            RiskLevel.CRITICAL -> Intervention(
                adjustedHrLower = (targetHrLower * 0.85).toInt(),
                adjustedHrUpper = (targetHrUpper * 0.85).toInt(),
                resistanceMultiplier = 0.7,
                message = "⚠️ 心脏负荷过高！自动降低强度"
            )
            
            RiskLevel.DANGER -> Intervention(
                adjustedHrLower = 0,
                adjustedHrUpper = 0,
                resistanceMultiplier = 0.0,  // 强制卸力
                message = "🚨 紧急！请立即停止训练并休息"
            )
        }
    }

    /**
     * ============================================
     * 公式 4: FHS 心率恢复评估 (HRR1)
     * ============================================
     * 
     * 停止运动后1分钟的心率下降值：
     * 
     * HRR1 = HR_peak - HR_after_1min
     * 
     * FHS 风险分层：
     * - HRR1 > 12 bpm: 低风险
     * - HRR1 8-12 bpm: 中等风险
     * - HRR1 < 8 bpm: 高风险（心血管事件风险增加）
     * - HRR1 < 4 bpm: 危险（建议医学评估）
     */
    fun assessHrr1(peakHr: Int, hrr1: Int): Hrr1Assessment {
        val level = when {
            hrr1 > 12 -> Hrr1Level.NORMAL
            hrr1 > 8 -> Hrr1Level.LOW
            hrr1 > 4 -> Hrr1Level.MODERATE
            else -> Hrr1Level.HIGH
        }
        
        val message = when (level) {
            Hrr1Level.NORMAL -> "心肺功能良好"
            Hrr1Level.LOW -> "心肺功能一般，建议增加有氧训练"
            Hrr1Level.MODERATE -> "心肺功能偏低，建议医学咨询"
            Hrr1Level.HIGH -> "心肺恢复较差，强烈建议医学评估"
        }
        
        return Hrr1Assessment(
            peakHr = peakHr,
            hrr1 = hrr1,
            level = level,
            message = message,
            recoveryScore = (hrr1.toDouble() / 20.0).coerceIn(0.0, 1.0)
        )
    }

    /**
     * ============================================
     * 公式 5: FHS 自主神经平衡指数
     * ============================================
     * 
     * 基于HRV频域分析：
     * 
     * LF/HF Ratio > 2.0: 交感神经主导（疲劳/压力）
     * LF/HF Ratio 1.0-2.0: 平衡
     * LF/HF Ratio < 1.0: 副交感主导（恢复良好）
     */
    fun calculateAutonomicBalance(lfHfRatio: Double): AutonomicBalance {
        return when {
            lfHfRatio > 4.0 -> AutonomicBalance(
                status = "严重交感主导",
                fatigueRisk = 0.9,
                recommendation = "立即休息，可能过度训练"
            )
            lfHfRatio > 2.0 -> AutonomicBalance(
                status = "交感神经主导",
                fatigueRisk = 0.6,
                recommendation = "注意休息，降低训练强度"
            )
            lfHfRatio > 1.0 -> AutonomicBalance(
                status = "平衡",
                fatigueRisk = 0.2,
                recommendation = "自主神经功能正常"
            )
            else -> AutonomicBalance(
                status = "副交感主导",
                fatigueRisk = 0.1,
                recommendation = "恢复良好，可以继续训练"
            )
        }
    }

    /**
     * ============================================
     * 公式 6: 综合风险评分
     * ============================================
     * 
     * TotalRisk = w1×CardiacRisk + w2×AutonomicRisk + w3×DriftRisk + w4×DurationRisk
     * 
     * 权重：
     * - w1 = 0.35 (心脏应激)
     * - w2 = 0.25 (自主神经)
     * - w3 = 0.20 (心率漂移)
     * - w4 = 0.20 (持续时间)
     */
    fun calculateComprehensiveRisk(
        cardiacRisk: Double,
        autonomicRisk: Double,
        cardiacDrift: Double,
        durationMinutes: Int,
        maxDuration: Int = 60
    ): ComprehensiveRisk {
        // 持续时间风险（越接近上限风险越高）
        val durationRisk = (durationMinutes.toDouble() / maxDuration).coerceIn(0.0, 1.0)
        
        // 心率漂移风险
        val driftRisk = (cardiacDrift * 10).coerceIn(0.0, 1.0)
        
        // 加权综合
        val totalRisk = 0.35 * cardiacRisk + 
                       0.25 * autonomicRisk + 
                       0.20 * driftRisk + 
                       0.20 * durationRisk
        
        return ComprehensiveRisk(
            totalRisk = totalRisk.coerceIn(0.0, 1.0),
            components = RiskComponents(
                cardiacRisk = cardiacRisk,
                autonomicRisk = autonomicRisk,
                driftRisk = driftRisk,
                durationRisk = durationRisk
            ),
            recommendation = generateRecommendation(totalRisk)
        )
    }

    private fun generateRecommendation(totalRisk: Double): String {
        return when {
            totalRisk >= 0.85 -> "立即停止训练！心血管负荷过高"
            totalRisk >= 0.70 -> "强烈建议降低强度，监测心率变化"
            totalRisk >= 0.50 -> "建议适当休息，注意补水"
            totalRisk >= 0.30 -> "训练状态良好，注意心率波动"
            else -> "状态正常，可继续训练"
        }
    }

    // 扩展函数：幂运算
    private fun Double.pow(exp: Double): Double {
        return kotlin.math.pow(this, exp)
    }

    // 数据类和枚举
    data class RiskAssessment(
        val riskScore: Double,
        val level: RiskLevel,
        val recommendedAction: RiskAction,
        val canContinue: Boolean
    )

    enum class RiskLevel(val description: String) {
        LOW("低风险"),
        MODERATE("中等风险"),
        HIGH("高风险"),
        CRITICAL("临界风险"),
        DANGER("危险")
    }

    enum class RiskAction(val description: String) {
        NONE("无操作"),
        RECORD("记录"),
        SUGGEST_REDUCTION("建议降低强度"),
        AUTO_REDUCE("自动降低强度"),
        FORCE_STOP("强制停止")
    }

    data class Intervention(
        val adjustedHrLower: Int,
        val adjustedHrUpper: Int,
        val resistanceMultiplier: Double,
        val message: String
    )

    data class Hrr1Assessment(
        val peakHr: Int,
        val hrr1: Int,
        val level: Hrr1Level,
        val message: String,
        val recoveryScore: Double
    )

    enum class Hrr1Level {
        NORMAL, LOW, MODERATE, HIGH
    }

    data class AutonomicBalance(
        val status: String,
        val fatigueRisk: Double,
        val recommendation: String
    )

    data class ComprehensiveRisk(
        val totalRisk: Double,
        val components: RiskComponents,
        val recommendation: String
    )

    data class RiskComponents(
        val cardiacRisk: Double,
        val autonomicRisk: Double,
        val driftRisk: Double,
        val durationRisk: Double
    )
}
