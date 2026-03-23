package z.ui.router

import androidx.navigation.NavController
import z.Utils

object Routers {
    lateinit var navController: NavController
    fun finish(){
        navController.popBackStack()
    }
    fun start(screen: String){
        navController.navigate(screen)
    }
    fun start(screen: Screen){
        navController.navigate(screen.route)
    }
    fun startFinish(start: Screen, finish: Screen){
        navController.popBackStack(finish.route, true)
        navController.navigate(start.route)
    }
    fun finish(finish: Screen){
        navController.popBackStack(finish.route, true)
    }
    fun startScanDev(isPerArg: Boolean = false){
        val hasActualPermission = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            androidx.core.content.ContextCompat.checkSelfPermission(Utils.app, android.Manifest.permission.BLUETOOTH_CONNECT) == android.content.pm.PackageManager.PERMISSION_GRANTED &&
            androidx.core.content.ContextCompat.checkSelfPermission(Utils.app, android.Manifest.permission.BLUETOOTH_SCAN) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            androidx.core.content.ContextCompat.checkSelfPermission(Utils.app, android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        
        val isPermission = isPerArg || (hasActualPermission && Utils.cache.getBoolean("isPermission", false))
        
        if(isPermission){
            try {
                if(Utils.getBluetoothAdapter()?.isEnabled == true){
                    navController.navigate(Screen.SearchDev.route)
                }else {
                    navController.navigate(Screen.BluetoothOff.route)
                }
            } catch (e: SecurityException) {
                // permission was revoked from settings despite cache saying true
                navController.navigate(Screen.BluetoothPermission.route)
            }
        }else{
            navController.navigate(Screen.BluetoothPermission.route)
        }
    }
}