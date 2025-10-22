package com.pp.common.saga;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Saga定义
 * 定义Saga的执行步骤和补偿逻辑
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SagaDefinition {

    /**
     * Saga类型
     */
    private String sagaType;

    /**
     * Saga名称
     */
    private String sagaName;

    /**
     * Saga描述
     */
    private String description;

    /**
     * Saga版本
     */
    private String version;

    /**
     * 执行步骤列表（按顺序执行）
     */
    private List<SagaStep> steps;

    /**
     * Saga配置
     */
    private SagaConfiguration configuration;

    /**
     * 超时时间（毫秒）
     */
    private Long timeoutMillis;

    /**
     * 重试配置
     */
    private RetryConfiguration retryConfiguration;

    /**
     * 补偿策略
     */
    private CompensationStrategy compensationStrategy;

    /**
     * 创建时间
     */
    private Long createdAt;

    /**
     * 更新时间
     */
    private Long updatedAt;

    /**
     * 创建者
     */
    private String createdBy;

    /**
     * 是否启用
     */
    private Boolean enabled;

    /**
     * 获取步骤总数
     */
    public int getStepCount() {
        return steps != null ? steps.size() : 0;
    }

    /**
     * 获取步骤
     */
    public SagaStep getStep(int index) {
        if (steps == null || index < 0 || index >= steps.size()) {
            return null;
        }
        return steps.get(index);
    }

    /**
     * 查找步骤
     */
    public SagaStep findStep(String stepId) {
        if (steps == null) {
            return null;
        }
        return steps.stream()
                .filter(step -> stepId.equals(step.getStepId()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 验证定义
     */
    public boolean isValid() {
        if (sagaType == null || sagaType.trim().isEmpty()) {
            return false;
        }
        if (steps == null || steps.isEmpty()) {
            return false;
        }
        if (steps.stream().anyMatch(step -> !step.isValid())) {
            return false;
        }
        return true;
    }

    // ========== 内部类定义 ==========

    /**
     * Saga配置
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SagaConfiguration {
        private Boolean asyncExecution;
        private Integer maxConcurrentSteps;
        private Long stepTimeoutMillis;
        private Boolean enableMetrics;
        private Map<String, Object> properties;
    }

    /**
     * 重试配置
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RetryConfiguration {
        private Integer maxRetries;
        private Long retryDelayMillis;
        private Double backoffMultiplier;
        private List<Class<? extends Exception>> retryableExceptions;
    }

    /**
     * 补偿策略
     */
    public enum CompensationStrategy {
        SEQUENTIAL,    // 顺序补偿
        PARALLEL,      // 并行补偿
        BEST_EFFORT,   // 尽力补偿
        MANUAL         // 手动补偿
    }
}