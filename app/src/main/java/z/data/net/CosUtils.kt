package z.data.net

import com.tencent.cos.xml.CosXmlServiceConfig
import com.tencent.cos.xml.CosXmlSimpleService
import com.tencent.cos.xml.exception.CosXmlClientException
import com.tencent.cos.xml.exception.CosXmlServiceException
import com.tencent.cos.xml.listener.CosXmlResultListener
import com.tencent.cos.xml.model.CosXmlRequest
import com.tencent.cos.xml.model.CosXmlResult
import com.tencent.cos.xml.transfer.COSXMLUploadTask
import com.tencent.cos.xml.transfer.TransferConfig
import com.tencent.cos.xml.transfer.TransferManager
import com.tencent.qcloud.core.auth.BasicLifecycleCredentialProvider
import com.tencent.qcloud.core.auth.QCloudCredentialProvider
import com.tencent.qcloud.core.auth.QCloudLifecycleCredentials
import com.tencent.qcloud.core.auth.SessionQCloudCredentials
import com.tencent.qcloud.core.common.QCloudClientException
import kotlinx.coroutines.suspendCancellableCoroutine


import z.Utils
import z.data.room.dao.FileUrlInfoDao
import z.data.room.entity.FileUrlInfo
import java.io.File
import kotlin.apply
import kotlin.jvm.Throws
import kotlin.let
import kotlin.printStackTrace
import kotlin.text.isEmpty
import kotlin.text.replace
import kotlin.to
import androidx.core.content.edit

class MySessionCredentialProvider(val accessKeyId: String?,
                                  val accessKeySecret: String?,
                                  val securityToken: String?,
                                  val expirationTimeStamp: Long,
                                  val startTimeStamp: Long) : BasicLifecycleCredentialProvider() {
    @Throws(QCloudClientException::class)
    override fun fetchNewCredentials(): QCloudLifecycleCredentials {

        // 首先从您的临时密钥服务器获取包含了密钥信息的响应

        // 然后解析响应，获取临时密钥信息
        val tmpSecretId = accessKeyId // 临时密钥 SecretId
        val tmpSecretKey = accessKeySecret // 临时密钥 SecretKey
        val sessionToken = securityToken // 临时密钥 Token
        val expiredTime = expirationTimeStamp //临时密钥有效截止时间戳，单位是秒

        //建议返回服务器时间作为签名的开始时间，避免由于用户手机本地时间偏差过大导致请求过期
        // 返回服务器时间作为签名的起始时间
        val startTime = startTimeStamp //临时密钥有效起始时间，单位是秒

        // 最后返回临时密钥信息对象
        return SessionQCloudCredentials(tmpSecretId, tmpSecretKey, sessionToken, startTime, expiredTime)
    }
}

object CosUtils {
    private const val endpoint = "ap-shanghai"
//    private const val devBucketName = "dev001-1317524714"
  //  private const val onLineBucketName = "uh001-1317524714"
    private const val onLineBucketName = "seth-prod-1317524714"
    private val  serviceConfig = CosXmlServiceConfig.Builder().setRegion(endpoint).isHttps(true) // 使用 HTTPS 请求, 默认为 HTTP 请求
        .builder()
    private var myCredentialProvider: QCloudCredentialProvider? = null
    private var cosXmlService: CosXmlSimpleService? = null
    private  val transferConfig = TransferConfig.Builder().build()
    // 初始化 TransferManager
    private var transferManager:TransferManager?=null
    private var accessKeyId: String = ""
    private var accessKeySecret: String = ""
    private var securityToken: String =""
   private var expirationTimeStamp: Long = 0
    private var startTimeStamp: Long = 0
    private fun initProvider(){
        myCredentialProvider =
            MySessionCredentialProvider(
                accessKeyId,
                accessKeySecret,
                securityToken,
                expirationTimeStamp,
                startTimeStamp
            )
        cosXmlService = CosXmlSimpleService(Utils.app, serviceConfig, myCredentialProvider)
        transferManager = TransferManager(cosXmlService, transferConfig)
    }
    private fun save(accessKeyId: String,
                     accessKeySecret: String,
                     securityToken: String,
                     expirationTimeStamp: Long,
                     startTimeStamp: Long){
        CosUtils.accessKeyId = accessKeyId
        CosUtils.accessKeySecret = accessKeySecret
        CosUtils.securityToken = securityToken
        CosUtils.expirationTimeStamp = expirationTimeStamp
        CosUtils.startTimeStamp = startTimeStamp
        initProvider()
        Utils.cache.edit {
            putLong("expirationTimeStamp", expirationTimeStamp).putLong(
                "startTimeStamp",
                startTimeStamp
            ).putString("securityToken", securityToken)
                .putString("accessKeySecret", accessKeySecret).putString("accessKeyId", accessKeyId)
        }

    }
    private fun hasExpired():Boolean{
        if(accessKeyId.isEmpty()){
            accessKeyId = Utils.cache.getString("accessKeyId","")!!
            accessKeySecret = Utils.cache.getString("accessKeySecret","")!!
            securityToken = Utils.cache.getString("securityToken","")!!
            expirationTimeStamp = Utils.cache.getLong("expirationTimeStamp",0)
            startTimeStamp = Utils.cache.getLong("startTimeStamp",0)
            if(System.currentTimeMillis() + 20000 <= (expirationTimeStamp * 1000)) {
                initProvider()
            }
        }
        return System.currentTimeMillis() + 20000 <= (expirationTimeStamp * 1000)
    }
    suspend fun update(f: File, cosPath1: String,dao: FileUrlInfoDao):Pair<Boolean,String>{
        return updateFile(f,cosPath1).apply {
            FileUrlInfo(localFile = f.path, netsPath = cosPath1, updated = if(first) 1 else 0, url = second).let {
                dao.insert(it)
            }
        }
    }
    suspend fun updateData(fui:FileUrlInfo,dao: FileUrlInfoDao){
        updateFile(File(fui.localFile),fui.netsPath).let {
            if(it.first){
                fui.url = it.second
                fui.updated = 1
                dao.update(fui)
            }
        }
    }
    suspend fun updateFile(f: File, cosPath1: String): Pair<Boolean, String> {
        val cosPath = cosPath1.replace("\"","")
        if (hasExpired()) {
            return update(f, cosPath)
        } else {
            val r = Utils.apiService.getCredential()
            val data = r.data
            if (r.success && data != null) {
                val it = data.credentials
                if (it != null) {
                    val startTime = data.startTime
                    val accessKeyId = it.tmpSecretId
                    val accessKeySecret = it.tmpSecretKey
                    val securityToken = it.sessionToken
                    val expiration = data.expiredTime
                    save(accessKeyId,accessKeySecret,securityToken, expiration, startTime)
                    return update(f,cosPath)
                }
            }
            return false to (r.message?:"异常")
        }
    }
    private suspend fun update(f: File,cosPath:String):Pair<Boolean,String> =
        suspendCancellableCoroutine { continuation ->
            val cosXmlUploadTask =
                transferManager?.upload(onLineBucketName, cosPath, f.absolutePath, null)
            cosXmlUploadTask?.setCosXmlResultListener(object : CosXmlResultListener {
                override fun onSuccess(request: CosXmlRequest?, result: CosXmlResult?) {
                    val uploadResult = result as COSXMLUploadTask.COSXMLUploadTaskResult
                    continuation.resumeWith(Result.success(true to uploadResult.accessUrl))
                }

                override fun onFail(
                    request: CosXmlRequest?,
                    clientException: CosXmlClientException?,
                    serviceException: CosXmlServiceException?
                ) {
                    expirationTimeStamp = 0
                    Utils.cache.edit{
                        putLong("expirationTimeStamp", 0).putLong("startTimeStamp", 0).apply()
                    }
                    clientException?.printStackTrace()
                    serviceException?.printStackTrace()
                    continuation.resumeWith(Result.success(false to ""))
                }
            })
        }

}