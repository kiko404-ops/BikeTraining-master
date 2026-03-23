package z.bike

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clj.fastble.BleManager
import com.clj.fastble.data.BleDevice
import com.huawei.health.csafetest.datastruct.IndoorBikeData
import com.uh.ble.IndoorBikeBle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import z.Organization
import z.Utils
import z.ble.ConnectionState
import z.formatSeconds
import z.service.HeartRateControlService.HeartRateControlCallback
import z.data.room.entity.TempTrainData

class BikeVM : ViewModel(), (IndoorBikeData) -> Unit ,HeartRateControlCallback{
    private val _power = mutableIntStateOf(0)
    val power: Int get() = _power.value
    private val _lvl = mutableIntStateOf(0)
    val lvl: Int get() = _lvl.value
    private val _rpm = mutableIntStateOf(0)
    val rpm: Int get() = _rpm.value
    var onClick: () -> Unit = {}
    val ecgFile = EcgFile()
    val mmu = MinMaxUtils()
    private val dkArray = arrayOf(
        0,
        25,
        30,
        40,
        50,
        60,
        70,
        80,
        90,
        100,
        110,
        120,
        130,
        140,
        150,
        160,
        170,
        180,
        190,
        200,
        210,
        220,
        230,
        240,
        250,
        260,
        270,
        280,
        290,
        300,
        310,
        320,
        330
    )
    private val onTorqueArray = arrayOf(
        0.0,
        4.15, 4.6, 5.06, 5.52, 5.9, 6.25, 6.7, 7.17, 7.63, 8.3,
        8.76, 9.2, 9.68, 10.0, 10.46, 10.92, 11.38, 12.0, 12.4, 12.91,
        13.37, 13.85, 14.3, 14.8, 15.23, 15.82, 16.4, 17.0, 17.27, 17.5,
        17.73, 18.2
    )
    private val onVerticalTorqueArray = arrayOf(
        0.0,
        8.561362845,
        9.44930844,
        10.337254035,
        11.22519963,
        12.113145225,
        13.00109082,
        13.889036415,
        14.77698201,
        15.664927605,
        16.5528732,
        17.440818795,
        18.32876439,
        19.216709985,
        20.10465558,
        20.992601175,
        21.88054677,
        22.768492365,
        23.65643796,
        24.544383555,
        25.43232915,
        26.320274745,
        27.20822034,
        28.096165935,
        28.98411153,
        29.872057125,
        30.76000272,
        31.647948315,
        32.53589391,
        33.423839505,
        34.3117851,
        35.199730695,
        36.08767629
    )
     val ble = IndoorBikeBle(this)
    val start = MutableLiveData<Boolean>()
    val connected = MutableLiveData<Boolean>()
    var data by mutableStateOf<IndoorBikeData?>(null)

    // ========== 连接状态管理 ==========
    private val _connectionState = mutableStateOf<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: ConnectionState = _connectionState.value

    // 自动重连配置
    private var autoReconnect = true
    private var maxReconnectAttempts = 3
    private var reconnectDelay = 2000L // 2秒后重连
    private var currentReconnectAttempt = 0

    // ========== 定时保存配置 ==========
    private val saveInterval = 30_000L // 30秒保存一次
    private var autoSaveJob = viewModelScope.launch(Dispatchers.IO) {
        // 初始不启动，在训练开始时启动
    }
    val _timeStr = mutableStateOf<String>("")
    val timeStr: String get() = _timeStr.value
    val _time = mutableIntStateOf(0)
    val time: Int get() = _time.value
    var maxL = 24
    var tempBikePower: IndoorBikeData? = null
    override fun invoke(p1: IndoorBikeData) {
        tempBikePower = p1
    }

    var fff: Boolean = true

    var lastTime = 0


    var selectedDevice: BleDevice? = null
    private fun startMockDataSimulation() {
        viewModelScope.launch(Dispatchers.IO) {
            // 初始化一个模拟的 IndoorBikeData 对象
            val bikePower = IndoorBikeData().apply {
                heart_Rate = 70 // 初始心率
                resistanceLevel = 5 // 阻力等级
                instantaneous_Cadence = 60 // 踏频
                instantaneous_Speed = 20 // 速度
                elapsed_Time = 0 // 时间从 0 开始
                total_Distance = 0
                total_Energy = 0
            }
            println("startMockDataSimulation")
            while (isActive) {
               val mockData =   bikePower.clone() as IndoorBikeData

                lastTime++
                mockData.elapsed_Time += lastTime
                mockData.heart_Rate = Utils.hr // 心率慢慢上升
                mockData.instantaneous_Cadence = (60..80).random()
                mockData.instantaneous_Speed = (15..25).random()
                mockData.total_Distance += (mockData.instantaneous_Speed * 1000 / 3600) // 简单计算距离
                mockData.total_Energy += (mockData.instantaneous_Power * 0.2).toInt() // 简单计算卡路里

                // 更新到 UI
                withContext(Dispatchers.Main) {
                    _power.value = mockData.instantaneous_Power
                    _lvl.value = mockData.resistanceLevel
                    _rpm.value = mockData.instantaneous_Cadence
                    _time.value = mockData.elapsed_Time
                    data = mockData // 假设 IndoorBikeData 有 copy() 方法或自己 clone
                    init(mockData)
                }
                mmu.init(mockData.heart_Rate)
                ecgFile.doit(mockData)
                delay(1000) // 每秒更新一次
            }
        }
    }
    var length = Utils.longTime * 60
    var allowAutoEnd = true  // 是否允许自动结束训练

    /**
     * 延长训练时间（用户选择继续训练时调用）
     */
    fun extendTraining(extraMinutes: Int = 5) {
        length += extraMinutes * 60
        allowAutoEnd = true
        println("训练已延长 ${extraMinutes} 分钟，新时长: ${length / 60} 分钟")
    }

    fun connect(test: Boolean) {
        // 更新连接状态为连接中
        _connectionState.value = ConnectionState.Connecting
        currentReconnectAttempt = 0
        Utils.ef = ecgFile
        println("connect(test: Boolean)")
        length = Utils.longTime * 60
        if (test) {

            startMockDataSimulation()
            return
        }



        if (selectedDevice == null) return

        viewModelScope.launch(Dispatchers.IO) {
            val p = ble.connect(selectedDevice!!)
            if (p.second != null) {
                maxL = p.second!!.maxLevel / 10
                if (Utils.ORG == Organization.TIANJIN_RUIQI_YILIAO) {
                    if (maxL > 25) maxL = 25
                }
            }
            connected.postValue(p.first)

            // 更新连接状态
            if (p.first) {
                _connectionState.value = ConnectionState.Connected(selectedDevice!!, -1)
                currentReconnectAttempt = 0 // 重置重连计数
            } else {
                _connectionState.value = ConnectionState.Error("连接失败")
            }

            if (p.first) {
                if (!fff) return@launch

                fff = false
                var dataFist = false
                var totalDistance = 0
                var totalEnergy = 0
                while (isActive) {
                    tempBikePower?.let { bikePower ->
                        lastTime++
                        val copiedBikePower = bikePower.clone() as IndoorBikeData
                        copiedBikePower.apply {
                            instantaneous_Cadence /= 2
                            heart_Rate = Utils.hr
                            elapsed_Time = lastTime
                            if (dataFist) {
                                total_Energy -= totalEnergy
                                total_Distance -= totalDistance
                            } else {
                                totalEnergy = total_Energy
                                totalDistance = total_Distance
                                dataFist = true
                            }
                            this.instantaneous_Power = when (Utils.devType) {
                                0 -> {
                                    ((onTorqueArray[resistanceLevel] * instantaneous_Cadence) / 9.549).toInt()
                                }

                                1 -> {
                                    ((onVerticalTorqueArray[resistanceLevel] * instantaneous_Cadence) / 9.549).toInt()
                                }

                                2 -> {
                                    (dkArray[resistanceLevel] * instantaneous_Cadence) / 60
                                }

                                else -> instantaneous_Power
                            }
                        }
                        tempBikePower = null
                        withContext(Dispatchers.Main) { data = copiedBikePower
                            _power.value = copiedBikePower.instantaneous_Power
                            _lvl.value = copiedBikePower.resistanceLevel
                            _rpm.value = copiedBikePower.instantaneous_Cadence
                            _time.value = copiedBikePower.elapsed_Time
                            init(copiedBikePower)
                        }
                        mmu.init(copiedBikePower.heart_Rate)
                        ecgFile.doit(copiedBikePower)
                    }
                    delay(1000)
                }
            }
        }

        // 启动定时保存
        startAutoSave()
    }

    /**
     * 处理连接失败
     */
    fun handleConnectionError(errorMessage: String) {
        _connectionState.value = ConnectionState.Error(errorMessage)

        // 如果启用自动重连且在重连次数范围内
        if (autoReconnect && currentReconnectAttempt < maxReconnectAttempts) {
            viewModelScope.launch {
                delay(reconnectDelay)
                attemptReconnect()
            }
        }
    }

    /**
     * 尝试重新连接
     */
    private fun attemptReconnect() {
        if (selectedDevice == null) return

        currentReconnectAttempt++
        _connectionState.value = ConnectionState.Reconnecting(
            currentReconnectAttempt,
            maxReconnectAttempts
        )

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val p = ble.connect(selectedDevice!!)

                if (p.first) {
                    // 重连成功
                    _connectionState.value = ConnectionState.Connected(
                        selectedDevice!!,
                        -1
                    )
                    currentReconnectAttempt = 0
                } else {
                    // 重连失败，继续重试
                    handleConnectionError("重连失败")
                }
            } catch (e: Exception) {
                handleConnectionError("重连异常: ${e.message}")
            }
        }
    }

    /**
     * 手动重连
     */
    fun manualReconnect() {
        currentReconnectAttempt = 0
        connect(false)
    }

    /**
     * 断开连接
     */
    fun disconnect() {
        autoReconnect = false // 手动断开时不再自动重连
        ble.close()
        _connectionState.value = ConnectionState.Disconnected
    }

    /**
     * 获取连接状态的StateFlow用于UI观察
     */
    fun observeConnectionState() = _connectionState

    /**
     * 启动自动保存
     */
    private fun startAutoSave() {
        // 取消之前的保存任务
        autoSaveJob.cancel()

        autoSaveJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(saveInterval)
                saveTempData()
            }
        }
    }

    /**
     * 停止自动保存
     */
    private fun stopAutoSave() {
        autoSaveJob.cancel()
    }

    /**
     * 保存临时训练数据到数据库
     */
    private fun saveTempData() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val phone = Utils.cache.getString("phone", "") ?: return@launch

                // 将列表转换为JSON字符串
                val gson = com.google.gson.Gson()
                val timeListJson = gson.toJson(ecgFile.times)
                val hrListJson = gson.toJson(ecgFile.hrs)
                val powerListJson = gson.toJson(ecgFile.exercisePowerList)
                val resistanceListJson = gson.toJson(ecgFile.exerciseResistanceList)
                val cadenceListJson = gson.toJson(ecgFile.exerciseCadenceList)

                val tempData = TempTrainData(
                    phone = phone,
                    timestamp = System.currentTimeMillis(),
                    elapsedTime = time,
                    currentHeartRate = Utils.hr,
                    currentPower = power,
                    currentResistance = lvl,
                    currentCadence = rpm,
                    heartRateList = hrListJson,
                    powerList = powerListJson,
                    resistanceList = resistanceListJson,
                    cadenceList = cadenceListJson,
                    timeList = timeListJson
                )

                Utils.db.tempTrainDataDao().insertOrReplace(tempData)
            } catch (e: Exception) {
                // 保存失败，记录错误但不要影响训练
                e.printStackTrace()
            }
        }
    }

    /**
     * 恢复临时训练数据
     * @return 是否恢复成功
     */
    suspend fun recoverTempData(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val phone = Utils.cache.getString("phone", "") ?: return@withContext false
                val tempData = Utils.db.tempTrainDataDao().getLatestTempData(phone)

                if (tempData != null) {
                    // 恢复数据
                    val gson = com.google.gson.Gson()

                    // 检查数据是否太旧（超过2小时则不恢复）
                    val dataAge = System.currentTimeMillis() - tempData.timestamp
                    if (dataAge > 2 * 60 * 60 * 1000) {
                        // 数据太旧，删除并返回false
                        Utils.db.tempTrainDataDao().deleteById(tempData.id)
                        return@withContext false
                    }

                    // TODO: 恢复数据到ecgFile和训练状态
                    // 这里需要根据实际的数据结构来恢复

                    // 恢复完成后删除临时数据
                    Utils.db.tempTrainDataDao().deleteById(tempData.id)

                    return@withContext true
                }

                false
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    /**
     * 清理过期的临时数据
     */
    fun cleanupExpiredTempData() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val expireTime = System.currentTimeMillis() - 24 * 60 * 60 * 1000 // 24小时前
                Utils.db.tempTrainDataDao().deleteExpiredData(expireTime)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        autoReconnect = false // ViewModel清理时不再重连
        stopAutoSave() // 停止自动保存
        ble.close()
    }

    fun init(d: IndoorBikeData) {
        println("time == "+ d.elapsed_Time)
        if(d.elapsed_Time > length && allowAutoEnd){
            onClick()
            return
        }
        _timeStr.value = d.elapsed_Time.formatSeconds()
        processing(d)
        start.postValue(true)
    }

    fun next() {
        lastTime = 1
    }

    private fun controlBikeMachine(duration: Int, heartRate: Int, resistance: Int) {
        val resist =
            RuleAlgorithmForBike.processHr(duration.toLong(), heartRate, resistance) ?: return
        viewModelScope.launch(Dispatchers.IO) {
            if (resist != resistance) {
                if (resist in 0 .. maxL) {
                    ble.setResistance(resist * 10)
                }
            }
        }
    }

    fun processing(fitnessData: IndoorBikeData) {
        controlBikeMachine(
            fitnessData.elapsed_Time,
           fitnessData.heart_Rate,
          fitnessData.resistanceLevel
        )
    }
    var resistance = 0
    override fun onResistanceChanged(newResistance: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            if (newResistance != resistance) {
                if (newResistance in 0 .. maxL) {
                    ble.setResistance(newResistance * 10)
                }
            }
        }
    }
    fun toOne(){
        viewModelScope.launch(Dispatchers.IO) {
            ble.setResistance(10)
        }
    }


    override fun onStatusUpdate(status: String?) {
        _statusStr.value = status ?: ""
    }
    val _statusStr = mutableStateOf<String>("")
    val status: String get() = _statusStr.value
}