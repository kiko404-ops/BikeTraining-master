package z.data.net

import android.content.Context
import android.content.SharedPreferences

/**
 * 短信服务（模拟版本）
 *
 * 注意：阿里云SDK暂时不可用，这是一个简化实现
 * 实际使用时需要配置真实的阿里云SDK
 */
class SmsService(private val context: Context) {

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences("sms_cache", Context.MODE_PRIVATE)
    }

    companion object {
        private const val CODE_EXPIRY_TIME = 5 * 60 * 1000 // 5分钟

        // 模拟验证码（开发环境使用）
        private const val MOCK_CODE = "123456"
    }

    /**
     * 发送验证码
     *
     * @param phoneNumber 手机号
     * @return Result<String> 成功返回验证码，失败返回错误信息
     */
    suspend fun sendVerificationCode(phoneNumber: String): Result<String> {
        return try {
            // 模拟网络延迟
            kotlinx.coroutines.delay(500)

            // 开发环境使用固定验证码
            val code = MOCK_CODE

            // 保存验证码和时间戳
            prefs.edit()
                .putString("sms_code_$phoneNumber", code)
                .putLong("sms_time_$phoneNumber", System.currentTimeMillis())
                .apply()

            Result.success(code)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 验证验证码
     *
     * @param phoneNumber 手机号
     * @param code 验证码
     * @return 是否验证成功
     */
    fun verifyCode(phoneNumber: String, code: String): Boolean {
        val savedCode = prefs.getString("sms_code_$phoneNumber", null) ?: return false
        val savedTime = prefs.getLong("sms_time_$phoneNumber", 0)

        // 检查是否过期
        val isExpired = System.currentTimeMillis() - savedTime > CODE_EXPIRY_TIME

        return !isExpired && savedCode == code
    }

    /**
     * 获取验证码剩余有效时间（秒）
     */
    fun getRemainingTime(phoneNumber: String): Long {
        val savedTime = prefs.getLong("sms_time_$phoneNumber", 0)
        val elapsed = System.currentTimeMillis() - savedTime
        val remaining = CODE_EXPIRY_TIME - elapsed
        return if (remaining > 0) remaining / 1000 else 0
    }

    /**
     * 清除验证码
     */
    fun clearCode(phoneNumber: String) {
        prefs.edit()
            .remove("sms_code_$phoneNumber")
            .remove("sms_time_$phoneNumber")
            .apply()
    }
}
