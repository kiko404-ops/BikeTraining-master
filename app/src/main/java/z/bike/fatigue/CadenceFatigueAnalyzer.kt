package z.bike.fatigue

/**
 * 踏频稳定性疲劳评估
 * 基于踏频稳定性 + 左右对称性 + 踏板平滑度
 */
class CadenceFatigueAnalyzer {

    // 踏频历史记录
    private val cadenceHistory = mutableListOf<CadenceSnapshot>()
    private val maxHistorySize = 300  // 最多保留5分钟

    data class CadenceSnapshot(
        val timestamp: Long,
        val cadence: Int,
        val duration: Long
    )

    /**
     * 更新踏频历史
     */
    fun updateCadenceHistory(cadence: Int, duration: Long) {
        cadenceHistory.add(CadenceSnapshot(
            timestamp = System.currentTimeMillis(),
            cadence = cadence,
            duration = duration
        ))
        if (cadenceHistory.size > maxHistorySize) {
            cadenceHistory.removeAt(0)
        }
    }

    /**
     * 计算踏频疲劳评分 (0-100)
     *
     * @param cadence 踏频指标数据
     * @return 疲劳分数 (0-100)
     */
    fun calculate(cadence: CadenceMetrics): Double {
        if (cadence.currentCadence <= 0) return 0.0

        // 1. 踏频稳定性下降
        val stabilityScore = calculateStabilityFatigue(cadence.cadenceStability)
        
        // 2. 左右腿不对称性增加
        val asymmetryScore = calculateAsymmetryFatigue(cadence.cadenceAsymmetry)
        
        // 3. 踏板平滑度下降
        val smoothnessScore = calculateSmoothnessFatigue(cadence.pedalSmoothness)
        
        // 4. 腿部疲劳指数
        val legFatigueScore = calculateLegFatigue(cadence.legFatigueIndex)

        return (stabilityScore * 0.25 + asymmetryScore * 0.30 + 
                smoothnessScore * 0.20 + legFatigueScore * 0.25)
            .coerceIn(0.0, 100.0)
    }

    /**
     * 踏频稳定性评估
     * 稳定性下降表示肌肉控制力降低
     */
    private fun calculateStabilityFatigue(stability: Double): Double {
        return when {
            stability < 0.5 -> 80.0   // 极不稳定
            stability < 0.6 -> 60.0   // 明显不稳定
            stability < 0.7 -> 40.0   // 中度不稳定
            stability < 0.8 -> 20.0   // 轻度不稳定
            else -> 5.0               // 稳定
        }
    }

    /**
     * 左右不对称性评估
     * 不对称性增加表示一侧肌肉疲劳更严重
     */
    private fun calculateAsymmetryFatigue(asymmetry: Double): Double {
        return when {
            asymmetry > 0.2 -> 85.0   // 严重不对称
            asymmetry > 0.15 -> 65.0  // 明显不对称
            asymmetry > 0.1 -> 45.0   // 中度不对称
            asymmetry > 0.05 -> 25.0  // 轻度不对称
            else -> 5.0               // 对称
        }
    }

    /**
     * 踏板平滑度评估
     * 平滑度下降表示踩踏不够圆滑
     */
    private fun calculateSmoothnessFatigue(smoothness: Double): Double {
        return when {
            smoothness < 0.4 -> 75.0   // 极不平滑
            smoothness < 0.5 -> 55.0   // 明显不平滑
            smoothness < 0.6 -> 35.0   // 中度不平滑
            smoothness < 0.7 -> 15.0   // 轻度不平滑
            else -> 5.0               // 平滑
        }
    }

    /**
     * 腿部疲劳指数评估
     * 综合指标，反映下肢整体疲劳状态
     */
    private fun calculateLegFatigue(legFatigue: Double): Double {
        return (legFatigue * 100.0).coerceIn(0.0, 100.0)
    }

    /**
     * 计算踏频稳定性
     * CV = 标准差 / 平均值，稳定性 = 1 - CV
     */
    fun calculateCadenceStability(): Double {
        if (cadenceHistory.size < 10) return 1.0

        val recent = cadenceHistory.takeLast(30)
        val cadences = recent.map { it.cadence.toDouble() }

        val mean = cadences.average()
        if (mean <= 0) return 1.0

        val variance = cadences.map { (it - mean) * (it - mean) }.average()
        val stdDev = kotlin.math.sqrt(variance)
        val cv = stdDev / mean

        return (1.0 - cv).coerceIn(0.0, 1.0)
    }

    /**
     * 计算踏频变异性
     */
    fun calculateCadenceVariability(): Double {
        if (cadenceHistory.size < 10) return 0.0

        val recent = cadenceHistory.takeLast(30)
        val cadences = recent.map { it.cadence.toDouble() }

        val mean = cadences.average()
        if (mean <= 0) return 0.0

        val variance = cadences.map { (it - mean) * (it - mean) }.average()
        val stdDev = kotlin.math.sqrt(variance)

        return stdDev / mean
    }

    /**
     * 清除历史数据
     */
    fun clearHistory() {
        cadenceHistory.clear()
    }
}
