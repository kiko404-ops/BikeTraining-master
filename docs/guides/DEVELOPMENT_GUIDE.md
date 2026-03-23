# 开发规范指南

## 📋 目录

1. [环境配置](#环境配置)
2. [代码规范](#代码规范)
3. [Git工作流](#git工作流)
4. [测试规范](#测试规范)
5. [代码审查](#代码审查)
6. [发布流程](#发布流程)

---

## 环境配置

### 开发工具

| 工具 | 版本要求 | 用途 |
|------|---------|------|
| **Android Studio** | Hedgehog (2023.1.1)+ | IDE |
| **JDK** | 11+ | Java开发工具包 |
| **Git** | 2.30+ | 版本控制 |
| **Gradle** | 8.9.0 | 构建工具 |

### IDE配置

#### 1. 代码风格配置

```kotlin
// .editorconfig (项目根目录)
[*.{kt,kts}]
indent_size = 4
continuation_indent_size = 4
max_line_length = 120
```

#### 2. 推荐插件

- **Kotlin** - Kotlin语言支持
- **.gitignore** - Git忽略文件生成
- **Detekt** - Kotlin代码质量检查
- **SonarLint** - 代码质量分析

#### 3. 构建变体

```bash
# Debug版本 - 开发调试
./gradlew assembleDebug

# Release版本 - 生产发布
./gradlew assembleRelease
```

---

## 代码规范

### Kotlin编码规范

#### 1. 命名规范

```kotlin
// ✅ 类名：大驼峰
class TrainingMonitorViewModel
class HeartRateController

// ✅ 函数名：小驼峰
fun calculateHeartRate()
fun connectToDevice()

// ✅ 变量名：小驼峰
val heartRate: Int
val targetPower: Double

// ✅ 常量：全大写下划线分隔
const val MAX_RESISTANCE = 32
const val MIN_ADJUST_INTERVAL = 5L

// ❌ 避免使用
val HR // 缩写
val data1 // 无意义的数字
val temp // 太通用的名称
```

#### 2. 文件组织

```kotlin
// 1. 文件头注释（可选）
/**
 * 心率控制算法
 *
 * @Author 作者名
 * @Email 邮箱
 * @Date 日期
 * @Description 描述
 */

// 2. 包声明
package z.bike

// 3. 导入语句（按字母顺序）
import android.util.Log
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.delay
import z.data.TrainingData

// 4. 类/接口声明
class HeartRateController {
    // 5. 类成员
    // 5.1 属性
    private val heartRateHistory = mutableListOf<Int>()

    // 5.2 初始化块
    init {
        Log.d(TAG, "HeartRateController initialized")
    }

    // 5.3 次要构造函数（如果有）

    // 5.4 方法（按public, internal, protected, private顺序）
    fun processHeartRate(input: Int): Int { }

    private fun calculateTrend(): Double { }

    // 5.5 伴生对象
    companion object {
        private const val TAG = "HeartRateController"
    }
}
```

#### 3. 注释规范

```kotlin
/**
 * 计算心率趋势
 *
 * 使用加权线性回归算法预测未来60秒的心率变化
 *
 * @param history 心率历史数据，格式为 (时间戳, 心率值)
 * @return 预测的心率趋势值，单位：bpm/分钟
 *
 * @throws IllegalArgumentException 如果历史数据少于3个点
 *
 * 示例：
 * ```
 * val trend = calculateHrTrend(listOf(0L to 120, 60L to 125, 120L to 130))
 * println(trend) // 输出: 5.0
 * ```
 */
fun calculateHrTrend(history: List<Pair<Long, Int>>): Double {
    require(history.size >= 3) { "至少需要3个历史数据点" }
    // 实现逻辑...
}
```

#### 4. 异常处理

```kotlin
// ✅ 使用try-catch处理已知异常
fun connectToDevice(device: BleDevice): Boolean {
    return try {
        bleService.connect(device)
        true
    } catch (e: BluetoothException) {
        Log.e(TAG, "连接失败: ${e.message}", e)
        false
    }
}

// ✅ 使用Result封装可能失败的操作
fun saveTrainingData(data: TrainingData): Result<Unit> {
    return try {
        repository.save(data)
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

// ❌ 避免捕获通用Exception
// fun process() {
//     try { ... } catch (e: Exception) { } // 不推荐
// }
```

#### 5. 协程使用

```kotlin
// ✅ ViewModel中使用viewModelScope
class BikeVM : ViewModel() {
    fun startTraining() {
        viewModelScope.launch {
            // 自动在ViewModel清除时取消
            trainingService.start()
        }
    }
}

// ✅ 使用适当的Dispatcher
withContext(Dispatchers.IO) {
    // IO密集型操作
    repository.saveData(data)
}

withContext(Dispatchers.Default) {
    // CPU密集型操作
    algorithm.calculate()
}

// ✅ 正确处理Flow
val heartRateFlow: StateFlow<Int> = heartRateController
    .heartRate
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )
```

---

## Git工作流

### 分支策略

```
master (主分支)
  ├── develop (开发分支)
  │   ├── feature/xxx (功能分支)
  │   ├── fix/xxx (修复分支)
  │   └── release/x.x (发布分支)
  └── hotfix/xxx (紧急修复分支)
```

### 分支命名

| 类型 | 命名格式 | 示例 |
|------|---------|------|
| **功能** | `feature/功能描述` | `feature/heart-rate-prediction` |
| **修复** | `fix/问题描述` | `fix/bluetooth-connection-crash` |
| **发布** | `release/版本号` | `release/v1.4` |
| **热修复** | `hotfix/问题描述` | `hotfix/critical-safety-issue` |

### 提交信息规范

#### 格式

```
<type>(<scope>): <subject>

<body>

<footer>
```

#### Type类型

| Type | 说明 | 示例 |
|------|------|------|
| **feat** | 新功能 | `feat(algorithm): 添加心率预测功能` |
| **fix** | Bug修复 | `fix(ble): 修复蓝牙连接超时问题` |
| **docs** | 文档更新 | `docs(readme): 更新环境配置说明` |
| **style** | 代码格式调整 | `style(ui): 统一Compose组件命名` |
| **refactor** | 重构 | `refactor(vm): 拆分BikeVM职责` |
| **test** | 测试相关 | `test(algorithm): 补充PID测试用例` |
| **chore** | 构建工具等 | `chore(gradle): 升级Kotlin版本` |

#### 示例

```bash
# 简单提交
git commit -m "feat(algorithm): 添加心率趋势预测"

# 详细提交
git commit -m "fix(ble): 修复蓝牙重连后数据丢失问题

问题描述：
蓝牙设备断开重连后，之前连接的心率带数据无法接收

修复方案：
1. 添加连接状态监听
2. 重连时重新注册数据监听器
3. 清空旧连接的缓存数据

影响范围：
- z.ble.BleConnectionManager
- z.bike.BikeVM

Fixes #123"
```

### 工作流程

#### 1. 开发新功能

```bash
# 1. 从develop创建功能分支
git checkout develop
git pull origin develop
git checkout -b feature/new-feature

# 2. 开发并提交
git add .
git commit -m "feat: 添加新功能"

# 3. 推送到远程
git push origin feature/new-feature

# 4. 创建Pull Request到develop
# 5. 代码审查通过后合并
# 6. 删除功能分支
git branch -d feature/new-feature
```

#### 2. 修复Bug

```bash
# 1. 从master创建hotfix分支
git checkout master
git pull origin master
git checkout -b hotfix/critical-bug

# 2. 修复并测试
# 3. 合并到master和develop
git checkout master
git merge hotfix/critical-bug
git checkout develop
git merge hotfix/critical-bug

# 4. 打标签
git tag -a v1.3.1 -m "修复紧急Bug"
```

---

## 测试规范

### 测试金字塔

```
        /\
       /  \    E2E Tests (5%)
      /----\
     /      \  Integration Tests (15%)
    /--------\
   /          \ Unit Tests (80%)
  /____________\
```

### 单元测试

#### 1. 测试命名

```kotlin
class RuleAlgorithmForBikeTest {

    // ✅ 清晰的测试名称
    @Test
    fun `心率超过上限时应降低阻力`() { }

    @Test
    fun `心率在目标区间内时应维持当前阻力`() { }

    @Test
    fun `预测算法误差应该在可接受范围内`() { }

    // ❌ 不清晰的测试名称
    @Test
    fun test1() { }
}
```

#### 2. 测试结构（Given-When-Then）

```kotlin
@Test
fun `心率异常上升时应触发紧急降低机制`() {
    // Given (准备)
    val algorithm = RuleAlgorithmForBike()
    algorithm.setHeartRateSigns(maxHr = 180, targetHrLower = 120, targetHrUpper = 150)
    val initialResistance = 15

    // When (执行)
    val adjustment = algorithm.processHr(
        duration = 60,
        hr = 175,  // 超过上限
        resistance = initialResistance
    )

    // Then (验证)
    assertTrue(adjustment < 0, "应该降低阻力")
    assertEquals(-5, adjustment, "应该立即降低5级阻力")
}
```

#### 3. Mock使用

```kotlin
@Test
fun `蓝牙断开时应显示错误提示`() {
    // Given
    val mockBleService = mockk<BleService>()
    val viewModel = BikeVM(mockBleService)
    every { mockBleService.connect(any()) } throws BluetoothException("连接失败")

    // When
    viewModel.connect(testDevice)

    // Then
    verify { mockBleService.connect(testDevice) }
    assertEquals(ConnectionState.Disconnected, viewModel.connectionState.value)
}
```

### 测试覆盖率要求

| 模块 | 目标覆盖率 | 说明 |
|------|-----------|------|
| **核心算法** | ≥90% | 心率控制算法必须充分测试 |
| **ViewModel** | ≥80% | 状态管理和业务逻辑 |
| **Repository** | ≥70% | 数据访问层 |
| **UI层** | ≥40% | Compose UI测试（可选） |
| **整体** | ≥70% | 项目整体覆盖率 |

---

## 代码审查

### 审查清单

#### 功能性
- [ ] 代码实现了预期功能
- [ ] 边界情况已处理
- [ ] 错误处理完善
- [ ] 没有明显的Bug

#### 代码质量
- [ ] 遵循编码规范
- [ ] 命名清晰有意义
- [ ] 代码可读性好
- [ ] 没有冗余代码
- [ ] 复杂度合理

#### 测试
- [ ] 有充分的单元测试
- [ ] 测试覆盖率达标
- [ ] 测试用例有效

#### 文档
- [ ] 公开API有KDoc注释
- [ ] 复杂逻辑有解释说明
- [ ] 必要时更新了相关文档

### 审查流程

1. **创建Pull Request**
   - 清晰描述改动内容
   - 关联相关Issue
   - 添加截图（如涉及UI）

2. **自动检查**
   - CI构建通过
   - 测试全部通过
   - 代码质量检查通过

3. **人工审查**
   - 至少1人审查批准
   - 所有审查意见被处理

4. **合并**
   - 使用Squash and Merge
   - 删除功能分支

---

## 发布流程

### 版本号规范

遵循 [语义化版本](https://semver.org/lang/zh-CN/)：

```
MAJOR.MINOR.PATCH

例如：1.3.0
- MAJOR (1): 不兼容的API修改
- MINOR (3): 向下兼容的功能性新增
- PATCH (0): 向下兼容的问题修正
```

### 发布步骤

#### 1. 准备发布

```bash
# 1. 更新版本号
# gradle/libs.versions.toml
versionCode = 4
versionName = "1.4.0"

# 2. 更新CHANGELOG
# CHANGELOG.md
## [1.4.0] - 2025-03-01
### Added
- 添加心率预测功能
- 支持自定义训练计划

### Fixed
- 修复蓝牙重连问题
- 修复数据导出崩溃

### Changed
- 优化算法响应速度
```

#### 2. 创建发布分支

```bash
git checkout develop
git checkout -b release/v1.4.0
```

#### 3. 测试验证

```bash
# 运行所有测试
./gradlew test

# 构建Release版本
./gradlew assembleRelease

# 安装测试
adb install app/build/outputs/apk/release/app-release.apk
```

#### 4. 合并与打标签

```bash
# 合并到master
git checkout master
git merge release/v1.4.0

# 打标签
git tag -a v1.4.0 -m "Release v1.4.0: 添加心率预测功能"

# 推送
git push origin master --tags
```

#### 5. 发布

```bash
# 构建并上传到应用商店
./gradlew bundleRelease

# 创建GitHub Release
# - 上传APK文件
# - 发布更新说明
```

---

## 工具和资源

### 代码检查工具

```bash
# Detekt - Kotlin代码质量检查
./gradlew detekt

# Lint - Android代码检查
./gradlew lint

# 测试覆盖率
./gradlew test createDebugCoverageReport
```

### 推荐阅读

- [Kotlin官方编码规范](https://kotlinlang.org/docs/coding-conventions.html)
- [Android开发最佳实践](https://developer.android.com/quality)
- [Effective Java](https://www.oreilly.com/library/view/effective-java/9780134686097/)
- [Clean Code](https://www.oreilly.com/library/view/clean-code-a/9780136083238/)

---

**文档版本**: v1.0
**最后更新**: 2025-02-10
**维护人**: Development Team
