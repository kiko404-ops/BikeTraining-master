package z.bike

import android.os.Environment
import com.huawei.health.csafetest.datastruct.IndoorBikeData
import z.Utils
import java.io.File
import java.io.FileOutputStream

class EcgFile {
    private val prefixEcgFilePath =
        Utils.app.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS).toString()
    private lateinit var file: File
    private var fos: FileOutputStream? = null
    var isFinish = false
    fun add(arr: List<Float>) {
        if (isFinish) return
        if (fos == null) {
            val time = System.currentTimeMillis()
            file = File("${prefixEcgFilePath}/ecg/ecg$time.txt").apply { parentFile?.mkdirs() }
            fos = FileOutputStream(file)
            fos?.write("{\"rawData\": [0".toByteArray(charset("utf-8")))
        }
        fos?.write(arr.joinToString(",",",") { String.format("%.3f", it) }
            .toByteArray(charset("utf-8")))
    }
    fun finish():File{
        if (isFinish) {
            if (!this::file.isInitialized) {
                // Should not happen if we handle it below, but just in case
                val time = System.currentTimeMillis()
                file = File("${prefixEcgFilePath}/ecg/ecg$time.txt").apply { parentFile?.mkdirs() }
            }
            return file
        }
        isFinish = true
        if (fos == null) {
            val time = System.currentTimeMillis()
            file = File("${prefixEcgFilePath}/ecg/ecg$time.txt").apply { parentFile?.mkdirs() }
            fos = FileOutputStream(file)
            fos?.write("{\"rawData\": [0".toByteArray(charset("utf-8")))
        }
        fos?.use { it.write("]}".toByteArray(charset("utf-8"))) }
        return file
    }

    var times:MutableList<Long> = ArrayList()
    var hrs:MutableList<Int> = ArrayList()
    var exercisePowerList: MutableList<Int> = ArrayList()
    var exerciseResistanceList: MutableList<Int> = ArrayList()
    var exerciseCadenceList: MutableList<Int> = ArrayList()
    fun doit(hr:Int){
        times.add(System.currentTimeMillis())
        hrs.add(hr)
    }
    fun doit(data: IndoorBikeData){
        times.add(System.currentTimeMillis())
        hrs.add(data.heart_Rate)
        exerciseCadenceList.add(data.instantaneous_Cadence)
        exercisePowerList.add(data.instantaneous_Power)
        exerciseResistanceList.add(data.resistanceLevel)
    }

}