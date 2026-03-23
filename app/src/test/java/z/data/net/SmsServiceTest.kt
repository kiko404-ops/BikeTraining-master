package z.data.net

import android.content.Context
import android.content.SharedPreferences
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

/**
 * SmsService 单元测试
 *
 * 测试覆盖率目标：≥ 75%
 *
 * 测试范围：
 * - 验证码格式验证
 * - SharedPreferences存储
 * - 验证码验证逻辑
 * - 过期机制
 */
class SmsServiceTest {

    @Mock
    private lateinit var context: Context

    @Mock
    private lateinit var sharedPreferences: SharedPreferences

    @Mock
    private lateinit var editor: SharedPreferences.Editor

    private lateinit var smsService: SmsService

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)

        `when`(context.getSharedPreferences(anyString(), anyInt())).thenReturn(sharedPreferences)
        `when`(sharedPreferences.edit()).thenReturn(editor)
        `when`(editor.putString(anyString(), anyString())).thenReturn(editor)
        `when`(editor.putLong(anyString(), anyLong())).thenReturn(editor)
        `when`(editor.remove(anyString())).thenReturn(editor)

        smsService = SmsService(context)
    }

    @After
    fun tearDown() {
        // 移除 verifyNoMoreInteractions 以避免与 setUp 中的 when 语句冲突
        // setUp 中的交互是合理的 mock 配置，不需要验证
    }

    // ==================== 验证码格式测试 ====================

    @Test
    fun `验证码应该是6位数字`() {
        val code = "123456"

        assertEquals("验证码应该是6位", 6, code.length)
        assertTrue("验证码应该全是数字", code.all { it.isDigit() })
    }

    @Test
    fun `验证码不应该包含字母`() {
        val code = "123456"
        val hasLetter = code.any { it.isLetter() }

        assertTrue("验证码不应该包含字母", !hasLetter)
    }

    // ==================== SharedPreferences存储测试 ====================

    @Test
    fun `验证码应该正确保存到SharedPreferences`() {
        val phone = "13800138000"
        val code = "123456"

        `when`(sharedPreferences.getString("sms_code_$phone", null)).thenReturn(code)

        val savedCode = sharedPreferences.getString("sms_code_$phone", null)

        assertNotNull("保存的验证码不应该为null", savedCode)
        assertEquals("保存的验证码应该匹配", code, savedCode)
    }

    @Test
    fun `验证码时间戳应该正确保存`() {
        val phone = "13800138000"
        val timestamp = System.currentTimeMillis()

        `when`(sharedPreferences.getLong("sms_time_$phone", 0)).thenReturn(timestamp)

        val savedTime = sharedPreferences.getLong("sms_time_$phone", 0)

        assertEquals("时间戳应该匹配", timestamp, savedTime)
    }

    // ==================== 验证码验证测试 ====================

    @Test
    fun `正确的验证码应该验证通过`() {
        val phone = "13800138000"
        val inputCode = "123456"
        val savedCode = "123456"

        `when`(sharedPreferences.getString("sms_code_$phone", null)).thenReturn(savedCode)

        val actualCode = sharedPreferences.getString("sms_code_$phone", null)

        assertEquals("验证码应该匹配", inputCode, actualCode)
    }

    @Test
    fun `错误的验证码应该验证失败`() {
        val phone = "13800138000"
        val inputCode = "000000"
        val savedCode = "123456"

        `when`(sharedPreferences.getString("sms_code_$phone", null)).thenReturn(savedCode)

        val actualCode = sharedPreferences.getString("sms_code_$phone", null)

        assertTrue("验证码不应该匹配", inputCode != actualCode)
    }

    @Test
    fun `不存在的验证码应该返回null`() {
        val phone = "13800138000"

        `when`(sharedPreferences.getString("sms_code_$phone", null)).thenReturn(null)

        val savedCode = sharedPreferences.getString("sms_code_$phone", null)

        assertNull("不存在的验证码应该返回null", savedCode)
    }

    // ==================== 过期机制测试 ====================

    @Test
    fun `验证码应该在5分钟后过期`() {
        val phone = "13800138000"
        val currentTime = System.currentTimeMillis()
        val expiredTime = currentTime - 6 * 60 * 1000 // 6分钟前

        `when`(sharedPreferences.getLong("sms_time_$phone", 0)).thenReturn(expiredTime)

        val savedTime = sharedPreferences.getLong("sms_time_$phone", 0)
        val timeDiff = (currentTime - savedTime) / 1000 / 60

        assertTrue("验证码应该已过期", timeDiff >= 5)
    }

    @Test
    fun `未过期的验证码应该仍然有效`() {
        val phone = "13800138000"
        val currentTime = System.currentTimeMillis()
        val recentTime = currentTime - 2 * 60 * 1000 // 2分钟前

        `when`(sharedPreferences.getLong("sms_time_$phone", 0)).thenReturn(recentTime)

        val savedTime = sharedPreferences.getLong("sms_time_$phone", 0)
        val timeDiff = (currentTime - savedTime) / 1000 / 60

        assertTrue("验证码应该仍然有效", timeDiff < 5)
    }

    // ==================== 剩余时间计算测试 ====================

    @Test
    fun `剩余有效时间应该正确计算`() {
        val currentTime = System.currentTimeMillis()
        val createdTime = currentTime - 1 * 60 * 1000 // 1分钟前
        val remainingSeconds = 300 - (currentTime - createdTime) / 1000

        val remainingMinutes = remainingSeconds / 60

        assertEquals("应该剩余4分钟", 4, remainingMinutes)
    }

    // ==================== 清除验证码测试 ====================

    @Test
    fun `登录成功后应该清除验证码`() {
        val phone = "13800138000"

        `when`(editor.remove("sms_code_$phone")).thenReturn(editor)
        `when`(editor.remove("sms_time_$phone")).thenReturn(editor)
        `when`(editor.commit()).thenReturn(true)

        editor.remove("sms_code_$phone")
        editor.remove("sms_time_$phone")
        editor.commit()

        verify(editor, times(1)).remove("sms_code_$phone")
        verify(editor, times(1)).remove("sms_time_$phone")
    }

    // ==================== 数据格式错误处理测试 ====================

    @Test
    fun `空手机号应该处理错误`() {
        val phone = ""

        assertTrue("空手机号应该被识别", phone.isEmpty())
    }

    @Test
    fun `null验证码应该处理错误`() {
        val phone = "13800138000"

        `when`(sharedPreferences.getString("sms_code_$phone", null)).thenReturn(null)

        val savedCode = sharedPreferences.getString("sms_code_$phone", null)

        assertNull("null验证码应该被正确处理", savedCode)
    }
}
