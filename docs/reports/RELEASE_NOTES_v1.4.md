# v1.4 版本发布说明

## 📦 版本信息

- **版本号**: v1.4
- **发布日期**: 2026-03-23
- **构建版本**: 4

---

## 🐛 Bug 修复

### 1. 疲劳度算法修复

**问题**: 疲劳度在正常训练区间内不累积，始终显示0%

**修复文件**:
- `app/src/main/java/z/bike/AcsmFhsHeartRateAlgorithm.kt`
- `app/src/main/java/z/bike/AcsmFhsPowerAlgorithm.kt`

**修复内容**:
- 添加基础疲劳累积逻辑：每tick按心率强度比例增加
- 调整恢复速率：心率低于靶区时不再快速归零

```kotlin
// 新增：基础疲劳累积
val baseStressPerTick = hrRatio * currentMode.fhsFatigueSensitivity * 0.05
fatigueMetrics.exponentialCardiacStress += baseStressPerTick
```

### 2. 有效时长显示修复

**问题**: 历史记录和训练详情的有效时长显示错误（如"5366时40分"）

**修复文件**:
- `app/src/main/java/z/ui/screen/DetailSreen.kt`
- `app/src/main/java/z/ui/screen/HisScreen.kt`

**修复内容**:
- 后端返回的是毫秒数，需要除以1000转换为秒
- 显示格式统一为 MM:SS（如 "05:22"）

```kotlin
// 修复后
val totalSeconds = ms / 1000
val minutes = totalSeconds / 60
val seconds = totalSeconds % 60
return "%02d:%02d".format(minutes, seconds)
```

### 3. 训练详情返回按钮

**问题**: 训练详情页面没有返回按钮

**修复文件**:
- `app/src/main/java/z/ui/screen/DetailSreen.kt`

**修复内容**:
- 使用 Scaffold + TopAppBar 标准布局
- 添加返回箭头按钮

---

## ✨ 功能优化

### 1. 图表心率区间显示

**文件**: `app/src/main/java/z/ui/screen/WorkoutChart.kt`

**新增功能**:
- 添加心率上限虚线（红色，标注"上限 XXX"）
- 添加心率下限虚线（橙色，标注"下限 XXX"）
- 接收 targetHrLower 和 targetHrUpper 参数

```kotlin
fun WorkoutChart(
    hrList: List<Int>,
    powerList: List<Int>,
    resistanceList: List<Int>,
    cadenceList: List<Int>,
    targetHrLower: Int = 0,  // 新增
    targetHrUpper: Int = 0   // 新增
)
```

### 2. App 图标优化

**文件**:
- `app/src/main/res/drawable/ic_launcher_foreground.xml`
- `app/src/main/res/drawable/ic_launcher_background.xml`

**设计**:
- 深蓝渐变背景
- 自行车轮毂 + 心率波形组合
- 替换默认 Android 机器人图标

### 3. 主题配色优化

**文件**:
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values/themes.xml`

**新增颜色**:
- 品牌主色: `#1A237E`
- 品牌强调色: `#4CAF50`
- 状态栏配色统一

---

## 📊 ViewModel 修复

**文件**: `app/src/main/java/z/vm/TrainingAlgorithmViewModel.kt`

**修复内容**:
- 将 `updateTrainingStatus` 从异步改为同步
- 修复快照记录时疲劳度值为旧值的问题
- 功率模式使用 `algo.getFatigueLevel()` 替代 TSS

---

## 🔄 升级说明

1. 升级后请执行 **File → Sync Project with Gradle Files**
2. 如需查看新图标，请 **Build → Clean Project → Rebuild**
3. 首次升级可能需要清除 App 缓存

---

## 📝 已知问题

- 无

---

## 🙏 致谢

感谢反馈问题的用户，帮助我们改进产品质量。

---

**上一版本**: [v1.3](RELEASE_NOTES_v1.3.md)
