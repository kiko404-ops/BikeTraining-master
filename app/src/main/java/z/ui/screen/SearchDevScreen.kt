package z.ui.screen

// 由于列表内容是BLE搜索到的蓝牙设备，下面是一个更合适的Item布局示例
// 这里假设需要显示设备名称和设备地址，你可以根据实际情况调整
// 导入必要的包
import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.clj.fastble.data.BleDevice
import z.Utils
import z.ui.router.Routers
import z.vm.DeviceType
import z.vm.GlobalViewModel
import z.vm.ScanDevViewModel


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchDevScreen(scanView: ScanDevViewModel = viewModel()) {
    val deviceType: DeviceType = if (GlobalViewModel.isEcg) DeviceType.ECG else DeviceType.POWER
    val devices by scanView.devices.collectAsState()
    val isSearching by scanView.isSearching.collectAsState()
    val error by scanView.err.collectAsState()
    var selectedDevice by remember { mutableStateOf<BleDevice?>(null) }

    DisposableEffect(Unit) {
        scanView.scan(deviceType)
        onDispose {
            scanView.cancelScan()
        }
    }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        TopAppBar(
            title = {
                Text(
                    text = if (isSearching) "搜索中..." else "设备列表",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .align(Alignment.CenterHorizontally)
                )
            },
            actions = {
                Button(
                    onClick = { scanView.scan(deviceType) },
                    enabled = !isSearching
                ) {
                    Text("重新搜索")
                }
            }
        )


        if (error.isNotEmpty()) {
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp)
            )
        }

        // 中间列表
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            items(devices) { device ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .clickable { selectedDevice = device },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = device.name ?: "未知设备",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = device.mac,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (selectedDevice?.mac == device.mac) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "已选中",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Spacer(modifier = Modifier.width(16.dp))
                        }
                    }
                }
            }
        }

        // 底部按钮组
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Button(
                onClick = {
                    val temp = scanView.data.firstOrNull { it.authDeviceCode == selectedDevice?.mac }
                    if (temp != null) {
                        if(GlobalViewModel.isEcg){
                            when (temp.deviceModelName) {
                                "ECG-P01"-> GlobalViewModel.isH = false
                                "LEA-B29"-> GlobalViewModel.isH = true
                            }
                        }else {
                            when (temp.deviceModelName) {
                                "SWAN-2443" -> {
                                    Utils.devType = 0
                                } //卧式功率车
                                "SWAN-24CF" -> {
                                    Utils.devType = 1
                                }

                                "道康功率测试" -> {
                                    Utils.devType = 2
                                }

                                else -> {
                                }
                            }
                        }
                    } else {
                        // Fallback logic incase it's somehow not in the data list
                        val name = selectedDevice?.name ?: ""
                        if (GlobalViewModel.isEcg) {
                            if (name.contains("LEA", ignoreCase = true)) GlobalViewModel.isH = true
                            else if (name.contains("ECG", ignoreCase = true)) GlobalViewModel.isH = false
                        } else {
                            if (name.contains("SWAN-2443", ignoreCase = true)) Utils.devType = 0
                            else if (name.contains("SWAN-24CF", ignoreCase = true)) Utils.devType = 1
                            else if (name.contains("道康", ignoreCase = true)) Utils.devType = 2
                        }
                    }
                    if (selectedDevice != null) {
                        GlobalViewModel.updateDev(selectedDevice)
                    }
                    Routers.finish()
                },
                enabled = selectedDevice != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text("确定")
            }
            Button(
                onClick = { Routers.finish() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text("取消")
            }
        }
    }
}


