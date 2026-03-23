package z.data.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 临时训练数据
 * 用于训练过程中的定时保存，防止数据丢失
 */
@Entity(tableName = "temp_train_data")
data class TempTrainData(
    @PrimaryKey(autoGenerate = true) var id: Long = 0,
    var phone: String = "",                     // 用户手机号
    var timestamp: Long = System.currentTimeMillis(),  // 时间戳
    var elapsedTime: Int = 0,                   // 已训练时长（秒）
    var currentHeartRate: Int = 0,              // 当前心率
    var currentPower: Int = 0,                  // 当前功率
    var currentResistance: Int = 0,             // 当前阻力
    var currentCadence: Int = 0,                // 当前踏频
    var heartRateList: String = "",             // 心率列表（JSON）
    var powerList: String = "",                 // 功率列表（JSON）
    var resistanceList: String = "",            // 阻力列表（JSON）
    var cadenceList: String = "",               // 踏频列表（JSON）
    var timeList: String = ""                   // 时间列表（JSON）
)
