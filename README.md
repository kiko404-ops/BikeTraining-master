# BikeTraining - 智能骑行训练系统

基于 ACSM（美国运动医学会）/ FHS（佛明翰心脏研究） 算法的专业骑行训练监控应用，支持蓝牙心率带和智能功率车。

## 📱 功能特性

### 核心功能
- **心率控制训练** - 基于 Karvonen 心率储备(HRR)的智能调控
- **功率控制训练** - ACSM七区功率模型，支持FTP训练
- **疲劳度监控** - FHS心脏风险评估算法，多传感器融合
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
│   ├── bike/
│   │   ├── acsm/        # ACSM运动负荷计算器
│   │   ├── fhs/         # FHS心血管疲劳干预模型
│   │   ├── fatigue/     # 多传感器融合疲劳系统
│   │   ├── AcsmFhsHeartRateAlgorithm.kt  # 心率控制算法
│   │   ├── AcsmFhsPowerAlgorithm.kt      # 功率控制算法
│   │   └── OptimizedControllers.kt       # PID控制器
│   ├── ble/             # 蓝牙管理
│   ├── data/            # 数据模型、API、Room
│   ├── ui/
│   │   ├── screen/      # 页面组件
│   │   ├── component/   # 通用组件
│   │   └── router/      # 导航路由
│   └── vm/              # ViewModel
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

## 📊 算法架构

### 1. ACSM 运动负荷模型

#### Karvonen 心率储备公式
```
HRR = HRmax - HRrest
THR = HRrest + HRR × intensity
```

#### 心率→功率映射
```
Power = FTP × ftp_ratio × (1 - fatigue_factor)
FatigueFactor = 1 / (1 + α × fatigue²)
```

#### 功率区间 (基于FTP)
| Zone | FTP% | 用途 |
|------|------|------|
| Z1 恢复 | <55% | 主动恢复 |
| Z2 耐力 | 56-75% | 基础有氧 |
| Z3 甜区 | 88-93% | 性价比最高 |
| Z4 阈值 | 91-105% | 提升阈值 |
| Z5 VO2max | 106-120% | 提升最大摄氧量 |

### 2. FHS 心血管疲劳模型

#### 心脏应激累积公式
```
dStress/dt = HR_ratio^1.5 × S × exp(2.0 × HR_ratio) × Δt

其中：
HR_ratio = (HR - HRrest) / HRR
S = 模式敏感系数 (0.1-2.0)
```

#### 风险阶梯干预
| 风险 | 分数 | 干预 |
|------|------|------|
| LOW | 0-0.30 | 无操作 |
| MODERATE | 0.30-0.50 | 记录 |
| HIGH | 0.50-0.75 | 靶区×0.95，阻力×0.9 |
| CRITICAL | 0.75-0.85 | 靶区×0.85，阻力×0.7 |
| DANGER | >0.85 | 强制停止 |

#### HRR1 心肺功能评估
```
HRR1 = HR_peak - HR_after_1min

>12 bpm: 正常
8-12 bpm: 偏低
<4 bpm: 危险
```

### 3. 多传感器融合疲劳系统

#### 四维度独立评分
- **ECG疲劳** - HRV频域分析、ST段监测
- **心率疲劳** - 心率漂移、恢复速度、变时功能
- **功率疲劳** - 功率衰减率、效率指数
- **踏频疲劳** - 稳定性、左右对称性

#### 加权融合公式
```
TotalFatigue = w1×ECG + w2×HR + w3×Power + w4×Cadence

权重动态调整：
- 心电-心率一致时 w1↑
- 踏频-功率耦合时 w3↑
```

### 4. 自适应PID控制器

```
Output = Kp×error + Ki×∫error + Kd×d(error)/dt

疲劳自适应：
Kp' = Kp × (1 - fatigue × 0.6)
Ki' = Ki × (1 - fatigue × 0.4)
```

## 📝 更新日志

### v1.5 (2026-03-23)
**算法升级**
- ✅ 实现多传感器融合疲劳评估系统
- ✅ 实现ACSM运动负荷阶梯公式
- ✅ 实现FHS心血管疲劳干预模型
- ✅ 优化PID控制器（疲劳自适应）
- ✅ 连接训练设置参数到算法

**UI优化**
- ✅ 隐藏训练状态卡片
- ✅ 添加训练时长到达提醒弹窗
  - 到达预设时间弹出提醒
  - 用户可选择「继续训练」或「结束训练」
  - 小字提示：建议按运动处方时间训练

**Bug修复**
- ✅ 修复训练超时自动结束问题
- ✅ 修复训练超时弹窗重复显示
- ✅ 修复首次连接白屏问题（空值检查）

### v1.4 (2026-03-23)
- ✅ 修复疲劳度累积逻辑
- ✅ 修复历史记录有效时长显示
- ✅ 训练详情添加返回按钮
- ✅ 图表显示心率目标区间
- ✅ 优化App图标和主题配色

### v1.3
- 初始版本发布

## 📄 许可证

Copyright © 2026. All rights reserved.
