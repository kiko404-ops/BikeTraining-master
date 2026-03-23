package z.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import z.Utils
import z.data.net.CosUtils
import z.data.net.safeApiCall

class MyWorker(appContext: Context, workerParams: WorkerParameters) :
    CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val db = Utils.db
        val dao = db.fileUrlInfoDao().apply {
            queryAllUpdate().forEach {
                if(it.updated == 0){
                    CosUtils.updateData(it,this)
                }
            }
        }
        val tdao = db.trainDataDao()
        val lists = tdao.queryAll()
        for(it in lists){
            val file = it.ecgRawFile
            if(file.isNullOrEmpty()){
                continue
            }else{
                if(file.startsWith("test")){
                    val r = safeApiCall {
                        Utils.apiService.submitTrain(it)
                    }
                    if(r.success){
                        tdao.delete(it)
                    }
                    continue
                }
            }
            dao.query(file).forEach {fui->
                if(fui.updated!=0){
                    it.ecgRawFile = fui.url
                    val r = safeApiCall {
                        Utils.apiService.submitTrain(it)
                    }
                    if(r.success){
                        tdao.delete(it)
                    }
                }
            }
        }
        return Result.success()
    }
}