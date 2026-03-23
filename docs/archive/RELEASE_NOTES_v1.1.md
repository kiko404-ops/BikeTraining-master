# v1.1 版本发布说明

## 📦 版本信息

- **版本号**: v1.1
- **发布日期**: 2025-02-10
- **构建版本**: 1

---

## ✨ 第一阶段完成内容

### 1. 🔒 短信验证码登录系统

#### 新增文件
- `app/src/main/java/z/data/net/SmsService.kt` - 阿里云短信服务封装
- `app/src/main/java/z/vm/LoginViewModel.kt` - 登录ViewModel
- `app/src/main/java/z/ui/screen/LoginScreen.kt` - 新登录界面（已重写）

#### 修改文件
- `gradle/libs.versions.toml` - 添加短信服务依赖
- `app/build.gradle.kts` - 添加依赖和BuildConfig配置
- `app/proguard-rules.pro` - 添加ProGuard混淆规则

#### ⚙️ 配置说明

在使用前，需要配置阿里云短信服务：

**步骤1**: 修改 `SmsService.kt` 中的配置

```kotlin
companion object {
    private const val SIGN_NAME = "联和健康"        // 修改为你的短信签名
    private const val TEMPLATE_CODE = "SMS_123456789"  // 修改为你的模板CODE
    private const val ACCESS_KEY_ID = "your_access_key_id"       // 替换为实际的AccessKey
    private const val ACCESS_KEY_SECRET = "your_access_key_secret" // 替换为实际的Secret
}
```

**步骤2**: 在阿里云控制台申请短信签名和模板

**步骤3**: 测试验证码发送功能

---

### 2. 🔵 蓝牙断开处理和自动重连

#### 新增文件
- `app/src/main/java/z/ble/ConnectionState.kt` - 蓝牙连接状态管理

#### 修改文件
- `app/src/main/java/z/bike/BikeVM.kt` - 添加连接状态管理和自动重连逻辑
- `app/src/main/java/z/ui/screen/TrainingMonitorScreen.kt` - 添加连接状态UI和断开提示

#### 🎯 功能说明

- **自动重连**: 蓝牙断开后自动尝试重连，最多3次
- **状态提示**: 实时显示连接状态和重连进度
- **手动重连**: 用户可手动触发重连
- **错误处理**: 完善的异常处理和用户提示

---

### 3. 💾 数据保护机制

#### 新增文件
- `app/src/main/java/z/data/room/entity/TempTrainData.kt` - 临时训练数据实体
- `app/src/main/java/z/data/room/dao/TempTrainDataDao.kt` - 临时数据DAO

#### 修改文件
- `app/src/main/java/z/data/room/database/XDatabase.kt` - 数据库升级到v3，添加临时数据表
- `app/src/main/java/z/bike/BikeVM.kt` - 添加定时保存和异常恢复逻辑

#### 🛡️ 功能说明

- **定时保存**: 每30秒自动保存训练数据到本地数据库
- **异常恢复**: 训练中断后可恢复最近的训练数据
- **数据清理**: 自动清理超过24小时的临时数据

---

### 4. 🔐 ProGuard代码混淆

#### 修改文件
- `app/build.gradle.kts` - 启用混淆和资源压缩
- `app/proguard-rules.pro` - 添加完整的混淆规则

#### 📦 混淆配置

```kotlin
buildTypes {
    release {
        isMinifyEnabled = true      // 启用混淆
        isShrinkResources = true   // 启用资源压缩
    }
}
```

---

## 🚀 如何构建

### Debug版本
```bash
./gradlew assembleDebug
```

### Release版本
```bash
./gradlew assembleRelease
```

**注意**: Release版本会启用代码混淆和资源压缩，APK体积更小。

---

## 📋 待办事项 (第二阶段)

- [ ] 新用户引导流程
- [ ] 训练参数智能推荐
- [ ] 设备自定义命名
- [ ] 训练语音提醒
- [ ] UI视觉优化
- [ ] 加载状态优化

---

## ⚠️ 重要提示

1. **短信服务配置**: 必须配置阿里云短信服务才能正常使用验证码登录
2. **数据库迁移**: 从旧版本升级会清空数据库，请注意备份
3. **测试建议**: 在发布前充分测试蓝牙重连和数据保存功能

---

## 🐛 已知问题

- 数据恢复功能待完善（TODO标记）
- 短信服务在开发环境可能失败（需要实际AccessKey）

---

## 📞 技术支持

如有问题，请联系开发团队。
