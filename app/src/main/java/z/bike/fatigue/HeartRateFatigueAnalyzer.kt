package z.bike.fatigue

/**
 * 心率动力学疲劳评估
 * 基于心率恢复能力 + 心率漂移 + 变时功能指数
 */
class HeartRateFatigueAnalyzer {

    // 历史心率记录（用于趋势分析）
    private val hrHistory = mutableListOf<HeartRateSnapshot>()
    private val maxHistorySize = 120  // 最多保留2分钟数据（每秒1个）

    data class HeartRateSnapshot(
        val timestamp: Long,
        val heartRate: Int,
        val duration: Long  // 训练进行的秒数
    )

    /**
     * 更新心率历史
     */
    fun updateHrHistory(hr: Int, duration: Long) {
        hrHistory.add(HeartRateSnapshot(
            timestamp = System.currentTimeMillis(),
            heartRate = hr,
            duration = duration
        ))
        if (hrHistory.size > maxHistorySize) {
            hrHistory.removeAt(0)
        }
    }

    /**
     * 计算心率疲劳评分 (0-100)
     *
     * @param hr 心率指标数据
     * @return 疲劳分数 (0-100)
     */
    fun calculate(hr: HeartRateMetrics): Double {
        // 1. 心率恢复能力下降 = 疲劳
        val recoveryScore = calculateRecoveryFatigue(hr.hrRecovery)
        
        // 2. 心率漂移：同等负荷下心率持续上升
        val driftScore = calculateDriftFatigue(hr.heartRateDrift)
        
        // 3. 变时功能指数：心脏对运动的响应效率
        val chronotropicScore = calculateChronotropicFatigue(hr.chronotropicIndex)
        
        // 4. 靶区外时间占比
        val zoneScore = calculateZoneFatigue(hr.hrZoneRatio)

        return (recoveryScore * 0.35 + driftScore * 0.25 + 
                chronotropicScore * 0.20 + zoneScore * 0.20)
            .coerceIn(0.0, 100.0)
    }

    /**
     * 心率恢复能力评估
     * 正常训练后心率应在30秒内下降12bpm以上
     */
    private fun calculateRecoveryFatigue(hrRecovery: Double): Double {
        // hrRecovery: bpm/s
        return when {
            hrRecovery < 0.5 -> 80.0   // 几乎不恢复
            hrRecovery < 1.0 -> 65.0   // 恢复极慢
            hrRecovery < 2.0 -> 50.0   // 恢复慢
            hrRecovery < 5.0 -> 30.0   // 恢复较慢
            hrRecovery < 10.0 -> 15.0  // 正常
            else -> 5.0                // 优秀
        }
    }

    /**
     * 心率漂移评估
     * 同等负荷下心率持续上升表示心血管效率下降
     * 正常漂移 < 2-3 bpm/min
     */
    private fun calculateDriftFatigue(drift: Double): Double {
        return when {
            drift > 10.0 -> 85.0   // 严重漂移
            drift > 7.0 -> 65.0    // 明显漂移
            drift > 5.0 -> 45.0    // 中度漂移
            drift > 3.0 -> 25.0    // 轻度漂移
            else -> 5.0            // 正常
        }
    }

    /**
     * 变时功能指数
     * CI = (HRpeak - HRrest) / (220 - age - HRrest)
     * CI < 0.80 表示变时功能不全
     */
    private fun calculateChronotropicFatigue(ci: Double): Double {
        return when {
            ci < 0.70 -> 80.0   // 变时功能严重不足
            ci < 0.80 -> 60.0   // 变时功能不全
            ci < 0.90 -> 35.0   // 边缘
            ci < 1.00 -> 15.0   // 正常
            else -> 5.0         // 优秀
        }
    }

    /**
     * 靶区内心率占比
     * 长时间偏离靶区增加疲劳
     */
    private fun calculateZoneFatigue(zoneRatio: Double): Double {
        // zoneRatio: 靶区内心率占比 (0-1)
        // 占比越低，偏离靶区越多，疲劳风险越高
        return when {
            zoneRatio < 0.3 -> 70.0  // 大部分时间不在靶区
            zoneRatio < 0.5 -> 50.0  // 一半时间不在靶区
            zoneRatio < 0.7 -> 30.0  // 较少时间在靶区
            zoneRatio < 0.9 -> 15.0  // 大部分时间在靶区
            else -> 5.0              // 几乎全在靶区
        }
    }

    /**
     * 计算心率漂移
     * 使用滑动窗口计算趋势
     */
    fun calculateHrDrift(): Double {
        if (hrHistory.size < 30) return 0.0

        // 取前30秒和后30秒的平均值比较
        val first30 = hrHistory.take(30)
        val last30 = hrHistory.takeLast(30)

        val avgFirst = first30.map { it.heartRate }.average()
        val avgLast = last30.map { it.heartRate }.average()
        val timeDiffMinutes = (last30.last().duration - first30.first().duration) / 60000.0

        return if (timeDiffMinutes > 0) {
            (avgLast - avgFirst) / timeDiffMinutes  // bpm/min
        } else 0.0
    }

    /**
     * 计算心率恢复速度
     * 使用最近5个采样点的变化率
     */
    fun calculateHrRecovery(): Double {
        if (hrHistory.size < 5) return 0.0

        val recent5 = hrHistory.takeLast(5)
        val timeSpan = (recent5.last().duration - recent5.first().duration) / 1000.0  // 秒
        val hrChange = recent5.first().heartRate - recent5.last().heartRate  // bpm

        return if (timeSpan > 0) hrChange / timeSpan else 0.0  // bpm/s
    }

    /**
     * 清除历史数据
     */
    fun clearHistory() {
        hrHistory.clear()
    }
}
