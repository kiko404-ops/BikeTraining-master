package z.vm

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 登录ViewModel
 * 处理手机号确认登录相关逻辑
 */
class LoginViewModel(application: Application) : AndroidViewModel(application) {

    // UI状态
    val phoneNumber = mutableStateOf("")
    val confirmPhoneNumber = mutableStateOf("")
    val isVerifying = mutableStateOf(false)
    val errorMessage = mutableStateOf<String?>(null)
    val loginSuccess = mutableStateOf(false)

    // 手机号输入验证
    val isPhoneValid = mutableStateOf(false)
    val isConfirmPhoneValid = mutableStateOf(false)
    val isPhoneMatch = mutableStateOf(false)

    /**
     * 验证登录
     */
    fun verifyLogin(onSuccess: (String) -> Unit) {
        val phone = phoneNumber.value
        val confirmPhone = confirmPhoneNumber.value

        // 验证输入
        when {
            phone.isEmpty() -> {
                errorMessage.value = "请输入手机号"
                return
            }
            phone.length != 11 -> {
                errorMessage.value = "请输入11位手机号"
                return
            }
            !phone.matches(Regex("^1[3-9]\\d{9}$")) -> {
                errorMessage.value = "请输入正确的手机号"
                return
            }
            confirmPhone.isEmpty() -> {
                errorMessage.value = "请再次输入手机号"
                return
            }
            phone != confirmPhone -> {
                errorMessage.value = "两次输入的手机号不一致"
                return
            }
        }

        isVerifying.value = true
        errorMessage.value = null

        viewModelScope.launch {
            delay(300) // 模拟处理延迟

            // 验证成功
            loginSuccess.value = true
            onSuccess(phone)

            isVerifying.value = false
        }
    }

    /**
     * 更新手机号并验证
     */
    fun updatePhoneNumber(phone: String) {
        phoneNumber.value = phone
        isPhoneValid.value = phone.matches(Regex("^1[3-9]\\d{9}$"))
        updatePhoneMatch()
    }

    /**
     * 更新确认手机号并验证
     */
    fun updateConfirmPhoneNumber(phone: String) {
        confirmPhoneNumber.value = phone
        isConfirmPhoneValid.value = phone.matches(Regex("^1[3-9]\\d{9}$"))
        updatePhoneMatch()
    }

    /**
     * 更新手机号匹配状态
     */
    private fun updatePhoneMatch() {
        isPhoneMatch.value = phoneNumber.value.isNotEmpty() &&
                           phoneNumber.value == confirmPhoneNumber.value
    }

    /**
     * 清除错误信息
     */
    fun clearError() {
        errorMessage.value = null
    }
}
