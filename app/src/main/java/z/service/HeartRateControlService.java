package z.service;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

import java.util.concurrent.atomic.AtomicInteger;

// 心率数据模型
 class HeartRateData {
    private int heartRate;
    private long timestamp;
    private boolean isValid;

    public HeartRateData(int heartRate, long timestamp) {
        this.heartRate = heartRate;
        this.timestamp = timestamp;
        this.isValid = heartRate > 40 && heartRate < 220; // 基本有效性检查
    }

    // Getters
    public int getHeartRate() { return heartRate; }
    public long getTimestamp() { return timestamp; }
    public boolean isValid() { return isValid; }
}

// 循环缓冲区用于存储历史数据
 class CircularBuffer<T> {
    private T[] buffer;
    private int head = 0;
    private int size = 0;
    private int capacity;

    @SuppressWarnings("unchecked")
    public CircularBuffer(int capacity) {
        this.capacity = capacity;
        this.buffer = (T[]) new Object[capacity];
    }

    public void add(T item) {
        buffer[head] = item;
        head = (head + 1) % capacity;
        if (size < capacity) size++;
    }

    public T get(int index) {
        if (index >= size) return null;
        int actualIndex = (head - size + index + capacity) % capacity;
        return buffer[actualIndex];
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }
    public T getLatest() { return size > 0 ? get(size - 1) : null; }
}

// PID控制器
 class PIDController {
    private double kp, ki, kd;
    private double integral = 0;
    private double previousError = 0;
    private long previousTime = 0;
    private boolean firstRun = true;

    // 输出限制
    private double maxOutput = 32;
    private double minOutput = 0;

    // 积分限制防止积分饱和
    private double maxIntegral = 16;
    private double minIntegral = -16;

    public PIDController(double kp, double ki, double kd) {
        this.kp = kp;
        this.ki = ki;
        this.kd = kd;
    }

    public double calculate(double setpoint, double actual, long currentTime) {
        if (firstRun) {
            firstRun = false;
            previousTime = currentTime;
            previousError = setpoint - actual;
            return 0;
        }

        double deltaTime = (currentTime - previousTime) / 1000.0; // 转换为秒
        if (deltaTime <= 0.001) { // 小于1ms视为0，避免除零错误
            return 0;
        }

        double error = setpoint - actual;

        // 比例项
        double proportional = kp * error;

        // 积分项
        integral += error * deltaTime;
        // 积分限制
        integral = Math.max(Math.min(integral, maxIntegral), minIntegral);
        double integralTerm = ki * integral;

        // 微分项
        double derivative = (error - previousError) / deltaTime;
        double derivativeTerm = kd * derivative;

        // 总输出
        double output = proportional + integralTerm + derivativeTerm;

        // 输出限制
        output = Math.max(Math.min(output, maxOutput), minOutput);

        // 更新历史值
        previousError = error;
        previousTime = currentTime;

        return output;
    }

    public void reset() {
        integral = 0;
        previousError = 0;
        firstRun = true;
    }

    public void setParameters(double kp, double ki, double kd) {
        this.kp = kp;
        this.ki = ki;
        this.kd = kd;
    }

    public void setOutputLimits(double min, double max) {
        this.minOutput = min;
        this.maxOutput = max;
    }
}

// 用户响应学习数据
 class ResponseLearningData {
    private int resistanceChange;     // 阻力变化量
    private int initialHeartRate;     // 初始心率
    private long timestamp;           // 时间戳
    private int peakHeartRate;        // 达到的峰值心率
    private long responseTime;        // 响应时间(ms)
    private boolean isComplete;       // 是否完成响应

    public ResponseLearningData(int resistanceChange, int initialHeartRate, long timestamp) {
        this.resistanceChange = resistanceChange;
        this.initialHeartRate = initialHeartRate;
        this.timestamp = timestamp;
        this.isComplete = false;
    }

    public void completeResponse(int peakHeartRate, long responseTime) {
        this.peakHeartRate = peakHeartRate;
        this.responseTime = responseTime;
        this.isComplete = true;
    }

    // Getters
    public int getResistanceChange() { return resistanceChange; }
    public int getInitialHeartRate() { return initialHeartRate; }
    public long getTimestamp() { return timestamp; }
    public int getPeakHeartRate() { return peakHeartRate; }
    public long getResponseTime() { return responseTime; }
    public boolean isComplete() { return isComplete; }
    public int getHeartRateChange() { return peakHeartRate - initialHeartRate; }
}

// 用户响应模式学习器
class UserResponseLearner {
    private static final int MAX_LEARNING_DATA = 50;
    private static final long MAX_RESPONSE_TIME = 60000; // 60秒最大响应时间
    private static final int MIN_SIGNIFICANT_CHANGE = 3; // 最小显著心率变化

    private CircularBuffer<ResponseLearningData> learningHistory;
    private ResponseLearningData currentLearning;

    // 学习到的用户特征
    private double averageResponseTime = 15000; // 平均响应时间(ms)
    private double responseEfficiency = 1.0;    // 响应效率(心率变化/阻力变化)
    private double responseVariability = 0.3;   // 响应变异性
    public int learnedSamples = 0;

    public UserResponseLearner() {
        learningHistory = new CircularBuffer<>(MAX_LEARNING_DATA);
    }

    // 开始学习一个新的阻力变化响应
    public void startLearning(int resistanceChange, int currentHeartRate) {
        if (Math.abs(resistanceChange) > 0) {
            currentLearning = new ResponseLearningData(resistanceChange, currentHeartRate, System.currentTimeMillis());
        }
    }

    // 更新学习过程
    public void updateLearning(int currentHeartRate) {
        if (currentLearning == null || currentLearning.isComplete()) {
            return;
        }

        long elapsedTime = System.currentTimeMillis() - currentLearning.getTimestamp();
        int heartRateChange = Math.abs(currentHeartRate - currentLearning.getInitialHeartRate());

        // 检查是否达到显著响应或超时
        boolean significantResponse = heartRateChange >= MIN_SIGNIFICANT_CHANGE;
        boolean timeout = elapsedTime >= MAX_RESPONSE_TIME;

        if (significantResponse || timeout) {
            currentLearning.completeResponse(currentHeartRate, elapsedTime);
            learningHistory.add(currentLearning);
            updateUserCharacteristics();
            currentLearning = null;
        }
    }

    // 更新用户特征参数
    private void updateUserCharacteristics() {
        if (learningHistory.isEmpty()) return;

        double totalResponseTime = 0;
        double totalEfficiency = 0;
        int validSamples = 0;

        for (int i = 0; i < learningHistory.size(); i++) {
            ResponseLearningData data = learningHistory.get(i);
            if (data != null && data.isComplete() && Math.abs(data.getResistanceChange()) > 0) {
                totalResponseTime += data.getResponseTime();
                totalEfficiency += Math.abs(data.getHeartRateChange()) / (double) Math.abs(data.getResistanceChange());
                validSamples++;
            }
        }

        if (validSamples > 0) {
            // 使用指数移动平均更新参数，新数据权重更高
            double alpha = 0.3; // 学习率
            double newAvgResponseTime = totalResponseTime / validSamples;
            double newEfficiency = totalEfficiency / validSamples;

            averageResponseTime = alpha * newAvgResponseTime + (1 - alpha) * averageResponseTime;
            responseEfficiency = alpha * newEfficiency + (1 - alpha) * responseEfficiency;

            // 计算响应变异性
            double varianceSum = 0;
            for (int i = 0; i < learningHistory.size(); i++) {
                ResponseLearningData data = learningHistory.get(i);
                if (data != null && data.isComplete()) {
                    double efficiency = Math.abs(data.getHeartRateChange()) / (double) Math.abs(data.getResistanceChange());
                    varianceSum += Math.pow(efficiency - responseEfficiency, 2);
                }
            }
            responseVariability = Math.sqrt(varianceSum / validSamples) / responseEfficiency;

            learnedSamples = validSamples;
        }
    }

    // 基于学习的参数预测心率变化
    public double predictHeartRateChange(int resistanceChange, long predictionTimeMs) {
        if (learnedSamples < 3) {
            // 学习样本不足，使用默认模型
            return resistanceChange * 0.8 * (predictionTimeMs / averageResponseTime);
        }

        // 使用学习到的响应效率
        double expectedChange = resistanceChange * responseEfficiency;

        // 考虑时间因素的响应曲线(指数逼近)
        double timeRatio = predictionTimeMs / averageResponseTime;
        double timeFactor = 1 - Math.exp(-timeRatio);

        // 考虑变异性增加不确定性
        double uncertainty = responseVariability * Math.random();

        return expectedChange * timeFactor * (1 + uncertainty);
    }

    // 获取个性化的PID参数调整因子
    public double getPIDGainAdjustment() {
        if (learnedSamples < 5) {
            return 1.0; // 默认增益
        }

        // 响应快的用户可以使用更高的增益
        double responseSpeed = 15000.0 / averageResponseTime; // 标准化响应速度
        double efficiencyFactor = Math.min(2.0, Math.max(0.5, responseEfficiency));

        return Math.min(2.0, Math.max(0.3, responseSpeed * efficiencyFactor));
    }

    // 获取建议的控制间隔
    public long getRecommendedControlInterval() {
        // 基于学习到的响应时间调整控制频率
        return Math.max(1000, (long)(averageResponseTime * 0.2));
    }

    // 获取学习统计信息
    public String getLearningStats() {
        return String.format("学习样本: %d\n平均响应时间: %.1fs\n响应效率: %.2f\n响应变异性: %.2f",
                learnedSamples, averageResponseTime / 1000.0, responseEfficiency, responseVariability);
    }

    // 保存学习数据到持久化存储
    public String serialize() {
        return String.format("%.0f,%.3f,%.3f,%d",
                averageResponseTime, responseEfficiency, responseVariability, learnedSamples);
    }

    // 从持久化存储加载学习数据
    public void deserialize(String data) {
        try {
            String[] parts = data.split(",");
            if (parts.length >= 4) {
                averageResponseTime = Double.parseDouble(parts[0]);
                responseEfficiency = Double.parseDouble(parts[1]);
                responseVariability = Double.parseDouble(parts[2]);
                learnedSamples = Integer.parseInt(parts[3]);
            }
        } catch (Exception e) {
            // 解析失败，使用默认值
        }
    }
}

// 心率控制算法主类
 class HeartRateController {
    private static final int BUFFER_SIZE = 20;
    private static final long CONTROL_INTERVAL_MS = 2000; // 2秒控制间隔
    private static final long PREDICTION_TIME_MS = 10000; // 10秒预测时间

    private CircularBuffer<HeartRateData> heartRateHistory;
    private PIDController pidController;
    private UserResponseLearner responseLearner;

    // 训练参数
    private int targetHeartRateMin;
    private int targetHeartRateMax;
    private final AtomicInteger currentResistance = new AtomicInteger(1); // 当前阻力级别 (0-100)

    // 控制状态
    public enum ControlPhase {
        WARMUP,           // 热身阶段
        FAST_APPROACH,    // 快速接近
        FINE_TUNE,        // 精细调整
        MAINTAIN          // 维持阶段
    }

    private ControlPhase currentPhase = ControlPhase.WARMUP;
    private long lastControlTime = 0;
    private boolean isControlActive = false;

    // 自适应参数
    private double basePGain = 2.0;
    private double baseIGain = 0.5;
    private double baseDGain = 1.0;

    public HeartRateController() {
        heartRateHistory = new CircularBuffer<>(BUFFER_SIZE);
        pidController = new PIDController(basePGain, baseIGain, baseDGain);
        pidController.setOutputLimits(-20, 20); // 每次最大调整20个阻力级别
        responseLearner = new UserResponseLearner();
    }

    public void setTargetHeartRate(int minHR, int maxHR) {
        this.targetHeartRateMin = minHR;
        this.targetHeartRateMax = maxHR;
    }

    public void startControl() {
        isControlActive = true;
        currentPhase = ControlPhase.WARMUP;
        pidController.reset();
        heartRateHistory = new CircularBuffer<>(BUFFER_SIZE);
    }

    public void stopControl() {
        isControlActive = false;
        currentPhase = ControlPhase.WARMUP;
    }

    // 添加新的心率数据
    public ControlResult addHeartRateData(int heartRate) {
        long currentTime = System.currentTimeMillis();
        HeartRateData newData = new HeartRateData(heartRate, currentTime);

        if (!newData.isValid()) {
            return new ControlResult(false, currentResistance.get(), "无效心率数据", currentPhase);
        }

        heartRateHistory.add(newData);

        // 更新用户响应学习
        responseLearner.updateLearning(heartRate);

        // 检查是否需要进行控制调整
        if (shouldPerformControl(currentTime)) {
            return performControl(currentTime);
        }

        return new ControlResult(false, currentResistance.get(), "等待控制间隔", currentPhase);
    }

    private boolean shouldPerformControl(long currentTime) {
        if (!isControlActive || heartRateHistory.size() < 3) {
            return false;
        }

        return (currentTime - lastControlTime) >= getControlInterval();
    }

    private long getControlInterval() {
        // 使用学习到的个性化控制间隔
        long baseInterval = responseLearner.getRecommendedControlInterval();

        switch (currentPhase) {
            case WARMUP:
                return baseInterval * 2; // 热身阶段较慢控制
            case FAST_APPROACH:
                return baseInterval;
            case FINE_TUNE:
                return Math.max(1000, baseInterval / 2); // 精细调整更频繁
            case MAINTAIN:
                return baseInterval;
            default:
                return baseInterval;
        }
    }

    private ControlResult performControl(long currentTime) {
        HeartRateData currentData = heartRateHistory.getLatest();
        if (currentData == null) {
            return new ControlResult(false, currentResistance.get(), "无心率数据", currentPhase);
        }

        int currentHeartRate = currentData.getHeartRate();

        // 更新控制阶段
        updateControlPhase(currentHeartRate);

        // 自适应PID参数
        updatePIDParameters();

        // 计算目标心率（区间中点）
        double targetHeartRate = (targetHeartRateMin + targetHeartRateMax) / 2.0;

        // 预测心率趋势
        double predictedHeartRate = predictHeartRate(currentTime);

        // 使用预测心率进行PID控制
        double pidOutput = pidController.calculate(targetHeartRate, predictedHeartRate, currentTime);

        // 应用控制输出
        int newResistance = applyResistanceChange(pidOutput);

        lastControlTime = currentTime;

        String status = String.format("HR: %d, 目标: %d-%d, 阻力: %d->%d, 阶段: %s",
                currentHeartRate, targetHeartRateMin, targetHeartRateMax,
                currentResistance.get(), newResistance, currentPhase.name());

        currentResistance.set(newResistance);

        return new ControlResult(true, newResistance, status, currentPhase);
    }

    private void updateControlPhase(int currentHeartRate) {
        int targetCenter = (targetHeartRateMin + targetHeartRateMax) / 2;
        int targetRange = targetHeartRateMax - targetHeartRateMin;
        double distancePercent = Math.abs(currentHeartRate - targetCenter) / (double) targetRange;

        if (currentPhase == ControlPhase.WARMUP && heartRateHistory.size() >= 5) {
            currentPhase = ControlPhase.FAST_APPROACH;
        } else if (distancePercent > 0.5) {
            currentPhase = ControlPhase.FAST_APPROACH;
        } else if (distancePercent > 0.2) {
            currentPhase = ControlPhase.FINE_TUNE;
        } else if (currentHeartRate >= targetHeartRateMin && currentHeartRate <= targetHeartRateMax) {
            currentPhase = ControlPhase.MAINTAIN;
        }
    }

    private void updatePIDParameters() {
        // 获取个性化PID增益调整因子
        double personalGainFactor = responseLearner.getPIDGainAdjustment();

        double pGain, iGain, dGain;

        switch (currentPhase) {
            case WARMUP:
                pGain = basePGain * 0.5 * personalGainFactor;
                iGain = baseIGain * 0.3 * personalGainFactor;
                dGain = baseDGain * 0.5 * personalGainFactor;
                break;
            case FAST_APPROACH:
                pGain = basePGain * 1.5 * personalGainFactor;
                iGain = baseIGain * 0.8 * personalGainFactor;
                dGain = baseDGain * 1.2 * personalGainFactor;
                break;
            case FINE_TUNE:
                pGain = basePGain * 0.8 * personalGainFactor;
                iGain = baseIGain * 1.0 * personalGainFactor;
                dGain = baseDGain * 1.5 * personalGainFactor;
                break;
            case MAINTAIN:
                pGain = basePGain * 0.6 * personalGainFactor;
                iGain = baseIGain * 1.2 * personalGainFactor;
                dGain = baseDGain * 1.0 * personalGainFactor;
                break;
            default:
                pGain = basePGain * personalGainFactor;
                iGain = baseIGain * personalGainFactor;
                dGain = baseDGain * personalGainFactor;
        }

        pidController.setParameters(pGain, iGain, dGain);
    }

    private double predictHeartRate(long currentTime) {
        if (heartRateHistory.size() < 3) {
            return heartRateHistory.getLatest().getHeartRate();
        }

        // 使用传统趋势分析作为基础
        HeartRateData latest = heartRateHistory.getLatest();
        HeartRateData previous = heartRateHistory.get(heartRateHistory.size() - 3);

        if (previous == null) {
            return latest.getHeartRate();
        }

        double timeDiff = (latest.getTimestamp() - previous.getTimestamp()) / 1000.0; // 秒
        double heartRateDiff = latest.getHeartRate() - previous.getHeartRate();

        if (timeDiff <= 0) {
            return latest.getHeartRate();
        }

        double trend = heartRateDiff / timeDiff; // 心率变化率 (bpm/秒)
        double predictionTime = PREDICTION_TIME_MS / 1000.0; // 预测时间

        // 基础预测
        double basicPrediction = latest.getHeartRate() + trend * predictionTime;

        // 如果有学习数据，结合用户响应模式预测
        if (responseLearner != null && lastControlTime > 0) {
            // 获取最近的阻力变化对心率的影响预测
            int recentResistanceChange = getCurrentResistanceChange();
            if (Math.abs(recentResistanceChange) > 0) {
                double learnedPrediction = responseLearner.predictHeartRateChange(
                        recentResistanceChange, currentTime - lastControlTime);

                // 将学习预测与趋势预测结合
                double combinedPrediction = latest.getHeartRate() + learnedPrediction;

                // 权重组合：学习数据越多，权重越高
                double learningWeight = Math.min(0.7, responseLearner.learnedSamples * 0.1);
                basicPrediction = (1 - learningWeight) * basicPrediction + learningWeight * combinedPrediction;
            }
        }

        // 限制预测幅度，避免过度预测
        double maxPredictionChange = 15; // 最大预测变化15bpm
        double predictedChange = basicPrediction - latest.getHeartRate();
        predictedChange = Math.max(-maxPredictionChange,
                Math.min(maxPredictionChange, predictedChange));

        return latest.getHeartRate() + predictedChange;
    }
    int crc = 0 ;
    // 获取当前阻力变化量（用于学习）
    private int getCurrentResistanceChange() {
        // 这里应该记录最近的阻力变化，简化实现
        return crc; // 需要在applyResistanceChange中记录
    }

    private int applyResistanceChange(double pidOutput) {
        int resistanceChange = (int) Math.round(pidOutput);

        // 根据控制阶段限制最大变化幅度
        int maxChange;
        switch (currentPhase) {
            case WARMUP:
                maxChange = 3;
                break;
            case FAST_APPROACH:
                maxChange = 4;
                break;
            case FINE_TUNE:
                maxChange = 2;
                break;
            case MAINTAIN:
                maxChange = 1;
                break;
            default:
                maxChange = 5;
        }

        resistanceChange = Math.max(-maxChange, Math.min(maxChange, resistanceChange));
        crc = resistanceChange ;
        int newResistance = currentResistance.get() + resistanceChange;

        // 开始学习新的阻力变化响应
        if (Math.abs(resistanceChange) > 0 && !heartRateHistory.isEmpty()) {
            responseLearner.startLearning(resistanceChange, heartRateHistory.getLatest().getHeartRate());
        }

        // 确保阻力在有效范围内
        return Math.max(0, Math.min(100, newResistance));
    }

    // 控制结果类
    public static class ControlResult {
        private boolean controlApplied;
        private int newResistance;
        private String status;
        private ControlPhase phase;

        public ControlResult(boolean controlApplied, int newResistance, String status, ControlPhase phase) {
            this.controlApplied = controlApplied;
            this.newResistance = newResistance;
            this.status = status;
            this.phase = phase;
        }

        // Getters
        public boolean isControlApplied() { return controlApplied; }
        public int getNewResistance() { return newResistance; }
        public String getStatus() { return status; }
        public ControlPhase getPhase() { return phase; }
    }

    // 获取当前统计信息
    public String getStatistics() {
        if (heartRateHistory.isEmpty()) {
            return "无心率数据";
        }

        HeartRateData latest = heartRateHistory.getLatest();
        double avgHeartRate = calculateAverageHeartRate();

        StringBuilder stats = new StringBuilder();
        stats.append(String.format("当前心率: %d bpm\n平均心率: %.1f bpm\n当前阻力: %d\n控制阶段: %s\n数据点数: %d\n",
                latest.getHeartRate(), avgHeartRate, currentResistance,
                currentPhase.name(), heartRateHistory.size()));

        // 添加学习统计信息
        if (responseLearner != null) {
            stats.append("\n用户学习状态:\n");
            stats.append(responseLearner.getLearningStats());
        }

        return stats.toString();
    }

    // 保存用户学习数据到持久化存储
    public void saveUserLearningData(Context context) {
        if (responseLearner != null) {
            SharedPreferences prefs = context.getSharedPreferences("HeartRateControl", Context.MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString("user_learning_data", responseLearner.serialize());
            editor.apply();
        }
    }

    // 从持久化存储加载用户学习数据
    public void loadUserLearningData(Context context) {
        if (responseLearner != null) {
            SharedPreferences prefs = context.getSharedPreferences("HeartRateControl", Context.MODE_PRIVATE);
            String learningData = prefs.getString("user_learning_data", "");
            if (!learningData.isEmpty()) {
                responseLearner.deserialize(learningData);
            }
        }
    }

    private double calculateAverageHeartRate() {
        if (heartRateHistory.isEmpty()) return 0;

        double sum = 0;
        int count = 0;
        for (int i = 0; i < heartRateHistory.size(); i++) {
            HeartRateData data = heartRateHistory.get(i);
            if (data != null && data.isValid()) {
                sum += data.getHeartRate();
                count++;
            }
        }

        return count > 0 ? sum / count : 0;
    }
}

// Android Service 集成示例
public class HeartRateControlService{
   public HeartRateController controller =new HeartRateController();
    public String txt = "";
    // 接口回调
    public interface HeartRateControlCallback {
        void onResistanceChanged(int newResistance);
        void onStatusUpdate(String status);
    }

    private HeartRateControlCallback callback;



    public void setCallback(HeartRateControlCallback callback) {
        this.callback = callback;
    }

    public void startHeartRateControl(int minHR, int maxHR) {
        controller.setTargetHeartRate(minHR, maxHR);
        controller.startControl();
    }

    public void stopHeartRateControl() {
            controller.stopControl();
    }

    public void onHeartRateReceived(int heartRate) {
        HeartRateController.ControlResult result = controller.addHeartRateData(heartRate);
        callback.onStatusUpdate(result.getStatus());
        if (result.isControlApplied()) {
            callback.onResistanceChanged(result.getNewResistance());
        }
    }
}