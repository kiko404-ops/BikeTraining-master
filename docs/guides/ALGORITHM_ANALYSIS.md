# 训练算法技术文档

## 算法架构

本项目实现了三套核心训练算法：

### 1. AcsmFhsHeartRateAlgorithm (心率控制)
- **基础**: ACSM 运动处方指南 + FHS 心脏风险模型
- **功能**: 基于心率储备(HRR)的靶心率控制
- **区间**: 8个心率区间动态判定
- **疲劳模型**: 指数级心脏应激累积

### 2. AcsmFhsPowerAlgorithm (功率控制)
- **基础**: Coggan 功率训练七大区间
- **功能**: 基于FTP百分比的功率目标控制
- **指标**: NP(标准化功率)、TSS(训练压力评分)
- **疲劳模型**: 功率超载+心率过载双因子

### 3. EnhancedBikeAlgorithm (传统算法)
- **基础**: 经典PID控制
- **功能**: 简单心率区间调节
- **兼容**: 保留用于对比测试

---

## 疲劳度计算 (Fatigue Metrics)

### FHS 心脏风险模型

```kotlin
// 基础疲劳累积（每tick）
baseStressPerTick = hrRatio * fatigueSensitivity * 0.05

// 超载突增疲劳（指数级）
stressSpike = exp(exceedRatio * 15.0 * sensitivity) - 1.0

// 恢复衰减
if (hr < targetLower) {
    stress -= 0.3 * recoveryRate
}

// 风险评分
overallRiskScore = exponentialCardiacStress / 100.0
```

### 风险等级

| 风险分数 | 等级 | 说明 |
|---------|------|------|
| 0.0 - 0.3 | 低 | 正常训练范围 |
| 0.3 - 0.6 | 中 | 需要注意 |
| 0.6 - 0.85 | 高 | 建议降低强度 |
| > 0.85 | 危险 | FHS干预，强制降压 |

---

## 数据格式说明

### 有效时长 (validDuration)
- **后端返回**: 毫秒数（如 `322000` = 322秒）
- **显示格式**: MM:SS（如 `05:22`）
- **计算**: `totalSeconds = milliseconds / 1000`

### 训练时长 (totalDuration)
- **来源**: endTime - startTime（毫秒时间戳差）
- **显示格式**: MM:SS

---

## 图表显示

### 心率区间高亮
- 红色虚线: 心率上限 (targetHrUpper)
- 橙色虚线: 心率下限 (targetHrLower)
- 区间内: 有效训练时间

---

## v1.4 更新内容

### Bug 修复
1. **疲劳度累积**: 添加基础疲劳累积，修复只在超载时累积的问题
2. **有效时长显示**: 正确解析后端返回的毫秒数，显示为 MM:SS 格式
3. **训练详情**: 添加返回按钮

### 功能优化
1. **图表**: 添加心率目标区间虚线显示
2. **图标**: 自定义骑行+心率主题图标
3. **主题**: 统一品牌配色
