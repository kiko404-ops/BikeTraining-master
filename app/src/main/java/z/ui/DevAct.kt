package z.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text
import z.ui.screen.BlePermissionScreen
import z.ui.screen.DetailSreen
import z.ui.screen.SearchDevScreen
import z.ui.screen.TrainingMonitorScreen

class DevAct: ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DetailSreen("")
        }
    }
}
