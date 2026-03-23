package z.bike.fatigue

import kotlin.math.abs

/**
 * 心电分析疲劳评估
 * 基于HRV频域分析 + ST段监测
 */
class EcgFatigueAnalyzer {

    // HRV正常范围基准值
    private val normalRmssd = 40.0      // 正常RMSSD参考值 (ms)
    private val normalLfHfRatio = 1.5   // 正常LF/HF参考值
    private val normalStSegment = 0.0   // 正常ST段偏移 (mV)

    /**
     * 计算心电疲劳评分 (0-100)
     * 
     * @param ecg 心电指标数据
     * @return 疲劳分数 (0-100)
     */
    fun calculate(ecg: EcgMetrics): Double {
        if (ecg.hrv <= 0 && ecg.rmssd <= 0) return 0.0

        // 1. HRV疲劳指数：LF/HF比值升高表示交感神经激活（疲劳）
        val hrvFatigue = calculateHrvFatigue(ecg.lfHfRatio)
        
        // 2. RMSSD下降表示副交感神经抑制（疲劳累积）
        val rmssdFatigue = calculateRmssdFatigue(ecg.rmssd)
        
        // 3. ST段异常检测（心肌缺血风险）
        val stRisk = calculateStRisk(ecg.stSegment)
        
        // 4. pNN50下降表示自主神经功能下降
        val pnn50Fatigue = calculatePnn50Fatigue(ecg.pnn50)

        // 综合评分（加权平均）
        return (hrvFatigue * 0.30 + rmssdFatigue * 0.30 + stRisk * 0.25 + pnn50Fatigue * 0.15)
            .coerceIn(0.0, 100.0)
    }

    /**
     * HRV频域分析：LF/HF比值
     * LF (0.04-0.15Hz): 交感+副交感
     * HF (0.15-0.4Hz): 副交感
     * 
     * 比值升高 = 交感激活 = 疲劳/压力
     */
    private fun calculateHrvFatigue(lfHfRatio: Double): Double {
        return when {
            lfHfRatio >= 4.0 -> 90.0   // 严重疲劳：交感完全主导
            lfHfRatio >= 3.0 -> 70.0   // 明显疲劳
            lfHfRatio >= 2.5 -> 50.0   // 中度疲劳
            lfHfRatio >= 2.0 -> 35.0   // 轻度疲劳
            lfHfRatio >= 1.5 -> 20.0   // 正常偏上
            else -> 10.0               // 正常
        }
    }

    /**
     * RMSSD：相邻NN间期差值均方根
     * 反映副交感神经活性
     * 下降 = 副交感抑制 = 累积疲劳
     */
    private fun calculateRmssdFatigue(rmssd: Double): Double {
        val normalized = (normalRmssd - rmssd) / normalRmssd
        return (normalized * 100.0).coerceIn(0.0, 100.0)
    }

    /**
     * ST段异常检测
     * ST段偏移 > 0.1mV 可能表示心肌缺血
     */
    private fun calculateStRisk(stSegment: Double): Double {
        val deviation = abs(stSegment)
        return when {
            deviation >= 0.2 -> 95.0   // 严重心肌缺血风险
            deviation >= 0.15 -> 75.0  // 明显异常
            deviation >= 0.1 -> 50.0   // 轻度异常
            deviation >= 0.05 -> 20.0  // 边缘异常
            else -> 0.0                // 正常
        }
    }

    /**
     * pNN50：相邻NN间期差值 > 50ms 的比例
     * 反映心脏自主神经调节能力
     */
    private fun calculatePnn50Fatigue(pnn50: Double): Double {
        return when {
            pnn50 >= 50.0 -> 5.0   // 正常
            pnn50 >= 30.0 -> 15.0  // 轻度下降
            pnn50 >= 20.0 -> 35.0  // 中度下降
            pnn50 >= 10.0 -> 55.0  // 明显下降
            else -> 75.0           // 严重下降
        }
    }

    /**
     * 分析HRV时域指标
     */
    fun analyzeHrvTimeDomain(ecg: EcgMetrics): HrvTimeDomainResult {
        return HrvTimeDomainResult(
            sdnn = ecg.sdnn,
            rmssd = ecg.rmssd,
            pnn50 = ecg.pnn50,
            sdnnStatus = when {
                ecg.sdnn >= 100 -> "优秀"
                ecg.sdnn >= 50 -> "正常"
                ecg.sdnn >= 30 -> "偏低"
                else -> "异常"
            },
            rmssdStatus = when {
                ecg.rmssd >= 50 -> "优秀"
                ecg.rmssd >= 30 -> "正常"
                ecg.rmssd >= 15 -> "偏低"
                else -> "异常"
            }
        )
    }

    data class HrvTimeDomainResult(
        val sdnn: Double,
        val rmssd: Double,
        val pnn50: Double,
        val sdnnStatus: String,
        val rmssdStatus: String
    )
}
