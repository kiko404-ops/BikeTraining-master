package z.bike.fatigue

import kotlin.math.pow

/**
 * 功率效率疲劳评估
 * 基于功率衰减 + 效率下降 + 扭矩分析
 */
class PowerFatigueAnalyzer {

    // 功率历史记录
    private val powerHistory = mutableListOf<PowerSnapshot>()
    private val maxHistorySize = 300  // 最多保留5分钟数据（每秒1个）

    data class PowerSnapshot(
        val timestamp: Long,
        val power: Int,
        val cadence: Int,
        val duration: Long
    )

    /**
     * 更新功率历史
     */
    fun updatePowerHistory(power: Int, cadence: Int, duration: Long) {
        powerHistory.add(PowerSnapshot(
            timestamp = System.currentTimeMillis(),
            power = power,
            cadence = cadence,
            duration = duration
        ))
        if (powerHistory.size > maxHistorySize) {
            powerHistory.removeAt(0)
        }
    }

    /**
     * 计算功率疲劳评分 (0-100)
     *
     * @param power 功率指标数据
     * @return 疲劳分数 (0-100)
     */
    fun calculate(power: PowerMetrics): Double {
        if (power.currentPower <= 0) return 0.0

        // 1. 功率衰减率：同等阻力下功率下降
        val decayScore = calculateDecayFatigue(power.powerDecayRate)
        
        // 2. 效率指数下降：输出功率/踏频比值降低
        val efficiencyScore = calculateEfficiencyFatigue(power.efficiencyIndex)
        
        // 3. 功率变异性增加表示肌肉控制力下降
        val variabilityScore = calculateVariabilityFatigue(power.powerVariability)
        
        // 4. 扭矩效率下降
        val torqueScore = calculateTorqueFatigue(power.torqueEffectiveness)

        return (decayScore * 0.30 + efficiencyScore * 0.25 + 
                variabilityScore * 0.25 + torqueScore * 0.20)
            .coerceIn(0.0, 100.0)
    }

    /**
     * 功率衰减率评估
     * 同等阻力下功率持续下降表示肌肉疲劳
     */
    private fun calculateDecayFatigue(decayRate: Double): Double {
        // decayRate: %/min
        return when {
            decayRate > 15.0 -> 85.0   // 严重衰减
            decayRate > 10.0 -> 65.0   // 明显衰减
            decayRate > 5.0 -> 40.0    // 中度衰减
            decayRate > 2.0 -> 20.0    // 轻度衰减
            else -> 5.0                // 稳定
        }
    }

    /**
     * 效率指数评估
     * 效率指数 = 实际功率 / 期望功率
     */
    private fun calculateEfficiencyFatigue(efficiencyIndex: Double): Double {
        return when {
            efficiencyIndex < 0.7 -> 80.0   // 效率极低
            efficiencyIndex < 0.8 -> 60.0   // 效率下降
            efficiencyIndex < 0.9 -> 40.0   // 效率偏低
            efficiencyIndex < 0.95 -> 20.0  // 正常偏下
            else -> 5.0                     // 正常
        }
    }

    /**
     * 功率变异性评估
     * CV > 0.15 表示功率控制不稳定
     */
    private fun calculateVariabilityFatigue(variability: Double): Double {
        return when {
            variability > 0.30 -> 80.0   // 高度变异
            variability > 0.20 -> 55.0   // 明显变异
            variability > 0.15 -> 35.0   // 中度变异
            variability > 0.10 -> 15.0   // 轻度变异
            else -> 5.0                  // 稳定
        }
    }

    /**
     * 扭矩效率评估
     * 扭矩效率 = 有效做功 / 总做功
     */
    private fun calculateTorqueFatigue(efficiency: Double): Double {
        return when {
            efficiency < 0.3 -> 75.0   // 效率极低
            efficiency < 0.4 -> 55.0   // 效率下降
            efficiency < 0.5 -> 35.0   // 效率偏低
            efficiency < 0.6 -> 15.0   // 正常
            else -> 5.0                // 优秀
        }
    }

    /**
     * 计算功率衰减率
     * 使用线性回归计算趋势
     */
    fun calculatePowerDecayRate(): Double {
        if (powerHistory.size < 30) return 0.0

        val recent = powerHistory.takeLast(60)  // 最近1分钟
        if (recent.size < 2) return 0.0

        // 简单线性回归
        val n = recent.size.toDouble()
        val sumX = recent.indices.sumOf { it.toDouble() }
        val sumY = recent.sumOf { it.power.toDouble() }
        val sumXY = recent.indices.sumOf { it * recent[it].power.toDouble() }
        val sumX2 = recent.indices.sumOf { it * it }

        val slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX)

        // 将斜率转换为 %/min
        val avgPower = sumY / n
        return if (avgPower > 0) {
            (slope / avgPower * 60.0 * -100.0)  // 负斜率表示衰减
        } else 0.0
    }

    /**
     * 计算功率变异性
     * CV = 标准差 / 平均值
     */
    fun calculatePowerVariability(): Double {
        if (powerHistory.size < 10) return 0.0

        val recent = powerHistory.takeLast(30)
        val powers = recent.map { it.power.toDouble() }

        val mean = powers.average()
        if (mean <= 0) return 0.0

        val variance = powers.map { (it - mean) * (it - mean) }.average()
        val stdDev = kotlin.math.sqrt(variance)

        return stdDev / mean
    }

    /**
     * 计算标准化功率 (NP)
     * 30秒滚动平均值的4次方平均的4次方根
     */
    fun calculateNormalizedPower(): Double {
        if (powerHistory.size < 30) return 0.0

        val rollingAverages = mutableListOf<Double>()
        for (i in 29 until powerHistory.size) {
            val window = powerHistory.subList(i - 29, i + 1)
            val avg = window.map { it.power }.average()
            rollingAverages.add(avg)
        }

        val fourthPowerAvg = rollingAverages.map { it * it * it * it }.average()
        return kotlin.math.pow(fourthPowerAvg, 0.25)
    }

    /**
     * 清除历史数据
     */
    fun clearHistory() {
        powerHistory.clear()
    }
}
