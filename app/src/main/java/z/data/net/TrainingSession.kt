package z.data.net

import com.google.gson.annotations.SerializedName

data class TrainingSession(
    @SerializedName("id")
    val id: String,

    @SerializedName("phone")
    val phone: String,

    @SerializedName("organId")
    val organId: String,

    @SerializedName("name")
    val name: String,

    @SerializedName("initHrMax")
    val initialMaxHeartRate: String,

    @SerializedName("targetHrLower")
    val targetHeartRateLower: String,

    @SerializedName("targetHrUpper")
    val targetHeartRateUpper: String,

    @SerializedName("targetTrainDuration")
    val targetTrainingDuration: String,  // 单位：秒

    @SerializedName("ecgRawFile")
    val ecgRawFileUrl: String,

    @SerializedName("timeList")
    val timestampList: List<Long>,  // 时间戳列表 (毫秒)

    @SerializedName("hrList")
    val heartRateList: List<Int>,  // 心率值列表 (BPM)

    @SerializedName("powerList")
    val powerOutputList: List<Int>,  // 功率输出列表 (瓦特)

    @SerializedName("resistanceList")
    val resistanceLevelList: List<Int>,  // 阻力级别列表

    @SerializedName("cadenceList")
    val cadenceList: List<Int>,  // 踏频列表 (RPM)

    @SerializedName("startTime")
    val sessionStartTime: Long,  // 训练开始时间 (毫秒)

    @SerializedName("endTime")
    val sessionEndTime: Long,  // 训练结束时间 (毫秒)

    @SerializedName("hrMax")
    val maxHeartRate: String,  // 最大心率值 (BPM)

    @SerializedName("hrMaxTime")
    val maxHeartRateTime: String,  // 达到最大心率的时间戳

    @SerializedName("hrAvg")
    val averageHeartRate: String,  // 平均心率 (BPM)

    @SerializedName("hrMin")
    val minHeartRate: String,  // 最小心率值 (BPM)

    @SerializedName("hrMinTime")
    val minHeartRateTime: String,  // 达到最小心率的时间戳

    @SerializedName("validDuration")
    val validDuration: String,  // 有效训练时长 (时分秒格式，如"30分15秒"、"1时20分")

    @SerializedName("powerMax")
    val maxPowerOutput: String,  // 最大功率输出 (瓦特)

    @SerializedName("resistanceMax")
    val maxResistanceLevel: String,  // 最大阻力级别

    @SerializedName("ecgPdf")
    val ecgReportUrl: String  // ECG报告PDF地址
)