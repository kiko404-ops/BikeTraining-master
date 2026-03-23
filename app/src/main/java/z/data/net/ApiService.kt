package z.data.net

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import z.data.TrainInfo
import z.data.room.entity.TrainData

class CredentialsBean(val tmpSecretId: String, val tmpSecretKey: String, val sessionToken: String)
class CosMagBean(val requestId: String?, val expiration: String?, val expiredTime: Long, val startTime: Long, val credentials: CredentialsBean?)
data class DevItemBean(var deviceModelName:String,var authDeviceCode:String,var id:String,var authDeviceName:String)
data class ROOT<T>(
    val message: String? = null,
    val code:Int = 200,
    val status:Int = 0,
    val success:Boolean = false,
    val data: T? = null
)
suspend fun <T> safeApiCall(apiCall: suspend () -> ROOT<T>): ROOT<T> {
    return try {
        apiCall()
    } catch (t: Throwable) {
        ROOT("错误：${t.message}")
    }
}
interface ApiService {
    @GET("https://manage.vigourverse.com/api2/cos/getCredential/")
    suspend fun  getCredential(): ROOT<CosMagBean>

    @GET("https://manage.vigourverse.com/plus/assess-train/getDeviceByOrgCodeAndType")
    suspend fun getDeviceByOrgIdAndType(@Query("orgId") orgId:String,@Query("deviceKindCode") deviceKindCode:String): ROOT<List<DevItemBean>>

    @POST("https://manage.vigourverse.com/plus/train/powerCarTrainInfo/measureData")
    suspend fun  submitTrain(@Body arg:TrainData): ROOT<Any>



    @GET("https://manage.vigourverse.com/plus/train/powerCarTrainInfo/trainList")
    suspend fun getTrainList(@Query("pageNum") pageNum:String,@Query("pageSize") pageSize:String,@Query("organId") organId:String,@Query("phone") phone:String,@Query("orderByColumn") orderByColumn:String,@Query("isAsc") isAsc:String): ROOT<List<TrainInfo>>


    @GET("https://manage.vigourverse.com/plus/train/powerCarTrainInfo/trainDetailById/{id}")
    suspend fun getTrainDetail(@Path("id") id:String): ROOT<TrainingSession>
}