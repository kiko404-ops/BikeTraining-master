package com.uh.busy
import android.net.Uri
import android.os.Bundle
import androidx.annotation.IdRes
import androidx.core.net.toUri
import androidx.navigation.*
import androidx.navigation.NavOptions.Builder
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class NavigationManager(
    private val navController: NavController
) {
    // 用于导航结果回调的 SharedFlow
    private val _navigationResult = MutableSharedFlow<NavigationResult>(replay = 0)
    val navigationResult = _navigationResult.asSharedFlow()

    // 记录上次导航时间，防止重复点击
    private var lastNavigationTime: Long = 0
    private val MIN_NAVIGATION_INTERVAL: Long = 300 // 毫秒

    // 基本导航方法
    fun navigate(@IdRes resId: Int, args: Bundle? = null, navOptions: NavOptions? = null) {
        if (!isDuplicateNavigation()) {
            try {
                navController.navigate(resId, args, navOptions)
            } catch (e: IllegalArgumentException) {
                handleNavigationError(e)
            } catch (e: IllegalStateException) {
                handleNavigationError(e)
            }
        }
    }

    // 带路由的导航方法
    fun navigate(route: String, navOptions: NavOptions? = null) {
        if (!isDuplicateNavigation()) {
            try {
                navController.navigate(route, navOptions)
            } catch (e: IllegalArgumentException) {
                handleNavigationError(e)
            } catch (e: IllegalStateException) {
                handleNavigationError(e)
            }
        }
    }

    // 带参数的导航方法
    fun navigate(
        @IdRes resId: Int,
        builder: Bundle.() -> Unit
    ) {
        val args = Bundle().apply(builder)
        navigate(resId, args)
    }

    // 安全的导航方法（避免重复导航到同一目的地）
    fun safeNavigate(@IdRes resId: Int, args: Bundle? = null) {
        if (navController.currentDestination?.id != resId) {
            navigate(resId, args)
        }
    }

    // 返回操作
    fun popBackStack(): Boolean {
        return navController.popBackStack()
    }

    // 返回指定目的地
    fun popBackStack(@IdRes destinationId: Int, inclusive: Boolean = false): Boolean {
        return navController.popBackStack(destinationId, inclusive)
    }

    // 返回根页面
    fun popToRoot() {
        navController.graph.startDestinationId?.let {
            popBackStack(it, false)
        }
    }

    // 处理深层链接
    fun navigateByDeepLink(uri: Uri) {
        try {
            navController.navigate(uri)
        } catch (e: Exception) {
            handleNavigationError(e)
        }
    }

    fun navigateByDeepLink(uri: String) {
        navigateByDeepLink(uri.toUri())
    }

    // 设置导航结果
    fun setNavigationResult(key: String, value: Any) {
        val result = NavigationResult(key, value)
        navController.previousBackStackEntry?.savedStateHandle?.set(key, result)
    }

    // 获取导航结果
    fun getNavigationResult(key: String): Any? {
        return navController.currentBackStackEntry?.savedStateHandle?.get<NavigationResult>(key)?.value
    }



    // 构建 NavOptions
    fun buildNavOptions(
        enterAnim: Int? = null,
        exitAnim: Int? = null,
        popEnterAnim: Int? = null,
        popExitAnim: Int? = null,
        launchSingleTop: Boolean = false,
        popUpTo: Int? = null,
        popUpToInclusive: Boolean = false
    ): NavOptions {
        val builder = Builder()

        enterAnim?.let { builder.setEnterAnim(it) }
        exitAnim?.let { builder.setExitAnim(it) }
        popEnterAnim?.let { builder.setPopEnterAnim(it) }
        popExitAnim?.let { builder.setPopExitAnim(it) }

        builder.setLaunchSingleTop(launchSingleTop)

        popUpTo?.let {
            builder.setPopUpTo(it, popUpToInclusive)
        }

        return builder.build()
    }

    // 导航到外部应用
    fun navigateToExternalApp(packageName: String, fallbackUrl: String? = null) {
        try {
            val intent = navController.context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                navController.context.startActivity(intent)
            } else if (!fallbackUrl.isNullOrEmpty()) {
                navigateByDeepLink(fallbackUrl)
            }
        } catch (e: Exception) {
            handleNavigationError(e)
        }
    }

    // 处理导航错误
    private fun handleNavigationError(exception: Exception) {
        // 这里可以添加全局异常处理逻辑
        // 例如：记录日志、显示错误提示等
        exception.printStackTrace()
    }

    // 防止重复导航
    private fun isDuplicateNavigation(): Boolean {
        val currentTime = System.currentTimeMillis()
        val isDuplicate = currentTime - lastNavigationTime < MIN_NAVIGATION_INTERVAL
        lastNavigationTime = currentTime
        return isDuplicate
    }
}

// 导航结果数据类
data class NavigationResult(
    val key: String,
    val value: Any
)