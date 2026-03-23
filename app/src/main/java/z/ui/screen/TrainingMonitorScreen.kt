package z.ui.screen

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.widget.Toast
import android.provider.OpenableColumns
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.delay
import z.Utils
import z.bike.BikeVM
import z.ble.ConnectionState
import z.data.room.entity.FileUrlInfo
import z.data.room.entity.TrainData
import z.ui.component.EcgWaveformChart
import z.ui.router.Routers
import z.vm.EcgVM
import z.vm.GlobalViewModel
import z.vm.TrainingAlgorithmViewModel
import z.work.MyWorker
import java.util.concurrent.TimeUnit
import androidx.compose.runtime.collectAsState

@Composable
fun TrainingMonitorScreen() {
    val context= LocalContext.current
    val bikeVm: BikeVM = viewModel()
    val ecgVm = viewModel<EcgVM>()
    val algorithmVm: TrainingAlgorithmViewModel = viewModel()
    var showEndConfirmation by remember { mutableStateOf(false) }
    var showConnectionError by remember { mutableStateOf(false) }
    var showTimeOutDialog by remember { mutableStateOf(false) }
    var index by remember { mutableIntStateOf(0) }

    // 监听蓝牙连接状态
    val connectionState by bikeVm.observeConnectionState()

    // 收集算法状态
    val currentPhase by algorithmVm.currentPhase.collectAsState()
    val fatigueLevel by algorithmVm.fatigueLevel.collectAsState()
    val trainingMode by algorithmVm.trainingMode.collectAsState()
    val controlMode by algorithmVm.controlMode.collectAsState()
    val targetPower by algorithmVm.targetPower.collectAsState()
    val targetHrLower by algorithmVm.targetHeartRateLower.collectAsState()
    val targetHrUpper by algorithmVm.targetHeartRateUpper.collectAsState()
    val isTrainingTimeOut by algorithmVm.isTrainingTimeOut.collectAsState()
    val cadenceWarning by algorithmVm.cadenceWarning.collectAsState()
    val trainingDurationMinutes by algorithmVm.trainingDurationMinutes.collectAsState()

    // 根据连接状态显示提示
    LaunchedEffect(connectionState) {
        when (connectionState) {
            is ConnectionState.Error -> {
                showConnectionError = true
            }
            is ConnectionState.Reconnecting -> {
                // 重连中，可以显示toast
                // Toast不明显，可以考虑用SnackBar
            }
            else -> {}
        }
    }

    // 训练时长到达提醒
    LaunchedEffect(isTrainingTimeOut) {
        if (isTrainingTimeOut) {
            bikeVm.allowAutoEnd = false  // 暂停自动结束，等待用户选择
            showTimeOutDialog = true
        }
    }

    fun save(context: Context){
        bikeVm.toOne()
        // 结束算法训练并保存数据
        algorithmVm.endTraining()

        if(GlobalViewModel.isH){
            TrainData().apply {
                ecgRawFile = "test"
                timeList = bikeVm.ecgFile.times
                hrList = bikeVm.ecgFile.hrs
                powerList = bikeVm.ecgFile.exercisePowerList
                resistanceList = bikeVm.ecgFile.exerciseResistanceList
                cadenceList = bikeVm.ecgFile.exerciseCadenceList
                // 计算有效时长：心率在目标区间内的时长（时分秒格式）
                val validSeconds = bikeVm.ecgFile.hrs.count { it in targetHrLower..targetHrUpper }
                validDuration = validSeconds.formatValidDuration() // 格式化为"X时Y分"或"X分Y秒"或"X秒"
                Utils.db.trainDataDao().insert(this)
                Routers.finish()
            }
        }else {
            val d = bikeVm.ecgFile.finish()
            Utils.db.fileUrlInfoDao().insert(
                FileUrlInfo(
                    localFile = d.path,
                    netsPath = "train/${d.name}"
                )
            )
            TrainData().apply {
                ecgRawFile = d.path
                timeList = bikeVm.ecgFile.times
                hrList = bikeVm.ecgFile.hrs
                powerList = bikeVm.ecgFile.exercisePowerList
                resistanceList = bikeVm.ecgFile.exerciseResistanceList
                cadenceList = bikeVm.ecgFile.exerciseCadenceList
                // 计算有效时长：心率在目标区间内的时长（时分秒格式）
                val validSeconds = bikeVm.ecgFile.hrs.count { it in targetHrLower..targetHrUpper }
                validDuration = validSeconds.formatValidDuration() // 格式化为"X时Y分"或"X分Y秒"或"X秒"
                Utils.db.trainDataDao().insert(this)
                Routers.finish()
            }
        }
        val workRequest = OneTimeWorkRequestBuilder<MyWorker>()
            .setInitialDelay(5, TimeUnit.SECONDS) // 延迟 5 秒执行
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)
    }
    val onClick: () -> Unit = {
        save(context)
    }

    LaunchedEffect(Unit) {
//        scanView.scan(deviceType)
        val tData = z.vm.GlobalViewModel.trainingData
        if (tData != null) {
            val controlModeEnum = z.bike.AcsmFhsPowerAlgorithm.ControlMode.values().find { it.displayName == tData.controlMode }
                ?: z.bike.AcsmFhsPowerAlgorithm.ControlMode.HEART_RATE

            if(controlModeEnum == z.bike.AcsmFhsPowerAlgorithm.ControlMode.HEART_RATE) {
                val modeEnum = z.bike.AcsmFhsHeartRateAlgorithm.TrainingMode.values().find { it.displayName == tData.trainingMode }
                    ?: z.bike.AcsmFhsHeartRateAlgorithm.TrainingMode.CARDIO
                algorithmVm.initializeHeartRateMode(
                    mode = modeEnum,
                    maxHr = tData.maxHeartRate,
                    targetHrLower = tData.minTargetHeartRate,
                    targetHrUpper = tData.maxTargetHeartRate,
                    trainingDuration = tData.trainingDuration,
                    minCadence = tData.minCadence,
                    maxCadence = tData.maxCadence
                )
            } else if (controlModeEnum == z.bike.AcsmFhsPowerAlgorithm.ControlMode.POWER) {
                val modeEnum = z.bike.AcsmFhsPowerAlgorithm.PowerMode.values().find { it.displayName == tData.trainingMode }
                    ?: z.bike.AcsmFhsPowerAlgorithm.PowerMode.ENDURANCE
                algorithmVm.initializePowerMode(
                    powerMode = modeEnum,
                    targetPower = tData.targetPower,
                    powerTolerance = tData.powerTolerance,
                    minCadence = tData.minCadence,
                    maxCadence = tData.maxCadence,
                    maxHr = tData.maxHeartRate,
                    targetHrLower = tData.minTargetHeartRate,
                    targetHrUpper = tData.maxTargetHeartRate
                )
            } else {
                val modeEnum = z.bike.AcsmFhsPowerAlgorithm.PowerMode.values().find { it.displayName == tData.trainingMode }
                    ?: z.bike.AcsmFhsPowerAlgorithm.PowerMode.ENDURANCE
                algorithmVm.initializeDualMode(
                    powerMode = modeEnum,
                    targetPower = tData.targetPower,
                    powerTolerance = tData.powerTolerance,
                    minCadence = tData.minCadence,
                    maxCadence = tData.maxCadence,
                    maxHr = tData.maxHeartRate,
                    targetHrLower = tData.minTargetHeartRate,
                    targetHrUpper = tData.maxTargetHeartRate
                )
            }

            if (tData.enableInterval) {
                algorithmVm.setIntervals(tData.intervalHighPower, tData.intervalLowPower, tData.intervalDuration)
            }
        }

        // 安全连接设备（添加空值检查）
        val ecgDevice = GlobalViewModel.ecgDev.value
        val bikeDevice = GlobalViewModel.bikeDev.value

        if (ecgDevice != null) {
            ecgVm.selectDevice(ecgDevice)
            ecgVm.connect()
        }

        if (bikeDevice != null) {
            bikeVm.selectedDevice = bikeDevice
            bikeVm.connect(false)
        }

        bikeVm.onClick = onClick
        ecgVm.outputFlow.collect{
            index = ecgVm.index
        }
    }

    // 实时处理训练数据，传递给算法
    LaunchedEffect(ecgVm.heartRate, bikeVm.power, bikeVm.rpm, bikeVm.lvl) {
        // 每当数据更新时，传递给算法处理
        algorithmVm.processTrainingData(
            currentTime = System.currentTimeMillis(),
            heartRate = ecgVm.heartRate,
            power = bikeVm.power,
            cadence = bikeVm.rpm,
            currentResistance = bikeVm.lvl
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 标题
            Text(
                text = "训练监控",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            if(GlobalViewModel.isH == false) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()

                    ) {
                        EcgWaveformChart(ecgVm.ecgData, index)
                    }
                }
            }

            // 心率数据区域
            HeartRateCard(ecgVm.heartRate)

            // 功率车数据区域
            ExerciseBikeCard(bikeVm.timeStr,bikeVm.power, bikeVm.rpm, bikeVm.lvl,bikeVm.time)

            // 训练状态卡片已隐藏（用户不需要关注）

            // 新增：数据导出按钮行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        // 导出训练数据（JSON）
                        exportTrainingData(context, "json", algorithmVm)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("导出JSON", fontSize = 14.sp)
                }

                Button(
                    onClick = {
                        // 导出训练数据（CSV）
                        exportTrainingData(context, "csv", algorithmVm)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("导出CSV", fontSize = 14.sp)
                }
            }

            // 结束训练按钮
            EndTrainingButton(
                onClick = { showEndConfirmation = true }
            )
        }
        // 确认对话框
        if (showEndConfirmation) {
            EndConfirmationDialog(
                onConfirm = { save(context)},
                onDismiss = { showEndConfirmation = false }
            )
        }

        // 蓝牙连接错误对话框
        if (showConnectionError) {
            ConnectionErrorDialog(
                connectionState = connectionState,
                onReconnect = {
                    bikeVm.manualReconnect()
                    showConnectionError = false
                },
                onDismiss = { showConnectionError = false }
            )
        }

        // 训练时长到达提醒对话框
        if (showTimeOutDialog) {
            TrainingTimeOutDialog(
                trainingDurationMinutes = trainingDurationMinutes,
                onContinue = {
                    showTimeOutDialog = false
                    algorithmVm.resetTimeOut()
                    bikeVm.extendTraining(5)  // 延长5分钟
                },
                onEnd = {
                    showTimeOutDialog = false
                    save(context)
                }
            )
        }

        // 连接状态提示（重连中）
        if (connectionState is ConnectionState.Reconnecting) {
            val reconnectState = connectionState as ConnectionState.Reconnecting
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "正在重连 (${reconnectState.attempt}/${reconnectState.maxAttempts})...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }

}

@Composable
fun EndTrainingButton(onClick: () -> Unit) {
    var countdownSeconds by remember { mutableIntStateOf(5) }
    var isCountingDown by remember { mutableStateOf(false) }

    LaunchedEffect(isCountingDown) {
        if (isCountingDown) {
            while (countdownSeconds > 0) {
                delay(1000)
                countdownSeconds--

            }
            // 倒计时结束后执行点击事件
            onClick()
        }
    }

    Button(
        onClick = {
            if (!isCountingDown) {
                isCountingDown = true
                countdownSeconds = 5
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isCountingDown) Color.Red.copy(alpha = 0.7f) else Color.Red,
            contentColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = if (isCountingDown) "结束训练 ($countdownSeconds)" else "结束训练",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun EndConfirmationDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "确认结束训练",
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Text(
                text = "您确定要结束当前训练吗？",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm()
                    onDismiss()
                }
            ) {
                Text("确认", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text("取消")
            }
        }
    )
}



@Composable
fun HeartRateCard(hr:Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "心率数据",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 当前心率
                HeartRateItem(
                    title = "当前心率",
                    value = hr.toString(),
                    unit = "bpm",
                    color = Color.Red
                )

                // 靶心率最小值
                HeartRateItem(
                    title = "靶心率下限",
                    value = Utils.targetHrLower.toString(),
                    unit = "bpm",
                    color = Color.Black
                )

                // 靶心率最大值
                HeartRateItem(
                    title = "靶心率上限",
                    value = Utils.targetHrUpper.toString(),
                    unit = "bpm",
                    color = Color.Black
                )
            }
        }
    }
}

@Composable
fun HeartRateItem(title: String, value: String, unit: String, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = value,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )

        Text(
            text = unit,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ExerciseBikeCard(timeStr:String,power:Int, rpm:Int, lvl:Int,time: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(250.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "功率车数据",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // 第一行数据
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BikeDataItem(
                    title = "当前功率",
                    value = (power.toString()),
                    unit = "W"
                )

                BikeDataItem(
                    title = "阻力等级",
                    value = (lvl.toString()),
                    unit = ""
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 第二行数据
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BikeDataItem(
                    title = "踏频",
                    value = (rpm.toString()),
                    unit = "rpm"
                )

                BikeDataItem(
                    title = "训练时间",
                    value = timeStr,
                    unit = ""
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 进度条区域
            val a = time
            val b= Utils.longTime*60L
            val progress = (a.toFloat() / b).toInt()
            if(progress*100 in 0..100) {
                TrainingProgressBar(progress)
            }
        }
    }
}
fun Long.formatSeconds(): String {
    val minutes = this / 60
    val seconds = this % 60
    return "%02d:%02d".format(minutes, seconds)
}

/**
 * 格式化有效时长为时分秒格式
 * - 超过60分钟显示"X时Y分"
 * - 超过60秒显示"X分Y秒"
 * - 否则显示"X秒"
 */
fun Int.formatValidDuration(): String {
    return when {
        this >= 3600 -> { // 超过60分钟
            val hours = this / 3600
            val minutes = (this % 3600) / 60
            "${hours}时${minutes}分"
        }
        this >= 60 -> { // 超过60秒
            val minutes = this / 60
            val seconds = this % 60
            "${minutes}分${seconds}秒"
        }
        else -> "${this}秒"
    }
}
@Composable
fun BikeDataItem(title: String, value: String, unit: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .width(100.dp)
                .height(50.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$value $unit",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun TrainingProgressBar(progress:Int) {

    Column {
        Text(
            text = "训练进度",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .background(
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp)
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress*.01f)
                    .background(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = RoundedCornerShape(8.dp)
                    )
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "${(progress * 100)}%",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.End)
        )
    }
}

/**
 * 蓝牙连接错误对话框
 */
@Composable
fun ConnectionErrorDialog(
    connectionState: ConnectionState,
    onReconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val errorMessage = when (connectionState) {
        is ConnectionState.Error -> connectionState.message
        else -> "连接失败"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Error,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = {
            Text(
                text = "设备连接异常",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "训练数据将继续保存，请选择重新连接或结束训练",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        },
        confirmButton = {
            Button(onClick = onReconnect) {
                Text("重新连接")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("稍后重试")
            }
        }
    )
}

// ============================================
// 新增：训练状态卡片
// ============================================
@Composable
fun TrainingStatusCard(
    currentPhase: String,
    fatigueLevel: Double,
    trainingMode: String,
    controlMode: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when {
                fatigueLevel > 0.7 -> Color(0xFFFFCDD2) // 高疲劳 - 红色
                fatigueLevel > 0.4 -> Color(0xFFFFF59D) // 中疲劳 - 黄色
                else -> Color(0xFFC8E6C9) // 低疲劳 - 绿色
            }
        ),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "训练状态",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "模式: $controlMode",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${(fatigueLevel * 100).toInt()}%",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (fatigueLevel > 0.6) Color(0xFFD32F2F) else Color(0xFF388E3C)
                    )
                    Text(
                        text = "疲劳度",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "当前阶段: $currentPhase",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = trainingMode,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// ============================================
// 新增：数据导出功能
// ============================================
fun exportTrainingData(context: Context, format: String, algorithmVm: TrainingAlgorithmViewModel) {
    try {
        val timestamp = android.text.format.DateFormat.format("yyyy-MM-dd_HH-mm-ss", System.currentTimeMillis())
        val fileName = "training_data_$timestamp.$format"

        // 从 ViewModel 获取实际的训练数据
        val content = when (format.lowercase()) {
            "json" -> algorithmVm.exportToJson()
            "csv" -> algorithmVm.exportToCsv()
            else -> return
        }

        // 保存到文件
        val resolver = context.contentResolver
        val contentValues = android.content.ContentValues().apply {
            put(android.provider.OpenableColumns.DISPLAY_NAME, fileName)
            put("mime_type", when (format.lowercase()) {
                "json" -> "application/json"
                "csv" -> "text/csv"
                else -> "text/plain"
            })
        }

        val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)

        uri?.let {
            resolver.openOutputStream(it)?.use { outputStream ->
                outputStream.write(content.toByteArray())
            }

            Toast.makeText(context, "数据已导出到 Downloads/$fileName", Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "导出失败: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}


/**
 * 训练时长到达提醒对话框
 */
@Composable
fun TrainingTimeOutDialog(
    trainingDurationMinutes: Int,
    onContinue: () -> Unit,
    onEnd: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { },
        icon = {
            Icon(
                imageVector = Icons.Default.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "训练目标时间已到达",
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "已达到预设的 $trainingDurationMinutes 分钟训练时长",
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "是否继续训练？",
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "建议：推荐按照运动处方建议的训练时间进行训练",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("继续训练")
            }
        },
        dismissButton = {
            TextButton(onClick = onEnd) {
                Text("结束训练")
            }
        }
    )
}


@Preview(showBackground = true)
@Composable
fun TrainingMonitorScreenPreview() {
    MaterialTheme {
        TrainingMonitorScreen()
    }
}