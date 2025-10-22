package com.pp.common.saga;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Saga步骤执行结果
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SagaStepResult {

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 结果数据
     */
    private Map<String, Object> data;

    /**
     * 错误消息
     */
    private String errorMessage;

    /**
     * 错误类型
     */
    private String errorType;

    /**
     * 执行时间
     */
    private LocalDateTime executionTime;

    /**
     * 执行时长（毫秒）
     */
    private Long executionDuration;

    /**
     * 是否需要重试
     */
    private boolean retryable;

    /**
     * 建议重试延迟（毫秒）
     */
    private Long retryDelayMillis;

    /**
     * 扩展信息
     */
    private Map<String, Object> metadata;

    /**
     * 创建成功结果
     */
    public static SagaStepResult success(Map<String, Object> data) {
        return SagaStepResult.builder()
                .success(true)
                .data(data)
                .executionTime(LocalDateTime.now())
                .retryable(false)
                .build();
    }

    /**
     * 创建失败结果
     */
    public static SagaStepResult failed(String errorMessage) {
        return SagaStepResult.builder()
                .success(false)
                .errorMessage(errorMessage)
                .executionTime(LocalDateTime.now())
                .retryable(true)
                .build();
    }

    /**
     * 创建失败结果（带错误类型）
     */
    public static SagaStepResult failed(String errorMessage, String errorType, boolean retryable) {
        return SagaStepResult.builder()
                .success(false)
                .errorMessage(errorMessage)
                .errorType(errorType)
                .executionTime(LocalDateTime.now())
                .retryable(retryable)
                .build();
    }

    /**
     * 创建需要重试的结果
     */
    public static SagaStepResult retry(String errorMessage, Long retryDelayMillis) {
        return SagaStepResult.builder()
                .success(false)
                .errorMessage(errorMessage)
                .executionTime(LocalDateTime.now())
                .retryable(true)
                .retryDelayMillis(retryDelayMillis)
                .build();
    }
}