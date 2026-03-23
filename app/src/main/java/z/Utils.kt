package z

import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.SharedPreferences
import com.clj.fastble.BleManager
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import z.bike.EcgFile
import z.data.net.ApiService
import z.data.room.database.XDatabase
import androidx.core.content.edit

class Utils:  Application() {
    override fun onCreate() {
        super.onCreate()
        app = this
        cache = getSharedPreferences("cache", MODE_PRIVATE)
//        cache.edit(commit = true) { putString("phone", "15224002593") }
        db = XDatabase.create(this)
        val retrofit = Retrofit.Builder()
            .baseUrl("https://manage.vigourverse.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        apiService = retrofit.create(ApiService::class.java)
        BleManager.getInstance().init(this)
    }
    companion object  {
        lateinit var app: Utils
        lateinit var cache: SharedPreferences
        lateinit var apiService: ApiService
        lateinit var db: XDatabase
        var ORG = Organization.HANGZHOU_LIANHE_JIANKANG_KEJI_YOUXIANGONGSI
        var devType = 1

        var hr = 0
        var targetHrUpper = 0
        var targetHrLower = 0
        var targetMax = 0
        var longTime = 0
        var ef:EcgFile? =null
        var name:String=""

        /**
         * 获取BluetoothAdapter实例（兼容API 31+）
         * @return BluetoothAdapter实例，如果不可用则返回null
         */
        fun getBluetoothAdapter(): BluetoothAdapter? {
            return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                val bluetoothManager = app.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
                bluetoothManager.adapter
            } else {
                @Suppress("DEPRECATION")
                BluetoothAdapter.getDefaultAdapter()
            }
        }
    }
}