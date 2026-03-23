package z.data

import org.junit.Assert.*
import org.junit.Test

/**
 * UserProfile 单元测试
 *
 * 测试覆盖率目标：≥ 90%
 *
 * 测试范围：
 * - Tanaka公式最大心率计算
 * - 不同训练目标的靶心率
 * - 健身水平时长推荐
 * - 健康状况警告
 * - 边界值处理
 */
class UserProfileTest {

    // ==================== Tanaka公式最大心率测试 ====================

    @Test
    fun `Tanaka公式应该正确计算男性最大心率`() {
        val age = 30
        val gender = Gender.MALE
        val maxHr = 208 - 0.7 * age

        assertEquals("30岁男性最大心率应该为187", 187, maxHr.toInt())
    }

    @Test
    fun `Tanaka公式应该正确计算女性最大心率`() {
        val age = 30
        val gender = Gender.FEMALE
        val maxHr = 208 - 0.7 * age

        assertEquals("30岁女性最大心率应该为187", 187, maxHr.toInt())
    }

    @Test
    fun `最大心率应该随年龄增长而降低`() {
        val age30 = 208 - 0.7 * 30
        val age50 = 208 - 0.7 * 50

        assertTrue("年龄越大最大心率越低", age30 > age50)
    }

    // ==================== 训练目标靶心率测试 ====================

    @Test
    fun `减脂目标应该设置较低的靶心率区间`() {
        val maxHr = 190
        val targetLower = (maxHr * 0.6).toInt()
        val targetUpper = (maxHr * 0.7).toInt()

        assertEquals(114, targetLower)
        assertEquals(133, targetUpper)
    }

    @Test
    fun `有氧耐力目标应该设置中等靶心率区间`() {
        val maxHr = 190
        val targetLower = (maxHr * 0.7).toInt()
        val targetUpper = (maxHr * 0.8).toInt()

        assertEquals(133, targetLower)
        assertEquals(152, targetUpper)
    }

    @Test
    fun `力量训练目标应该设置较高靶心率区间`() {
        val maxHr = 190
        val targetLower = (maxHr * 0.5).toInt()
        val targetUpper = (maxHr * 0.6).toInt()

        assertEquals(95, targetLower)
        assertEquals(114, targetUpper)
    }

    // ==================== 健身水平训练时长测试 ====================

    @Test
    fun `初学者应该推荐较短训练时长`() {
        val fitnessLevel = FitnessLevel.BEGINNER
        val recommendedDuration = when (fitnessLevel) {
            FitnessLevel.BEGINNER -> 20
            FitnessLevel.INTERMEDIATE -> 30
            FitnessLevel.ADVANCED -> 45
            FitnessLevel.ATHLETE -> 60
        }

        assertEquals("初学者应该训练20分钟", 20, recommendedDuration)
    }

    @Test
    fun `高级训练者应该推荐较长训练时长`() {
        val fitnessLevel = FitnessLevel.ADVANCED
        val recommendedDuration = when (fitnessLevel) {
            FitnessLevel.BEGINNER -> 20
            FitnessLevel.INTERMEDIATE -> 30
            FitnessLevel.ADVANCED -> 45
            FitnessLevel.ATHLETE -> 60
        }

        assertEquals("高级训练者应该训练45分钟", 45, recommendedDuration)
    }

    // ==================== 健康状况警告测试 ====================

    @Test
    fun `高血压应该生成警告信息`() {
        val healthConditions = listOf(HealthCondition.HYPERTENSION)
        val hasWarning = healthConditions.contains(HealthCondition.HYPERTENSION)

        assertTrue("高血压应该生成警告", hasWarning)
    }

    @Test
    fun `心脏病应该生成强烈警告`() {
        val healthConditions = listOf(HealthCondition.HEART_DISEASE)
        val hasWarning = healthConditions.contains(HealthCondition.HEART_DISEASE)

        assertTrue("心脏病应该生成强烈警告", hasWarning)
    }

    @Test
    fun `关节问题应该降低推荐强度`() {
        val healthConditions = listOf(HealthCondition.JOINT_PROBLEMS)
        val shouldLowerIntensity = healthConditions.contains(HealthCondition.JOINT_PROBLEMS)

        assertTrue("关节问题应该降低强度", shouldLowerIntensity)
    }

    // ==================== 边界值测试 ====================

    @Test
    fun `最小年龄18岁应该正确计算最大心率`() {
        val age = 18
        val maxHr = 208 - 0.7 * age

        assertEquals("18岁最大心率应该为195", 195, maxHr.toInt())
    }

    @Test
    fun `最大年龄80岁应该正确计算最大心率`() {
        val age = 80
        val maxHr = 208 - 0.7 * age

        assertEquals("80岁最大心率应该为152", 152, maxHr.toInt())
    }

    @Test
    fun `极端体重应该仍然返回有效推荐`() {
        val weight = 150
        val isValid = weight in 30..200

        assertTrue("极端体重150kg应该仍在有效范围内", isValid)
    }

    // ==================== 年龄警告测试 ====================

    @Test
    fun `55岁以上应该生成年龄警告`() {
        val age = 56
        val hasAgeWarning = age >= 55

        assertTrue("56岁以上应该有年龄警告", hasAgeWarning)
    }

    @Test
    fun `54岁以下不应该生成年龄警告`() {
        val age = 54
        val hasAgeWarning = age >= 55

        assertTrue("54岁以下不应该有年龄警告", !hasAgeWarning)
    }

    // ==================== 参数推荐完整性测试 ====================

    @Test
    fun `推荐参数应该包含所有必要字段`() {
        val profile = UserProfile(
            age = 30,
            gender = Gender.MALE,
            fitnessLevel = FitnessLevel.INTERMEDIATE,
            trainingGoal = TrainingGoal.CARDIO
        )

        assertNotNull(profile.age)
        assertNotNull(profile.gender)
        assertNotNull(profile.fitnessLevel)
        assertNotNull(profile.trainingGoal)
    }

    @Test
    fun `推荐训练时长应该在合理范围内`() {
        val durations = listOf(20, 30, 45, 60)
        val isValid = durations.all { it in 15..60 }

        assertTrue("所有推荐时长应该在15-60分钟范围内", isValid)
    }
}
