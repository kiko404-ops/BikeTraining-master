package z.data.room.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import z.Utils
import z.data.room.ListConverter
import java.util.Collections

@Entity
@TypeConverters(ListConverter::class)
class TrainData(
    @PrimaryKey(autoGenerate = true) var dbId: Long = 0,
    var organId: String = Utils.ORG.id,
    var name: String = Utils.name,
    var phone: String = Utils.cache.getString("phone",  "")!!,
    var initHrMax: String = Utils.targetMax.toString(),// 设定最大心率
    var targetHrLower: String = Utils.targetHrLower.toString(), //目标最低心率
    var targetHrUpper: String = Utils.targetHrUpper.toString(), //目标最高心率
    var targetTrainDuration: String = (Utils.longTime*60).toString(),// 设定训练时长
    var ecgRawFile: String? = null,// 运动心电文件
    var timeList: List<Long> = Collections.emptyList(),
    var hrList: List<Int> = Collections.emptyList(),
    var powerList: List<Int> = Collections.emptyList(),
    var resistanceList: List<Int> = Collections.emptyList(),
    var cadenceList: List<Int> = Collections.emptyList(),
    var validDuration: String = "0秒", // 有效训练时长 (时分秒格式) - 心率在目标区间内的时长
)