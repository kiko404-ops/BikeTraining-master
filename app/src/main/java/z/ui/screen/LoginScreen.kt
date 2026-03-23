package z.ui.screen

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import z.Organization
import z.Utils
import z.vm.LoginViewModel

/**
 * 登录界面 - 手机号确认版本
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: (phone: String) -> Unit
) {
    val viewModel: LoginViewModel = viewModel()
    val context = LocalContext.current

    // 监听登录成功状态
    LaunchedEffect(viewModel.loginSuccess.value) {
        if (viewModel.loginSuccess.value) {
            onLoginSuccess(viewModel.phoneNumber.value)
        }
    }

    // 显示错误提示
    LaunchedEffect(viewModel.errorMessage.value) {
        viewModel.errorMessage.value?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("登录") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 机构名称
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = Utils.ORG.organizationName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "智能训练监控系统",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                }
            }

            // 手机号输入
            OutlinedTextField(
                value = viewModel.phoneNumber.value,
                onValueChange = {
                    viewModel.updatePhoneNumber(it)
                },
                label = { Text("手机号码") },
                leadingIcon = {
                    Icon(Icons.Default.Phone, contentDescription = "手机号")
                },
                placeholder = { Text("请输入11位手机号") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                isError = viewModel.phoneNumber.value.isNotEmpty() &&
                          !viewModel.isPhoneValid.value
            )

            if (viewModel.phoneNumber.value.isNotEmpty() &&
                !viewModel.isPhoneValid.value) {
                Text(
                    text = "请输入正确的手机号",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 确认手机号输入
            OutlinedTextField(
                value = viewModel.confirmPhoneNumber.value,
                onValueChange = {
                    viewModel.updateConfirmPhoneNumber(it)
                },
                label = { Text("确认手机号码") },
                leadingIcon = {
                    Icon(Icons.Default.Phone, contentDescription = "确认手机号")
                },
                placeholder = { Text("请再次输入手机号") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    if (viewModel.confirmPhoneNumber.value.isNotEmpty()) {
                        Icon(
                            imageVector = if (viewModel.isPhoneMatch.value)
                                Icons.Default.CheckCircle else Icons.Default.Error,
                            contentDescription = if (viewModel.isPhoneMatch.value) "匹配" else "不匹配",
                            tint = if (viewModel.isPhoneMatch.value)
                                Color(0xFF4CAF50) else MaterialTheme.colorScheme.error
                        )
                    }
                },
                isError = viewModel.confirmPhoneNumber.value.isNotEmpty() &&
                          !viewModel.isConfirmPhoneValid.value
            )

            if (viewModel.confirmPhoneNumber.value.isNotEmpty() &&
                !viewModel.isConfirmPhoneValid.value) {
                Text(
                    text = "请输入正确的手机号",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp)
                )
            } else if (viewModel.confirmPhoneNumber.value.isNotEmpty() &&
                      viewModel.isPhoneValid.value &&
                      !viewModel.isPhoneMatch.value) {
                Text(
                    text = "两次输入的手机号不一致",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // 登录按钮
            Button(
                onClick = {
                    viewModel.verifyLogin(onLoginSuccess)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !viewModel.isVerifying.value &&
                          viewModel.isPhoneValid.value &&
                          viewModel.isConfirmPhoneValid.value &&
                          viewModel.isPhoneMatch.value,
                shape = MaterialTheme.shapes.large
            ) {
                if (viewModel.isVerifying.value) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "登录",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 提示信息
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "登录说明",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "请两次输入相同的手机号进行验证",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}
