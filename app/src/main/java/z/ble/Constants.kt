package z.ble

// 常量定义
object Constants {
    const val NEW_SERVICE_UUID = "5052fff6-4f4e-5f45-4347-5f3030303030"
    // 新设备的通知 UUID
    const val NEW_NOTIFY_UUID = "5052fff7-4f4e-5f45-4347-5f3030303030"
    // 新设备的写入 UUID
    const val NEW_WRITE_UUID = "5052fff8-4f4e-5f45-4347-5f3030303030"
    // 旧设备的服务 UUID
    const val OLD_SERVICE_UUID = "0000fff6-0000-1000-8000-00805f9b34fb"
    // 旧设备的通知 UUID
    const val OLD_NOTIFY_UUID = "0000fff7-0000-1000-8000-00805f9b34fb"
    // 旧设备的写入 UUID
    const val OLD_WRITE_UUID = "0000fff8-0000-1000-8000-00805f9b34fb"
    // 电池服务 UUID
    const val BATTERY_SERVICE_UUID = "0000180f-0000-1000-8000-00805f9b34fb"
    // 电池特征 UUID
    const val BATTERY_CHARACTERISTIC_UUID = "00002a19-0000-1000-8000-00805f9b34fb"
    // 采样周期乘数
    const val SAMPLE_PERIOD_MULTIPLIER = 3600f
    // ADC 最大值
    const val MAX_ADC_VALUE = 2048
    // 每批样本数量
    const val SAMPLES_PER_BATCH = 4
    // 滤波窗口大小
    const val FILTER_WINDOW_SIZE = 5
}