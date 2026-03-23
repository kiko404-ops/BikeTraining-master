# 项目优化工作计划

## 📅 创建时间
2025-03-16

## ✅ 第一阶段：清理和修复（已完成）

### 1.1 文档清理 ✅

**归档的文档**（移至 `docs/archive/`）：
- COMPILE_FIX_REPORT.md
- FINAL_EXECUTION_REPORT.md
- IMPLEMENTATION_COMPLETE_REPORT.md
- PARALLEL_AGENT_EXECUTION_REPORT.md
- PROJECT_SUMMARY.md
- RELEASE_NOTES_v1.1.md
- RELEASE_NOTES_v1.2.md

**删除的临时文件**：
- docs/logs/*.log （构建日志）

**效果**：
- 减少根目录文件数量
- 提高项目可维护性
- 保留必要的历史文档

### 1.2 代码清理 ✅

**删除的重复文件**：
- `com/uh/busy/ui/screen/ui/theme/` - 重复的主题目录
- `com/uh/busy/vm/ECGViewModel.kt` - 未使用的ViewModel
- `com/uh/busy/vm/LoginViewModel.kt` - 未使用的ViewModel
- `com/uh/busy/viewmodel/BLEDeviceViewModel.kt` - 未使用的ViewModel

**效果**：
- 消除代码重复
- 减少维护成本
- 提高代码清晰度

### 1.3 编译警告修复 ✅

**警告数量**：17个 → **0个**

**修复内容**：

| 警告类型 | 位置 | 修复方案 |
|---------|------|----------|
| **Icons.Filled.* 弃用** | DashboardScreen.kt | 改用 Icons.AutoMirrored.Filled.* |
| **CircularProgressIndicator 弃用** | DashboardScreen.kt | 改用lambda参数传递progress |
| **menuAnchor() 弃用** | TrainingSetupScreen.kt | 添加ExposedDropdownMenuAnchorType参数 |
| **BluetoothAdapter.getDefaultAdapter() 弃用** | 多处 | 创建Utils.getBluetoothAdapter()兼容新旧API |
| **fallbackToDestructiveMigration() 弃用** | XDatabase.kt | 改用fallbackToDestructiveMigrationOnDowngrade() |

**效果**：
- ✅ 编译零警告
- ✅ 代码兼容性提升（API 31+）
- ✅ 为未来升级铺平道路

---

## 🚀 第二阶段：核心优化（进行中）

### 2.1 优先级矩阵

根据CTO报告，按**风险-影响**评估优先级：

| 任务 | 风险 | 影响 | 优先级 | 预计工时 |
|------|------|------|--------|----------|
| **核心算法单元测试** | 🔴 极高 | 🔴 极高 | P0 | 3-5天 |
| **引入Repository层** | 🟠 高 | 🟡 中 | P1 | 2-3天 |
| **重构大类** | 🟡 中 | 🟠 高 | P1 | 3-4天 |
| **异常处理完善** | 🟠 高 | 🟡 中 | P2 | 2天 |
| **性能优化** | 🟢 低 | 🟡 中 | P3 | 2天 |

### 2.2 P0任务：核心算法单元测试

**目标文件**：
- `z/bike/RuleAlgorithmForBike.kt` - 心率控制算法（682行）
- `z/bike/AdaptiveBikeAlgorithm.kt` - 自适应算法（450行）

**测试场景**：

#### ✅ 安全机制测试
```kotlin
// 1. 心率异常保护
@Test
fun `心率超过最大心率95%时应立即降低阻力`()
@Test
fun `心率突然飙升至200时应触发紧急停止`()

// 2. 边界值测试
@Test
fun `心率在下限边界应正确调整阻力`()
@Test
fun `心率在上限边界应正确调整阻力`()
```

#### ✅ 算法准确性测试
```kotlin
// 1. PID控制器稳定性
@Test
fun `PID控制器不应产生持续振荡`()

// 2. 预测算法准确性
@Test
fun `预测误差应在可接受范围内（±5 bpm）`()

// 3. 阶段切换逻辑
@Test
fun `应正确识别APPROACH阶段`()
@Test
fun `应正确识别FINE_TUNE阶段`()
@Test
fun `应正确识别MAINTAIN阶段`()
```

#### ✅ 用户适应性测试
```kotlin
// 1. 响应延迟学习
@Test
fun `应记录用户心率响应延迟`()

// 2. 敏感度调整
@Test
fun `应根据用户响应调整敏感度`()

// 3. 体能水平识别
@Test
fun `应正确评估用户体能水平`()
```

**覆盖率目标**：
- 核心算法：≥90%
- 分支覆盖率：≥85%
- 行覆盖率：≥95%

### 2.3 P1任务：Repository层

**目标**：
- 抽象数据访问逻辑
- 提高可测试性
- 支持数据缓存策略

**设计**：
```kotlin
// Repository接口
interface TrainingRepository {
    suspend fun saveTraining(data: TrainingData)
    suspend fun getTrainingHistory(limit: Int): List<TrainingData>
    suspend fun uploadToCloud(data: TrainingData)
    fun getTrainingStream(): Flow<List<TrainingData>>
}

// 实现
class TrainingRepositoryImpl(
    private val localDataSource: TrainingLocalDataSource,
    private val remoteDataSource: TrainingRemoteDataSource
) : TrainingRepository
```

### 2.4 P1任务：重构大类

**目标文件**：
- `z/bike/BikeVM.kt` - 500+ 行，职责过重

**重构方案**：
```kotlin
// Before: 单一类包含所有逻辑
class BikeVM : ViewModel() { 500+行 }

// After: 拆分为多个职责清晰的组件
class BikeVM : ViewModel() {
    private val heartRateController = HeartRateController()
    private val dataRecorder = TrainingDataRecorder()
    private val connectionManager = BluetoothConnectionManager()
    private val uiStateMapper = TrainingUiStateMapper()
}
```

---

## 📋 第三阶段：质量提升（计划中）

### 3.1 异常处理完善

**当前状态**：部分异常处理不完整

**改进方向**：
```kotlin
// 添加统一异常处理
class Result<T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error<T>(val exception: Exception, val message: String) : Result<T>()
}

// 使用示例
fun connectDevice(device: BleDevice): Flow<Result<Unit>> = flow {
    try {
        bleService.connect(device)
        emit(Result.Success(Unit))
    } catch (e: BluetoothException) {
        emit(Result.Error(e, "蓝牙连接失败"))
        reportToAnalytics(e)
    }
}
```

### 3.2 性能优化

**优化目标**：

| 指标 | 当前值 | 目标值 |
|------|--------|--------|
| **应用启动时间** | 未知 | <2秒 |
| **APK大小** | 28MB | <25MB |
| **内存占用** | 未知 | <150MB |
| **帧率** | 未知 | ≥60fps |

**优化方向**：
1. 启用R8混淆（减小APK体积）
2. 延迟加载非关键模块
3. 优化Compose重组
4. 内存泄漏检查

### 3.3 CI/CD搭建

**目标**：自动化构建和测试流程

**工具选择**：
- GitHub Actions
- 自托管Runner（避免超时）

**流水线配置**：
```yaml
name: CI
on: [push, pull_request]
jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      - name: Run Tests
        run: |
          ./gradlew test
          ./gradlew lint
          ./gradlew detekt
```

---

## 📊 第四阶段：架构优化（规划中）

### 4.1 Clean Architecture

**当前架构**：
```
UI → ViewModel → Data
```

**目标架构**：
```
UI → ViewModel → UseCase → Repository → DataSource
```

**优势**：
- 业务逻辑独立
- 易于测试
- 可复用性强

### 4.2 依赖注入

**当前状态**：手动依赖注入

**目标**：使用Hilt
```kotlin
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideTrainingRepository(
        localDS: TrainingLocalDataSource,
        remoteDS: TrainingRemoteDataSource
    ): TrainingRepository = TrainingRepositoryImpl(localDS, remoteDS)
}
```

---

## 🎯 执行计划

### 时间线

| 阶段 | 任务 | 预计时间 | 状态 |
|------|------|----------|------|
| **第一阶段** | 清理和修复 | 1天 | ✅ 已完成 |
| **第二阶段** | 核心优化 | 2周 | 🔄 进行中 |
| **第三阶段** | 质量提升 | 1周 | ⏳ 计划中 |
| **第四阶段** | 架构优化 | 2周 | ⏳ 计划中 |

### 下周计划（Week 1）

**周一-周二**：
- [ ] 补充核心算法单元测试（RuleAlgorithmForBike）
- [ ] 创建测试数据和Mock对象

**周三-周四**：
- [ ] 完成PID控制器测试
- [ ] 完成预测算法测试
- [ ] 完成安全机制测试

**周五**：
- [ ] 代码审查
- [ ] 测试报告生成
- [ ] 部署到测试环境

### 第二周计划（Week 2）

**周一-周二**：
- [ ] 引入Repository层
- [ ] 重构BikeVM

**周三-周四**：
- [ ] 完善异常处理
- [ ] 性能优化

**周五**：
- [ ] 集成测试
- [ ] 文档更新
- [ ] 发布v1.4版本

---

## 📈 成功指标

### 技术指标

| 指标 | 当前值 | 目标值 | 测量方式 |
|------|--------|--------|----------|
| **测试覆盖率** | 0% | ≥70% | JaCoCo |
| **编译警告** | 0个 | 0个 | Gradle |
| **代码复杂度** | 高 | 中 | Detekt |
| **构建时间** | 4分钟 | <3分钟 | Gradle Profiler |

### 质量指标

| 指标 | 当前值 | 目标值 | 测量方式 |
|------|--------|--------|----------|
| **Crash率** | 未知 | <0.1% | Firebase Crashlytics |
| **用户反馈** | 未知 | <5个bug/版本 | Issue Tracker |
| **代码审查通过率** | 未知 | >90% | Pull Request |

---

## 🔧 工具和资源

### 开发工具

- **测试框架**：JUnit 4, MockK, Kotlin Coroutines Test
- **代码质量**：Detekt, Lint, ktlint
- **性能分析**：Android Profiler, LeakCanary
- **CI/CD**：GitHub Actions

### 参考文档

- [Kotlin测试指南](https://developer.android.com/training/testing/set-up-project)
- [Clean Architecture](https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html)
- [Android最佳实践](https://developer.android.com/quality)

---

## 💡 经验总结

### 已取得的成果

1. ✅ **项目清理完成** - 文档结构清晰，无冗余代码
2. ✅ **编译质量提升** - 零警告，代码现代化
3. ✅ **开发环境优化** - 工具配置完善

### 关键经验

1. **渐进式修复** - 逐步解决警告，避免大规模重构
2. **兼容性优先** - 使用Utils工具类封装API差异
3. **测试驱动** - 先写测试，再重构代码

### 待解决问题

1. ⚠️ **核心算法未测试** - 存在安全隐患
2. ⚠️ **Repository层缺失** - 数据访问耦合
3. ⚠️ **大类未拆分** - 可维护性差

---

**文档版本**: v1.0
**最后更新**: 2025-03-16
**维护人**: Development Team

下一步：开始P0任务 - 补充核心算法单元测试
