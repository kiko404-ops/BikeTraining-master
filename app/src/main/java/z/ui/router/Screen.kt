package z.ui.router

import androidx.navigation.NavType
import androidx.navigation.navArgument

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")  // 新用户引导
    object BluetoothPermission : Screen("bluetooth_permission_screen")
    object BluetoothOff : Screen("bluetooth_off_screen")
    object Login : Screen("login")
    object Dashboard : Screen("dashboard")  // 数据统计看板
    object TrainingSetup : Screen("trainingSetup")
    object His:Screen("his")
    object TrainingMonitor : Screen("TrainingMonitor")
    object SearchDev : Screen("searchDev")
    object Detail : Screen("detail/{id}") {
        fun createRoute(id: String) = "detail/$id"
        val arguments = listOf(
            navArgument("id") { type = NavType.StringType }
        )
    }
}