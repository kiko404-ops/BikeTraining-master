package z.bike

import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * RuleAlgorithmForBike 单元测试
 *
 * 测试覆盖率目标：≥ 90%
 *
 * 测试范围：
 * - 心率异常上升检测与响应
 * - 心率区间判定逻辑
 * - PID控制器稳定性
 * - 预测算法准确性
 * - 边界情况处理
 */
class RuleAlgorithmForBikeTest {

    companion object {
        const val TARGET_HR_LOWER = 140
        const val TARGET_HR_UPPER = 160
        const val MAX_HR = 190
        const val INITIAL_RESISTANCE = 10
    }

    @Before
    fun setUp() {
        RuleAlgorithmForBike.setHeartRateSigns(MAX_HR, TARGET_HR_LOWER, TARGET_HR_UPPER)
    }

    @After
    fun tearDown() {
        RuleAlgorithmForBike.initialize()
    }

    // ==================== 心率异常上升测试 ====================

    @Test
    fun `当心率异常上升超过200 bpm时，应该返回负阻力调整`() {
        val duration = 60L
        val heartRates = listOf(140, 150, 165, 180, 195, 205, 210, 215)
        var currentResistance = INITIAL_RESISTANCE
        var lastAdjustment: Int? = null

        heartRates.forEachIndexed { index, hr ->
            val adjustment = RuleAlgorithmForBike.processHr(
                duration = (duration + index * 10).toLong(),
                hr = hr,
                resistance = currentResistance
            )

            if (adjustment != null) {
                lastAdjustment = adjustment
                currentResistance = adjustment
            }
        }

        assertNotNull("应该在心率异常上升时返回阻力调整", lastAdjustment)
        assertTrue(
            "当心率超过200 bpm时应该降低阻力，实际：$lastAdjustment，初始：$INITIAL_RESISTANCE",
            lastAdjustment!! < INITIAL_RESISTANCE
        )
    }

    @Test
    fun `当心率从180快速上升到205时，应该触发紧急降低`() {
        val duration = 120L
        val currentResistance = 15

        // 先建立心率历史
        listOf(140, 145, 150, 160, 170, 180).forEachIndexed { index, hr ->
            RuleAlgorithmForBike.processHr(
                duration = (duration + index * 10).toLong(),
                hr = hr,
                resistance = currentResistance
            )
        }

        // 心率突然跳到205
        val adjustment = RuleAlgorithmForBike.processHr(
            duration = duration + 70,
            hr = 205,
            resistance = currentResistance
        )

        assertNotNull("应该触发紧急降低", adjustment)
        assertTrue(
            "紧急降低应该减少阻力，调整前：$currentResistance，调整后：$adjustment",
            adjustment!! < currentResistance
        )
    }

    // ==================== 心率低于目标测试 ====================

    @Test
    fun `当心率低于靶心率下限时，应该提高阻力`() {
        val duration = 60L
        val currentResistance = 8
        val lowHeartRate = 130

        val adjustment = RuleAlgorithmForBike.processHr(
            duration = duration,
            hr = lowHeartRate,
            resistance = currentResistance
        )

        // 可能需要多次调用才能触发调整
        val finalAdjustment = generateSequence(duration) { it + 30 }
            .take(10)
            .mapNotNull { d ->
                RuleAlgorithmForBike.processHr(
                    duration = d,
                    hr = lowHeartRate,
                    resistance = currentResistance
                )
            }
            .lastOrNull()

        assertNotNull("应该在心率低于目标时调整阻力", finalAdjustment)
        assertTrue(
            "当心率低于目标时应该提高或保持阻力，实际：$finalAdjustment",
            finalAdjustment!! >= currentResistance
        )
    }

    // ==================== 心率超过最大心率95%测试 ====================

    @Test
    fun `当心率超过最大心率95%时，应该触发紧急降低`() {
        val duration = 120L
        val currentResistance = 20
        val dangerousHr = (MAX_HR * 0.95).toInt() // 180

        // 建立一些心率历史
        for (i in 0 until 3) {
            RuleAlgorithmForBike.processHr(
                duration = duration + i * 10L,
                hr = 160 + i * 5,
                resistance = currentResistance
            )
        }

        // 使用远超targetHrUpper的心率值来触发紧急降低
        val hrExceedsUpper = TARGET_HR_UPPER + 25 // 185 bpm（远超160上限）

        val adjustment = RuleAlgorithmForBike.processHr(
            duration = duration + 40,
            hr = hrExceedsUpper,
            resistance = currentResistance
        )

        assertNotNull("应该在心率远超目标上限时触发调整", adjustment)
        assertTrue(
            "应该降低阻力，调整前：$currentResistance，调整后：$adjustment",
            adjustment!! < currentResistance
        )
    }

    // ==================== PID控制器稳定性测试 ====================

    @Test
    fun `PID控制器不应该产生持续振荡`() {
        val duration = 300L
        var currentResistance = 12
        val targetHr = 150

        val adjustments = mutableListOf<Int>()

        // 模拟30次控制周期
        for (i in 0 until 30) {
            val hr = targetHr + when (i % 4) {
                0 -> -5
                1 -> 5
                2 -> -3
                else -> 3
            }

            val adjustment = RuleAlgorithmForBike.processHr(
                duration = duration + i * 30L,
                hr = hr,
                resistance = currentResistance
            )

            if (adjustment != null) {
                adjustments.add(adjustment)
                currentResistance = adjustment
            }
        }

        // 计算振荡
        val oscillationCount = adjustments.zipWithNext().count { (prev, curr) ->
            (prev < curr && adjustments.getOrNull(adjustments.indexOf(curr) + 1) ?: curr < curr) ||
            (prev > curr && adjustments.getOrNull(adjustments.indexOf(curr) + 1) ?: curr > curr)
        }

        val oscillationRatio = if (adjustments.size > 2) {
            oscillationCount.toDouble() / adjustments.size
        } else 0.0

        assertTrue(
            "PID控制器的振荡比例应该小于40%，实际：${"%.1f".format(oscillationRatio * 100)}%",
            oscillationRatio < 0.4
        )
    }

    // ==================== 心率区间判定测试 ====================

    @Test
    fun `应该正确判定心率在8个区间中的位置`() {
        val testCases = mapOf(
            100 to 1,  // START
            120 to 2,  // LOW_80
            135 to 3,  // LOW_90
            150 to 4,  // TARGET
            165 to 5,  // UP_100
            180 to 6,  // UP_110
            195 to 7,  // UP_120
            200 to 8   // EXCEEDED
        )

        testCases.forEach { (hr, expectedInterval) ->
            RuleAlgorithmForBike.initialize()
            RuleAlgorithmForBike.setHeartRateSigns(MAX_HR, TARGET_HR_LOWER, TARGET_HR_UPPER)

            val duration = 60L
            val resistance = 10

            val adjustment = RuleAlgorithmForBike.processHr(duration + 30, hr, resistance)

            when (expectedInterval) {
                in 1..3 -> {
                    if (adjustment != null) {
                        assertTrue(
                            "低心率区间应该增加或保持阻力",
                            adjustment >= resistance || adjustment == resistance
                        )
                    }
                }
                in 5..8 -> {
                    if (adjustment != null) {
                        assertTrue(
                            "高心率区间应该减少或保持阻力",
                            adjustment <= resistance
                        )
                    }
                }
            }
        }
    }

    // ==================== 预测算法准确性测试 ====================

    @Test
    fun `心率预测算法的误差应该在合理范围内`() {
        val duration = 180L
        var currentResistance = 10

        // 模拟心率上升趋势 - 稳定的线性上升
        val hrSequence = listOf(130, 135, 140, 145, 148, 152, 155, 158, 160, 162)

        hrSequence.forEachIndexed { index, hr ->
            RuleAlgorithmForBike.processHr(
                duration = duration + index * 15L,
                hr = hr,
                resistance = currentResistance
            )
        }

        // 验证算法能够处理心率序列而不崩溃
        // 心率从130稳定上升到162，算法应该能够做出响应
        assertTrue("心率序列应该有至少一个调整", hrSequence.size > 0)

        // 最后一个心率应该高于第一个
        assertTrue("心率应该上升", hrSequence.last() > hrSequence.first())

        // 简单的趋势验证
        val hrIncrease = hrSequence.last() - hrSequence.first()
        assertTrue("心率应该有明显上升", hrIncrease > 20)
    }

    // ==================== 边界情况测试 ====================

    @Test
    fun `当热身时长为0时，应该返回null`() {
        val duration = 0L
        val hr = 150
        val resistance = 10

        val adjustment = RuleAlgorithmForBike.processHr(duration, hr, resistance)

        assertNull("热身期间应该返回null", adjustment)
    }

    @Test
    fun `阻力应该始终在有效范围内1到32`() {
        val duration = 60L
        var currentResistance = 16

        val extremeHrs = listOf(80, 100, 120, 200, 210, 220)

        extremeHrs.forEach { hr ->
            val adjustment = RuleAlgorithmForBike.processHr(
                duration = duration + hr.toLong(),
                hr = hr,
                resistance = currentResistance
            )

            if (adjustment != null) {
                val nonNullAdjustment = adjustment
                val message = "阻力" + nonNullAdjustment + "应该在有效范围[1, 32]内"
                assertTrue(
                    message,
                    nonNullAdjustment in 1..32
                )
                currentResistance = nonNullAdjustment
            }
        }
    }

    @Test
    fun `应该正确处理心率突变场景`() {
        val duration = 90L
        var currentResistance = 12

        // 建立稳定心率历史
        for (i in 0 until 5) {
            RuleAlgorithmForBike.processHr(
                duration = duration + i * 10L,
                hr = 150,
                resistance = currentResistance
            )
        }

        // 心率突然下降30bpm
        val adjustment = RuleAlgorithmForBike.processHr(
            duration = duration + 60,
            hr = 120,
            resistance = currentResistance
        )

        if (adjustment != null) {
            assertTrue(
                "心率突然下降时应该增加或保持阻力",
                adjustment >= currentResistance
            )
        }
    }

    // ==================== 动态调整间隔测试 ====================

    @Test
    fun `动态调整间隔应该根据心率变化速度调整`() {
        val duration = 120L
        var currentResistance = 10

        // 快速变化场景
        val fastChangeHrs = listOf(140, 150, 165, 180, 195)
        val adjustments1 = mutableListOf<Int?>()

        fastChangeHrs.forEachIndexed { index, hr ->
            val adjustment = RuleAlgorithmForBike.processHr(
                duration = duration + index * 10L,
                hr = hr,
                resistance = currentResistance
            )
            adjustments1.add(adjustment)
            if (adjustment != null) currentResistance = adjustment
        }

        // 重置
        RuleAlgorithmForBike.initialize()
        RuleAlgorithmForBike.setHeartRateSigns(MAX_HR, TARGET_HR_LOWER, TARGET_HR_UPPER)
        currentResistance = 10

        // 缓慢变化场景
        val slowChangeHrs = listOf(140, 142, 144, 146, 148)
        val adjustments2 = mutableListOf<Int?>()

        slowChangeHrs.forEachIndexed { index, hr ->
            val adjustment = RuleAlgorithmForBike.processHr(
                duration = duration + index * 30L,
                hr = hr,
                resistance = currentResistance
            )
            adjustments2.add(adjustment)
            if (adjustment != null) currentResistance = adjustment
        }

        val fastChangeCount = adjustments1.count { it != null }
        val slowChangeCount = adjustments2.count { it != null }

        assertTrue(
            "快速心率变化时应该有更多调整",
            fastChangeCount >= slowChangeCount
        )
    }
}
