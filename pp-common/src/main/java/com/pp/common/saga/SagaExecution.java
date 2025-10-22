package com.pp.common.saga;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Saga执行实例
 * 记录Saga的执行状态和进度
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SagaExecution {

    /**
     * 执行ID
     */
    private String sagaId;

    /**
     * Saga类型
     */
    private String sagaType;

    /**
     * Saga定义
     */
    private SagaDefinition definition;

    /**
     * 执行上下文
     */
    private SagaContext context;

    /**
     * 执行状态
     */
    private SagaStatus status;

    /**
     * 当前步骤索引
     */
    private Integer currentStepIndex;

    /**
     * 已完成的步骤
     */
    private List<StepExecution> completedSteps;

    /**
     * 失败的步骤
     */
    private List<StepExecution> failedSteps;

    /**
     * 补偿中的步骤
     */
    private List<StepExecution> compensatingSteps;

    /**
     * 已补偿的步骤
     */
    private List<StepExecution> compensatedSteps;

    /**
     * 执行开始时间
     */
    private LocalDateTime startedAt;

    /**
     * 执行结束时间
     */
    private LocalDateTime completedAt;

    /**
     * 最后更新时间
     */
    private LocalDateTime lastUpdatedAt;

    /**
     * 执行时长（毫秒）
     */
    private Long executionDuration;

    /**
     * 错误消息
     */
    private String errorMessage;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * 最大重试次数
     */
    private Integer maxRetries;

    /**
     * 执行日志
     */
    private List<ExecutionLog> executionLogs;

    /**
     * 构造方法
     */
    public SagaExecution(String sagaId, String sagaType, SagaDefinition definition, SagaContext context) {
        this.sagaId = sagaId;
        this.sagaType = sagaType;
        this.definition = definition;
        this.context = context;
        this.status = SagaStatus.RUNNING;
        this.currentStepIndex = 0;
        this.completedSteps = new ArrayList<>();
        this.failedSteps = new ArrayList<>();
        this.compensatingSteps = new ArrayList<>();
        this.compensatedSteps = new ArrayList<>();
        this.startedAt = LocalDateTime.now();
        this.lastUpdatedAt = LocalDateTime.now();
        this.retryCount = 0;
        this.maxRetries = 3;
        this.executionLogs = new ArrayList<>();
    }

    /**
     * 获取下一步
     */
    public SagaStep getNextStep() {
        if (definition == null || definition.getSteps() == null) {
            return null;
        }

        if (currentStepIndex >= definition.getSteps().size()) {
            return null;
        }

        return definition.getSteps().get(currentStepIndex);
    }

    /**
     * 检查是否还有更多步骤
     */
    public boolean hasMoreSteps() {
        return currentStepIndex < definition.getStepCount();
    }

    /**
     * 标记步骤完成
     */
    public void markStepCompleted(String stepId, Map<String, Object> result) {
        SagaStep step = findStepById(stepId);
        if (step == null) {
            throw new IllegalArgumentException("未找到步骤: " + stepId);
        }

        StepExecution stepExecution = StepExecution.builder()
                .stepId(stepId)
                .stepName(step.getStepName())
                .status(StepExecution.StepStatus.COMPLETED)
                .startedAt(LocalDateTime.now())
                .completedAt(LocalDateTime.now())
                .result(result)
                .build();

        completedSteps.add(stepExecution);
        currentStepIndex++;
        lastUpdatedAt = LocalDateTime.now();

        addExecutionLog("STEP_COMPLETED", "步骤完成: " + stepId);
    }

    /**
     * 标记步骤失败
     */
    public void markStepFailed(String stepId, String errorMessage) {
        SagaStep step = findStepById(stepId);
        if (step == null) {
            throw new IllegalArgumentException("未找到步骤: " + stepId);
        }

        StepExecution stepExecution = StepExecution.builder()
                .stepId(stepId)
                .stepName(step.getStepName())
                .status(StepExecution.StepStatus.FAILED)
                .startedAt(LocalDateTime.now())
                .completedAt(LocalDateTime.now())
                .errorMessage(errorMessage)
                .build();

        failedSteps.add(stepExecution);
        this.errorMessage = errorMessage;
        status = SagaStatus.FAILED;
        lastUpdatedAt = LocalDateTime.now();

        addExecutionLog("STEP_FAILED", "步骤失败: " + stepId + ", 错误: " + errorMessage);
    }

    /**
     * 标记补偿完成
     */
    public void markCompensationCompleted(String stepId) {
        StepExecution stepExecution = findStepExecutionById(stepId);
        if (stepExecution == null) {
            throw new IllegalArgumentException("未找到步骤执行记录: " + stepId);
        }

        stepExecution.setStatus(StepExecution.StepStatus.COMPENSATED);
        stepExecution.setCompensatedAt(LocalDateTime.now());

        compensatingSteps.remove(stepExecution);
        compensatedSteps.add(stepExecution);
        lastUpdatedAt = LocalDateTime.now();

        addExecutionLog("COMPENSATION_COMPLETED", "补偿完成: " + stepId);
    }

    /**
     * 标记补偿失败
     */
    public void markCompensationFailed(String stepId, String errorMessage) {
        StepExecution stepExecution = findStepExecutionById(stepId);
        if (stepExecution == null) {
            throw new IllegalArgumentException("未找到步骤执行记录: " + stepId);
        }

        stepExecution.setStatus(StepExecution.StepStatus.COMPENSATION_FAILED);
        stepExecution.setCompensationError(errorMessage);
        stepExecution.setCompensatedAt(LocalDateTime.now());

        lastUpdatedAt = LocalDateTime.now();
        addExecutionLog("COMPENSATION_FAILED", "补偿失败: " + stepId + ", 错误: " + errorMessage);
    }

    /**
     * 标记执行完成
     */
    public void markCompleted() {
        status = SagaStatus.COMPLETED;
        completedAt = LocalDateTime.now();
        executionDuration = calculateExecutionDuration();
        lastUpdatedAt = LocalDateTime.now();

        addExecutionLog("SAGA_COMPLETED", "Saga执行完成");
    }

    /**
     * 标记执行中止
     */
    public void markAborted() {
        status = SagaStatus.ABORTED;
        completedAt = LocalDateTime.now();
        executionDuration = calculateExecutionDuration();
        lastUpdatedAt = LocalDateTime.now();

        addExecutionLog("SAGA_ABORTED", "Saga执行中止");
    }

    /**
     * 标记补偿中
     */
    public void markCompensating() {
        status = SagaStatus.COMPENSATING;
        lastUpdatedAt = LocalDateTime.now();

        addExecutionLog("SAGA_COMPENSATING", "开始补偿流程");
    }

    /**
     * 标记需要人工介入
     */
    public void markRequiresManualIntervention() {
        status = SagaStatus.REQUIRES_MANUAL_INTERVENTION;
        lastUpdatedAt = LocalDateTime.now();

        addExecutionLog("SAGA_REQUIRES_MANUAL_INTERVENTION", "需要人工介入");
    }

    /**
     * 重置为重试状态
     */
    public void resetForRetry() {
        status = SagaStatus.RUNNING;
        currentStepIndex = failedSteps.size(); // 从失败步骤开始
        failedSteps.clear();
        errorMessage = null;
        retryCount++;
        lastUpdatedAt = LocalDateTime.now();

        addExecutionLog("SAGA_RESET_FOR_RETRY", "重置为重试状态，重试次数: " + retryCount);
    }

    /**
     * 检查补偿是否完成
     */
    public boolean isCompensationCompleted() {
        return completedSteps.size() == compensatedSteps.size();
    }

    /**
     * 获取成功执行的步骤
     */
    public List<StepExecution> getSuccessfulSteps() {
        return completedSteps.stream()
                .filter(step -> step.getStatus() == StepExecution.StepStatus.COMPLETED)
                .toList();
    }

    /**
     * 获取执行进度
     */
    public double getProgress() {
        if (definition == null || definition.getStepCount() == 0) {
            return 0.0;
        }
        return (double) completedSteps.size() / definition.getStepCount();
    }

    /**
     * 计算执行时长
     */
    private Long calculateExecutionDuration() {
        if (startedAt == null) {
            return null;
        }
        LocalDateTime end = completedAt != null ? completedAt : LocalDateTime.now();
        return java.time.Duration.between(startedAt, end).toMillis();
    }

    /**
     * 查找步骤
     */
    private SagaStep findStepById(String stepId) {
        if (definition == null || definition.getSteps() == null) {
            return null;
        }
        return definition.getSteps().stream()
                .filter(step -> stepId.equals(step.getStepId()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 查找步骤执行记录
     */
    private StepExecution findStepExecutionById(String stepId) {
        return completedSteps.stream()
                .filter(step -> stepId.equals(step.getStepId()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 添加执行日志
     */
    private void addExecutionLog(String logType, String message) {
        ExecutionLog log = ExecutionLog.builder()
                .logType(logType)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
        executionLogs.add(log);
    }

    // ========== 枚举定义 ==========

    /**
     * Saga状态
     */
    public enum SagaStatus {
        PENDING,                       // 等待中
        RUNNING,                       // 运行中
        COMPLETED,                     // 已完成
        FAILED,                        // 失败
        COMPENSATING,                  // 补偿中
        ABORTED,                       // 已中止
        REQUIRES_MANUAL_INTERVENTION   // 需要人工介入
    }

    // ========== 内部类定义 ==========

    /**
     * 步骤执行记录
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StepExecution {
        private String stepId;
        private String stepName;
        private StepStatus status;
        private LocalDateTime startedAt;
        private LocalDateTime completedAt;
        private LocalDateTime compensatedAt;
        private Map<String, Object> result;
        private String errorMessage;
        private String compensationError;
        private Integer retryCount;
        private Long executionDuration;

        public enum StepStatus {
            PENDING,
            RUNNING,
            COMPLETED,
            FAILED,
            COMPENSATING,
            COMPENSATED,
            COMPENSATION_FAILED
        }
    }

    /**
     * 执行日志
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExecutionLog {
        private String logType;
        private String message;
        private LocalDateTime timestamp;
        private Map<String, Object> details;
    }
}