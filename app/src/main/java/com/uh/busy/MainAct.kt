package com.uh.busy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.uh.busy.ui.theme.BusyTheme
import androidx.compose.runtime.*
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import z.ui.screen.BlePermissionScreen
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme

val LocalNavController = compositionLocalOf<NavController> { error("No NavController provided") }
class MainAct : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        @Composable
        fun BleDeviceList(devices: List<String>, onDeviceSelected: (String) -> Unit, onConfirm: () -> Unit, onCancel: () -> Unit) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(devices) { device ->
                        Button(onClick = { onDeviceSelected(device) }) {
                            Text(text = device)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onConfirm) {
                        Text("确认选择")
                    }
                    Button(onClick = onCancel) {
                        Text("取消选择")
                    }
                }
            }
        }
        setContent {
            val navController = rememberNavController()
            CompositionLocalProvider(LocalNavController provides navController) {
                BusyTheme {
                    val devices = listOf("设备1", "设备2", "设备3")
                    BleDeviceList(devices, onDeviceSelected = { device ->
                        println("Selected device: $device")
                    }, onConfirm = {
                        println("Confirmed")
                    }, onCancel = {
                        println("Cancelled")
                    })
                }
            }
        }
    }
}
