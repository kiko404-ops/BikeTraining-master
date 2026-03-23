package z.bike

/**
 *
 * @Author fangyi
 * @Email yi.fang@protontek.com
 * @Date 2023/8/9 9:57
 * @Description
 */
object RuleAlgorithmForBikeX {
    const val MAP_KEY_RESISTANCE = "RESISTANCE"
    private var targetHrLower: Int? = null              //靶心率下限
    private var targetHrUpper: Int? = null              //靶心率上限
    private var maxHr: Int? = null                      //最大心率

    private const val DURATION_WARMUP = 0                //热身时长（单位秒）

    private const val HR_INTERVAL_START = 1                   //实时心率≤靶心率下限80%
    private const val HR_INTERVAL_TARGET_HR_LOW_80 = 2        //靶心率下限80%<实时心率≤靶心率下限90%
    private const val HR_INTERVAL_TARGET_HR_LOW_90 = 3        //靶心率下限90%<实时心率≤靶心率下限
    private const val HR_INTERVAL_TARGET_HR = 4               //靶心率下限<实时心率<靶心率上限
    private const val HR_INTERVAL_TARGET_HR_UP_100 = 5        //靶心率上限≤实时心率<靶心率上限110%
    private const val HR_INTERVAL_TARGET_HR_UP_110 = 6        //靶心率上限110%≤实时心率<靶心率上限120%
    private const val HR_INTERVAL_TARGET_HR_UP_120 = 7        //靶心率上限120%≤实时心率
    private const val HR_INTERVAL_EXCEEDED_MAX = 8            //超出最大心率

    private const val TIME_INTERVAL_IN_HR_INTERVAL_START = 30
    private const val TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_LOW_80 = 40
    private const val TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_LOW_90 = 50
    private const val TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR = 10
    private const val TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_UP_100 = 50
    private const val TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_UP_110 = 40
    private const val TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_UP_120 = 30
    private const val TIME_INTERVAL_IN_HR_INTERVAL_EXCEEDED_MAX = 5

    private val timeIntervals = mapOf(
        HR_INTERVAL_START to TIME_INTERVAL_IN_HR_INTERVAL_START,
        HR_INTERVAL_TARGET_HR_LOW_80 to TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_LOW_80,
        HR_INTERVAL_TARGET_HR_LOW_90 to TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_LOW_90,
        HR_INTERVAL_TARGET_HR_UP_100 to TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_UP_100,
        HR_INTERVAL_TARGET_HR_UP_110 to TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_UP_110,
        HR_INTERVAL_TARGET_HR_UP_120 to TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_UP_120,
        HR_INTERVAL_EXCEEDED_MAX to TIME_INTERVAL_IN_HR_INTERVAL_EXCEEDED_MAX
    )
//    lateinit var algorithm: AdaptiveBikeAlgorithm
    fun setHeartRateSigns(maxHr: Int, targetHrLower: Int, targetHrUpper: Int) {
//        algorithm = AdaptiveBikeAlgorithm()
//        algorithm.setHeartRateParameters(targetHrLower,targetHrUpper,maxHr)
        this.maxHr = maxHr
        this.targetHrLower = targetHrLower
        this.targetHrUpper = targetHrUpper
    }

    fun processHr(duration: Long, hr: Int, resistance: Int): Int? {
//      return  algorithm.processHeartRate(duration,hr,resistance).newResistance
        if (duration <= 0L || duration <= DURATION_WARMUP) return null

        val hrInterval = heartReteInterval(hr) ?: return null

        val timeInterval = timeIntervals[hrInterval] ?: return null

        if (duration % timeInterval == 0L) {
            return adjustingResistance(timeInterval, hr, resistance)
        }
        return null
    }

    private fun adjustingResistance(durationInterval: Int, hr: Int, resistance: Int): Int? {
        val granularity = adjustingGranularityResistance(durationInterval, hr) ?: return null
        return if (granularity != 0) {
            (resistance + granularity)
        } else {
            null
        }
    }

    private fun adjustingGranularityResistance(durationInterval: Int, hr: Int): Int? {
        val hrInterval = heartReteInterval(hr) ?: return null

        return when (hrInterval) {
            HR_INTERVAL_START -> if (durationInterval == TIME_INTERVAL_IN_HR_INTERVAL_START) 2 else null
            HR_INTERVAL_TARGET_HR_LOW_80 -> if (durationInterval == TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_LOW_80) 1 else null
            HR_INTERVAL_TARGET_HR_LOW_90 -> if (durationInterval == TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_LOW_90) 1 else null
            HR_INTERVAL_TARGET_HR_UP_100 -> if (durationInterval == TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_UP_100) -1 else null
            HR_INTERVAL_TARGET_HR_UP_110 -> if (durationInterval == TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_UP_110) -1 else null
            HR_INTERVAL_TARGET_HR_UP_120 -> if (durationInterval == TIME_INTERVAL_IN_HR_INTERVAL_TARGET_HR_UP_120) -2 else null
            HR_INTERVAL_EXCEEDED_MAX -> if (durationInterval == TIME_INTERVAL_IN_HR_INTERVAL_EXCEEDED_MAX) -2 else null
            else -> null
        }
    }

    private fun  heartReteInterval(hr: Int?): Int? {
        if (hr == null) return null
        val lower80 = targetHrLower?.times(0.8) ?: return null
        val lower90 = targetHrLower?.times(0.9) ?: return null
        val upper110 = targetHrUpper?.times(1.1) ?: return null
        val upper120 = targetHrUpper?.times(1.2) ?: return null

        return when {
            hr <= lower80 -> HR_INTERVAL_START
            hr <= lower90 -> HR_INTERVAL_TARGET_HR_LOW_80
            hr <= targetHrLower!! -> HR_INTERVAL_TARGET_HR_LOW_90
            hr < targetHrUpper!! -> HR_INTERVAL_TARGET_HR
            hr < upper110 -> HR_INTERVAL_TARGET_HR_UP_100
            hr < upper120 -> HR_INTERVAL_TARGET_HR_UP_110
            hr < maxHr!! -> HR_INTERVAL_TARGET_HR_UP_120
            else -> HR_INTERVAL_EXCEEDED_MAX
        }
    }
}
