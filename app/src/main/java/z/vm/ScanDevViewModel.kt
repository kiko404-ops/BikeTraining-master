package z.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clj.fastble.BleManager
import com.clj.fastble.callback.BleScanCallback
import com.clj.fastble.data.BleDevice

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import z.Utils
import z.data.net.DevItemBean
import z.data.net.safeApiCall
import kotlin.collections.any
import kotlin.collections.isNotEmpty
import kotlin.collections.plus
enum class DeviceType(val code: String) {

    ECG("ELECTROCARDIOSCANNER"),
    SPO2("OXIMETER"),
    BP("BPM"),
    POWER("POWER_CAR"),
    BODY("BODY_COMPOSITION_ANALYZER"),
    STRENGTH("STRENGTH_TRAINNING_EQUIPMENT"), WATCH("INTELLIGENT_WEARABLE");
}
class ScanDevViewModel:ViewModel(){
    val isTest = false
    private val _devices = MutableStateFlow<List<BleDevice>>(emptyList())
    val devices: StateFlow<List<BleDevice>> = _devices.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _err = MutableStateFlow("")
    val err: StateFlow<String> = _err.asStateFlow()

    private val callback: BleScanCallback = object :BleScanCallback(){
        override fun onScanFinished(p0: List<BleDevice?>?) {
            _isSearching.value = false
        }

        override fun onScanStarted(p0: Boolean) {
            _isSearching.value = true
        }

        override fun onScanning(p0: BleDevice?) {
            if (p0 == null) return
            if(isTest){
                _devices.update { list ->
                    list + p0
                }
            }else
            if(data.any { it.authDeviceCode == p0.mac }) {
                _devices.update { list ->
                    list + p0
                }
            }
        }
    }
    fun cancelScan() {
        job?.cancel()
        job = null
        BleManager.getInstance().cancelScan()
    }
     var job: Job? = null
     var data: MutableList<DevItemBean> = mutableListOf()
    fun scan(devType:DeviceType){
        _devices.update { list -> emptyList() }
        if(isTest){
            BleManager.getInstance().scan(callback)
            return
        }
       job = viewModelScope.launch(Dispatchers.IO) {
           data.clear()
           if(devType.code == DeviceType.ECG.code){
               val result = safeApiCall{
                   Utils.apiService.getDeviceByOrgIdAndType(Utils.ORG.id, DeviceType.WATCH.code)
               }
               result.data?.forEach {
                   data.add(it)
               }
               System.out.println("data:$data")
           }
           val result = safeApiCall{
                Utils.apiService.getDeviceByOrgIdAndType(Utils.ORG.id,devType.code)
            }
           result.data?.forEach {
               data.add(it)
           }

            if(data.isNotEmpty()){
                try {
                    BleManager.getInstance().scan(callback)
                } catch(e: SecurityException) {
                    withContext(Dispatchers.Main) { _err.value = "缺少蓝牙权限，请在设置中开启" }
                } catch(e: Exception) {
                    withContext(Dispatchers.Main) { _err.value = "蓝牙搜索异常: ${e.message}" }
                }
            }else if(result.success){
                withContext(Dispatchers.Main) { _err.value = "该项目下没有设备" }
            }else{
                withContext(Dispatchers.Main) { _err.value = result.message ?: "" }
            }
        }
    }
}