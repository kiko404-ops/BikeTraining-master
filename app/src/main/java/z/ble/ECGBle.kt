package z.ble

import android.bluetooth.BluetoothGatt
import android.os.Handler
import android.os.HandlerThread
import android.os.Message
import com.clj.fastble.BleManager
import com.clj.fastble.callback.*
import com.clj.fastble.data.BleDevice
import com.clj.fastble.exception.BleException
import z.ble.DataProcessing.updateWindowSize
import kotlinx.coroutines.suspendCancellableCoroutine

// ECGBle 类用于管理与 ECG 设备的蓝牙连接，处理原始数据和滤波后数据的回调
class ECGBle(

    // 处理滤波后 ECG 数据的回调函数
    private val onFilteredDataReceived: (data: List<Float>) -> Unit,
    // 处理 ECG 信号的回调函数
    private val callback: (hr: Int, time: Int) -> Unit,
    // 处理原始 ECG 数据的回调函数
    private val onOriginalDataReceived: (data: List<Float>) -> Unit = {},

): HandlerThread("ht"), Handler.Callback {
    // 获取蓝牙管理实例
    private val bleManager = BleManager.getInstance()
    // 当前连接的蓝牙设备
    private var connectedDevice: BleDevice? = null
    // 是否为新设备
    private var isNewDevice = true
    // 设备电池电量
    private var batteryLevel = 0
    // 是否已收到邀请标志
    private var isInvitationReceived = false
    private var esp = EcgSignalProcessor(callback)
    private var handler: Handler? = null
    fun init(){
        if(handler==null) {
            start()
            handler = Handler(this.looper, this)
        }
    }
    override fun handleMessage(msg: Message): Boolean {
        DataProcessing.processBatchData(msg.obj as ByteArray)?.let { dataList ->
            onOriginalDataReceived(dataList)
            val filteredData = DataProcessing.movingAverageFilter(dataList)
            filteredData.forEach {
                esp.processSignal(it)
            }
            onFilteredDataReceived(filteredData)
        }
        return true
    }
    // 连接到指定的蓝牙设备
    private suspend fun connectToDevice(targetDevice: BleDevice): Pair<Boolean, BluetoothGatt?> =
        suspendCancellableCoroutine { continuation ->
            this.connectedDevice = targetDevice
            bleManager.connect(targetDevice, object : BleGattCallback() {
                override fun onStartConnect() {}
                // 连接失败回调
                override fun onConnectFail(bleDevice: BleDevice?, exception: BleException?) {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.success(false to null))
                    }
                }
                // 连接成功回调
                override fun onConnectSuccess(
                    bleDevice: BleDevice?,
                    gatt: BluetoothGatt?,
                    status: Int
                ) {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.success(true to gatt))
                    }
                }
                // 断开连接回调
                override fun onDisConnected(
                    isActiveDisConnected: Boolean,
                    device: BleDevice?,
                    gatt: BluetoothGatt?,
                    status: Int
                ) {}
            })
        }

    // 启用通知功能
    private suspend fun enableNotification(): Boolean =
        suspendCancellableCoroutine { continuation ->
            val serviceUuid = if (isNewDevice) Constants.NEW_SERVICE_UUID else Constants.OLD_SERVICE_UUID
            val notifyUuid = if (isNewDevice) Constants.NEW_NOTIFY_UUID else Constants.OLD_NOTIFY_UUID
            bleManager.notify(connectedDevice, serviceUuid, notifyUuid, object : BleNotifyCallback() {
                // 通知启用成功回调
                override fun onNotifySuccess() {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.success(true))
                    }
                }
                // 通知启用失败回调
                override fun onNotifyFailure(exception: BleException?) {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.success(false))
                    }
                }
                // 特征值改变回调，处理接收到的数据
                override fun onCharacteristicChanged(data: ByteArray) {
                    handleReceivedData(data)
                }
            })
        }
    private fun handleReceivedData(data: ByteArray) {
        if (isInvitationReceived) {
            handler?.sendMessage(Message.obtain(handler,0,0,0,data))
//            DataProcessing.processBatchData(data)?.let { dataList ->
//                onOriginalDataReceived(dataList)
//                val filteredData = DataProcessing.movingAverageFilter(dataList)
//                filteredData.forEach {
//                    esp.processSignal(it)
//                }
//                onFilteredDataReceived(filteredData)
//            }
        } else {
            when {
                // 判断是否为更新窗口大小的命令：AA 11 0E [窗口大小] ...
                data.size >= 3 && data[0] == 0xAA.toByte() && data[1] == 0x11.toByte() && data[2] == 0x0E.toByte() -> updateWindowSize(data)
                // 判断是否为邀请命令：AA 04 0E FF
                data.size >= 4 && data[0] == 0xAA.toByte() && data[1] == 0x04.toByte() && data[2] == 0x0E.toByte() && data[3] == 0xFF.toByte() -> isInvitationReceived = true
            }
        }
    }
    // 关闭蓝牙连接
    fun closeConnection() {
        connectedDevice?.let {
            bleManager.disconnect(it)
            connectedDevice = null
        }

    }
    fun close(){
        closeConnection()
        handler = null
        this.quitSafely()
    }

    // 连接到指定设备并初始化
    suspend fun connectToTargetDevice(targetDevice: BleDevice): Pair<Boolean, Int> {
        this.connectedDevice = targetDevice
        val isConnected = connectToDevice(targetDevice).second?.services?.any { service ->
            when (service.uuid.toString()) {
                // 初始化新设备
                Constants.NEW_SERVICE_UUID -> initializeDevice(true)
                // 初始化旧设备
                Constants.OLD_SERVICE_UUID -> initializeDevice(false)
                else -> false
            }
        } == true
        return isConnected to batteryLevel
    }

    // 读取指定服务和特征的值
    private suspend fun readCharacteristicValue(
        serviceUuid: String,
        characteristicUuid: String
    ): Pair<Boolean, ByteArray?> =
        suspendCancellableCoroutine { continuation ->
            bleManager.read(connectedDevice, serviceUuid, characteristicUuid, object : BleReadCallback() {
                // 读取成功回调
                override fun onReadSuccess(data: ByteArray) {
                    if (continuation.isActive)
                        continuation.resumeWith(Result.success(true to data))
                }
                // 读取失败回调
                override fun onReadFailure(exception: BleException?) {
                    if (continuation.isActive)
                        continuation.resumeWith(Result.success(false to null))
                }
            })
        }

    // 读取设备电池电量
    private suspend fun readBatteryLevel(): Int {
        val result = readCharacteristicValue(Constants.BATTERY_SERVICE_UUID, Constants.BATTERY_CHARACTERISTIC_UUID)
        return if (result.first) {
            result.second!![0].toInt()
        } else {
            -1
        }
    }

    // 初始化设备
    private suspend fun initializeDevice(isNew: Boolean): Boolean {
        isNewDevice = isNew
        setMTU(247)
        batteryLevel = readBatteryLevel()
        return (enableNotification() &&
                writeData(byteArrayOf(0x11.toByte(), 0.toByte())) &&
                writeData(byteArrayOf(0x4.toByte(), 0.toByte())))
    }

    // 向设备写入数据
    private suspend fun writeData(buffer: ByteArray): Boolean =
        suspendCancellableCoroutine { continuation ->
            val serviceUuid = if (isNewDevice) Constants.NEW_SERVICE_UUID else Constants.OLD_SERVICE_UUID
            val writeUuid = if (isNewDevice) Constants.NEW_WRITE_UUID else Constants.OLD_WRITE_UUID
            bleManager.write(connectedDevice, serviceUuid, writeUuid, buffer, object : BleWriteCallback() {
                // 写入成功回调
                override fun onWriteSuccess(current: Int, total: Int, justWrite: ByteArray?) {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.success(true))
                    }
                }
                // 写入失败回调
                override fun onWriteFailure(exception: BleException) {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.success(false))
                    }
                }
            })
        }

    // 设置 MTU 大小
    private suspend fun setMTU(mtu: Int): Boolean? =
        suspendCancellableCoroutine { continuation ->
            bleManager.setMtu(connectedDevice, mtu, object : BleMtuChangedCallback() {
                // 设置 MTU 失败回调
                override fun onSetMTUFailure(exception: BleException?) {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.success(true))
                    }
                }
                // MTU 改变回调
                override fun onMtuChanged(mtu: Int) {
                    if (continuation.isActive) {
                        continuation.resumeWith(Result.success(true))
                    }
                }
            })
        }
}