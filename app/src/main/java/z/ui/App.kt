package z.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import z.Utils
import z.ui.router.Screen

class App : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme{
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = if(Utils.cache.getString("phone","")!!.isEmpty()) Screen.Login.route else Screen.TrainingSetup.route
                ){

                }
            }
        }
    }
    @Composable
    fun AppNavHost() {
        val navController = rememberNavController()
        NavHost(
            navController = navController,
            startDestination = if(Utils.cache.getString("phone","")!!.isEmpty()) Screen.Login.route else Screen.TrainingSetup.route
        ){

        }
    }
}