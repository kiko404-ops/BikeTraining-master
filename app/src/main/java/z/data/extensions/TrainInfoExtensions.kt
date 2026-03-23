package z.data.extensions

import z.data.TrainInfo

/**
 * TrainInfo 扩展属性
 * 提供对训练数据的便捷访问
 */

/**
 * 最大心率
 */
val TrainInfo.maxHeartRate: Int
    get() = hrMax.toIntOrNull() ?: 0

/**
 * 平均心率
 */
val TrainInfo.averageHeartRate: Int
    get() = hrAvg.toIntOrNull() ?: 0

/**
 * 最大功率
 */
val TrainInfo.maxPowerOutput: Int
    get() = powerMax.toIntOrNull() ?: 0

/**
 * 心率列表（从已有数据构造）
 */
val TrainInfo.heartRateList: List<Int>
    get() = listOfNotNull(
        hrMin.toIntOrNull(),
        hrAvg.toIntOrNull(),
        hrMax.toIntOrNull()
    )

/**
 * 功率列表（从已有数据构造）
 */
val TrainInfo.powerList: List<Int>
    get() = listOfNotNull(
        powerMax.toIntOrNull(),
        resistanceMax.toIntOrNull()
    )
