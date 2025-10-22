package com.pp.common.saga;

import lombok.AllArgsConstructor;
import lombok.Builder;
    import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * Saga步骤
 * 定义Saga中的单个执行步骤
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SagaStep {

    /**
     * 步骤ID
     */
    private String stepId;

    /**
     * 步骤名称
     */
    private String stepName;

    /**
     * 步骤描述
     */
    private String description;

    /**
     * 处理器类型
     */
    private String handlerType;

    /**
     * 补偿处理器类型
     */
    private String compensationHandlerType;

    /**
     * 执行参数
     */
    private Map<String, Object> parameters;

    /**
     * 补偿参数
     */
    private Map<String, Object> compensationParameters;

    /**
     * 步骤顺序
     */
    private Integer order;

    /**
     * 超时时间（毫秒）
     */
    private Long timeoutMillis;

    /**
     * 重试配置
     */
    private StepRetryConfiguration retryConfiguration;

    /**
     * 是否必需步骤
     */
    private Boolean required;

    /**
     * 是否可以跳过
     */
    private Boolean skippable;

    /**
     * 执行条件
     */
    private String executionCondition;

    /**
     * 补偿条件
     */
    private String compensationCondition;

    /**
     * 验证步骤
     */
    public boolean isValid() {
        if (stepId == null || stepId.trim().isEmpty()) {
            return false;
        }
        if (handlerType == null || handlerType.trim().isEmpty()) {
            return false;
        }
        return true;
    }

    /**
     * 检查是否可以执行
     */
    public boolean canExecute(SagaContext context) {
        if (executionCondition == null || executionCondition.trim().isEmpty()) {
            return true;
        }

        // 这里可以实现条件评估逻辑
        // 暂时返回true
        return true;
    }

    /**
     * 检查是否需要补偿
     */
    public boolean needsCompensation(SagaContext context) {
        if (compensationHandlerType == null || compensationHandlerType.trim().isEmpty()) {
            return false;
        }

        if (compensationCondition == null || compensationCondition.trim().isEmpty()) {
            return true;
        }

        // 这里可以实现补偿条件评估逻辑
        // 暂时返回true
        return true;
    }

    /**
     * 步骤重试配置
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StepRetryConfiguration {
        private Integer maxRetries;
        private Long retryDelayMillis;
        private Double backoffMultiplier;
        private Boolean exponentialBackoff;
    }
}