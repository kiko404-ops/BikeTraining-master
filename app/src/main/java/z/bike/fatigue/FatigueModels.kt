package z.bike.fatigue

/**
 * 心电分析指标
 * 基于ECG波形数据计算的生理参数
 */
data class EcgMetrics(
    val hrv: Double = 0.0,              // 心率变异性 (ms)
    val sdnn: Double = 0.0,             // NN间期标准差 (ms)
    val rmssd: Double = 0.0,            // 相邻NN间期差值均方根 (ms)
    val lfHfRatio: Double = 1.0,        // LF/HF比值（自主神经平衡）
    val stSegment: Double = 0.0,        // ST段偏移 (mV) - 心肌缺血指标
    val qrsWidth: Double = 0.0,         // QRS波宽度 (ms) - 心室传导
    val tWaveAmplitude: Double = 0.0,   // T波振幅 - 心肌复极化
    val pnn50: Double = 0.0,            // 相邻NN间期差值>50ms的比例 (%)
    val heartRateFromEcg: Int = 0       // 从ECG计算的心率
)

/**
 * 心率动力学指标
 */
data class HeartRateMetrics(
    val currentHr: Int = 0,
    val hrReserve: Double = 0.0,        // 心率储备百分比 (0-1)
    val hrRecovery: Double = 0.0,       // 心率恢复速度 (bpm/s)
    val hrAsymmetry: Double = 0.0,      // 心率不对称性
    val heartRateDrift: Double = 0.0,   // 心率漂移（慢成分, bpm/min）
    val chronotropicIndex: Double = 1.0,// 变时功能指数
    val hrZoneRatio: Double = 0.0       // 靶区内心率占比
)

/**
 * 功率效率指标
 */
data class PowerMetrics(
    val currentPower: Int = 0,
    val normalizedPower: Double = 0.0,  // 标准化功率 (NP)
    val powerDecayRate: Double = 0.0,   // 功率衰减率 (%/min)
    val powerVariability: Double = 0.0, // 功率变异性 (CV)
    val efficiencyIndex: Double = 1.0,  // 效率指数 = Power/Cadence
    val torqueEffectiveness: Double = 0.0, // 扭矩效率 (%)
    val intensityFactor: Double = 0.0,  // 强度因子 (IF)
    val trainingStressScore: Double = 0.0 // 训练压力评分 (TSS)
)

/**
 * 踏频稳定性指标
 */
data class CadenceMetrics(
    val currentCadence: Int = 0,
    val cadenceStability: Double = 1.0,    // 踏频稳定性指数 (0-1)
    val cadenceAsymmetry: Double = 0.0,    // 左右不对称性 (0-1)
    val pedalSmoothness: Double = 1.0,     // 踏板平滑度 (0-1)
    val torqueEffectiveness: Double = 0.0, // 扭矩效率 (%)
    val legFatigueIndex: Double = 0.0,     // 腿部疲劳指数 (0-1)
    val cadenceVariability: Double = 0.0   // 踏频变异性 (CV)
)

/**
 * 疲劳风险等级
 */
enum class RiskLevel {
    SAFE,       // 安全 (0-30%)
    CAUTION,    // 注意 (30-50%)
    WARNING,    // 警告 (50-75%)
    DANGER      // 危险 (75-100%)
}

/**
 * 疲劳趋势
 */
enum class FatigueTrend {
    STABLE,         // 稳定
    INCREASING,     // 上升
    RAPID_INCREASE, // 快速上升
    DECREASING      // 下降（恢复中）
}

/**
 * 交叉验证指标
 */
data class CrossValidationMetrics(
    val hrPowerCorrelation: Double = 1.0,   // 心率-功率相关性 (0-1)
    val ecgHrConsistency: Double = 1.0,     // 心电-心率一致性 (0-1)
    val cadencePowerCoupling: Double = 1.0, // 踏频-功率耦合度 (0-1)
    val overallConfidence: Double = 1.0,    // 综合置信度 (0-1)
    val fatigueTrend: FatigueTrend = FatigueTrend.STABLE
)

/**
 * 各维度疲劳权重
 */
data class FatigueWeights(
    var ecgWeight: Double = 0.30,
    var hrWeight: Double = 0.25,
    var powerWeight: Double = 0.25,
    var cadenceWeight: Double = 0.20
)

/**
 * 疲劳快照（用于历史记录）
 */
data class FatigueSnapshot(
    val timestamp: Long,
    val fatigue: Double,
    val ecgFatigue: Double = 0.0,
    val hrFatigue: Double = 0.0,
    val powerFatigue: Double = 0.0,
    val cadenceFatigue: Double = 0.0
)

/**
 * 综合疲劳评估结果
 */
data class FusionFatigueResult(
    val overallFatigue: Double,         // 综合疲劳度 (0-100%)
    val ecgFatigue: Double,             // 心电疲劳度
    val hrFatigue: Double,              // 心率疲劳度
    val powerFatigue: Double,           // 功率疲劳度
    val cadenceFatigue: Double,         // 踏频疲劳度
    val confidence: Double,             // 置信度 (0-1)
    val riskLevel: RiskLevel,           // 风险等级
    val recommendedAction: String,      // 建议操作
    val crossValidation: CrossValidationMetrics
)

/**
 * 全维度训练数据快照
 */
data class TrainingDataSnapshot(
    val timestamp: Long,
    val duration: Long,

    // 原始传感器数据
    val heartRate: Int,
    val power: Int,
    val cadence: Int,
    val resistance: Int,

    // 计算指标
    val hrv: Double = 0.0,
    val rmssd: Double = 0.0,
    val lfHfRatio: Double = 1.0,
    val stSegment: Double = 0.0,
    val hrRecovery: Double = 0.0,
    val powerEfficiency: Double = 0.0,
    val cadenceStability: Double = 1.0,

    // 疲劳指标
    val ecgFatigue: Double = 0.0,
    val hrFatigue: Double = 0.0,
    val powerFatigue: Double = 0.0,
    val cadenceFatigue: Double = 0.0,
    val fusedFatigue: Double = 0.0,

    // 交叉验证指标
    val hrPowerCorrelation: Double = 0.0,
    val ecgHrConsistency: Double = 0.0,
    val confidence: Double = 0.0,

    // 控制输出
    val targetResistance: Int = 0,
    val pidOutput: Double = 0.0,
    val riskLevel: RiskLevel = RiskLevel.SAFE
)
