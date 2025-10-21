/**
 * 风险监控实体
 *
 * 管理风险监控任务，包括实时监控、异常检测、告警等
 */

package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 风险监控实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskMonitoring {

    /**
     * 监控ID
     */
    @Id
    private String monitoringId;

    /**
     * 监控名称
     */
    private String monitoringName;

    /**
     * 监控描述
     */
    private String description;

    /**
     * 监控类型
     */
    private MonitoringType monitoringType;

    /**
     * 监控状态
     */
    private MonitoringStatus status;

    /**
     * 监控配置
     */
    private MonitoringConfig config;

    /**
     * 监控条件
     */
    private List<MonitoringCondition> conditions;

    /**
     * 告警配置
     */
    private List<AlertConfig> alertConfigs;

    /**
     * 监控指标
     */
    private List<MonitoringMetric> metrics;

    /**
     * 执行计划
     */
    private ExecutionSchedule schedule;

    /**
     * 最后执行时间
     */
    private LocalDateTime lastExecutedAt;

    /**
     * 下次执行时间
     */
    private LocalDateTime nextExecutionAt;

    /**
     * 执行统计
     */
    private ExecutionStatistics statistics;

    /**
     * 活跃告警
     */
    private List<ActiveAlert> activeAlerts;

    /**
     * 监控结果
     */
    private List<MonitoringResult> results;

    /**
     * 创建者
     */
    private String createdBy;

    /**
     * 更新者
     */
    private String updatedBy;

    /**
     * 标签
     */
    private List<String> tags;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 是否启用
     */
    private Boolean enabled;

    /**
     * 创建风险监控
     */
    public static RiskMonitoring create(String monitoringName, String description, MonitoringType monitoringType,
                                       MonitoringConfig config, List<MonitoringCondition> conditions,
                                       List<AlertConfig> alertConfigs, ExecutionSchedule schedule,
                                       String createdBy) {
        RiskMonitoring monitoring = RiskMonitoring.builder()
                .monitoringId(UUID.randomUUID().toString())
                .monitoringName(monitoringName)
                .description(description)
                .monitoringType(monitoringType)
                .status(MonitoringStatus.ACTIVE)
                .config(config)
                .conditions(conditions != null ? new ArrayList<>(conditions) : new ArrayList<>())
                .alertConfigs(alertConfigs != null ? new ArrayList<>(alertConfigs) : new ArrayList<>())
                .metrics(new ArrayList<>())
                .schedule(schedule)
                .lastExecutedAt(null)
                .nextExecutionAt(schedule != null ? schedule.calculateNextExecution() : null)
                .statistics(new ExecutionStatistics())
                .activeAlerts(new ArrayList<>())
                .results(new ArrayList<>())
                .createdBy(createdBy)
                .tags(new ArrayList<>())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .enabled(true)
                .build();

        return monitoring;
    }

    /**
     * 执行监控
     */
    public MonitoringExecutionResult executeMonitoring() {
        if (!canExecute()) {
            return MonitoringExecutionResult.skipped("监控未启用或无法执行");
        }

        try {
            // 更新执行状态
            this.lastExecutedAt = LocalDateTime.now();
            this.nextExecutionAt = schedule != null ? schedule.calculateNextExecution() : null;
            this.updatedAt = LocalDateTime.now();

            // 执行监控逻辑
            MonitoringExecutionResult result = performMonitoring();

            // 更新统计信息
            updateStatistics(result);

            // 检查告警条件
            checkAlertConditions(result);

            // 保存执行结果
            addMonitoringResult(result);

            return result;

        } catch (Exception e) {
            MonitoringExecutionResult errorResult = MonitoringExecutionResult.error("监控执行失败: " + e.getMessage());
            updateStatistics(errorResult);
            addMonitoringResult(errorResult);
            return errorResult;
        }
    }

    /**
     * 添加监控条件
     */
    public void addCondition(MonitoringCondition condition) {
        if (this.conditions == null) {
            this.conditions = new ArrayList<>();
        }
        this.conditions.add(condition);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 移除监控条件
     */
    public void removeCondition(String conditionId) {
        if (this.conditions != null) {
            this.conditions.removeIf(condition -> condition.getConditionId().equals(conditionId));
            this.updatedAt = LocalDateTime.now();
        }
    }

    /**
     * 更新监控条件
     */
    public void updateCondition(String conditionId, MonitoringCondition updatedCondition) {
        if (this.conditions != null) {
            for (int i = 0; i < this.conditions.size(); i++) {
                if (this.conditions.get(i).getConditionId().equals(conditionId)) {
                    this.conditions.set(i, updatedCondition);
                    this.updatedAt = LocalDateTime.now();
                    break;
                }
            }
        }
    }

    /**
     * 添加告警配置
     */
    public void addAlertConfig(AlertConfig alertConfig) {
        if (this.alertConfigs == null) {
            this.alertConfigs = new ArrayList<>();
        }
        this.alertConfigs.add(alertConfig);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 触发告警
     */
    public void triggerAlert(String alertName, String alertLevel, String message, Map<String, Object> alertData) {
        ActiveAlert alert = ActiveAlert.builder()
                .alertId(UUID.randomUUID().toString())
                .alertName(alertName)
                .alertLevel(alertLevel)
                .message(message)
                .alertData(alertData != null ? new HashMap<>(alertData) : new HashMap<>())
                .triggeredAt(LocalDateTime.now())
                .status(AlertStatus.ACTIVE)
                .build();

        if (this.activeAlerts == null) {
            this.activeAlerts = new ArrayList<>();
        }
        this.activeAlerts.add(alert);
        this.updatedAt = LocalDateTime.now();

        // 发布告警事件
        // eventPublisher.publishEvent(new RiskAlertTriggeredEvent(...));
    }

    /**
     * 解决告警
     */
    public void resolveAlert(String alertId, String resolution, String resolvedBy) {
        if (this.activeAlerts != null) {
            for (ActiveAlert alert : this.activeAlerts) {
                if (alert.getAlertId().equals(alertId)) {
                    alert.setStatus(AlertStatus.RESOLVED);
                    alert.setResolution(resolution);
                    alert.setResolvedBy(resolvedBy);
                    alert.setResolvedAt(LocalDateTime.now());
                    this.updatedAt = LocalDateTime.now();
                    break;
                }
            }
        }
    }

    /**
     * 激活监控
     */
    public void activate() {
        this.status = MonitoringStatus.ACTIVE;
        this.enabled = true;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 停用监控
     */
    public void deactivate() {
        this.status = MonitoringStatus.INACTIVE;
        this.enabled = false;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 暂停监控
     */
    public void pause() {
        this.status = MonitoringStatus.PAUSED;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 恢复监控
     */
    public void resume() {
        this.status = MonitoringStatus.ACTIVE;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新监控配置
     */
    public void updateConfig(MonitoringConfig newConfig) {
        this.config = newConfig;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新执行计划
     */
    public void updateSchedule(ExecutionSchedule newSchedule) {
        this.schedule = newSchedule;
        this.nextExecutionAt = newSchedule.calculateNextExecution();
        this.updatedAt = LocalDateTime.now();
    }

    // 私有方法

    /**
     * 检查是否可以执行
     */
    private boolean canExecute() {
        return enabled && status == MonitoringStatus.ACTIVE &&
               (nextExecutionAt == null || !LocalDateTime.now().isBefore(nextExecutionAt));
    }

    /**
     * 执行监控逻辑
     */
    private MonitoringExecutionResult performMonitoring() {
        MonitoringExecutionResult.Builder resultBuilder = MonitoringExecutionResult.builder()
                .monitoringId(monitoringId)
                .executedAt(LocalDateTime.now())
                .success(true);

        List<ConditionEvaluationResult> conditionResults = new ArrayList<>();

        try {
            // 评估所有监控条件
            if (conditions != null) {
                for (MonitoringCondition condition : conditions) {
                    ConditionEvaluationResult conditionResult = evaluateCondition(condition);
                    conditionResults.add(conditionResult);

                    if (conditionResult.isTriggered()) {
                        resultBuilder.triggered(true);
                    }
                }
            }

            // 收集监控指标
            collectMetrics(resultBuilder);

            resultBuilder.conditionResults(conditionResults);

        } catch (Exception e) {
            resultBuilder.success(false);
            resultBuilder.errorMessage("监控执行异常: " + e.getMessage());
        }

        return resultBuilder.build();
    }

    /**
     * 评估监控条件
     */
    private ConditionEvaluationResult evaluateCondition(MonitoringCondition condition) {
        try {
            // 根据条件类型执行不同的评估逻辑
            Object actualValue = getActualValue(condition);
            boolean triggered = checkConditionTriggered(condition, actualValue);

            return ConditionEvaluationResult.builder()
                    .conditionId(condition.getConditionId())
                    .conditionName(condition.getConditionName())
                    .actualValue(actualValue)
                    .expectedValue(condition.getThreshold())
                    .triggered(triggered)
                    .evaluatedAt(LocalDateTime.now())
                    .build();

        } catch (Exception e) {
            return ConditionEvaluationResult.builder()
                    .conditionId(condition.getConditionId())
                    .conditionName(condition.getConditionName())
                    .triggered(false)
                    .errorMessage("条件评估失败: " + e.getMessage())
                    .evaluatedAt(LocalDateTime.now())
                    .build();
        }
    }

    /**
     * 获取实际值
     */
    private Object getActualValue(MonitoringCondition condition) {
        // TODO: 根据指标类型获取实际值
        // 这里需要查询相关的数据源或调用相应的服务
        
        switch (condition.getMetricType()) {
            case RISK_SCORE:
                return getCurrentAverageRiskScore();
            case TRANSACTION_COUNT:
                return getCurrentTransactionCount();
            case FRAUD_RATE:
                return getCurrentFraudRate();
            case ALERT_COUNT:
                return getCurrentAlertCount();
            case RESPONSE_TIME:
                return getCurrentResponseTime();
            case SYSTEM_LOAD:
                return getCurrentSystemLoad();
            default:
                return 0;
        }
    }

    /**
     * 检查条件是否触发
     */
    private boolean checkConditionTriggered(MonitoringCondition condition, Object actualValue) {
        if (actualValue == null || condition.getThreshold() == null) {
            return false;
        }

        double actual = Double.parseDouble(actualValue.toString());
        double threshold = Double.parseDouble(condition.getThreshold().toString());

        return switch (condition.getOperator()) {
            case GREATER_THAN -> actual > threshold;
            case LESS_THAN -> actual < threshold;
            case EQUALS -> Math.abs(actual - threshold) < 0.001;
            case GREATER_THAN_OR_EQUAL -> actual >= threshold;
            case LESS_THAN_OR_EQUAL -> actual <= threshold;
            case NOT_EQUALS -> Math.abs(actual - threshold) >= 0.001;
        };
    }

    /**
     * 收集监控指标
     */
    private void collectMetrics(MonitoringExecutionResult.Builder resultBuilder) {
        // TODO: 收集各种监控指标
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("riskScore", getCurrentAverageRiskScore());
        metrics.put("transactionCount", getCurrentTransactionCount());
        metrics.put("fraudRate", getCurrentFraudRate());
        metrics.put("alertCount", getCurrentAlertCount());
        metrics.put("responseTime", getCurrentResponseTime());
        metrics.put("systemLoad", getCurrentSystemLoad());
        
        resultBuilder.metrics(metrics);
    }

    /**
     * 更新统计信息
     */
    private void updateStatistics(MonitoringExecutionResult result) {
        if (statistics != null) {
            statistics.addExecution(result);
        }
    }

    /**
     * 检查告警条件
     */
    private void checkAlertConditions(MonitoringExecutionResult result) {
        if (alertConfigs == null || !result.isSuccess()) {
            return;
        }

        for (AlertConfig alertConfig : alertConfigs) {
            if (shouldTriggerAlert(alertConfig, result)) {
                triggerAlert(
                        alertConfig.getAlertName(),
                        alertConfig.getAlertLevel(),
                        generateAlertMessage(alertConfig, result),
                        generateAlertData(alertConfig, result)
                );
            }
        }
    }

    /**
     * 判断是否应该触发告警
     */
    private boolean shouldTriggerAlert(AlertConfig alertConfig, MonitoringExecutionResult result) {
        if (!alertConfig.isEnabled()) {
            return false;
        }

        // 检查触发条件
        if (alertConfig.getTriggerConditions() != null) {
            for (String conditionId : alertConfig.getTriggerConditions()) {
                boolean conditionTriggered = result.getConditionResults().stream()
                        .filter(cr -> cr.getConditionId().equals(conditionId))
                        .anyMatch(ConditionEvaluationResult::isTriggered);
                
                if (conditionTriggered) {
                    return true;
                }
            }
        }

        // 检查指标阈值
        if (alertConfig.getMetricThresholds() != null && result.getMetrics() != null) {
            for (Map.Entry<String, Object> threshold : alertConfig.getMetricThresholds().entrySet()) {
                String metricName = threshold.getKey();
                Double thresholdValue = Double.parseDouble(threshold.getValue().toString());
                Object actualValue = result.getMetrics().get(metricName);
                
                if (actualValue != null) {
                    Double actual = Double.parseDouble(actualValue.toString());
                    if (actual >= thresholdValue) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    /**
     * 生成告警消息
     */
    private String generateAlertMessage(AlertConfig alertConfig, MonitoringExecutionResult result) {
        StringBuilder message = new StringBuilder();
        message.append("风险监控告警: ").append(alertConfig.getAlertName());
        
        if (result.getConditionResults() != null) {
            result.getConditionResults().stream()
                    .filter(ConditionEvaluationResult::isTriggered)
                    .forEach(cr -> message.append("\n- ").append(cr.getConditionName()).append(" 触发"));
        }
        
        return message.toString();
    }

    /**
     * 生成告警数据
     */
    private Map<String, Object> generateAlertData(AlertConfig alertConfig, MonitoringExecutionResult result) {
        Map<String, Object> alertData = new HashMap<>();
        alertData.put("monitoringId", monitoringId);
        alertData.put("monitoringName", monitoringName);
        alertData.put("alertConfigId", alertConfig.getAlertId());
        alertData.put("executedAt", result.getExecutedAt());
        alertData.put("metrics", result.getMetrics());
        alertData.put("conditionResults", result.getConditionResults());
        
        return alertData;
    }

    /**
     * 添加监控结果
     */
    private void addMonitoringResult(MonitoringExecutionResult result) {
        if (results == null) {
            results = new ArrayList<>();
        }
        results.add(result);
        
        // 保持最近的结果数量
        if (results.size() > 100) {
            results.remove(0);
        }
    }

    // 获取当前指标的方法（示例实现）

    private Double getCurrentAverageRiskScore() {
        // TODO: 查询当前平均风险评分
        return 25.5;
    }

    private Integer getCurrentTransactionCount() {
        // TODO: 查询当前交易数量
        return 1000;
    }

    private Double getCurrentFraudRate() {
        // TODO: 查询当前欺诈率
        return 0.5;
    }

    private Integer getCurrentAlertCount() {
        // TODO: 查询当前告警数量
        return 5;
    }

    private Long getCurrentResponseTime() {
        // TODO: 查询当前响应时间
        return 150L;
    }

    private Double getCurrentSystemLoad() {
        // TODO: 查询当前系统负载
        return 65.2;
    }

    // 枚举定义

    /**
     * 监控类型
     */
    public enum MonitoringType {
        REAL_TIME("实时监控"),
        BATCH("批量监控"),
        PERIODIC("周期监控"),
        EVENT_DRIVEN("事件驱动监控"),
        THRESHOLD("阈值监控"),
        ANOMALY("异常检测");

        private final String description;

        MonitoringType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 监控状态
     */
    public enum MonitoringStatus {
        ACTIVE("激活"),
        INACTIVE("停用"),
        PAUSED("暂停"),
        ERROR("错误");

        private final String description;

        MonitoringStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 告警状态
     */
    public enum AlertStatus {
        ACTIVE("活跃"),
        RESOLVED("已解决"),
        SUPPRESSED("已抑制");

        private final String description;

        AlertStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 比较操作符
     */
    public enum ComparisonOperator {
        GREATER_THAN("大于"),
        LESS_THAN("小于"),
        EQUALS("等于"),
        GREATER_THAN_OR_EQUAL("大于等于"),
        LESS_THAN_OR_EQUAL("小于等于"),
        NOT_EQUALS("不等于");

        private final String description;

        ComparisonOperator(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    // 嵌套类定义

    /**
     * 监控配置
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonitoringConfig {
        private Integer maxExecutionTime;
        private Integer retryCount;
        private Integer retryDelay;
        private Boolean enableParallel;
        private Map<String, Object> parameters;
    }

    /**
     * 监控条件
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonitoringCondition {
        private String conditionId;
        private String conditionName;
        private String description;
        private String metricType;
        private ComparisonOperator operator;
        private Object threshold;
        private Integer weight;
        private Boolean enabled;
        private Map<String, Object> parameters;
    }

    /**
     * 告警配置
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AlertConfig {
        private String alertId;
        private String alertName;
        private String alertLevel;
        private String description;
        private Boolean enabled;
        private List<String> triggerConditions;
        private Map<String, Object> metricThresholds;
        private List<String> notificationChannels;
        private Map<String, Object> notificationParams;
    }

    /**
     * 监控指标
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonitoringMetric {
        private String metricName;
        private String metricType;
        private Object value;
        private LocalDateTime collectedAt;
        private Map<String, Object> attributes;
    }

    /**
     * 执行计划
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExecutionSchedule {
        private String scheduleType; // CRON, INTERVAL, ONCE
        private String cronExpression;
        private Integer intervalSeconds;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private List<Integer> allowedDays;
        private List<Integer> allowedHours;

        public LocalDateTime calculateNextExecution() {
            // TODO: 实现下次执行时间计算逻辑
            return LocalDateTime.now().plusMinutes(5);
        }
    }

    /**
     * 执行统计
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExecutionStatistics {
        private Long totalExecutions;
        private Long successfulExecutions;
        private Long failedExecutions;
        private LocalDateTime lastExecutionTime;
        private LocalDateTime lastSuccessTime;
        private LocalDateTime lastFailureTime;
        private Double averageExecutionTime;
        private Long totalAlerts;

        public ExecutionStatistics() {
            this.totalExecutions = 0L;
            this.successfulExecutions = 0L;
            this.failedExecutions = 0L;
            this.totalAlerts = 0L;
        }

        public void addExecution(MonitoringExecutionResult result) {
            this.totalExecutions++;
            if (result.isSuccess()) {
                this.successfulExecutions++;
                this.lastSuccessTime = result.getExecutedAt();
            } else {
                this.failedExecutions++;
                this.lastFailureTime = result.getExecutedAt();
            }
            this.lastExecutionTime = result.getExecutedAt();
        }

        public Double getSuccessRate() {
            return totalExecutions > 0 ? (double) successfulExecutions / totalExecutions * 100 : 0.0;
        }
    }

    /**
     * 活跃告警
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActiveAlert {
        private String alertId;
        private String alertName;
        private String alertLevel;
        private String message;
        private Map<String, Object> alertData;
        private AlertStatus status;
        private String resolution;
        private String resolvedBy;
        private LocalDateTime triggeredAt;
        private LocalDateTime resolvedAt;
    }

    /**
     * 监控结果
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MonitoringResult {
        private String resultId;
        private LocalDateTime executedAt;
        private Boolean success;
        private String errorMessage;
        private Map<String, Object> metrics;
        private List<ConditionEvaluationResult> conditionResults;
        private Long executionTime;
    }

    /**
     * 条件评估结果
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ConditionEvaluationResult {
        private String conditionId;
        private String conditionName;
        private Object actualValue;
        private Object expectedValue;
        private Boolean triggered;
        private String errorMessage;
        private LocalDateTime evaluatedAt;
    }

    /**
     * 监控执行结果
     */
    public static class MonitoringExecutionResult {
        private final String monitoringId;
        private final LocalDateTime executedAt;
        private final boolean success;
        private final boolean triggered;
        private final String errorMessage;
        private final List<ConditionEvaluationResult> conditionResults;
        private final Map<String, Object> metrics;

        private MonitoringExecutionResult(String monitoringId, LocalDateTime executedAt, boolean success,
                                        boolean triggered, String errorMessage,
                                        List<ConditionEvaluationResult> conditionResults,
                                        Map<String, Object> metrics) {
            this.monitoringId = monitoringId;
            this.executedAt = executedAt;
            this.success = success;
            this.triggered = triggered;
            this.errorMessage = errorMessage;
            this.conditionResults = conditionResults != null ? conditionResults : new ArrayList<>();
            this.metrics = metrics != null ? metrics : new HashMap<>();
        }

        public static MonitoringExecutionResult skipped(String reason) {
            return new MonitoringExecutionResult(null, LocalDateTime.now(), false, false, reason, null, null);
        }

        public static MonitoringExecutionResult error(String errorMessage) {
            return new MonitoringExecutionResult(null, LocalDateTime.now(), false, false, errorMessage, null, null);
        }

        public String getMonitoringId() { return monitoringId; }
        public LocalDateTime getExecutedAt() { return executedAt; }
        public boolean isSuccess() { return success; }
        public boolean isTriggered() { return triggered; }
        public String getErrorMessage() { return errorMessage; }
        public List<ConditionEvaluationResult> getConditionResults() { return conditionResults; }
        public Map<String, Object> getMetrics() { return metrics; }

        public static Builder builder() {
            return new Builder();
        }

        public static class Builder {
            private String monitoringId;
            private LocalDateTime executedAt;
            private boolean success = true;
            private boolean triggered = false;
            private String errorMessage;
            private List<ConditionEvaluationResult> conditionResults;
            private Map<String, Object> metrics;

            public Builder monitoringId(String monitoringId) {
                this.monitoringId = monitoringId;
                return this;
            }

            public Builder executedAt(LocalDateTime executedAt) {
                this.executedAt = executedAt;
                return this;
            }

            public Builder success(boolean success) {
                this.success = success;
                return this;
            }

            public Builder triggered(boolean triggered) {
                this.triggered = triggered;
                return this;
            }

            public Builder errorMessage(String errorMessage) {
                this.errorMessage = errorMessage;
                return this;
            }

            public Builder conditionResults(List<ConditionEvaluationResult> conditionResults) {
                this.conditionResults = conditionResults;
                return this;
            }

            public Builder metrics(Map<String, Object> metrics) {
                this.metrics = metrics;
                return this;
            }

            public MonitoringExecutionResult build() {
                return new MonitoringExecutionResult(monitoringId, executedAt, success, triggered,
                        errorMessage, conditionResults, metrics);
            }
        }
    }
}