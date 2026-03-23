# BikeTraining - 智能骑行训练系统

基于 ACSM/ACSM-FHS 算法的专业骑行训练监控应用，支持蓝牙心率带和智能功率车。

## 📱 功能特性

### 核心功能
- **心率控制训练** - 基于心率储备(HRR)的8区间智能调控
- **功率控制训练** - ACSM七区功率模型，支持FTP训练
- **疲劳度监控** - FHS心脏风险评估算法，实时监测训练负荷
- **双模式监控** - 心率+功率联合控制
- **蓝牙连接** - 支持 BLE 心率带和智能健身车

### 数据分析
- **实时图表** - 心率、功率、踏频、阻力多维展示
- **心率区间** - 目标区间高亮显示（上限/下限虚线）
- **训练历史** - 完整训练记录和趋势分析
- **有效时长** - 心率在目标区间内的累计时间

## 🛠 技术栈

| 组件 | 技术 |
|------|------|
| 语言 | Kotlin |
| UI | Jetpack Compose + Material 3 |
| 架构 | MVVM |
| 网络 | Retrofit + OkHttp |
| 蓝牙 | FastBle |
| 图表 | MPAndroidChart |
| 数据库 | Room |

## 📁 项目结构

```
app/src/main/java/
├── z/
│   ├── bike/          # 训练算法（心率/功率/FHS）
│   ├── ble/           # 蓝牙管理
│   ├── data/          # 数据模型、API、Room
│   ├── ui/
│   │   ├── screen/    # 页面组件
│   │   ├── component/ # 通用组件
│   │   └── router/    # 导航路由
│   └── vm/            # ViewModel
```

## 🚀 快速开始

### 环境要求
- Android Studio Hedgehog+
- JDK 11+
- Android SDK 35

### 构建运行
```bash
# 克隆项目
git clone https://github.com/zdjyn/BikeTraining.git

# 使用 Android Studio 打开项目
# 点击 Build > Make Project
# 点击 Run > Run 'app'
```

## 📊 算法说明

### 心率控制算法 (AcsmFhsHeartRateAlgorithm)
- 基于 ACSM 运动处方指南
- FHS 心脏风险评估模型
- 指数级疲劳累积计算
- 实时风险干预机制

### 功率控制算法 (AcsmFhsPowerAlgorithm)
- Coggan 功率训练七大区间
- FTP 百分比目标设定
- NP/TSS 训练负荷计算
- 自适应阻力学习模型

## 📝 更新日志

### v1.4 (2026-03-23)
- ✅ 修复疲劳度累积逻辑（基础疲劳+超载突增）
- ✅ 修复历史记录有效时长显示（毫秒转 MM:SS）
- ✅ 训练详情添加返回按钮
- ✅ 图表显示心率目标区间
- ✅ 优化 App 图标和主题配色

### v1.3
- 初始版本发布

## 📄 许可证

Copyright © 2026. All rights reserved.
