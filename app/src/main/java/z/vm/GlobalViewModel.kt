package z.vm

import androidx.lifecycle.ViewModel
import com.clj.fastble.data.BleDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object GlobalViewModel{
    var isEcg = true

    private val _bikeDev: MutableStateFlow<BleDevice?> = MutableStateFlow(null)
    val bikeDev: StateFlow<BleDevice?> = _bikeDev
    private val _ecgDev: MutableStateFlow<BleDevice?> = MutableStateFlow(null)
    val ecgDev: StateFlow<BleDevice?> = _ecgDev
    var isH= false
    var trainingData: z.ui.screen.TrainingData? = null
    fun updateDev(newValue:BleDevice?) {
        if(isEcg) {
            _ecgDev.value = newValue
        }else{
            _bikeDev.value = newValue
        }
    }
}