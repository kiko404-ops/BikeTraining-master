package lib

import android.bluetooth.BluetoothGatt
import com.clj.fastble.BleManager
import com.clj.fastble.callback.*
import com.clj.fastble.data.BleDevice
import com.clj.fastble.exception.BleException
import kotlinx.coroutines.suspendCancellableCoroutine

abstract class BaseBle {

    protected suspend fun notifySuspend(service:String,notify:String):Boolean = suspendCancellableCoroutine { continuation ->
        manager.notify(device, service,notify, object : BleNotifyCallback() {
            override fun onNotifySuccess() {
                if(continuation.isActive) {
                    continuation.resumeWith(Result.success(true))
                }
            }

            override fun onNotifyFailure(exception: BleException?) {
                if(continuation.isActive) {
                    continuation.resumeWith(Result.success(false))
                }
            }

            override fun onCharacteristicChanged(data: ByteArray) {
                    callback(data)
            }
        })
    }
   abstract fun callback(data: ByteArray)
    protected suspend fun readSuspend(service:String,write:String):Pair<Boolean,ByteArray?> = suspendCancellableCoroutine { continuation ->
        manager.read(device, service,  write, object : BleReadCallback(){
            override fun onReadSuccess(data: ByteArray?) {
                if(continuation.isActive) {
                    continuation.resumeWith(Result.success(true to data))
                }
            }
            override fun onReadFailure(exception: BleException?) {
                if(continuation.isActive) {
                    continuation.resumeWith(Result.success(false to null))
                }
            }

        })
    }
    protected suspend fun writeSuspend(service:String,write:String,buffer: ByteArray):Boolean = suspendCancellableCoroutine { continuation ->
        manager.write(device, service,  write,buffer, object : BleWriteCallback() {
            override fun onWriteSuccess(current: Int, total: Int, justWrite: ByteArray?) {
                if(continuation.isActive) {
                    continuation.resumeWith(Result.success(true))
                }
            }
            override fun onWriteFailure(exception: BleException) {
                if(continuation.isActive) {
                    continuation.resumeWith(Result.success(false))
                }
            }
        })
    }
    protected suspend fun setMtuSuspend(mtu: Int): Boolean = suspendCancellableCoroutine { continuation ->
        manager.setMtu(device, mtu, object : BleMtuChangedCallback() {
            override fun onSetMTUFailure(exception: BleException?) {
                if(continuation.isActive) {
                    continuation.resumeWith(Result.success(true))
                }
            }
            override fun onMtuChanged(mtu: Int) {
                if(continuation.isActive) {
                    continuation.resumeWith(Result.success(true))
                }
            }
        })
    }

    fun close(){
        if(device!=null){
            manager.disconnect(this.device)
            this.device = null
        }
    }
    private val manager = BleManager.getInstance()
    private var device: BleDevice? = null
    protected suspend fun  connectDev(MAC: BleDevice):Pair<Boolean, BluetoothGatt?> = suspendCancellableCoroutine { continuation ->
        this.device = MAC
        manager.connect(MAC,object : BleGattCallback(){
            override fun onStartConnect() {
            }
            override fun onConnectFail(bleDevice: BleDevice?, exception: BleException?) {
                if(continuation.isActive) {
                    continuation.resumeWith(Result.success(false to null))
                }
            }
            override fun onConnectSuccess(
                bleDevice: BleDevice?,
                gatt: BluetoothGatt?,
                status: Int
            ) {
                if(continuation.isActive) {
                    continuation.resumeWith(Result.success(true to gatt))
                }
            }
            override fun onDisConnected(
                isActiveDisConnected: Boolean,
                device: BleDevice?,
                gatt: BluetoothGatt?,
                status: Int
            ) {
            }
        })
    }

}