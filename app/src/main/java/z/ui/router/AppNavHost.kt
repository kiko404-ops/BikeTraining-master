package z.ui.router

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import z.ui.component.BluetoothPermissionScreen
import z.Utils
import z.ui.component.BluetoothOffScreen
import z.ui.screen.LoginScreen
import z.ui.screen.SearchDevScreen
import z.ui.screen.TrainingMonitorScreen
import z.ui.screen.TrainingSetupScreen
import androidx.core.content.edit
import z.bike.RuleAlgorithmForBike
import z.ui.screen.DetailSreen
import z.ui.screen.HisScreen
import z.ui.screen.OnboardingScreen
import z.ui.screen.DashboardScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    Routers.navController = navController

    // 确定启动页面
    val phone = Utils.cache.getString("phone", "")
    val hasOnboarded = Utils.cache.getBoolean("onboarded", false)

    val startDestination = when {
        !hasOnboarded -> Screen.Onboarding.route  // 首次使用显示引导
        phone.isNullOrEmpty() -> Screen.Login.route
        else -> Screen.TrainingSetup.route
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // 新用户引导
        composable(Screen.Onboarding.route) {
            OnboardingScreen {
                Utils.cache.edit { putBoolean("onboarded", true) }
                navController.navigate(Screen.Login.route) {
                    popUpTo(Screen.Onboarding.route) { inclusive = true }
                }
            }
        }
        composable(Screen.BluetoothPermission.route) {//蓝牙权限界面
            BluetoothPermissionScreen(
                onPermissionGranted = {
                    Utils.cache.edit { putBoolean("isPermission", true) }
                    Routers.finish(Screen.BluetoothPermission)
                    Routers.startScanDev(true)
                }
            ) {
                navController.popBackStack()
            }
        }

        composable(Screen.BluetoothOff.route) {//蓝牙开关界面
            BluetoothOffScreen(onTurnOnBluetooth = {
                Routers.startFinish(Screen.SearchDev, Screen.BluetoothOff)
            }) {
                navController.popBackStack()
            }
        }

        composable(Screen.Login.route) {//登录界面
            if(true) {
                LoginScreen {
                    Utils.cache.edit() { putString("phone", it) }
                    navController.navigate(Screen.TrainingSetup.route) {
                        popUpTo(Screen.Login.route) {
                            inclusive = true
                        }
                    }
                }
            }else{
                LoginScreen {
                    navController.navigate(Screen.TrainingSetup.route) {
                        popUpTo(Screen.Login.route) {
                            inclusive = true
                        }
                    }
                }
            }
        }
        composable(Screen.Dashboard.route) {//数据统计看板
            DashboardScreen()
        }
        composable(Screen.TrainingSetup.route) {//训练设置界面

            TrainingSetupScreen {
                Utils.name = it.userName
                Utils.targetHrUpper = it.maxTargetHeartRate
                Utils.targetHrLower = it.minTargetHeartRate
                Utils.targetMax = it.maxHeartRate
                Utils.longTime = it.trainingDuration
                RuleAlgorithmForBike.setHeartRateSigns(
                    Utils.targetMax,
                    Utils.targetHrLower,
                    Utils.targetHrUpper
                )
                z.vm.GlobalViewModel.trainingData = it
                navController.navigate(Screen.TrainingMonitor.route)
            }
        }
        composable(Screen.TrainingMonitor.route){//训练监控界面
            TrainingMonitorScreen()
        }
        composable(Screen.SearchDev.route) {//搜索设备界面
            SearchDevScreen() }
        composable(Screen.His.route){//历史界面
            HisScreen()
        }
        composable(
            route = Screen.Detail.route,
            arguments = Screen.Detail.arguments
        ){ backStackEntry -> //获取参数
            val exerciseId = backStackEntry.arguments?.getString("id") ?: ""
            DetailSreen( exerciseId) //详情界面
        }
    }
}