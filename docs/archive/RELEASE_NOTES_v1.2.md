# v1.2 版本发布说明

## 📦 版本信息

- **版本号**: v1.2
- **发布日期**: 2025-02-10
- **构建版本**: 2

---

## ✨ 第二阶段完成内容：用户体验优化

### 1. 🎯 新用户引导流程

#### 新增文件
- `app/src/main/java/z/ui/screen/OnboardingScreen.kt` - 4页引导内容

#### 修改文件
- `app/src/main/java/z/ui/router/Screen.kt` - 添加Onboarding路由
- `app/src/main/java/z/ui/router/AppNavHost.kt` - 集成引导流程

#### 🎨 功能说明

**4页引导内容：**
1. **产品介绍** - 欢迎使用智能训练监控系统
2. **蓝牙设备** - 设备连接说明
3. **科学训练** - 智能训练方案介绍
4. **数据分析** - 数据记录与分析

**交互特性：**
- 滑动翻页
- 指示器显示进度
- 可跳过引导
- 完成后自动进入登录

---

### 2. 🧠 训练参数智能推荐

#### 新增文件
- `app/src/main/java/z/data/UserProfile.kt` - 用户画像和推荐算法

#### 修改文件
- `app/src/main/java/z/ui/screen/TrainingSetupScreen.kt` - 添加智能推荐按钮和对话框

#### 🤖 智能推荐功能

**用户画像采集：**
- 基本信息：年龄、性别、身高、体重
- 健身水平：初学者/中级/高级/运动员
- 训练目标：减脂/有氧/力量/耐力/康复
- 健康状况：高血压/心脏病/糖尿病等（可多选）
- 训练频率：每周训练次数

**智能推荐算法：**
- 使用Tanaka公式计算最大心率：`208 - (0.7 × 年龄)`
- 根据训练目标自动设置靶心率区间
- 根据健身水平推荐训练时长
- 特殊健康状况自动降低强度
- 生成个性化推荐说明和警告

**推荐示例：**
```
目标：减脂
水平：初学者
推荐：60-65% 最大心率（燃脂区间）
时长：20-30分钟
```

---

### 3. 📝 设备自定义命名

#### 修改文件
- `app/src/main/java/z/ui/screen/TrainingSetupScreen.kt` - DeviceItem组件

#### ✨ 功能说明

- 设备列表显示自定义名称
- 只显示MAC后8位（更简洁）
- 名称存储在SharedPreferences
- Key格式：`device_name_{MAC地址}`

---

## 🎨 UI/UX 改进

### 视觉优化
- 引导页面采用渐变色背景
- 图标使用大尺寸显示（100dp）
- 功能列表使用Check图标
- 统一Material 3设计语言

### 交互优化
- 智能推荐按钮使用AutoAwesome图标
- 下拉菜单选择性别/健身水平/训练目标
- 健康状况复选框
- 滑动翻页手势支持

---

## 📊 数据流

```
用户首次使用
    ↓
检查onboarded标志
    ↓
显示引导页（4页）
    ↓
用户完成引导 → 标记onboarded=true
    ↓
进入登录页
    ↓
训练设置 → 点击智能推荐按钮✨
    ↓
用户画像采集对话框
    ↓
智能推荐算法计算
    ↓
自动填充训练参数
    ↓
显示警告信息（如有）
```

---

## 🚀 如何测试

### 测试引导流程
```kotlin
// 清除引导标记
Utils.cache.edit().remove("onboarded").apply()

// 重新启动应用，会显示引导页
```

### 测试智能推荐
1. 进入训练设置页
2. 点击右上角✨图标
3. 填写用户画像信息
4. 点击"应用推荐"
5. 查看自动填充的训练参数

---

## 📋 待办事项 (第三阶段)

- [ ] 训练语音提醒（TTS集成）
- [ ] 加载状态优化（Skeleton Screen）
- [ ] 训练数据统计分析
- [ ] 训练对比分析
- [ ] 数据导出功能

---

## ⚠️ 已知问题

- 设备重命名功能UI未完成（仅支持存储）
- 引导页缺少动画效果
- 智能推荐结果未展示详细信息

---

## 🔧 技术细节

### 新增枚举类
```kotlin
enum class Gender { MALE, FEMALE }
enum class FitnessLevel { BEGINNER, INTERMEDIATE, ADVANCED, ATHLETE }
enum class TrainingGoal { FAT_LOSS, CARDIO, STRENGTH, ENDURANCE, RECOVERY }
enum class HealthCondition { NONE, HYPERTENSION, HEART_DISEASE, ... }
```

### 推荐算法核心
```kotlin
// 最大心率计算
val maxHR = 208 - (0.7 * age)

// 靶心率区间
val lower = (maxHR * 0.6).toInt()  // 燃脂区间下限
val upper = (maxHR * 0.7).toInt()  // 燃脂区间上限
```

---

## 📞 技术支持

如有问题，请联系开发团队。
