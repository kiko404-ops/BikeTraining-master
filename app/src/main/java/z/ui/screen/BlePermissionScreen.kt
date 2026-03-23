package z.ui.screen

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import z.Utils

@Composable
fun BlePermissionScreen(content: @Composable (Boolean) -> Unit) {
    val context = LocalContext.current
    var showPermissionScreen by remember { mutableStateOf(false) }
    var showBluetoothEnableScreen by remember { mutableStateOf(false) }

    // 获取蓝牙适配器
    val bluetoothAdapter = remember { Utils.getBluetoothAdapter() }


    // 动态权限列表（兼容Android 12+）
    val permissions = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        } else {
            listOf(
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.BLUETOOTH,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    // 权限启动器
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.all { it.value }) {
            showPermissionScreen = false  // 权限通过，检查蓝牙状态
            if (bluetoothAdapter != null) {
                if (!bluetoothAdapter.isEnabled) {
                    showBluetoothEnableScreen = true
                }
            } else if (bluetoothAdapter == null) {
                Toast.makeText(context, "设备不支持蓝牙", Toast.LENGTH_SHORT).show()
            }
        } else {
            // 处理拒绝场景
            val deniedPermissions = results.filter { !it.value }.keys
            Toast.makeText(
                context,
                "被拒绝的权限: ${deniedPermissions.joinToString()}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    // 蓝牙启用启动器
    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            // 蓝牙已启用
            showBluetoothEnableScreen = false
        } else {
            // 用户拒绝启用蓝牙
            Toast.makeText(context, "蓝牙未开启，无法扫描设备", Toast.LENGTH_SHORT).show()
        }
    }

    // 检查蓝牙状态
    val checkBluetoothStatus: () -> Unit = {
        // 确保有必要的权限才能检查蓝牙状态
        val hasBluetoothPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true // Android 11及以下不需要额外权限
        }

        if (hasBluetoothPermission && bluetoothAdapter != null) {
            if (!bluetoothAdapter.isEnabled) {
                showBluetoothEnableScreen = true
            }
        } else if (bluetoothAdapter == null) {
            Toast.makeText(context, "设备不支持蓝牙", Toast.LENGTH_SHORT).show()
        }
    }

    // 自动触发权限检查和蓝牙状态检查
    LaunchedEffect(Unit) {
        val allGranted = permissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        showPermissionScreen = !allGranted

        if (allGranted) {
            checkBluetoothStatus()
        }
    }
    val r = rememberNavController()
    val onCancelClick:()->  Unit = {
        println(">>>>>>>>"+r.hashCode())
        r.popBackStack()
    }
    // 界面路由
    when {
        showPermissionScreen -> {
            PermissionRequestScreen(
                onRequestClick = {
                    permissionLauncher.launch(permissions.toTypedArray())
                },
                onCancelClick,
                rationale = "开启蓝牙权限及定位权限后，才能扫描附近的智能设备"
            )
        }
        showBluetoothEnableScreen -> {
            BluetoothEnableScreen(
                onEnableClick = {
                    val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                    enableBluetoothLauncher.launch(enableBtIntent)
                },
                onCancelClick = onCancelClick
            )
        }
        else -> {
            content(bluetoothAdapter?.isEnabled == true)
        }
    }
}

@Composable
fun PermissionRequestScreen(
    onRequestClick: () -> Unit,
    onCancelClick: () -> Unit,
    rationale: String = "需要蓝牙权限以搜索附近设备"
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF0F0F0)
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 40.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "蓝牙权限申请",
                style = TextStyle(fontSize = 24.sp),
                modifier = Modifier.padding(bottom = 40.dp)
            )

            Text(
                text = "需要蓝牙权限",
                style = TextStyle(fontSize = 20.sp, color = Color(0xFF212121)),
                modifier = Modifier.padding(vertical = 20.dp)
            )
            Text(
                text = rationale.replace("，", "\n"),
                style = TextStyle(fontSize = 16.sp, color = Color(0xFF616161)),
                lineHeight = 22.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick =onCancelClick,
                    modifier = Modifier
                        .width(150.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0E0E0))
                ) {
                    Text(text = "取消", color = Color.Black)
                }
                Button(
                    onClick = onRequestClick,
                    modifier = Modifier
                        .width(150.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                ) {
                    Text(text = "允许", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun BluetoothEnableScreen(
    onEnableClick: () -> Unit,
    onCancelClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF0F0F0)
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = 40.dp)
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "蓝牙未开启",
                style = TextStyle(fontSize = 24.sp),
                modifier = Modifier.padding(bottom = 40.dp)
            )

            Text(
                text = "需要开启蓝牙",
                style = TextStyle(fontSize = 20.sp, color = Color(0xFF212121)),
                modifier = Modifier.padding(vertical = 20.dp)
            )
            Text(
                text = "开启蓝牙后才能扫描附近的智能设备",
                style = TextStyle(fontSize = 16.sp, color = Color(0xFF616161)),
                lineHeight = 22.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = onCancelClick,
                    modifier = Modifier
                        .width(150.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0E0E0))
                ) {
                    Text(text = "取消", color = Color.Black)
                }
                Button(
                    onClick = onEnableClick,
                    modifier = Modifier
                        .width(150.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2196F3))
                ) {
                    Text(text = "开启蓝牙", color = Color.White)
                }
            }
        }
    }
}