# ====================================
# 项目特定ProGuard规则
# ====================================

# 保持所有继承自特定类的类不被混淆
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider
-keep public class * extends androidx.fragment.app.Fragment
-keep public class * extends androidx.compose.ui.AndroidView

# ====================================
# Retrofit
# ====================================
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepattributes Signature
-keepattributes Exceptions
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# ====================================
# OkHttp
# ====================================
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }
-keep interface okhttp3.** { *; }

# ====================================
# Gson
# ====================================
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# 应用中使用的Gson可序列化/反序列化的类
-keep class com.google.gson.examples.android.model.** { <fields>; }
-keep class z.data.** { *; }
-keep class z.bike.** { *; }
-keep class z.ble.** { *; }

# ====================================
# Room
# ====================================
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# ====================================
# Jetpack Compose
# ====================================
-keep class androidx.compose.** { *; }
-keep interface androidx.compose.** { *; }

# 保留Compose使用的Kotlin元数据
-keepattributes KotlinMetadata
-keepattributes *Annotation*

# ====================================
# Coroutines
# ====================================
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn kotlinx.coroutines.**

# ====================================
# FastBle (蓝牙库)
# ====================================
-dontwarn com.clj.**
-keep class com.clj.** { *; }

# ====================================
# 腾讯云COS
# ====================================
-dontwarn com.tencent.**
-keep class com.tencent.** { *; }

# ====================================
# MPAndroidChart
# ====================================
-dontwarn com.github.mikephil.charting.**
-keep class com.github.mikephil.charting.** { *; }

# ====================================
# Vico
# ====================================
-dontwarn com.patrykandpatrick.**
-keep class com.patrykandpatrick.vico.** { *; }

# ====================================
# KoalaPlot
# ====================================
-dontwarn io.github.koalaplot.**
-keep class io.github.koalaplot.** { *; }

# ====================================
# WorkManager
# ====================================
-dontwarn androidx.work.**
-keep class androidx.work.** { *; }

# ====================================
# 保留源文件名和行号（用于调试）
# ====================================
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# ====================================
# 移除日志
# ====================================
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
