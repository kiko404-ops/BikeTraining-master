# 开发环境快速设置指南

## 📋 概述

本指南将帮助您快速搭建训练助手App的开发环境。

## ✅ 已完成的配置

### 1. 项目结构整理

```
trainApp/
├── docs/                      # 所有项目文档
│   ├── guides/               # 指南文档
│   │   ├── USER_MANUAL.md
│   │   ├── ALGORITHM_ANALYSIS.md
│   │   ├── QUICK_START_GUIDE.md
│   │   ├── DEVELOPMENT_GUIDE.md
│   │   └── SETUP_GUIDE.md     # 本文件
│   ├── reports/              # 报告文档
│   │   ├── PROJECT_DIAGNOSTIC_REPORT.md
│   │   ├── BUILD_STATUS_REPORT.md
│   │   ├── COMPILE_FIX_REPORT.md
│   │   └── RELEASE_NOTES_v1.x.md
│   └── logs/                 # 构建日志
├── scripts/                  # 开发辅助脚本
│   ├── dev.sh               # Linux/Mac脚本
│   └── dev.bat              # Windows脚本
├── config/                   # 配置文件
│   └── detekt/              # Detekt代码检查配置
├── app/                      # 应用主模块
├── README.md                 # 项目说明
├── .editorconfig            # 代码风格配置
└── .gitignore               # Git忽略配置
```

### 2. Gradle依赖配置

- ✅ 修复Vico版本：从alpha改为稳定版 (2.1.3)
- ✅ Compose BOM版本：2024.02.01 (稳定版)
- ✅ Kotlin版本：2.1.21
- ✅ AGP版本：8.9.0

### 3. 开发工具配置

- ✅ `.editorconfig` - 代码风格统一
- ✅ `config/detekt/detekt.yml` - Kotlin代码质量检查
- ✅ 更新的`.gitignore` - 完善的忽略规则
- ✅ 开发辅助脚本 - 快速执行常见任务

### 4. 项目文档

- ✅ `README.md` - 项目说明和快速开始
- ✅ `docs/guides/DEVELOPMENT_GUIDE.md` - 完整的开发规范
- ✅ `docs/guides/SETUP_GUIDE.md` - 本文件

## 🚀 快速开始

### 环境要求

| 工具 | 最低版本 | 推荐版本 |
|------|---------|---------|
| **JDK** | 11 | 17 |
| **Android Studio** | Hedgehog (2023.1.1) | Iguana (2023.2.1) 或更新 |
| **Gradle** | 8.9 | 8.9 |
| **Kotlin** | 2.1.21 | 2.1.21 |

### 安装步骤

#### 1. 克隆项目（如果还没有）

```bash
git clone <repository-url>
cd trainApp
```

#### 2. 打开Android Studio

```
File → Open → 选择 trainApp 目录
```

等待Gradle同步完成（首次可能需要几分钟）

#### 3. 配置Gradle

Android Studio会自动检测Gradle配置，如果提示，选择使用Gradle Wrapper：

```
File → Settings → Build, Execution, Deployment → Build Tools → Gradle
→ Gradle JDK: 选择 JDK 11 或更高
→ Use Gradle from: gradle-wrapper.properties
```

#### 4. 同步项目

```bash
# 使用脚本同步（推荐）
./gradlew --refresh-dependencies

# 或在Android Studio中
点击 "Sync Project with Gradle Files" 按钮
```

#### 5. 构建项目

```bash
# 使用脚本构建
./scripts/dev.sh build      # Linux/Mac
.\scripts\dev.bat build     # Windows

# 或直接使用Gradle
./gradlew assembleDebug
```

## 📝 开发工作流

### 日常开发

#### 1. 创建功能分支

```bash
git checkout develop
git checkout -b feature/your-feature-name
```

#### 2. 开发和测试

```bash
# 构建项目
./scripts/dev.sh build

# 运行测试
./scripts/dev.sh test

# 代码检查
./scripts/dev.sh lint
./scripts/dev.sh detekt
```

#### 3. 提交代码

```bash
git add .
git commit -m "feat(scope): 描述你的改动"
git push origin feature/your-feature-name
```

#### 4. 创建Pull Request

在GitHub/GitLab上创建PR到`develop`分支

### 快速命令参考

```bash
# 清理构建
./scripts/dev.sh clean

# 完整构建（清理+构建+测试）
./scripts/dev.sh full

# 安装到设备
./scripts/dev.sh install-debug

# Release构建
./scripts/dev.sh release
```

## 🔧 配置说明

### 代码风格

项目使用`.editorconfig`统一代码风格：

- 缩进：4个空格
- 最大行长度：120字符
- 文件编码：UTF-8
- 行尾符：LF

Android Studio会自动识别并应用这些设置。

### 代码质量检查

#### Detekt（Kotlin代码质量）

```bash
# 运行检查
./gradlew detekt

# 查看报告
open app/build/reports/detekt/detekt.html
```

配置文件：`config/detekt/detekt.yml`

#### Lint（Android代码检查）

```bash
# 运行检查
./gradlew lint

# 查看报告
open app/build/reports/lint-results.html
```

### 测试

```bash
# 运行所有测试
./gradlew test

# 运行特定包的测试
./gradlew test --tests "z.bike.*"

# 查看测试报告
open app/build/reports/tests/testDebugUnitTest/index.html
```

## 📱 运行应用

### 在模拟器中运行

1. 在Android Studio中创建虚拟设备（AVD）
2. 点击运行按钮（绿色三角形）
3. 选择目标设备并等待安装

### 在真机上运行

1. 启用开发者选项和USB调试
2. 连接设备到电脑
3. 运行安装命令：

```bash
./scripts/dev.sh install-debug
```

或在Android Studio中直接点击运行按钮

## 🐛 常见问题

### 问题1：Gradle同步失败

**解决方案**：

```bash
# 清理缓存
./gradlew clean

# 删除.gradle目录
rm -rf .gradle

# 重新同步
./gradlew --refresh-dependencies
```

### 问题2：依赖下载缓慢

**解决方案**：

已在`settings.gradle.kts`中配置阿里云镜像：

```kotlin
maven { setUrl("https://maven.aliyun.com/repository/central") }
maven { setUrl("https://maven.aliyun.com/repository/google") }
maven { setUrl("https://maven.aliyun.com/repository/public") }
```

如果仍然缓慢，可以配置代理：

```bash
# gradle.properties
systemProp.http.proxyHost=your-proxy-host
systemProp.http.proxyPort=your-proxy-port
systemProp.https.proxyHost=your-proxy-host
systemProp.https.proxyPort=your-proxy-port
```

### 问题3：编译错误

**解决方案**：

```bash
# 清理并重新构建
./scripts/dev.sh clean
./scripts/dev.sh build

# 查看详细错误信息
./gradlew assembleDebug --stacktrace
```

### 问题4：蓝牙权限问题

**解决方案**：

确保在`AndroidManifest.xml`中已声明所有必要的权限：

```xml
<uses-permission android:name="android.permission.BLUETOOTH_SCAN"/>
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT"/>
```

运行时需要动态请求权限（已在代码中实现）。

## 📚 更多资源

### 文档

- [用户使用手册](docs/guides/USER_MANUAL.md)
- [算法原理说明](docs/guides/ALGORITHM_ANALYSIS.md)
- [开发规范指南](docs/guides/DEVELOPMENT_GUIDE.md)
- [项目诊断报告](docs/reports/PROJECT_DIAGNOSTIC_REPORT.md)

### 在线资源

- [Kotlin官方文档](https://kotlinlang.org/docs/home.html)
- [Jetpack Compose文档](https://developer.android.com/jetpack/compose)
- [Android开发指南](https://developer.android.com/guide)
- [Gradle文档](https://docs.gradle.org/)

## ✅ 验证清单

开发环境设置完成后，请验证以下项目：

- [ ] Android Studio能正常打开项目
- [ ] Gradle同步成功，无错误
- [ ] 项目能够成功构建（assembleDebug）
- [ ] 能够运行测试（./gradlew test）
- [ ] Detekt检查能正常运行
- [ ] Lint检查能正常运行
- [ ] 应用能在模拟器或真机上运行

## 🎯 下一步

开发环境设置完成后，您可以：

1. **熟悉项目结构** - 阅读README.md和架构文档
2. **运行应用** - 在设备上体验功能
3. **查看代码** - 从核心算法开始了解
4. **修复Bug** - 从Issue中挑选简单的Bug开始
5. **添加功能** - 参考开发规范提交PR

## 💡 提示

- 定期运行`./scripts/dev.sh full`确保代码质量
- 提交代码前确保所有测试通过
- 遵循[开发规范指南](DEVELOPMENT_GUIDE.md)
- 遇到问题查看[常见问题](#-常见问题)或询问团队

---

**环境配置完成后，祝您开发愉快！** 🚀

如有问题，请联系团队或提交Issue。
