package z.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import z.Utils
import z.formatSeconds
import z.ui.router.Routers

data class TrainingUiState(
    val maxHeartRate: String = "-- bpm",
    val avgHeartRate: String = "-- bpm",
    val maxPower: String = "-- W",
    val maxResistanceLevel: String = "-- 级",
    val totalDuration: String = "--:--",
    val effectiveDuration: String = "--",
    val targetHrLower: Int = 0,
    val targetHrUpper: Int = 0,
    val heartRateList: List<Int> = emptyList<Int>(),
    val powerOutputList: List<Int> = emptyList<Int>(),
    val resistanceLevelList: List<Int> = emptyList<Int>(),
    val cadenceList: List<Int> = emptyList<Int>(),
)

/**
 * 安全计算训练时长
 * 后端 startTime/endTime 是毫秒时间戳
 */
private fun safeFormatDuration(startTime: Long, endTime: Long): String {
    if (startTime <= 0 || endTime <= 0 || endTime <= startTime) return "--:--"
    val diffMs = endTime - startTime
    val diffSeconds = diffMs / 1000  // 毫秒转秒
    if (diffSeconds <= 0) return "--:--"
    val minutes = (diffSeconds / 60).toInt()
    val seconds = (diffSeconds % 60).toInt()
    return "%02d:%02d".format(minutes, seconds)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSreen(id: String) {
    var chartKey by remember { mutableStateOf(0) }
    var uiState by remember { mutableStateOf(TrainingUiState()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                Utils.apiService.getTrainDetail(id)
            }
            if (result.success && result.data != null) {
                val train = result.data

                // 处理有效时长：后端返回的是毫秒数，转换为 MM:SS 格式
                val validDurationDisplay = train.validDuration.let { raw ->
                    if (raw.isBlank() || raw == "0") "--"
                    else {
                        val ms = raw.toLongOrNull() ?: return@let raw
                        if (ms <= 0) "--"
                        else {
                            val totalSeconds = ms / 1000
                            val minutes = totalSeconds / 60
                            val seconds = totalSeconds % 60
                            "%02d:%02d".format(minutes, seconds)
                        }
                    }
                }

                Log.d("DetailScreen", "validDuration raw: '${train.validDuration}'")

                uiState = TrainingUiState(
                    maxHeartRate = "${train.maxHeartRate} bpm",
                    avgHeartRate = "${train.averageHeartRate} bpm",
                    maxPower = "${train.maxPowerOutput} W",
                    maxResistanceLevel = "${train.maxResistanceLevel} 级",
                    totalDuration = safeFormatDuration(train.sessionStartTime, train.sessionEndTime),
                    effectiveDuration = validDurationDisplay,
                    targetHrLower = train.targetHeartRateLower.toIntOrNull() ?: 0,
                    targetHrUpper = train.targetHeartRateUpper.toIntOrNull() ?: 0,
                    heartRateList = train.heartRateList,
                    powerOutputList = train.powerOutputList,
                    resistanceLevelList = train.resistanceLevelList,
                    cadenceList = train.cadenceList
                )
                chartKey++
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "训练详情",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { Routers.finish() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // 心率卡片
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailCard(
                    title = "最大心率",
                    value = uiState.maxHeartRate,
                    modifier = Modifier.weight(1f)
                )
                DetailCard(
                    title = "平均心率",
                    value = uiState.avgHeartRate,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 功率卡片
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailCard(
                    title = "最大功率",
                    value = uiState.maxPower,
                    modifier = Modifier.weight(1f)
                )
                DetailCard(
                    title = "最大阻力等级",
                    value = uiState.maxResistanceLevel,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 时长卡片
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailCard(
                    title = "训练时长",
                    value = uiState.totalDuration,
                    modifier = Modifier.weight(1f)
                )
                DetailCard(
                    title = "有效时长",
                    value = uiState.effectiveDuration,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 图表
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White)
                ) {
                    key(chartKey) {
                        WorkoutChart(
                            hrList = uiState.heartRateList,
                            powerList = uiState.powerOutputList,
                            resistanceList = uiState.resistanceLevelList,
                            cadenceList = uiState.cadenceList,
                            targetHrLower = uiState.targetHrLower,
                            targetHrUpper = uiState.targetHrUpper
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(90.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
