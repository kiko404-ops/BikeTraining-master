package z.ui.screen


import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import z.formatSeconds
import z.formatTime
import z.formatTimeHHmm
import z.ui.router.Routers
import z.ui.router.Screen
import z.vm.HisViewModel

/**
 * 安全计算训练时长
 * 后端 startTime/endTime 是毫秒时间戳
 */
private fun formatDuration(startTime: Long, endTime: Long): String {
    if (startTime <= 0 || endTime <= 0 || endTime <= startTime) return "--:--"
    val diffMs = endTime - startTime
    val diffSeconds = diffMs / 1000  // 毫秒转秒
    if (diffSeconds <= 0) return "--:--"
    val minutes = (diffSeconds / 60).toInt()
    val seconds = (diffSeconds % 60).toInt()
    return "%02d:%02d".format(minutes, seconds)
}

/**
 * 格式化有效时长
 * 后端返回的是毫秒数，转换为 MM:SS 格式
 */
private fun formatValidDuration(raw: String): String {
    if (raw.isBlank() || raw == "0") return "--"
    val ms = raw.toLongOrNull() ?: return raw
    if (ms <= 0) return "--"
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HisScreen() {
    val vm: HisViewModel = viewModel()
    val uiState by vm.uiState.collectAsState()

    LaunchedEffect(Unit) {
        vm.start()
    }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("历史记录") },
                    navigationIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack, // 返回图标
                            contentDescription = "返回",
                            modifier = Modifier
                                .size(24.dp)
                                .clickable {
                                    Routers.finish() // 调用返回上一页的路由方法
                                }
                        )
                    }
                )
            },

                    content = { padding ->
                Column(
                    modifier = Modifier.padding(padding).padding(horizontal = 16.dp)
                ) {
                    when (uiState) {
                        is HisViewModel.UiState.Loading -> {
                            // 显示加载状态
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }

                        is HisViewModel.UiState.Success -> {
                            val trainInfoList = (uiState as HisViewModel.UiState.Success).data

                            if (trainInfoList.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text("暂无历史记录")
                                }
                            } else {
                                LazyColumn {
                                    items(trainInfoList.size) { index ->
                                        val trainInfo = trainInfoList[index]
                                        Card(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(8.dp).clickable(onClick = {
                                                    Routers.start(Screen.Detail.createRoute(trainInfo.id))
                                                }),
                                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(16.dp),

                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = "姓名："+trainInfo.name,
                                                        style = MaterialTheme.typography.titleMedium
                                                    )
                                                    Text(
                                                        text = "训练时长:  ${formatDuration(trainInfo.startTime, trainInfo.endTime)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                    Text(
                                                        text = "有效时长:  ${formatValidDuration(trainInfo.validDuration)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                    Text(
                                                        text = "训练时间:  ${trainInfo.startTime.formatTime()} - ${trainInfo.endTime.formatTimeHHmm()}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                }

                                            }
                                        }
                                    }
                                }
                            }
                        }

                        is HisViewModel.UiState.Error -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text((uiState as HisViewModel.UiState.Error).message)
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Button(onClick = { vm.start() }) {
                                        Text("重试")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        )
}