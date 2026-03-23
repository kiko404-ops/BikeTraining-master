package z.bike.acsm

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln

/**
 * ACSM (美国运动医学会) 运动负荷计算模型
 * 
 * 核心公式：
 * 1. VO2 = 3.5 + 0.2×速度 + 0.9×速度×坡度（跑步）
 * 2. VO2 = 功率相关公式（骑行）
 * 3. HRR = Karvonen 公式计算靶心率
 * 
 * 实现心率-功率阶梯映射
 */
object AcsmLoadCalculator {

    /**
     * ============================================
     * 公式 1: Karvonen 心率储备公式
     * ============================================
     * 
     * HRR = HRmax - HRrest
     * THR = HRrest + HRR × intensity
     * 
     * 反推：intensity = (THR - HRrest) / HRR
     */
    fun calculateHrrZone(
        maxHr: Int,
        restingHr: Int,
        targetHrLower: Int,
        targetHrUpper: Int
    ): HrrZone {
        val hrr = maxHr - restingHr
        val lowerIntensity = (targetHrLower - restingHr).toDouble() / hrr
        val upperIntensity = (targetHrUpper - restingHr).toDouble() / hrr
        
        return HrrZone(
            hrr = hrr,
            lowerIntensity = lowerIntensity.coerceIn(0.0, 1.0),
            upperIntensity = upperIntensity.coerceIn(0.0, 1.0),
            zoneName = classifyHrrZone(lowerIntensity, upperIntensity)
        )
    }

    /**
     * 根据HRR强度区间分类
     */
    private fun classifyHrrZone(lower: Double, upper: Double): String {
        val midIntensity = (lower + upper) / 2
        return when {
            midIntensity < 0.35 -> "ACSM Zone 1 (恢复)"
            midIntensity < 0.55 -> "ACSM Zone 2 (轻度有氧)"
            midIntensity < 0.70 -> "ACSM Zone 3 (中等有氧)"
            midIntensity < 0.85 -> "ACSM Zone 4 (高强度)"
            else -> "ACSM Zone 5 (最大强度)"
        }
    }

    /**
     * ============================================
     * 公式 2: 心率到功率的 ACSM 阶梯映射
     * ============================================
     * 
     * 基于以下关系：
     * - HR 与 VO2 在稳态下线性相关
     * - VO2 与功率在骑行中近似线性相关
     * - 因此 HR 与功率在稳态下近似线性相关
     * 
     * 公式：Power = HR × k + b
     * 
     * 其中 k = (Power_max - Power_min) / (HR_max - HR_min)
     *      b = Power_min - k × HR_min
     */
    fun estimatePowerFromHeartRate(
        currentHr: Int,
        targetHrLower: Int,
        targetHrUpper: Int,
        userFtp: Int,           // 用户FTP（功能阈值功率）
        powerMode: AcssPowerMode
    ): PowerEstimate {
        val targetHr = (targetHrLower + targetHrUpper) / 2.0
        val hrReserve = targetHr - targetHrUpper  // 半个区间作为缓冲

        // 当前心率对应的目标功率（线性映射）
        val targetPower = when {
            // 心率低于靶区下限，按比例降低功率
            currentHr < targetHrLower -> {
                val deficit = (targetHrLower - currentHr).toDouble() / hrReserve
                val reduction = deficit.coerceAtMost(0.5)  // 最多减少50%
                (userFtp * powerMode.ftpRatioRange.second * (1 - reduction)).toInt()
            }
            // 心率在靶区内，使用当前模式的标准功率
            currentHr in targetHrLower..targetHrUpper -> {
                (userFtp * (powerMode.ftpRatioRange.first + powerMode.ftpRatioRange.second) / 2).toInt()
            }
            // 心率超过靶区上限，按比例增加功率
            else -> {
                val excess = (currentHr - targetHrUpper).toDouble() / hrReserve
                val increase = excess.coerceAtMost(0.3)  // 最多增加30%
                (userFtp * powerMode.ftpRatioRange.first * (1 + increase)).toInt()
            }
        }

        return PowerEstimate(
            targetPower = targetPower,
            minPower = (userFtp * powerMode.ftpRatioRange.first).toInt(),
            maxPower = (userFtp * powerMode.ftpRatioRange.second).toInt(),
            confidence = calculateConfidence(currentHr, targetHrLower, targetHrUpper)
        )
    }

    /**
     * 计算映射置信度
     * 心率越接近靶区中心，置信度越高
     */
    private fun calculateConfidence(currentHr: Int, targetLower: Int, targetUpper: Int): Double {
        val center = (targetLower + targetUpper) / 2.0
        val range = (targetUpper - targetLower) / 2.0
        val deviation = abs(currentHr - center)
        
        return if (range > 0) {
            (1.0 - deviation / range).coerceIn(0.3, 1.0)
        } else {
            0.5
        }
    }

    /**
     * ============================================
     * 公式 3: 功率衰减模型 (Fatigue-Adjusted Power)
     * ============================================
     * 
     * 基于 FHS 疲劳模型的功率调整：
     * 
     * EffectivePower = BasePower × FatigueFactor
     * 
     * FatigueFactor = 1.0 / (1.0 + α × FatigueScore^β)
     * 
     * 其中：
     * - α = 模式敏感系数（0.1-0.5）
     * - β = 非线性指数（通常 2.0）
     * - FatigueScore = FHS 疲劳分数（0-100）
     */
    fun adjustPowerForFatigue(
        basePower: Int,
        fatigueScore: Double,  // 0-100
        sensitivityAlpha: Double = 0.2
    ): Int {
        val normalizedFatigue = fatigueScore / 100.0
        val fatigueFactor = 1.0 / (1.0 + sensitivityAlpha * normalizedFatigue * normalizedFatigue)
        return (basePower * fatigueFactor).toInt()
    }

    /**
     * ============================================
     * 公式 4: ACSM 骑行效率模型
     * ============================================
     * 
     * 基于 ACSM 骑行方程：
     * VO2 (ml/kg/min) = 7.0 + 1.8 × 功率 / 体重 + 3.5
     * 
     * 简化版（不考虑体重）：
     * VO2 = 10.5 + 1.8 × 功率
     */
    fun estimateVo2FromPower(power: Int): Double {
        return 10.5 + 1.8 * power
    }

    /**
     * ============================================
     * 公式 5: 训练压力评分 (TSS)
     * ============================================
     * 
     * TSS = (秒数 × NP × IF) / (FTP × 3600) × 100
     * 
     * 其中：
     * - NP = 标准化功率（Normalized Power）
     * - IF = 强度因子 = NP / FTP
     * - FTP = 功能阈值功率
     */
    fun calculateTss(
        durationSeconds: Long,
        normalizedPower: Double,
        ftp: Int
    ): Double {
        if (ftp <= 0) return 0.0
        val intensityFactor = normalizedPower / ftp
        return (durationSeconds * normalizedPower * intensityFactor) / (ftp * 3600.0) * 100
    }

    /**
     * ============================================
     * 公式 6: 心率漂移 (Cardiac Drift)
     * ============================================
     * 
     * 用于检测脱水/疲劳导致的心率上升
     * 
     * Drift = (HR_end - HR_start) / HR_start × (1 / duration_hours)
     */
    fun calculateCardiacDrift(
        startHr: Int,
        endHr: Int,
        durationMinutes: Int
    ): Double {
        if (durationMinutes <= 0 || startHr <= 0) return 0.0
        val drift = (endHr - startHr).toDouble() / startHr
        val durationHours = durationMinutes / 60.0
        return if (durationHours > 0) drift / durationHours else drift
    }

    // 数据类
    data class HrrZone(
        val hrr: Int,
        val lowerIntensity: Double,
        val upperIntensity: Double,
        val zoneName: String
    )

    data class PowerEstimate(
        val targetPower: Int,
        val minPower: Int,
        val maxPower: Int,
        val confidence: Double
    )

    enum class AcssPowerMode(
        val ftpRatioRange: Pair<Double, Double>
    ) {
        RECOVERY(Pair(0.01, 0.55)),        // 恢复
        ENDURANCE(Pair(0.56, 0.75)),       // 耐力
        SWEET_SPOT(Pair(0.88, 0.93)),      // 甜区
        THRESHOLD(Pair(0.91, 1.05)),       // 阈值
        VO2MAX(Pair(1.06, 1.20)),          // VO2max
        SPRINT(Pair(1.21, 1.50))           // 冲刺
    }
}
