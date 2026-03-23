# 训练助手 App (Training Assistant)

一个基于心率控制的智能健身训练应用，专注于动感单车训练场景。

## 📱 项目简介

训练助手是一款Android应用，通过实时监测用户心率并智能调节健身车阻力，帮助用户安全高效地完成训练目标。

### 核心功能

- 🎯 **智能心率控制** - 基于PID控制算法的8区间心率调节
- 📊 **实时数据监控** - 心率、功率、踏频、阻力等多维度数据展示
- 💾 **训练数据管理** - 完整的训练记录和数据导出功能
- 📈 **疲劳度监控** - 实时计算训练疲劳度，防止过度训练
- 🔵 **蓝牙设备连接** - 支持心率带和智能健身车的蓝牙连接

## 🏗️ 技术栈

### 核心技术
- **语言**: Kotlin 2.1.21
- **UI框架**: Jetpack Compose + Material 3
- **架构**: MVVM (ViewModel + LiveData/StateFlow)
- **依赖注入**: 手动依赖注入（可迁移到Hilt）
- **数据库**: Room 2.7.0
- **网络**: Retrofit 2.11.0 + OkHttp 4.12.0
- **蓝牙**: FastBle 2.3.4
- **图表**: KoalaPlot 0.8.0 + Vico 2.1.3

### 架构组件
- **AndroidX Lifecycle** - 生命周期感知组件
- **AndroidX Navigation** - 导航组件
- **AndroidX Paging** - 分页库
- **Kotlin Coroutines** - 协程异步处理
- **Kotlin Flow** - 响应式数据流

## 📁 项目结构

```
trainApp/
├── app/                           # 应用模块
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/z/           # Kotlin源代码
│   │   │   │   ├── bike/         # 心率控制算法
│   │   │   │   ├── ble/          # 蓝牙管理
│   │   │   │   ├── data/         # 数据层
│   │   │   │   ├── ui/           # UI层
│   │   │   │   └── vm/           # ViewModel层
│   │   │   ├── res/              # 资源文件
│   │   │   └── AndroidManifest.xml
│   │   └── test/                 # 单元测试
│   └── build.gradle.kts          # 应用级构建配置
├── docs/                          # 项目文档
│   ├── guides/                   # 指南文档
│   ├── reports/                  # 报告文档
│   └── logs/                     # 构建日志
├── gradle/                        # Gradle配置
├── build.gradle.kts              # 项目级构建配置
├── settings.gradle.kts           # Gradle设置
└── README.md                     # 项目说明（本文件）
```

## 🚀 快速开始

### 环境要求

- **JDK**: 11+
- **Android Studio**: Hedgehog (2023.1.1) 或更高版本
- **Android SDK**: API Level 35 (compileSdk)
- **Gradle**: 8.9.0
- **Kotlin**: 2.1.21

### 克隆项目

```bash
git clone <repository-url>
cd trainApp
```

### 构建项目

```bash
# 清理构建缓存
./gradlew clean

# 同步依赖
./gradlew --refresh-dependencies

# 构建Debug版本
./gradlew assembleDebug
```

### 运行测试

```bash
# 运行所有测试
./gradlew test

# 运行特定测试
./gradlew test --tests "z.bike.*"
```

## 📖 文档导航

### 用户文档
- [用户使用手册](docs/guides/USER_MANUAL.md) - 应用使用指南
- [算法原理说明](docs/guides/ALGORITHM_ANALYSIS.md) - 心率控制算法详解

### 开发文档
- [快速开发指南](docs/guides/QUICK_START_GUIDE.md) - 开发环境搭建
- [架构设计文档](docs/guides/ARCHITECTURE.md) - 系统架构说明
- [API接口文档](docs/guides/API.md) - API接口定义

### 报告文档
- [项目诊断报告](docs/reports/PROJECT_DIAGNOSTIC_REPORT.md) - 技术评估
- [构建状态报告](docs/reports/BUILD_STATUS_REPORT.md) - 构建信息
- [版本发布说明](docs/reports/RELEASE_NOTES_v1.3.md) - 最新版本更新

## 🎯 开发规范

### 代码规范

- 遵循 [Kotlin编码规范](https://kotlinlang.org/docs/coding-conventions.html)
- 使用4空格缩进
- 类名使用大驼峰命名法
- 方法名和变量名使用小驼峰命名法
- 常量使用全大写下划线分隔

### Git规范

- 分支命名: `feature/功能描述`, `fix/问题描述`
- 提交信息: `type(scope): description`
  - type: `feat`, `fix`, `docs`, `style`, `refactor`, `test`, `chore`
  - 示例: `feat(algorithm): 添加心率预测功能`

### 测试规范

- 核心算法测试覆盖率 ≥ 90%
- 整体代码测试覆盖率 ≥ 70%
- 每个功能单元测试不少于3个测试用例

## 🐛 问题反馈

如遇到问题，请通过以下方式反馈：

- 提交 [Issue](<issue-tracker-url>)
- 发送邮件至: support@example.com

## 📄 许可证

Copyright © 2025. All rights reserved.

## 🙏 致谢

感谢所有为这个项目做出贡献的开发者。

---

**当前版本**: v1.3
**最后更新**: 2025-02-10
**维护团队**: Development Team
