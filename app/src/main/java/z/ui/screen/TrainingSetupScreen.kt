package z.ui.screen


import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clj.fastble.data.BleDevice
import z.Utils
import z.data.FitnessLevel
import z.data.HealthCondition
import z.data.Gender
import z.data.TrainingGoal
import z.data.TrainingParamsRecommender
import z.data.UserProfile
import z.bike.EnhancedBikeAlgorithm
import z.bike.PowerControlAlgorithm
import z.ui.router.Routers
import z.ui.router.Screen
import z.vm.GlobalViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingSetupScreen(
    onStartTraining: (TrainingData) -> Unit = {}
) {

    var maxHeartRate by rememberSaveable { mutableStateOf("180") }
    var trainingDuration by rememberSaveable { mutableStateOf("") }
    var minTargetHeartRate by rememberSaveable { mutableStateOf("110") }
    var maxTargetHeartRate by rememberSaveable { mutableStateOf("120") }
    var userName by rememberSaveable { mutableStateOf("") }

    var maxHeartRateError by rememberSaveable { mutableStateOf(false) }
    var trainingDurationError by rememberSaveable { mutableStateOf(false) }
    var targetHeartRateError by rememberSaveable { mutableStateOf(false) }
    var userNameError by rememberSaveable { mutableStateOf(false) }

    // 新增：控制模式相关状态
    var controlModeExpanded by rememberSaveable { mutableStateOf(false) }
    var selectedControlMode by rememberSaveable { mutableStateOf("恒心率模式") }

    // 新增：运动模式相关状态
    var trainingModeExpanded by rememberSaveable { mutableStateOf(false) }
    var selectedTrainingMode by rememberSaveable { mutableStateOf("有氧模式") }

    // 新增：功率相关状态
    var targetPower by rememberSaveable { mutableStateOf("150") }
    var powerTolerance by rememberSaveable { mutableStateOf("10") }
    var minCadence by rememberSaveable { mutableStateOf("80") }
    var maxCadence by rememberSaveable { mutableStateOf("100") }

    // 新增：间歇训练状态
    var enableIntervalTraining by rememberSaveable { mutableStateOf(false) }
    var intervalHighPower by rememberSaveable { mutableStateOf("200") }
    var intervalLowPower by rememberSaveable { mutableStateOf("100") }
    var intervalDuration by rememberSaveable { mutableStateOf("60") }

    // 智能推荐相关状态
    var showRecommendDialog by rememberSaveable { mutableStateOf(false) }
    var showUserProfileDialog by rememberSaveable { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    var ecgDev = GlobalViewModel.ecgDev.collectAsState()
    var bikeDev = GlobalViewModel.bikeDev.collectAsState()


    val content = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            elevation = CardDefaults.cardElevation(4.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "训练设置",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                    Spacer(modifier = Modifier.weight(1f))

                    // 智能推荐按钮
                    IconButton(
                        onClick = {
                            showUserProfileDialog = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "智能推荐",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Button(
                        onClick = {
                            // 返回登录页
                            Routers.start(Screen.Login)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent, // 透明背景
                            contentColor = MaterialTheme.colorScheme.onSurface // 文字颜色
                        ),
                        elevation = null // 不需要阴影
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Close, // 使用关闭图标
                                contentDescription = "退出",
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "退出",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                ),
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }
                }
                // 姓名输入
                InputField(
                    value = userName,
                    onValueChange = {
                        userName = it
                        userNameError = it.isNotEmpty() && it.length > 20
                    },
                    label = "姓名",
                    leadingIcon = Icons.Default.Person,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done
                    ),
                    isError = userNameError,
                    errorMessage = "请输入不超过20个字符的姓名"
                )
                // 最大心率输入
                InputField(
                    value = maxHeartRate,
                    onValueChange = {
                        maxHeartRate = it
                        maxHeartRateError = it.isNotEmpty() && (it.toIntOrNull() ?: 0 !in 60..220)
                    },
                    label = "最大心率 (mhr)",
                    leadingIcon = Icons.Default.Favorite,
                    trailingText = "bpm",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    isError = maxHeartRateError,
                    errorMessage = "请输入60-220之间的数值"
                )

                // 训练时长输入
                InputField(
                    value = trainingDuration,
                    onValueChange = {
                        trainingDuration = it
                        trainingDurationError = it.isNotEmpty() && (it.toIntOrNull() ?: 0 !in 1..180)
                    },
                    label = "训练时长 (min)",
                    leadingIcon = Icons.Default.Timer,
                    trailingText = "分钟",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    isError = trainingDurationError,
                    errorMessage = "请输入1-180之间的数值"
                )

                // 靶心率区间输入
                Text(
                    text = "靶心率 (bpm)",
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                )


                    InputField(
                        value = minTargetHeartRate,
                        onValueChange = {
                            minTargetHeartRate = it
                            validateTargetHeartRate(minTargetHeartRate, maxTargetHeartRate) { error ->
                                targetHeartRateError = error
                            }
                        },
                        label = "最低值",
                        leadingIcon = Icons.Default.ArrowDownward,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        )
                    )
                    InputField(
                        value = maxTargetHeartRate,
                        onValueChange = {
                            maxTargetHeartRate = it
                            validateTargetHeartRate(minTargetHeartRate, maxTargetHeartRate) { error ->
                                targetHeartRateError = error
                            }
                        },
                        label = "最高值",
                        leadingIcon = Icons.Default.ArrowUpward,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        )
                    )

                if (targetHeartRateError) {
                    Text(
                        text = "请确保最低值 ≤ 最高值，且在正常范围内",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }


            }
        }

        // 新增：控制模式与运动模式设置
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            elevation = CardDefaults.cardElevation(4.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "控制模式",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                // 控制模式选择
                ExposedDropdownMenuBox(
                    expanded = controlModeExpanded,
                    onExpandedChange = { controlModeExpanded = !controlModeExpanded }
                ) {
                    TextField(
                        value = selectedControlMode,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("控制模式") },
                        trailingIcon = {
                            Icon(Icons.Default.ArrowDownward, "展开")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = controlModeExpanded,
                        onDismissRequest = { controlModeExpanded = false }
                    ) {
                        listOf("恒心率模式", "恒功率模式", "双模式监控").forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode) },
                                onClick = {
                                    selectedControlMode = mode
                                    controlModeExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 运动模式选择
                ExposedDropdownMenuBox(
                    expanded = trainingModeExpanded,
                    onExpandedChange = { trainingModeExpanded = !trainingModeExpanded }
                ) {
                    TextField(
                        value = selectedTrainingMode,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("运动模式") },
                        trailingIcon = {
                            Icon(Icons.Default.ArrowDownward, "展开")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = trainingModeExpanded,
                        onDismissRequest = { trainingModeExpanded = false }
                    ) {
                        val modes = when(selectedControlMode) {
                            "恒心率模式" -> listOf("减脂模式", "有氧模式", "HIIT模式", "耐力模式", "康复模式", "自定义模式")
                            "恒功率模式" -> listOf("耐力功率", "甜区功率", "阈值功率", "VO2max", "冲刺功率", "恢复功率", "自定义功率")
                            else -> listOf("减脂模式", "有氧模式", "耐力功率", "阈值功率")
                        }
                        modes.forEach { mode ->
                            DropdownMenuItem(
                                text = { Text(mode) },
                                onClick = {
                                    selectedTrainingMode = mode
                                    trainingModeExpanded = false
                                }
                            )
                        }
                    }
                }

                // 当选择恒功率模式时显示功率设置
                if (selectedControlMode == "恒功率模式" || selectedControlMode == "双模式监控") {
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "功率设置",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // 目标功率
                    OutlinedTextField(
                        value = targetPower,
                        onValueChange = { targetPower = it },
                        label = { Text("目标功率") },
                        trailingIcon = { Text("W", modifier = Modifier.padding(end = 8.dp)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // 功率容差
                    OutlinedTextField(
                        value = powerTolerance,
                        onValueChange = { powerTolerance = it },
                        label = { Text("功率容差 (±W)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // 踏频范围
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = minCadence,
                            onValueChange = { minCadence = it },
                            label = { Text("最小踏频") },
                            trailingIcon = { Text("rpm", modifier = Modifier.padding(end = 4.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxCadence,
                            onValueChange = { maxCadence = it },
                            label = { Text("最大踏频") },
                            trailingIcon = { Text("rpm", modifier = Modifier.padding(end = 4.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 间歇训练设置
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = enableIntervalTraining,
                        onCheckedChange = { enableIntervalTraining = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "启用间歇训练",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                if (enableIntervalTraining) {
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = intervalHighPower,
                            onValueChange = { intervalHighPower = it },
                            label = { Text("高强度功率") },
                            trailingIcon = { Text("W", modifier = Modifier.padding(end = 4.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = intervalLowPower,
                            onValueChange = { intervalLowPower = it },
                            label = { Text("低强度功率") },
                            trailingIcon = { Text("W", modifier = Modifier.padding(end = 4.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = intervalDuration,
                        onValueChange = { intervalDuration = it },
                        label = { Text("间歇时长 (秒)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 设备选择区域
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            elevation = CardDefaults.cardElevation(4.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bluetooth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "设备",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                // 设备列表
                DeviceItem(
                    bleDevice = ecgDev.value,
                    icon = Icons.Default.Favorite,
                    onClick = {
                        GlobalViewModel.isEcg = true
                        Routers.startScanDev()
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                DeviceItem(
                    bleDevice = bikeDev.value,
                    icon = Icons.AutoMirrored.Filled.DirectionsRun,
                    onClick = {
                        GlobalViewModel.isEcg = false
                        Routers.startScanDev()
                    }
                )
            }
        }

        // 开始训练按钮
        Button(
            onClick = {
//                Routers.navigateTo(Screen.TrainingMonitor.route)
                // 最终验证并提交
                maxHeartRateError = maxHeartRate.isEmpty() || (maxHeartRate.toIntOrNull() ?: 0 !in 60..220)
                trainingDurationError = trainingDuration.isEmpty() || (trainingDuration.toIntOrNull() ?: 0 !in 1..180)
                userNameError = userName.isEmpty() || userName.length > 20

                validateTargetHeartRate(minTargetHeartRate, maxTargetHeartRate) { error ->
                    targetHeartRateError = error
                }

                if (!maxHeartRateError && !trainingDurationError && !targetHeartRateError && !userNameError) {
                    if(bikeDev.value == null || ecgDev.value == null){
                        Toast.makeText(content, "请选择设备", Toast.LENGTH_SHORT).show()
                    }else {
                        onStartTraining(
                            TrainingData(
                                maxHeartRate = maxHeartRate.toInt(),
                                trainingDuration = trainingDuration.toInt(),
                                minTargetHeartRate = minTargetHeartRate.toInt(),
                                maxTargetHeartRate = maxTargetHeartRate.toInt(),
                                userName = userName,
                                controlMode = selectedControlMode,
                                trainingMode = selectedTrainingMode,
                                targetPower = targetPower.toIntOrNull() ?: 150,
                                powerTolerance = powerTolerance.toIntOrNull() ?: 10,
                                minCadence = minCadence.toIntOrNull() ?: 80,
                                maxCadence = maxCadence.toIntOrNull() ?: 100,
                                enableInterval = enableIntervalTraining,
                                intervalHighPower = intervalHighPower.toIntOrNull() ?: 200,
                                intervalLowPower = intervalLowPower.toIntOrNull() ?: 100,
                                intervalDuration = intervalDuration.toIntOrNull() ?: 60
                            )
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 4.dp,
                pressedElevation = 8.dp
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "开始训练",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp
                    ),
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button( modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
            onClick = { Routers.start(Screen.His) },
        ) {
            Text("训练历史")
        }

        // 用户画像采集对话框
        if (showUserProfileDialog) {
            UserProfileDialog(
                onDismiss = { showUserProfileDialog = false },
                onApply = { profile ->
                    // 应用智能推荐
                    val recommended = TrainingParamsRecommender.recommend(profile)

                    // 更新训练参数
                    maxHeartRate = recommended.maxHeartRate.toString()
                    trainingDuration = recommended.trainingDuration.toString()
                    minTargetHeartRate = recommended.targetHRLower.toString()
                    maxTargetHeartRate = recommended.targetHRUpper.toString()

                    showUserProfileDialog = false

                    // 显示推荐结果
                    if (recommended.warnings.isNotEmpty()) {
                        // 显示警告
                        showRecommendDialog = true
                    }
                }
            )
        }
    }
}

// 自定义输入框组件
@Composable
fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: ImageVector,
    trailingText: String = "",
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    isError: Boolean = false,
    errorMessage: String = ""
) {
    Column(modifier = modifier) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (trailingText.isNotEmpty()) {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    )
                }
            },
            singleLine = true,
            keyboardOptions = keyboardOptions,
            isError = isError,

            modifier = Modifier.fillMaxWidth()
        )

        if (isError && errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// 自定义设备项组件
@Composable
fun DeviceItem(bleDevice: BleDevice?=null,
    icon: ImageVector,
               onClick:  () -> Unit={}
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50),
                modifier = Modifier.padding(end = 12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp)
                )
            }
            if(bleDevice!=null) {
                // 获取自定义设备名称
                val customName = Utils.cache.getString("device_name_${bleDevice.mac}", null)
                val displayName = customName ?: bleDevice.name

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = "MAC: ${bleDevice.mac.takeLast(8)}",  // 只显示MAC后8位
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    )
                }
            }else{
                Text(
                    text = "未选择设备",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }
}

/**
 * 用户画像采集对话框
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileDialog(
    onDismiss: () -> Unit,
    onApply: (UserProfile) -> Unit
) {
    var age by remember { mutableStateOf("30") }
    var gender by remember { mutableStateOf(Gender.MALE) }
    var weight by remember { mutableStateOf("70") }
    var height by remember { mutableStateOf("170") }
    var fitnessLevel by remember { mutableStateOf(FitnessLevel.BEGINNER) }
    var trainingGoal by remember { mutableStateOf(TrainingGoal.FAT_LOSS) }
    var selectedConditions by remember { mutableStateOf(setOf<HealthCondition>()) }
    var trainingFrequency by remember { mutableStateOf("3") }

    // 下拉菜单展开状态
    var expandedGender by remember { mutableStateOf(false) }
    var expandedFitness by remember { mutableStateOf(false) }
    var expandedGoal by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "个性化训练设置",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 年龄
                OutlinedTextField(
                    value = age,
                    onValueChange = { age = it },
                    label = { Text("年龄") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // 性别
                ExposedDropdownMenuBox(
                    expanded = expandedGender,
                    onExpandedChange = { expandedGender = !expandedGender }
                ) {
                    TextField(
                        value = if (gender == Gender.MALE) "男" else "女",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("性别") },
                        trailingIcon = {
                            Icon(Icons.Default.ArrowDownward, "展开")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = expandedGender,
                        onDismissRequest = { expandedGender = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("男") },
                            onClick = {
                                gender = Gender.MALE
                                expandedGender = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("女") },
                            onClick = {
                                gender = Gender.FEMALE
                                expandedGender = false
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 体重
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it },
                        label = { Text("体重(kg)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )

                    // 身高
                    OutlinedTextField(
                        value = height,
                        onValueChange = { height = it },
                        label = { Text("身高(cm)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                // 健身水平
                ExposedDropdownMenuBox(
                    expanded = expandedFitness,
                    onExpandedChange = { expandedFitness = !expandedFitness }
                ) {
                    TextField(
                        value = when (fitnessLevel) {
                            FitnessLevel.BEGINNER -> "初学者"
                            FitnessLevel.INTERMEDIATE -> "中级"
                            FitnessLevel.ADVANCED -> "高级"
                            FitnessLevel.ATHLETE -> "运动员"
                        },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("健身水平") },
                        trailingIcon = {
                            Icon(Icons.Default.ArrowDownward, "展开")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = expandedFitness,
                        onDismissRequest = { expandedFitness = false }
                    ) {
                        FitnessLevel.entries.forEach { level ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (level) {
                                            FitnessLevel.BEGINNER -> "初学者"
                                            FitnessLevel.INTERMEDIATE -> "中级"
                                            FitnessLevel.ADVANCED -> "高级"
                                            FitnessLevel.ATHLETE -> "运动员"
                                        }
                                    )
                                },
                                onClick = {
                                    fitnessLevel = level
                                    expandedFitness = false
                                }
                            )
                        }
                    }
                }

                // 训练目标
                ExposedDropdownMenuBox(
                    expanded = expandedGoal,
                    onExpandedChange = { expandedGoal = !expandedGoal }
                ) {
                    TextField(
                        value = when (trainingGoal) {
                            TrainingGoal.FAT_LOSS -> "减脂"
                            TrainingGoal.CARDIO -> "有氧能力"
                            TrainingGoal.STRENGTH -> "力量"
                            TrainingGoal.ENDURANCE -> "耐力"
                            TrainingGoal.RECOVERY -> "康复"
                        },
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("训练目标") },
                        trailingIcon = {
                            Icon(Icons.Default.ArrowDownward, "展开")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true)
                    )
                    ExposedDropdownMenu(
                        expanded = expandedGoal,
                        onDismissRequest = { expandedGoal = false }
                    ) {
                        TrainingGoal.entries.forEach { goal ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (goal) {
                                            TrainingGoal.FAT_LOSS -> "减脂"
                                            TrainingGoal.CARDIO -> "有氧能力"
                                            TrainingGoal.STRENGTH -> "力量"
                                            TrainingGoal.ENDURANCE -> "耐力"
                                            TrainingGoal.RECOVERY -> "康复"
                                        }
                                    )
                                },
                                onClick = {
                                    trainingGoal = goal
                                    expandedGoal = false
                                }
                            )
                        }
                    }
                }

                // 训练频率
                OutlinedTextField(
                    value = trainingFrequency,
                    onValueChange = { trainingFrequency = it },
                    label = { Text("每周训练次数") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // 健康状况
                Text(
                    text = "健康状况（可多选）",
                    style = MaterialTheme.typography.labelMedium
                )
                HealthCondition.entries.forEach { condition ->
                    if (condition != HealthCondition.NONE) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = selectedConditions.contains(condition),
                                onCheckedChange = { checked ->
                                    selectedConditions = if (checked) {
                                        selectedConditions + condition
                                    } else {
                                        selectedConditions - condition
                                    }
                                }
                            )
                            Text(
                                text = when (condition) {
                                    HealthCondition.HYPERTENSION -> "高血压"
                                    HealthCondition.HEART_DISEASE -> "心脏病"
                                    HealthCondition.DIABETES -> "糖尿病"
                                    HealthCondition.JOINT_PROBLEMS -> "关节问题"
                                    HealthCondition.PREGNANCY -> "怀孕"
                                    HealthCondition.OTHER -> "其他"
                                    else -> ""
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val profile = UserProfile(
                        age = age.toIntOrNull() ?: 30,
                        gender = gender,
                        weight = weight.toIntOrNull() ?: 70,
                        height = height.toIntOrNull() ?: 170,
                        fitnessLevel = fitnessLevel,
                        trainingGoal = trainingGoal,
                        healthConditions = selectedConditions.toList(),
                        trainingFrequency = trainingFrequency.toIntOrNull() ?: 3
                    )
                    onApply(profile)
                }
            ) {
                Text("应用推荐")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

// 验证靶心率区间
private fun validateTargetHeartRate(
    min: String,
    max: String,
    callback: (Boolean) -> Unit
) {
    val minValue = min.toIntOrNull() ?: 0
    val maxValue = max.toIntOrNull() ?: 0

    callback(
        (min.isNotEmpty() && max.isNotEmpty() && minValue > maxValue) ||
                (min.isNotEmpty() && (minValue < 40 || minValue > 220)) ||
                (max.isNotEmpty() && (maxValue < 40 || maxValue > 220)) ||
                (min.isNotEmpty() && max.isEmpty()) ||
                (min.isEmpty() && max.isNotEmpty())
    )
}

// 训练数据类
data class TrainingData(
    val maxHeartRate: Int,
    val trainingDuration: Int,
    val minTargetHeartRate: Int,
    val maxTargetHeartRate: Int,
    val userName: String,
    val controlMode: String = "恒心率模式",
    val trainingMode: String = "有氧模式",
    val targetPower: Int = 150,
    val powerTolerance: Int = 10,
    val minCadence: Int = 80,
    val maxCadence: Int = 100,
    val enableInterval: Boolean = false,
    val intervalHighPower: Int = 200,
    val intervalLowPower: Int = 100,
    val intervalDuration: Int = 60
)

