package z.ble

import com.clj.fastble.data.BleDevice

/**
 * 蓝牙连接状态
 */
sealed class ConnectionState {
    /**
     * 未连接
     */
    object Disconnected : ConnectionState()

    /**
     * 连接中
     */
    object Connecting : ConnectionState()

    /**
     * 已连接
     */
    data class Connected(val device: BleDevice, val batteryLevel: Int = -1) : ConnectionState()

    /**
     * 断开连接错误
     */
    data class Error(val message: String, val canReconnect: Boolean = true) : ConnectionState()

    /**
     * 重连中
     */
    data class Reconnecting(val attempt: Int, val maxAttempts: Int) : ConnectionState()
}

/**
 * 蓝牙设备类型
 */
enum class BluetoothDeviceType {
    ECG,        // 心电设备
    BIKE        // 功率车
}
