package lib

import com.clj.fastble.data.BleDevice

class HWBle(val handle: (Int) -> Unit) : BaseBle() {
    // 心率服务
    private val HR_SERVICE = "0000180d-0000-1000-8000-00805f9b34fb"
    // 心率特征值
    private val HR_CHARACTERISTIC = "00002a37-0000-1000-8000-00805f9b34fb"

    override fun callback(data: ByteArray) {
        if (data.size == 2) {
            // 解析心率数据，第二个字节为心率值
            val heartRate = data[1].toInt().and(0x00ff)
            handle(heartRate)
        }
    }

    suspend fun connect(MAC: BleDevice): Boolean {
        return connectDev(MAC).second?.services?.any { s ->
            when (s.uuid.toString()) {
                HR_SERVICE -> {
                    setMtuSuspend(247)
                    notifySuspend(HR_SERVICE, HR_CHARACTERISTIC)
                }

                else -> false
            }
        } == true
    }
}