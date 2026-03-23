package z.vm

import android.util.Log
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clj.fastble.data.BleDevice
import com.uh.ble.ECGBle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import lib.HWBle
import z.Utils
import z.ble.EcgSignalProcessor
import kotlin.time.Duration.Companion.milliseconds

class EcgVM : ViewModel(), (List<Float>) -> Unit, (Int, Int) -> Unit {
    private val _heartRate = mutableIntStateOf(0)
    val heartRate: Int get() = _heartRate.value

    private var selectedDevice: BleDevice? = null

    fun selectDevice(device: BleDevice) {
        selectedDevice = device
    }
    val ecgData = FloatArray(256 * 4)
    // 创建一个带缓冲的Channel
    private val dataChannel = Channel<Float>(
        capacity = 2048,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val points = mutableListOf<Float>()
    // 输出数据流
    val outputFlow: Flow<List<Float>> = flow {
        while (currentCoroutineContext().isActive) {
                points.clear()
            // 收集125ms内的数据或最多32个点
                var count = 0
                while (count++ < 32) {
                    val t = dataChannel.tryReceive()
                    if(t.isSuccess) {
                        points.add(t.getOrThrow())
                    }
                }
            delay(125.milliseconds)
            if (points.isNotEmpty()) {
                flush(points)
                emit(points)
            }
        }
    }
        .flowOn(Dispatchers.Default)
//        .shareIn(
//            scope = viewModelScope,
//            started = SharingStarted.Companion.WhileSubscribed()
//        )
    val ecgBLe = ECGBle({  Utils.ef?.add(it) }, this)

    val hwBle = HWBle {
        Utils.hr = it
        viewModelScope.launch {
            _heartRate.value = it
        }
    }
//    init{
//        ecgBLe.init()
//    }
    val esp = EcgSignalProcessor(this)
    override fun invoke(p1: List<Float>) {

        p1.forEach {
            esp.processSignal(it)
            dataChannel.trySend(it)
        }
    }
    override fun invoke(p1: Int, p2: Int) {
        Utils.hr = p1
        viewModelScope.launch {
            _heartRate.value = p1
        }
    }

    fun connect() {
        if(selectedDevice != null) {
            viewModelScope.launch(Dispatchers.IO) {
                if(GlobalViewModel.isH){
                    hwBle.connect(selectedDevice!!)
                }else{
                    ecgBLe.connect(selectedDevice!!)
                }
//                val (success, code) = ecgBLe.connect(selectedDevice!!)
            }
        }
    }
    override fun onCleared(){
        ecgBLe.close()
    }
    val size = ecgData.size
    var index = 0
    fun flush(fa:List<Float>){
        fa.forEach {
            ecgData[index] = it
            index++
            if(index >= size){
                index = 0
            }
        }
    }

}