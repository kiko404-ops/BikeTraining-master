package z.vm

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import z.bike.AcsmFhsHeartRateAlgorithm as EnhancedBikeAlgorithm
import z.bike.AcsmFhsPowerAlgorithm as PowerControlAlgorithm
import z.bike.AcsmFhsHeartRateAlgorithm.TrainingMode as HRTrainingMode
import z.bike.AcsmFhsPowerAlgorithm.ControlMode
import z.bike.AcsmFhsPowerAlgorithm.PowerMode
import java.io.File

/**
 * 训练算法ViewModel
 *
 * 管理训练算法实例，协调心率控制和功率控制
 *
 * @Author Integrated
 * @Date 2025
 */
class TrainingAlgorithmViewModel(application: Application) : AndroidViewModel(application) {

    // ============================================
    // 1. 控制模式相关状态
    // ============================================
    private var _controlMode: MutableStateFlow<ControlMode> = MutableStateFlow(ControlMode.HEART_RATE)
    val controlMode: StateFlow<ControlMode> = _controlMode

    private var _trainingMode: MutableStateFlow<String> = MutableStateFlow("有氧模式")
    val trainingMode: StateFlow<String> = _trainingMode

    // ============================================
    // 2. 算法实例
    // ============================================
    private var heartRateAlgorithm: EnhancedBikeAlgorithm? = null
    private var powerAlgorithm: PowerControlAlgorithm? = null

    // ============================================
    // 3. 训练状态
    // ============================================
    private var _currentPhase: MutableStateFlow<String> = MutableStateFlow("热身阶段")
    val currentPhase: StateFlow<String> = _currentPhase

    private var _fatigueLevel: MutableStateFlow<Double> = MutableStateFlow(0.0)
    val fatigueLevel: StateFlow<Double> = _fatigueLevel

    private var _targetPower: MutableStateFlow<Int> = MutableStateFlow(0)
    val targetPower: StateFlow<Int> = _targetPower

    private var _targetHeartRateLower: MutableStateFlow<Int> = MutableStateFlow(0)
    val targetHeartRateLower: StateFlow<Int> = _targetHeartRateLower

    private var _targetHeartRateUpper: MutableStateFlow<Int> = MutableStateFlow(0)
    val targetHeartRateUpper: StateFlow<Int> = _targetHeartRateUpper

    // 训练时长（分钟）
    private var _trainingDurationMinutes: MutableStateFlow<Int> = MutableStateFlow(0)
    val trainingDurationMinutes: StateFlow<Int> = _trainingDurationMinutes

    // 踏频范围
    private var _minCadence: MutableStateFlow<Int> = MutableStateFlow(60)
    val minCadence: StateFlow<Int> = _minCadence

    private var _maxCadence: MutableStateFlow<Int> = MutableStateFlow(120)
    val maxCadence: StateFlow<Int> = _maxCadence

    // 训练是否超时
    private var _isTrainingTimeOut: MutableStateFlow<Boolean> = MutableStateFlow(false)
    val isTrainingTimeOut: StateFlow<Boolean> = _isTrainingTimeOut
    private var hasShownTimeOutDialog = false  // 是否已显示过超时弹窗

    // 踏频异常警告
    private var _cadenceWarning: MutableStateFlow<String> = MutableStateFlow("")
    val cadenceWarning: StateFlow<String> = _cadenceWarning

    // ============================================
    // 4. 训练数据记录
    // ============================================
    private var trainingStartTime: Long = 0
    private var trainingDuration: Long = 0
    private var snapshotCount: Int = 0

    // 实时数据缓存（用于导出）
    private val exportedData = mutableListOf<ExportedSnapshot>()

    data class ExportedSnapshot(
        val timestamp: Long,
        val duration: Long,
        val heartRate: Int,
        val power: Int,
        val cadence: Int,
        val resistance: Int,
        val phase: String,
        val fatigueLevel: Double,
        val targetPower: Int,
        val targetHrLower: Int,
        val targetHrUpper: Int
    )

    // ============================================
    // 5. 初始化方法
    // ============================================
    /**
     * 初始化心率控制模式
     */
    fun initializeHeartRateMode(
        mode: HRTrainingMode,
        maxHr: Int,
        targetHrLower: Int,
        targetHrUpper: Int,
        restingHr: Int = 60,
        trainingDuration: Int = 30,
        minCadence: Int = 60,
        maxCadence: Int = 120
    ) {
        heartRateAlgorithm = EnhancedBikeAlgorithm().apply {
            initialize(
                mode = mode,
                maxHr = maxHr,
                targetHrLower = targetHrLower,
                targetHrUpper = targetHrUpper,
                restingHr = restingHr
            )
        }

        powerAlgorithm = null
        _controlMode.value = ControlMode.HEART_RATE
        _trainingMode.value = mode.displayName

        // 更新目标心率状态
        _targetHeartRateLower.value = targetHrLower
        _targetHeartRateUpper.value = targetHrUpper

        // 更新训练时长
        _trainingDurationMinutes.value = trainingDuration

        // 更新踏频范围
        _minCadence.value = minCadence
        _maxCadence.value = maxCadence

        trainingStartTime = System.currentTimeMillis()
        exportedData.clear()
        snapshotCount = 0

        Log.d("TrainingAlgorithm", "初始化心率控制模式: ${mode.displayName}")
    }

    /**
     * 初始化功率控制模式
     */
    fun initializePowerMode(
        powerMode: PowerMode,
        targetPower: Int,
        powerTolerance: Int = 10,
        minCadence: Int = 80,
        maxCadence: Int = 100,
        maxHr: Int = 200,
        targetHrLower: Int = 0,
        targetHrUpper: Int = 0
    ) {
        powerAlgorithm = PowerControlAlgorithm().apply {
            initialize(
                controlMode = ControlMode.POWER,
                powerMode = powerMode,
                targetPower = targetPower,
                powerTolerance = powerTolerance,
                maxHr = maxHr,
                targetHrLower = targetHrLower,
                targetHrUpper = targetHrUpper
            )
        }

        heartRateAlgorithm = null
        _controlMode.value = ControlMode.POWER
        _trainingMode.value = powerMode.displayName
        _targetPower.value = targetPower

        trainingStartTime = System.currentTimeMillis()
        exportedData.clear()
        snapshotCount = 0

        Log.d("TrainingAlgorithm", "初始化功率控制模式: ${powerMode.displayName}, 目标功率: ${targetPower}W")
    }

    /**
     * 初始化双模式监控（功率优先，心率保护）
     */
    fun initializeDualMode(
        powerMode: PowerMode,
        targetPower: Int,
        powerTolerance: Int = 10,
        minCadence: Int = 80,
        maxCadence: Int = 100,
        maxHr: Int = 200,
        targetHrLower: Int = 140,
        targetHrUpper: Int = 160,
        restingHr: Int = 60
    ) {
        powerAlgorithm = PowerControlAlgorithm().apply {
            initialize(
                controlMode = ControlMode.DUAL,
                powerMode = powerMode,
                targetPower = targetPower,
                powerTolerance = powerTolerance,
                maxHr = maxHr,
                targetHrLower = targetHrLower,
                targetHrUpper = targetHrUpper
            )
        }

        heartRateAlgorithm = EnhancedBikeAlgorithm().apply {
            initialize(
                mode = HRTrainingMode.CARDIO,
                maxHr = maxHr,
                targetHrLower = targetHrLower,
                targetHrUpper = targetHrUpper,
                restingHr = restingHr
            )
        }

        _controlMode.value = ControlMode.DUAL
        _trainingMode.value = powerMode.displayName
        _targetPower.value = targetPower
        _targetHeartRateLower.value = targetHrLower
        _targetHeartRateUpper.value = targetHrUpper

        trainingStartTime = System.currentTimeMillis()
        exportedData.clear()
        snapshotCount = 0

        Log.d("TrainingAlgorithm", "初始化双模式监控: ${powerMode.displayName}")
    }

    /**
     * 设置间歇训练模式
     */
    fun setIntervals(highPower: Int, lowPower: Int, intervalDuration: Int) {
        powerAlgorithm?.setIntervals(listOf(highPower, lowPower), intervalDuration)
        Log.d("TrainingAlgorithm", "设置间歇训练: ${highPower}W/${lowPower}W, ${intervalDuration}秒")
    }

    // ============================================
    // 6. 实时数据处理
    // ============================================
    /**
     * 处理实时训练数据
     * @param currentTime 当前时间戳
     * @param heartRate 心率
     * @param power 功率（瓦特）
     * @param cadence 踏频（rpm）
     * @param currentResistance 当前阻力
     * @return 建议的新阻力（可能为null）
     */
    fun processTrainingData(
        currentTime: Long,
        heartRate: Int,
        power: Int,
        cadence: Int,
        currentResistance: Int
    ): Int? {
        // 检查训练时长是否超时（只触发一次）
        val durationSeconds = (currentTime - trainingStartTime) / 1000
        val durationMinutes = durationSeconds / 60
        if (_trainingDurationMinutes.value > 0 && 
            durationMinutes >= _trainingDurationMinutes.value && 
            !hasShownTimeOutDialog) {
            _isTrainingTimeOut.value = true
            hasShownTimeOutDialog = true
            Log.d("TrainingAlgorithm", "训练时间已到: ${durationMinutes}分钟")
        }

        // 检查踏频范围
        if (cadence > 0) {
            when {
                cadence < _minCadence.value -> {
                    _cadenceWarning.value = "踏频过低 (${cadence}rpm < ${_minCadence.value}rpm)"
                }
                cadence > _maxCadence.value -> {
                    _cadenceWarning.value = "踏频过高 (${cadence}rpm > ${_maxCadence.value}rpm)"
                }
                else -> {
                    _cadenceWarning.value = ""
                }
            }
        }

        val newResistance = when (_controlMode.value) {
            ControlMode.HEART_RATE -> {
                heartRateAlgorithm?.processHeartRate(currentTime, heartRate, currentResistance)
            }
            ControlMode.POWER -> {
                powerAlgorithm?.processTrainingData(currentTime, heartRate, power, cadence, currentResistance)
            }
            ControlMode.DUAL -> {
                powerAlgorithm?.processTrainingData(currentTime, heartRate, power, cadence, currentResistance)
            }
        }

        // 同步更新训练状态（不再异步，确保快照数据准确）
        updateTrainingStatusSync()

        // 记录快照（用于导出）
        recordSnapshot(currentTime, heartRate, power, cadence, currentResistance)

        return newResistance
    }

    /**
     * 同步更新训练状态
     */
    private fun updateTrainingStatusSync() {
        when (_controlMode.value) {
            ControlMode.HEART_RATE -> {
                heartRateAlgorithm?.let { algo ->
                    _currentPhase.value = algo.getCurrentPhase().displayName
                    _fatigueLevel.value = algo.getFatigueLevel()
                }
            }
            ControlMode.POWER, ControlMode.DUAL -> {
                powerAlgorithm?.let { algo ->
                    _currentPhase.value = algo.getCurrentPhase().displayName
                    _fatigueLevel.value = algo.getFatigueLevel()
                }
            }
        }
    }

    /**
     * 记录训练快照
     */
    private fun recordSnapshot(
        currentTime: Long,
        heartRate: Int,
        power: Int,
        cadence: Int,
        resistance: Int
    ) {
        val duration = (currentTime - trainingStartTime) / 1000
        snapshotCount++

        exportedData.add(ExportedSnapshot(
            timestamp = currentTime,
            duration = duration,
            heartRate = heartRate,
            power = power,
            cadence = cadence,
            resistance = resistance,
            phase = _currentPhase.value,
            fatigueLevel = _fatigueLevel.value,
            targetPower = _targetPower.value,
            targetHrLower = _targetHeartRateLower.value,
            targetHrUpper = _targetHeartRateUpper.value
        ))

        // 限制快照数量（避免内存占用过大）
        if (exportedData.size > 2000) {
            exportedData.removeAt(0)
        }

        // 每30个快照保存一次到文件（防止数据丢失）
        if (snapshotCount % 30 == 0) {
            saveSnapshotToFile()
        }
    }

    // ============================================
    // 7. 数据导出功能
    // ============================================
    /**
     * 导出训练数据为JSON字符串
     */
    fun exportToJson(): String {
        val sessionInfo = buildSessionInfo()

        val snapshots = exportedData.joinToString(",\n") { snapshot ->
            """
                |{
                |  "timestamp": ${snapshot.timestamp},
                |  "duration": ${snapshot.duration},
                |  "heartRate": ${snapshot.heartRate},
                |  "power": ${snapshot.power},
                |  "cadence": ${snapshot.cadence},
                |  "resistance": ${snapshot.resistance},
                |  "phase": "${snapshot.phase}",
                |  "fatigueLevel": ${"%.2f".format(snapshot.fatigueLevel)},
                |  "targetPower": ${snapshot.targetPower},
                |  "targetHrLower": ${snapshot.targetHrLower},
                |  "targetHrUpper": ${snapshot.targetHrUpper}
                |}
            """.trimMargin()
        }

        return """
            |{
            |  $sessionInfo,
            |  "snapshots": [$snapshots]
            |}
        """.trimMargin()
    }

    /**
     * 导出训练数据为CSV字符串
     */
    fun exportToCsv(): String {
        val header = "timestamp,duration,heartRate,power,cadence,resistance,phase,fatigueLevel,targetPower,targetHrLower,targetHrUpper\n"

        val rows = exportedData.joinToString("") { snapshot ->
            "${snapshot.timestamp},${snapshot.duration},${snapshot.heartRate}," +
            "${snapshot.power},${snapshot.cadence},${snapshot.resistance}," +
            "\"${snapshot.phase}\",${"%.2f".format(snapshot.fatigueLevel)}," +
            "${snapshot.targetPower},${snapshot.targetHrLower},${snapshot.targetHrUpper}\n"
        }

        return header + rows
    }

    /**
     * 保存快照到文件（后台保存）
     */
    private fun saveSnapshotToFile() {
        viewModelScope.launch {
            try {
                val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault())
                    .format(java.util.Date())
                val fileName = "training_backup_$timestamp.json"

                val content = exportToJson()

                // 保存到应用私有目录
                val context = getApplication<Application>()
                val file = File(context.filesDir, fileName)
                file.writeText(content)

                Log.d("TrainingAlgorithm", "快照已保存: ${file.absolutePath}, 快照数: ${exportedData.size}")
            } catch (e: Exception) {
                Log.e("TrainingAlgorithm", "保存快照失败: ${e.message}")
            }
        }
    }

    /**
     * 获取训练会话信息
     */
    private fun buildSessionInfo(): String {
        val duration = (System.currentTimeMillis() - trainingStartTime) / 1000
        val avgHr = if (exportedData.isNotEmpty()) {
            exportedData.map { it.heartRate }.average()
        } else 0.0
        val avgPower = if (exportedData.isNotEmpty()) {
            exportedData.map { it.power }.average()
        } else 0.0

        return """
            |"sessionId": "${System.currentTimeMillis()}",
            |"startTime": $trainingStartTime,
            |"endTime": ${System.currentTimeMillis()},
            |"duration": $duration,
            |"controlMode": "${_controlMode.value.displayName}",
            |"trainingMode": "${_trainingMode.value}",
            |"avgHeartRate": ${"%.1f".format(avgHr)},
            |"avgPower": ${"%.1f".format(avgPower)},
            |"snapshotCount": ${exportedData.size}
        """.trimMargin()
    }

    /**
     * 结束训练并保存最终数据
     */
    fun endTraining() {
        try {
            heartRateAlgorithm?.endSession()
            powerAlgorithm?.endSession()

            // 保存最终数据
            val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.getDefault())
                .format(java.util.Date())
            val finalFileName = "training_final_$timestamp.json"

            val context = getApplication<Application>()
            val file = File(context.filesDir, finalFileName)
            file.writeText(exportToJson())

            Log.d("TrainingAlgorithm", "训练数据已保存: ${file.absolutePath}")
            Log.d("TrainingAlgorithm", "总快照数: ${exportedData.size}")
        } catch (e: Exception) {
            Log.e("TrainingAlgorithm", "保存最终数据失败: ${e.message}")
        }
    }

    /**
     * 重置训练超时状态（用户选择继续训练时调用）
     */
    fun resetTimeOut() {
        _isTrainingTimeOut.value = false
        Log.d("TrainingAlgorithm", "用户选择继续训练，重置超时状态")
    }

    /**
     * 获取当前算法状态摘要
     */
    fun getStatusSummary(): String {
        val duration = (System.currentTimeMillis() - trainingStartTime) / 1000 / 60 // 分钟
        return """
            |训练时长: ${duration}分钟
            |控制模式: ${_controlMode.value.displayName}
            |运动模式: ${_trainingMode.value}
            |当前阶段: ${_currentPhase.value}
            |疲劳度: ${"%.0f".format(_fatigueLevel.value * 100)}%
            |快照数量: ${exportedData.size}
        """.trimMargin()
    }

    /**
     * 清理资源
     */
    override fun onCleared() {
        super.onCleared()
        Log.d("TrainingAlgorithm", "ViewModel已清理")
    }
}
