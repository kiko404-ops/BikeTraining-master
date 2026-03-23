package z.data

/**
 * 用户画像
 * 用于个性化训练参数推荐
 */
data class UserProfile(
    val age: Int = 30,                    // 年龄
    val gender: Gender = Gender.MALE,     // 性别
    val weight: Int = 70,                 // 体重(kg)
    val height: Int = 170,                // 身高(cm)
    val fitnessLevel: FitnessLevel = FitnessLevel.BEGINNER,     // 健身水平
    val trainingGoal: TrainingGoal = TrainingGoal.FAT_LOSS,     // 训练目标
    val healthConditions: List<HealthCondition> = emptyList(),  // 健康状况
    val trainingFrequency: Int = 3        // 每周训练次数
)

/**
 * 性别
 */
enum class Gender {
    MALE,    // 男
    FEMALE   // 女
}

/**
 * 健身水平
 */
enum class FitnessLevel {
    BEGINNER,       // 初学者（0-3个月）
    INTERMEDIATE,   // 中级（3-12个月）
    ADVANCED,       // 高级（12个月以上）
    ATHLETE         // 运动员
}

/**
 * 训练目标
 */
enum class TrainingGoal {
    FAT_LOSS,       // 减脂
    CARDIO,         // 有氧能力
    STRENGTH,       // 力量
    ENDURANCE,      // 耐力
    RECOVERY        // 康复
}

/**
 * 健康状况/注意事项
 */
enum class HealthCondition {
    NONE,               // 无
    HYPERTENSION,       // 高血压
    HEART_DISEASE,      // 心脏病
    DIABETES,           // 糖尿病
    JOINT_PROBLEMS,     // 关节问题
    PREGNANCY,          // 怀孕
    OTHER               // 其他
}

/**
 * 推荐的训练参数
 */
data class RecommendedTrainingParams(
    val maxHeartRate: Int,              // 最大心率
    val targetHRLower: Int,             // 靶心率下限
    val targetHRUpper: Int,             // 靶心率上限
    val trainingDuration: Int,          // 训练时长（分钟）
    val recommendation: String,          // 推荐说明
    val warnings: List<String> = emptyList()  // 注意事项
)

/**
 * 智能训练参数推荐器
 */
object TrainingParamsRecommender {

    /**
     * 根据用户画像推荐训练参数
     */
    fun recommend(profile: UserProfile): RecommendedTrainingParams {
        // 1. 计算最大心率（使用更精确的Tanaka公式）
        val maxHR = calculateMaxHeartRate(profile.age, profile.gender)

        // 2. 根据训练目标确定靶心率区间
        val targetRange = getTargetHeartRateRange(
            profile.trainingGoal,
            profile.fitnessLevel,
            profile.healthConditions
        )

        val targetHRLower = (maxHR * targetRange.first).toInt()
        val targetHRUpper = (maxHR * targetRange.second).toInt()

        // 3. 根据健身水平确定训练时长
        val duration = getTrainingDuration(
            profile.fitnessLevel,
            profile.trainingGoal,
            profile.trainingFrequency
        )

        // 4. 生成推荐说明和警告
        val recommendation = generateRecommendation(profile, targetRange)
        val warnings = generateWarnings(profile)

        return RecommendedTrainingParams(
            maxHeartRate = maxHR,
            targetHRLower = targetHRLower,
            targetHRUpper = targetHRUpper,
            trainingDuration = duration,
            recommendation = recommendation,
            warnings = warnings
        )
    }

    /**
     * 计算最大心率
     * Tanaka公式：208 - (0.7 × 年龄)
     * 女性稍微调整
     */
    private fun calculateMaxHeartRate(age: Int, gender: Gender): Int {
        val baseMaxHR = 208 - (0.7 * age)
        return if (gender == Gender.FEMALE) {
            (baseMaxHR - 5).toInt()  // 女性通常稍低
        } else {
            baseMaxHR.toInt()
        }
    }

    /**
     * 获取靶心率区间（百分比）
     */
    private fun getTargetHeartRateRange(
        goal: TrainingGoal,
        level: FitnessLevel,
        conditions: List<HealthCondition>
    ): Pair<Double, Double> {
        // 如果有健康问题，降低强度
        if (conditions.isNotEmpty()) {
            return when (goal) {
                TrainingGoal.RECOVERY -> 0.5 to 0.6
                else -> 0.5 to 0.65
            }
        }

        // 根据训练目标和健身水平确定区间
        return when (goal) {
            TrainingGoal.FAT_LOSS -> {
                // 燃脂区间：60-70% 最大心率
                when (level) {
                    FitnessLevel.BEGINNER -> 0.55 to 0.65
                    FitnessLevel.INTERMEDIATE -> 0.6 to 0.7
                    else -> 0.65 to 0.75
                }
            }
            TrainingGoal.CARDIO -> {
                // 有氧区间：70-80% 最大心率
                when (level) {
                    FitnessLevel.BEGINNER -> 0.65 to 0.75
                    FitnessLevel.INTERMEDIATE -> 0.7 to 0.8
                    else -> 0.75 to 0.85
                }
            }
            TrainingGoal.STRENGTH -> {
                // 力量训练：间歇性高强度
                when (level) {
                    FitnessLevel.BEGINNER -> 0.7 to 0.8
                    FitnessLevel.INTERMEDIATE -> 0.75 to 0.85
                    else -> 0.8 to 0.9
                }
            }
            TrainingGoal.ENDURANCE -> {
                // 耐力训练：长时间中等强度
                0.7 to 0.8
            }
            TrainingGoal.RECOVERY -> {
                // 康复训练：低强度
                0.5 to 0.6
            }
        }
    }

    /**
     * 获取训练时长（分钟）
     */
    private fun getTrainingDuration(
        level: FitnessLevel,
        goal: TrainingGoal,
        frequency: Int
    ): Int {
        // 根据健身水平确定基础时长
        val baseDuration = when (level) {
            FitnessLevel.BEGINNER -> 20
            FitnessLevel.INTERMEDIATE -> 30
            FitnessLevel.ADVANCED -> 45
            FitnessLevel.ATHLETE -> 60
        }

        // 根据训练频率调整（频率低则时长短）
        val frequencyAdjustment = when {
            frequency <= 2 -> 0.8
            frequency >= 5 -> 1.2
            else -> 1.0
        }

        return (baseDuration * frequencyAdjustment).toInt()
    }

    /**
     * 生成推荐说明
     */
    private fun generateRecommendation(
        profile: UserProfile,
        targetRange: Pair<Double, Double>
    ): String {
        val goalName = when (profile.trainingGoal) {
            TrainingGoal.FAT_LOSS -> "减脂"
            TrainingGoal.CARDIO -> "有氧能力提升"
            TrainingGoal.STRENGTH -> "力量增强"
            TrainingGoal.ENDURANCE -> "耐力提升"
            TrainingGoal.RECOVERY -> "康复训练"
        }

        val levelName = when (profile.fitnessLevel) {
            FitnessLevel.BEGINNER -> "初学者"
            FitnessLevel.INTERMEDIATE -> "中级"
            FitnessLevel.ADVANCED -> "高级"
            FitnessLevel.ATHLETE -> "运动员"
        }

        return "基于您${profile.age}岁、${levelName}水平和${goalName}目标，" +
                "为您推荐靶心率区间为最大心率的${(targetRange.first * 100).toInt()}-${(targetRange.second * 100).toInt()}%。"
    }

    /**
     * 生成警告信息
     */
    private fun generateWarnings(profile: UserProfile): List<String> {
        val warnings = mutableListOf<String>()

        // 健康状况警告
        if (profile.healthConditions.isNotEmpty()) {
            warnings.add("您有特殊健康状况，请在医生指导下进行训练")

            when {
                profile.healthConditions.contains(HealthCondition.HYPERTENSION) -> {
                    warnings.add("高血压患者避免高强度训练，注意监测血压")
                }
                profile.healthConditions.contains(HealthCondition.HEART_DISEASE) -> {
                    warnings.add("心脏病患者必须在医生许可下训练")
                }
                profile.healthConditions.contains(HealthCondition.JOINT_PROBLEMS) -> {
                    warnings.add("关节问题建议选择低冲击训练方式")
                }
            }
        }

        // 年龄警告
        if (profile.age > 55) {
            warnings.add("55岁以上建议先进行体检，确保适合训练")
        }

        // 初学者警告
        if (profile.fitnessLevel == FitnessLevel.BEGINNER) {
            warnings.add("初学者建议从低强度开始，逐步提升")
        }

        return warnings
    }
}
