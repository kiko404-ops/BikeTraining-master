package lib
import android.bluetooth.BluetoothGatt
import android.os.Handler
import android.os.HandlerThread
import com.clj.fastble.BleManager
import com.clj.fastble.callback.*
import com.clj.fastble.data.BleDevice
import com.clj.fastble.exception.BleException
import kotlinx.coroutines.suspendCancellableCoroutine
class ECGBle(val original:(data:List<Float>)->Unit, private val filtered:(data:List<Float>)->Unit) {
    private val service = "5052fff6-4f4e-5f45-4347-5f3030303030"
    private val notify = "5052fff7-4f4e-5f45-4347-5f3030303030"
    private val write = "5052fff8-4f4e-5f45-4347-5f3030303030"
    private val serviceOld = "0000fff6-0000-1000-8000-00805f9b34fb"
    private val notifyOld = "0000fff7-0000-1000-8000-00805f9b34fb"
    private val writeOld = "0000fff8-0000-1000-8000-00805f9b34fb"
    private val manager = BleManager.getInstance()
    private var device: BleDevice? = null
    private var ht:HandlerThread = HandlerThread("ecgble")
    private var hdler:Handler?=null
    init {
        ht.start()
        hdler = Handler(ht.looper)
    }
    private  suspend fun  connectDev(MAC: BleDevice):Pair<Boolean, BluetoothGatt?> = suspendCancellableCoroutine { continuation ->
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
    private suspend fun notifySuspend():Boolean = suspendCancellableCoroutine { continuation ->
        manager.notify(device, if(isNew) service else serviceOld,if(isNew) notify else notifyOld, object : BleNotifyCallback() {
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
                hdler?.post {
                    callback(data)
                }
            }
        })
    }
   private fun callback(data: ByteArray) {
        val hexString = data.joinToString("") { "%02X".format(it) }
        when {
            isInvited -> processData(hexString, data)
            hexString.startsWith("AA110E") -> updateWindowSize(data)
            hexString.startsWith("AA040EFF") -> isInvited = true
        }
    }
    fun close(){
        if(device!=null){
            manager.disconnect(this.device)
            this.device = null
        }
        ht.quit()
        hdler = null
    }
   private var isNew = true

    suspend fun connect(MAC: BleDevice): Pair<Boolean,Int> {
        this.device = MAC
        val result = connectDev(MAC).second?.services?.any { s ->
            when(s.uuid.toString()){
                service->{
                    initializeDevice(true)
                }

                serviceOld->{
                    initializeDevice(false)
                }

                else->false
            }
        } == true
        return  result to bat
    }
    private  suspend fun readSuspend(s: String, c: String):Pair<Boolean, ByteArray?> = suspendCancellableCoroutine { continuation ->
        manager.read(device, s, c, object : BleReadCallback() {
            override fun onReadSuccess(data: ByteArray) {
                if(continuation.isActive)
                    continuation.resumeWith(Result.success(true to data))
            }
            override fun onReadFailure(exception: BleException?) {
                if(continuation.isActive)
                    continuation.resumeWith(Result.success(false  to null))
            }
        })
    }
   private suspend fun readBattery():Int{
        val b= readSuspend("0000180f-0000-1000-8000-00805f9b34fb", "00002a19-0000-1000-8000-00805f9b34fb")
        return if(b.first){
            b.second!![0].toInt()
        }else{
            -1
        }
    }
    private var bat = 0
    private suspend fun initializeDevice(new:Boolean): Boolean {
        isNew = new
        setMtuSuspend(247)
        bat = readBattery()
        return (notifySuspend() &&
                    writeSuspend(byteArrayOf(0x11.toByte(), 0.toByte())) &&
                    writeSuspend(byteArrayOf(0x4.toByte(), 0.toByte())))


    }
    private suspend fun writeSuspend(buffer: ByteArray):Boolean = suspendCancellableCoroutine { continuation ->
        manager.write(device, if(isNew) service else serviceOld,  if(isNew) write else writeOld,buffer, object : BleWriteCallback() {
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
    private suspend fun setMtuSuspend(mtu: Int): Boolean? = suspendCancellableCoroutine { continuation ->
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
    private fun updateWindowSize(data: ByteArray) {
        windowSize = data[3].toInt() and 0x00FF
    }
    var sum = 0f
    var array = arrayOf(0f,0f,0f,0f,0f)
    var index = 0
    private fun processData(hexString: String, data: ByteArray) {
        processPatchData(hexString, data, windowSize)?.let {list->
            original(list)
            list.map { 
                sum-=array[index]
                sum+=it
                array[index] = it
                index++
                if(index>=5){
                    index = 0
                }
                sum/5
                //5点平滑滤波
             }.let(filtered)
        }
    }
    private var windowSize = 200
    private var isInvited = false

    private  val SAMPLE_PERIOD_MULTIPLIER = 3600f
    private  val MAX_ADC_VALUE = 2048
    private  val SAMPLES_PER_BATCH = 4
    private var tempSum = 0f
    private var currentIndex = SAMPLES_PER_BATCH
    private val results = mutableListOf<Float>()

    private fun processNumbers(numbers: List<Float>) {
        numbers.forEach {
            tempSum += it
            currentIndex--
            if (currentIndex == 0) {
                results.add(tempSum / SAMPLES_PER_BATCH)
                tempSum = 0f
                currentIndex = SAMPLES_PER_BATCH
            }
        }
    }

    private fun convertToFloatX(decimalValue: Int): Float {
        return decimalValue * k - b
    }

    private var gain = 0
    private var k = 0f
    private var b = 0f

    private fun updateCoefficients() {
        k = SAMPLE_PERIOD_MULTIPLIER / (MAX_ADC_VALUE * gain.toFloat())
        b = SAMPLE_PERIOD_MULTIPLIER / gain.toFloat()
    }

    private var ecgDataBuffer = ArrayList<Float>()
    private var tempResult = ArrayList<Float>()

    private fun processPatchData(str: String, rawData: ByteArray, gain: Int): List<Float>? {
        if (this.gain != gain) {
            this.gain = gain
            updateCoefficients()
        }
        val ecgRawData = str.substring(4, 46)
            .chunked(3)
            .map { it.toInt(16) }
            .map { convertToFloatX(it) }
        ecgDataBuffer.addAll(ecgRawData)
        val size =ecgDataBuffer.size
        return if ( size>= 128&& ((size and 3) == 0)) {
            if ((rawData[1].toInt() and 16) != 0) {
                processNumbers(ecgDataBuffer)
                tempResult.addAll(results)
                results.clear()
            } else {
                tempResult.addAll(ecgDataBuffer)
            }
            ArrayList<Float>().apply {
                addAll(tempResult)
                tempResult.clear()
                ecgDataBuffer.clear()
            }
        } else {
            null
        }
    }

}