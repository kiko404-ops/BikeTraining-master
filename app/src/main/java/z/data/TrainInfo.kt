package z.data

data class TrainInfo(
    val id: String,
    val phone: String,
    val organId: String,
    val name: String,
    val initHrMax: String,
    val targetHrLower: String,
    val targetHrUpper: String,
    val targetTrainDuration: String,
    val startTime: Long,
    val endTime: Long,
    val hrMax: String,
    val hrMaxTime: String,
    val hrAvg: String,
    val hrMin: String,
    val hrMinTime: String,
    val validDuration: String, // 有效训练时长 (时分秒格式，如"30分15秒"、"1时20分")
    val powerMax: String,
    val resistanceMax: String,
    val ecgPdf: Any?,
    val ecgStatus: String,
    val ecgResultIndex: Any?,
    val ecgResult: Any?,
    val trainPdf: Any?
)