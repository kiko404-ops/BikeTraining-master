package z.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * 新用户引导页面
 * 4页引导内容，介绍产品核心功能
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onCompleted: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 跳过按钮
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                if (pagerState.currentPage < 3) {
                    TextButton(
                        onClick = {
                            // 标记已完成引导
                            markOnboardingCompleted()
                            onCompleted()
                        },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Text("跳过", fontWeight = FontWeight.Medium)
                    }
                }
            }

            // 引导内容
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                OnboardingPage(page = page)
            }

            // 指示器和操作按钮
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 指示器
                Row(
                    modifier = Modifier.padding(bottom = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(4) { index ->
                        val isSelected = pagerState.currentPage == index
                        val color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                        val size = if (isSelected) 12.dp else 8.dp

                        Box(
                            modifier = Modifier
                                .size(size)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }

                // 下一步/开始使用按钮
                val currentPage = pagerState.currentPage
                val isLastPage = currentPage == 3

                Button(
                    onClick = {
                        if (isLastPage) {
                            markOnboardingCompleted()
                            onCompleted()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = if (isLastPage) "开始使用" else "下一步",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * 单个引导页面
 */
@Composable
fun OnboardingPage(page: Int) {
    val content = getOnboardingContent(page)
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // 图标/图片占位
        Box(
            modifier = Modifier
                .size(160.dp)
                .background(
                    color = content.color.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(32.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = content.icon,
                contentDescription = null,
                modifier = Modifier.size(80.dp),
                tint = content.color
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 标题
        Text(
            text = content.title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 描述
        Text(
            text = content.description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )

        // 特色功能列表
        if (content.features.isNotEmpty()) {
            Spacer(modifier = Modifier.height(24.dp))
            content.features.forEach { feature ->
                FeatureItem(feature)
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

/**
 * 功能特色项
 */
@Composable
fun FeatureItem(feature: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = feature,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 引导内容数据
 */
data class OnboardingContent(
    val title: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color,
    val features: List<String> = emptyList()
)

fun getOnboardingContent(page: Int): OnboardingContent {
    return when (page) {
        0 -> OnboardingContent(
            title = "欢迎使用智能训练监控系统",
            description = "专业的健身训练监控解决方案，通过实时心率监测和智能阻力调节，帮助您安全高效地完成训练目标。",
            icon = Icons.Default.CheckCircle,
            color = Color(0xFF4CAF50),
            features = listOf(
                "实时心率监控",
                "智能阻力调节",
                "数据云端同步"
            )
        )
        1 -> OnboardingContent(
            title = "蓝牙设备连接",
            description = "支持多种蓝牙设备连接，包括心率监测设备和功率车。只需简单几步，即可开始您的智能训练之旅。",
            icon = Icons.Default.Bluetooth,
            color = Color(0xFF2196F3),
            features = listOf(
                "心电设备实时监测",
                "功率车智能控制",
                "自动重连保证稳定性"
            )
        )
        2 -> OnboardingContent(
            title = "科学训练方案",
            description = "根据您的身体状况和训练目标，智能推荐最佳训练参数。实时监控心率区间，确保训练效果最大化。",
            icon = Icons.Default.CheckCircle,
            color = Color(0xFFFF9800),
            features = listOf(
                "个性化靶心率区间",
                "智能阻力自动调节",
                "训练效果评估报告"
            )
        )
        3 -> OnboardingContent(
            title = "数据记录与分析",
            description = "完整的训练数据记录，包括心率、功率、踏频等多维度数据。随时查看历史训练，追踪您的进步轨迹。",
            icon = Icons.Default.CheckCircle,
            color = Color(0xFF9C27B0),
            features = listOf(
                "多维度数据记录",
                "历史训练对比",
                "详细数据报告"
            )
        )
        else -> OnboardingContent(
            title = "",
            description = "",
            icon = Icons.Default.CheckCircle,
            color = Color.Gray
        )
    }
}

/**
 * 标记引导已完成
 */
fun markOnboardingCompleted() {
    // 使用SharedPreferences标记
    // 这里会在实际集成时使用
}
