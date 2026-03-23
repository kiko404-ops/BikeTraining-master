
package z.bike

/**
 *
 * @Author fangyi
 * @Email yi.fang@protontek.com
 * @Date 2023/8/9 9:57
 * @Description
 */
object RuleAlgorithmForBike {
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

    fun setHeartRateSigns(maxHr: Int?, targetHrLower: Int?, targetHrUpper: Int?) {
        this.maxHr = maxHr
        this.targetHrLower = targetHrLower
        this.targetHrUpper = targetHrUpper

        // 每次设置参数时初始化
        initialize()
    }

    // 心率历史记录，用于趋势分析
    private val hrHistory = mutableListOf<Pair<Long, Int>>()
    private const val HISTORY_MAX_SIZE = 10

    // PID控制参数 - 不同阶段使用不同参数
    private data class PidParams(val kp: Double, val ki: Double, val kd: Double)
    private val pidParamsMap = mapOf(
        HR_INTERVAL_START to PidParams(0.15, 0.05, 0.2),         // 降低P值，增加D值
        HR_INTERVAL_TARGET_HR_LOW_80 to PidParams(0.12, 0.04, 0.15),
        HR_INTERVAL_TARGET_HR_LOW_90 to PidParams(0.1, 0.03, 0.12),
        HR_INTERVAL_TARGET_HR to PidParams(0.08, 0.02, 0.1),
        HR_INTERVAL_TARGET_HR_UP_100 to PidParams(0.1, 0.03, 0.12),
        HR_INTERVAL_TARGET_HR_UP_110 to PidParams(0.12, 0.04, 0.15),
        HR_INTERVAL_TARGET_HR_UP_120 to PidParams(0.15, 0.05, 0.2)
    )

    // 安全限制
    private const val MAX_RESISTANCE = 32
    private const val MIN_RESISTANCE = 1
    private const val MAX_RESISTANCE_CHANGE = 5

    // 累积误差和上次误差，用于PID控制
    private var accumulatedError = 0.0
    private var lastError = 0.0

    // 用户个体差异学习
    private data class UserResponseProfile(
        var responseDelay: Long = 30, // 用户心率响应延迟(秒)
        var responseSensitivity: Double = 1.0, // 对阻力变化的敏感度
        var stabilizationTime: Long = 60 // 心率稳定所需时间(秒)
    )
    private val userProfile = UserResponseProfile()

    // 控制阶段定义
    private const val CONTROL_PHASE_APPROACH = 1 // 快速接近阶段
    private const val CONTROL_PHASE_FINE_TUNE = 2 // 精细调整阶段
    private const val CONTROL_PHASE_MAINTAIN = 3 // 维持阶段
    private var currentControlPhase = CONTROL_PHASE_APPROACH

    // 动态调整间隔相关
    private var lastAdjustmentTime: Long = 0
    private var dynamicAdjustInterval: Long = 30 // 初始动态调整间隔(秒)
    private const val MIN_ADJUST_INTERVAL = 5L // 最小调整间隔(秒)
    private const val MAX_ADJUST_INTERVAL = 60L // 最大调整间隔(秒)

    // 心率变化速度和加速度
    private var hrChangeRate = 0.0 // 心率变化速度(bpm/秒)
    private var hrChangeAcceleration = 0.0 // 心率变化加速度

    // 阻力调整历史，用于学习用户响应模式
    private val resistanceAdjustmentHistory = mutableListOf<Triple<Long, Int, Int>>() // 时间、阻力变化、心率变化
    private const val ADJUSTMENT_HISTORY_SIZE = 20

    // 添加心率趋势方向常量
    private const val HR_TREND_RISING = 1
    private const val HR_TREND_STABLE = 0
    private const val HR_TREND_FALLING = -1

    // 添加当前心率趋势方向变量
    private var currentHrTrendDirection = HR_TREND_STABLE

    // 添加心率趋势阈值
    private const val HR_TREND_THRESHOLD_RISING = 3.0  // 心率上升趋势阈值(bpm/分钟)
    private const val HR_TREND_THRESHOLD_FALLING = -3.0 // 心率下降趋势阈值(bpm/分钟)

    // 添加心率预测调整系数
    private const val HR_PREDICTION_FACTOR_RISING = 0.6  // 上升时的调整系数
    private const val HR_PREDICTION_FACTOR_FALLING = 0.4 // 下降时的调整系数

    // 增加预测窗口，提前预见心率上升趋势
    private const val PREDICTION_WINDOW = 60L // 预测未来60秒的心率变化

    // 增加心率上升速率限制
    private const val MAX_HR_INCREASE_RATE = 0.5 // 每秒最大心率上升速率(bpm/s)

    // 添加阻力变化历史，用于分析阻力与心率的关系
    private val resistanceChangeHistory = mutableListOf<Pair<Long, Int>>() // 时间、阻力
    private const val RESISTANCE_HISTORY_SIZE = 10

    // 添加目标达成时间控制
    private const val MIN_TARGET_REACH_TIME = 180L // 最短达到目标心率时间(秒)
    private const val MAX_TARGET_REACH_TIME = 300L // 最长达到目标心率时间(秒)
    private var estimatedTimeToTarget = 0L // 估计达到目标心率的时间(秒)

    // 增加保守因子，在接近目标区间时更加保守
    private var conservativeFactor = 1.0

    // 添加上次紧急降低阻力的时间记录
    private var lastEmergencyReductionTime: Long = 0
    // 添加紧急降低阻力后的冷却期
    private const val EMERGENCY_REDUCTION_COOLDOWN = 60L // 紧急降低后的冷却期(秒)

    fun processHr(duration: Long, hr: Int, resistance: Int): Int? {
        if (duration <= 0L || duration <= DURATION_WARMUP) return null

        // 记录心率历史
        updateHrHistory(duration, hr)

        // 记录阻力历史
        updateResistanceHistory(duration, resistance)

        // 计算心率变化速度和加速度
        calculateHrDynamics()

        // 确定当前控制阶段
        determineControlPhase(hr)

        // 计算动态调整间隔
        updateDynamicAdjustInterval()

        // 估计达到目标心率的时间
        estimateTimeToTarget(hr)

        // 心率超出上限时，考虑紧急降低阻力
        if (hr > targetHrUpper!!) {
            // 检查是否在冷却期内
            val timeSinceLastEmergency = duration - lastEmergencyReductionTime

            // 只有在冷却期外或首次超出时才执行紧急降低
            if (timeSinceLastEmergency >= EMERGENCY_REDUCTION_COOLDOWN || lastEmergencyReductionTime == 0L) {
                lastEmergencyReductionTime = duration
                lastAdjustmentTime = duration
                return emergencyResistanceReduction(duration, hr, resistance)
            } else {
                // 在冷却期内，但仍需要调整
                if (duration - lastAdjustmentTime >= dynamicAdjustInterval) {
                    lastAdjustmentTime = duration
                    // 使用更温和的调整方式
                    return gentleResistanceReduction(duration, hr, resistance)
                }
            }
        }

        // 使用动态间隔调整阻力
        if (duration - lastAdjustmentTime >= dynamicAdjustInterval) {
            lastAdjustmentTime = duration

            // 根据控制阶段选择不同的阻力调整策略
            val newResistance = when (currentControlPhase) {
                CONTROL_PHASE_APPROACH -> approachPhaseControl(duration, hr, resistance)
                CONTROL_PHASE_FINE_TUNE -> fineTunePhaseControl(duration, hr, resistance)
                else -> maintainPhaseControl(duration, hr, resistance)
            }

            // 记录调整历史，用于学习
            if (hrHistory.size >= 2) {
                val recentHrChange = hrHistory.last().second - hrHistory[hrHistory.size - 2].second
                resistanceAdjustmentHistory.add(Triple(duration, newResistance - resistance, recentHrChange))
                if (resistanceAdjustmentHistory.size > ADJUSTMENT_HISTORY_SIZE) {
                    resistanceAdjustmentHistory.removeAt(0)
                }

                // 定期更新用户响应模型
                if (duration % 300 == 0L) { // 每5分钟更新一次
                    updateUserResponseProfile()
                }
            }

            return newResistance
        }
        return null
    }

    private fun updateHrHistory(duration: Long, hr: Int) {
        hrHistory.add(Pair(duration, hr))
        if (hrHistory.size > HISTORY_MAX_SIZE) {
            hrHistory.removeAt(0)
        }
    }

    private fun calculateHrDynamics() {
        if (hrHistory.size < 3) return

        // 计算心率变化速度 (bpm/秒)
        val recent = hrHistory.takeLast(3)
        val timeSpan = (recent.last().first - recent.first().first).toDouble()
        if (timeSpan <= 0) return

        val hrChange = (recent.last().second - recent.first().second).toDouble()
        val newHrChangeRate = hrChange / timeSpan

        // 计算心率变化加速度
        hrChangeAcceleration = (newHrChangeRate - hrChangeRate) / (timeSpan / 2)
        hrChangeRate = newHrChangeRate
    }

    private fun determineControlPhase(hr: Int) {
        val targetHr = (targetHrLower!! + targetHrUpper!!) / 2.0
        val hrError = Math.abs(hr - targetHr)
        val targetRange = (targetHrUpper!! - targetHrLower!!) / 2.0

        // 更保守的阶段划分，考虑心率趋势
        currentControlPhase = when {
            // 距离目标心率较远 (超过目标区间的100%)
            hrError > targetRange * 2.0 -> CONTROL_PHASE_APPROACH

            // 接近目标心率 (在目标区间外但距离不远)
            hrError > targetRange * 0.7 -> CONTROL_PHASE_FINE_TUNE

            // 已在目标区间内或非常接近
            else -> CONTROL_PHASE_MAINTAIN
        }

        // 如果心率接近或超过上限，或接近或低于下限，强制进入维持阶段
        if (hr > targetHrUpper!! - 5 || hr < targetHrLower!! + 5) {
            currentControlPhase = CONTROL_PHASE_MAINTAIN
        }
    }

    private fun updateDynamicAdjustInterval() {
        // 基于控制阶段和心率变化动态调整间隔
        val baseInterval = when (currentControlPhase) {
            CONTROL_PHASE_APPROACH -> 10L  // 快速接近阶段：频繁调整
            CONTROL_PHASE_FINE_TUNE -> 20L // 精细调整阶段：中等频率
            else -> 30L                     // 维持阶段：低频率调整
        }

        // 根据心率变化速度调整
        // 心率变化快时更频繁检查，变化慢时减少检查频率
        val speedFactor = when {
            Math.abs(hrChangeRate) > 1.0 -> 0.5  // 心率快速变化
            Math.abs(hrChangeRate) > 0.5 -> 0.8  // 心率中速变化
            else -> 1.2                          // 心率缓慢变化
        }

        // 根据心率加速度进一步调整
        // 心率加速度大时更频繁检查
        val accelFactor = when {
            Math.abs(hrChangeAcceleration) > 0.1 -> 0.7  // 心率变化加速
            Math.abs(hrChangeAcceleration) > 0.05 -> 0.9 // 心率变化轻微加速
            else -> 1.0                                  // 心率变化稳定
        }

        // 计算新的动态间隔
        dynamicAdjustInterval = (baseInterval * speedFactor * accelFactor).toLong()

        // 确保在安全范围内
        dynamicAdjustInterval = dynamicAdjustInterval.coerceIn(MIN_ADJUST_INTERVAL, MAX_ADJUST_INTERVAL)
    }

    private fun updateUserResponseProfile() {
        if (resistanceAdjustmentHistory.size < 10) return

        // 计算平均响应延迟
        var totalDelay = 0L
        var validSamples = 0

        for (i in 1 until resistanceAdjustmentHistory.size) {
            val current = resistanceAdjustmentHistory[i]
            val previous = resistanceAdjustmentHistory[i-1]

            // 如果阻力变化和心率变化方向相反(负相关)，则认为是有效样本
            if (current.second * current.third < 0) {
                totalDelay += current.first - previous.first
                validSamples++
            }
        }

        if (validSamples > 0) {
            userProfile.responseDelay = totalDelay / validSamples
        }

        // 计算响应敏感度 (心率变化与阻力变化的比率)
        var totalSensitivity = 0.0
        validSamples = 0

        for (record in resistanceAdjustmentHistory) {
            if (record.second != 0) {
                totalSensitivity += Math.abs(record.third.toDouble() / record.second.toDouble())
                validSamples++
            }
        }

        if (validSamples > 0) {
            userProfile.responseSensitivity = totalSensitivity / validSamples
        }
    }

    // 更新阻力历史
    private fun updateResistanceHistory(duration: Long, resistance: Int) {
        resistanceChangeHistory.add(Pair(duration, resistance))
        if (resistanceChangeHistory.size > RESISTANCE_HISTORY_SIZE) {
            resistanceChangeHistory.removeAt(0)
        }
    }

    // 估计达到目标心率的时间
    private fun estimateTimeToTarget(hr: Int) {
        if (hr >= targetHrLower!!) return // 已达到目标，不需要估计

        val hrTrend = calculateHrTrend()
        if (hrTrend <= 0) return // 心率不上升，无法估计

        // 计算到达目标心率所需的时间(秒)
        val hrDiff = targetHrLower!! - hr
        estimatedTimeToTarget = (hrDiff / hrTrend * 60).toLong()

        // 限制在合理范围内
        estimatedTimeToTarget = estimatedTimeToTarget.coerceIn(MIN_TARGET_REACH_TIME, MAX_TARGET_REACH_TIME)
    }

    // 接近阶段控制 - 从静息到接近靶心率
    private fun approachPhaseControl(duration: Long, hr: Int, resistance: Int): Int {
        // 获取心率趋势
        val hrTrend = calculateHrTrend()

        // 预测未来心率
        val predictedHrChange = hrTrend * (PREDICTION_WINDOW / 60.0)
        val predictedHr = hr + predictedHrChange.toInt()

        // 计算阻力变化趋势
        val resistanceTrend = calculateResistanceTrend()

        // 计算心率与阻力变化的关系
        val hrToResistanceRatio = calculateHrToResistanceRatio()

        // 基于预测和目标达成时间调整阻力
        var adjustment = 0

        // 如果预测心率将超过靶心率下限，减缓阻力增加
        if (predictedHr >= targetHrLower!!) {
            // 预测将超过下限，减缓增加
            adjustment = 1
        } else {
            // 基于估计达到时间调整阻力增加幅度
            adjustment = when {
                // 估计时间过长，加速增加阻力
                estimatedTimeToTarget > MAX_TARGET_REACH_TIME -> 3
                // 估计时间适中，中等增加阻力
                estimatedTimeToTarget > (MIN_TARGET_REACH_TIME + MAX_TARGET_REACH_TIME) / 2 -> 2
                // 估计时间较短，缓慢增加阻力
                else -> 1
            }

            // 考虑心率上升速度，避免过快上升
            if (hrTrend > 10.0) { // 心率上升过快(>10bpm/分钟)
                adjustment = adjustment.coerceAtMost(1) // 限制最大增加幅度
            }
        }

        // 安全检查：如果心率接近靶心率下限，减小调整幅度
        if (hr > targetHrLower!! - 10) {
            adjustment = 1
        }

        // 应用调整并确保在安全范围内
        return (resistance + adjustment).coerceIn(MIN_RESISTANCE, MAX_RESISTANCE)
    }

    // 紧急阻力降低 - 心率超过上限时的首次响应
    private fun emergencyResistanceReduction(duration: Long, hr: Int, resistance: Int): Int {
        // 计算超出量
        val overAmount = hr - targetHrUpper!!

        // 根据超出量计算降低百分比
        val reductionPercent = when {
            overAmount > 15 -> 0.5  // 大幅超出，降低50%
            overAmount > 10 -> 0.4  // 中度超出，降低40%
            overAmount > 5 -> 0.3   // 轻度超出，降低30%
            else -> 0.2             // 略微超出，降低20%
        }

        // 计算新阻力
        val newResistance = (resistance * (1 - reductionPercent)).toInt()

        // 确保不低于最小阻力
        return newResistance.coerceAtLeast(MIN_RESISTANCE)
    }

    // 温和阻力降低 - 在紧急降低后的冷却期内使用
    private fun gentleResistanceReduction(duration: Long, hr: Int, resistance: Int): Int {
        // 计算超出量
        val overAmount = hr - targetHrUpper!!

        // 获取心率趋势
        val hrTrend = calculateHrTrend()

        // 基于心率趋势和超出量决定调整幅度
        val adjustment = when {
            // 心率仍在快速上升，需要更大幅度减小
            hrTrend > 5.0 -> -2

            // 心率缓慢上升或稳定，中等幅度减小
            hrTrend > 0 -> -1

            // 心率已开始下降，但仍超出上限，小幅度减小
            overAmount > 5 -> -1

            // 心率已开始下降，且接近上限，保持不变
            else -> 0
        }

        // 应用调整并确保在安全范围内
        return (resistance + adjustment).coerceIn(MIN_RESISTANCE, MAX_RESISTANCE)
    }

    // 计算阻力变化趋势
    private fun calculateResistanceTrend(): Double {
        if (resistanceChangeHistory.size < 3) return 0.0

        // 获取最近的阻力历史
        val recentPoints = resistanceChangeHistory.takeLast(Math.min(5, resistanceChangeHistory.size))
        if (recentPoints.size < 3) return 0.0

        // 线性回归计算趋势
        var sumX = 0.0
        var sumY = 0.0
        var sumXY = 0.0
        var sumX2 = 0.0

        recentPoints.forEach { (time, resistance) ->
            val timeInMinutes = time / 60.0
            sumX += timeInMinutes
            sumY += resistance.toDouble()
            sumXY += timeInMinutes * resistance.toDouble()
            sumX2 += timeInMinutes * timeInMinutes
        }

        val n = recentPoints.size.toDouble()
        val slope = if (Math.abs(n * sumX2 - sumX * sumX) > 0.0001) {
            (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX)
        } else {
            0.0
        }

        // 返回阻力变化率 (单位: 阻力/分钟)
        return slope
    }

    // 计算心率与阻力变化的比率
    private fun calculateHrToResistanceRatio(): Double {
        if (hrHistory.size < 3 || resistanceChangeHistory.size < 3) return 1.0

        val hrTrend = calculateHrTrend()
        val resistanceTrend = calculateResistanceTrend()

        // 避免除以零
        if (Math.abs(resistanceTrend) < 0.0001) return 1.0

        // 计算比率：心率变化/阻力变化
        return hrTrend / resistanceTrend
    }

    // 精细调整阶段 - 心率接近靶心率区间
    private fun fineTunePhaseControl(duration: Long, hr: Int, resistance: Int): Int {
        // 获取心率趋势
        val hrTrend = calculateHrTrend()

        // 预测未来心率
        val predictedHrChange = hrTrend * (PREDICTION_WINDOW / 60.0)
        val predictedHr = hr + predictedHrChange.toInt()

        var adjustment = 0

        // 基于预测心率调整阻力
        if (predictedHr > targetHrUpper!!) {
            // 预测将超过上限，减小阻力
            adjustment = -1
            // 如果预测大幅超过上限，更大幅度减小
            if (predictedHr > targetHrUpper!! + 10) {
                adjustment = -2
            }
        } else if (predictedHr < targetHrLower!!) {
            // 预测将低于下限，增加阻力
            adjustment = 1
        } else {
            // 预测在目标区间内，微调
            adjustment = if (hr < (targetHrLower!! + targetHrUpper!!) / 2) {
                // 低于区间中点，轻微增加
                if (hrTrend < 0) 1 else 0
            } else {
                // 高于区间中点，轻微减小
                if (hrTrend > 0) -1 else 0
            }
        }

        // 应用调整并确保在安全范围内
        return (resistance + adjustment).coerceIn(MIN_RESISTANCE, MAX_RESISTANCE)
    }

    // 维持阶段 - 心率在靶心率区间内
    private fun maintainPhaseControl(duration: Long, hr: Int, resistance: Int): Int {
        // 获取心率趋势
        val hrTrend = calculateHrTrend()

        // 预测未来心率
        val predictedHrChange = hrTrend * (PREDICTION_WINDOW / 60.0)
        val predictedHr = hr + predictedHrChange.toInt()

        var adjustment = 0

        // 基于当前心率位置和趋势调整
        if (hr > targetHrUpper!! - 5) {
            // 接近上限，需要减小阻力
            adjustment = -1
            // 如果还在上升，更大幅度减小
            if (hrTrend > 0) {
                adjustment = -2
            }
        } else if (hr < targetHrLower!! + 5) {
            // 接近下限，需要增加阻力
            adjustment = 1
            // 如果还在下降，更大幅度增加
            if (hrTrend < 0) {
                adjustment = 2
            }
        } else {
            // 在区间中部，根据趋势微调
            adjustment = when {
                hrTrend > 3.0 -> -1  // 明显上升趋势，轻微减小
                hrTrend < -3.0 -> 1  // 明显下降趋势，轻微增加
                else -> 0            // 稳定，保持不变
            }
        }

        // 应用调整并确保在安全范围内
        return (resistance + adjustment).coerceIn(MIN_RESISTANCE, MAX_RESISTANCE)
    }

    // 修改updateConservativeFactor方法，考虑下限情况
    private fun updateConservativeFactor(hr: Int) {
        val targetRange = targetHrUpper!! - targetHrLower!!
        val distanceToUpper = targetHrUpper!! - hr
        val distanceToLower = hr - targetHrLower!!

        // 距离上限或下限越近，越保守
        conservativeFactor = when {
            // 上限相关
            distanceToUpper < -10 -> 0.2  // 远超上限，极度保守
            distanceToUpper < 0 -> 0.3    // 已超过上限，非常保守
            distanceToUpper < targetRange * 0.1 -> 0.4  // 非常接近上限，很保守

            // 下限相关
            distanceToLower < -10 -> 0.2  // 远低于下限，极度保守
            distanceToLower < 0 -> 0.3    // 已低于下限，非常保守
            distanceToLower < targetRange * 0.1 -> 0.4  // 非常接近下限，很保守

            // 在区间中部
            distanceToUpper < targetRange * 0.2 || distanceToLower < targetRange * 0.2 -> 0.5  // 接近边界，较保守
            else -> 1.0  // 在区间中部，正常控制
        }

        // 如果心率变化速率大，进一步增加保守性
        if (Math.abs(hrChangeRate) > 0.5) {
            conservativeFactor *= 0.8
        }

        // 如果心率加速度大，更加保守
        if (Math.abs(hrChangeAcceleration) > 0.05) {
            conservativeFactor *= 0.9
        }
    }

    private fun calculateHrTrend(): Double {
        if (hrHistory.size < 3) return 0.0

        // 获取最近的心率历史
        val recentPoints = hrHistory.takeLast(Math.min(8, hrHistory.size))
        if (recentPoints.size < 3) return 0.0

        // 加权线性回归计算趋势，更重视最近数据
        var sumX = 0.0
        var sumY = 0.0
        var sumXY = 0.0
        var sumX2 = 0.0
        var sumWeights = 0.0

        // 计算权重 - 最近的数据权重最高
        val weights = recentPoints.mapIndexed { index, _ ->
            Math.pow(1.5, index.toDouble()) // 指数增长的权重
        }

        recentPoints.forEachIndexed { index, (time, hr) ->
            val weight = weights[index]
            // 时间单位是秒，转换为分钟进行计算
            val timeInMinutes = time / 60.0
            sumX += timeInMinutes * weight
            sumY += hr.toDouble() * weight
            sumXY += timeInMinutes * hr.toDouble() * weight
            sumX2 += timeInMinutes * timeInMinutes * weight
            sumWeights += weight
        }

        // 计算加权斜率 (单位: bpm/分钟)
        val slope = if (Math.abs(sumX2 - (sumX * sumX) / sumWeights) > 0.0001) {
            (sumXY - (sumX * sumY) / sumWeights) / (sumX2 - (sumX * sumX) / sumWeights)
        } else {
            0.0 // 避免除以接近零的值
        }

        // 限制斜率范围，防止极端值
        return slope.coerceIn(-30.0, 30.0) // 每分钟心率变化不超过30bpm
    }

    // 添加初始化/重置方法
    fun initialize() {
        // 清理所有历史数据和状态
        hrHistory.clear()
        resistanceChangeHistory.clear()
        resistanceAdjustmentHistory.clear()

        // 重置所有计算值
        accumulatedError = 0.0
        lastError = 0.0
        hrChangeRate = 0.0
        hrChangeAcceleration = 0.0
        currentHrTrendDirection = HR_TREND_STABLE
        estimatedTimeToTarget = 0L
        conservativeFactor = 1.0

        // 重置时间记录
        lastAdjustmentTime = 0
        lastEmergencyReductionTime = 0

        // 重置控制阶段
        currentControlPhase = CONTROL_PHASE_APPROACH

        // 重置动态调整间隔
        dynamicAdjustInterval = 30

        // 重置用户响应模型
        userProfile.responseDelay = 30
        userProfile.responseSensitivity = 1.0
        userProfile.stabilizationTime = 60
    }
}
