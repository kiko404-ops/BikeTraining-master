plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)  // 确保 KSP 插件正确应用
}

android {
    namespace = "com.uh.busy"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.uh.busy"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true  // 同时启用资源压缩
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "API_BASE_URL", "\"https://manage.vigourverse.com/\"")
        }
        debug {
            isMinifyEnabled = false  // Debug构建不启用混淆
            buildConfigField("String", "API_BASE_URL", "\"https://manage.vigourverse.com/\"")
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    implementation(libs.mpandroidchart)
    // AndroidX 核心库
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Compose 相关
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.compose.material3)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.ui.tooling)

    // 导航
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)

    // 分页
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)
    // 辅助库
    implementation(libs.foundation)

    // 网络
    implementation(libs.retrofit.core)
    implementation(libs.retrofit.converter.gson)

    implementation(libs.okhttp.logging)
//    implementation(libs.retrofit.converter.moshi.kotlin)
//    implementation(libs.moshi)
//    implementation(libs.moshi.kotlin)
//    ksp(libs.moshi.kotlin.codegen.android)



    // 协程
    implementation(libs.kotlinx.coroutines.android)

    // 数据库
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    debugImplementation(libs.androidx.ui.test.manifest)



    // 使用 KSP 替代 kapt
    ksp(libs.room.compiler)
    implementation(libs.koalaplot.core)  // 使用 libs 对象引用 KoalaPlot 核心库

    implementation(files("libs/ecg-algorithm-V1.1.5.aar"))
    implementation(files("libs/encrypt-1.0.2.aar"))
    implementation(files("libs/decrypt-1.0.0.aar"))
    implementation(files("libs/ble-release.aar"))

    implementation(libs.fastble)

    implementation(libs.cos)
    implementation("androidx.compose.runtime:runtime-livedata:1.8.2")

    // 基础 WorkManager 库
    implementation ("androidx.work:work-runtime:2.10.1")

// 如果使用 Kotlin 协程
    implementation ("androidx.work:work-runtime-ktx:2.10.1")

    implementation("com.google.accompanist:accompanist-permissions:0.37.0")


    // 仅使用 Compose 和 Material 3 主题
    implementation(libs.vico.compose)
    implementation(libs.vico.compose.m3)

    // 短信服务依赖
    // implementation(libs.aliyun.dysmsapi)  // 暂时注释：Maven仓库不可达
    // implementation(libs.aliyun.tea)
    // implementation(libs.aliyun.teaUtil)

    // ========== 测试依赖 ==========
    // 单元测试框架
    testImplementation("junit:junit:4.13.2")

    // Kotlin协程测试
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0")

    // Mock框架（Kotlin友好）
    testImplementation("io.mockk:mockk:1.13.9")

    // Android核心测试（InstantTaskExecutorRule）
    testImplementation("androidx.arch.core:core-testing:2.2.0")

    // Google Truth断言库
    testImplementation("com.google.truth:truth:1.1.5")

    // Room测试支持
    testImplementation("androidx.room:room-testing:2.7.0")

    // ========== Android测试（UI和集成）==========
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.8.0")
}
