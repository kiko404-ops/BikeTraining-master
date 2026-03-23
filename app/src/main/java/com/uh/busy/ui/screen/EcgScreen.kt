package com.uh.busy.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Battery6Bar
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import z.ui.component.EcgWaveformChart
import z.vm.EcgVM


@Composable
fun EcgScreen() {
    val context = LocalContext.current
    val size =  256*3
    var ecgVM: EcgVM = viewModel()
    var heartRate by remember { mutableStateOf(75) }
    var power by remember { mutableStateOf(0) }
    var batteryLevel by remember { mutableStateOf(100) }
    var list  = ecgVM.outputFlow.collectAsState(initial = emptyList())
    var index = 0
    var buffer = FloatArray(size)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        // 顶部状态栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Battery6Bar,
                    contentDescription = "电量",
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "$batteryLevel%",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Favorite,
                    contentDescription = "心率",
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "$heartRate bpm",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
        ecgVM.flush(list.value)
        EcgWaveformChart(ecgVM.ecgData,ecgVM.index)
    }

}