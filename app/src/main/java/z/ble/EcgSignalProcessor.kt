package z.ble

import com.proton.ecg.algorithm.callback.EcgAlgorithmListener
import com.proton.ecg.algorithm.interfaces.impl.EcgPatchAlgorithm
import com.proton.encrypt.EncryptHelper
import java.util.ArrayList

class EcgSignalProcessor(val callback: (hr: Int, time: Int) -> Unit) {
    private var currentHeartRate = 0
    private val ecgProcessor = EcgPatchAlgorithm(object : EcgAlgorithmListener() {
        override fun receiverHeartRate(i: Int) {
            if(i>=0) {
                currentHeartRate = i
            }
        }
        override fun signalInterference(i: Int) {
        }
    })
    private var bufferCycle = 0
    private val signalBuffer: MutableList<Float> = ArrayList(256)
    fun processSignal(src: Float) {
        signalBuffer.add(src)
        if (signalBuffer.size == 256) {
            bufferCycle++
            ecgProcessor.processEcgData(256, EncryptHelper.encryptData(signalBuffer, 256))
            callback(currentHeartRate, bufferCycle)
            signalBuffer.clear()
        }
    }
}
