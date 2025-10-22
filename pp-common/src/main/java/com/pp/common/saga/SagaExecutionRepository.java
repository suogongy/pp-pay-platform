package com.pp.common.saga;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Saga执行仓储接口
 * 负责持久化Saga执行实例
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface SagaExecutionRepository {

    /**
     * 保存Saga执行实例
     */
    void save(SagaExecution execution);

    /**
     * 根据ID查找Saga执行实例
     */
    SagaExecution findById(String sagaId);

    /**
     * 根据业务ID查找Saga执行实例
     */
    List<SagaExecution> findByBusinessId(String businessId);

    /**
     * 根据Saga类型查找执行实例
     */
    List<SagaExecution> findBySagaType(String sagaType);

    /**
     * 根据状态查找执行实例
     */
    List<SagaExecution> findByStatus(SagaExecution.SagaStatus status);

    /**
     * 根据多个条件查找执行实例
     */
    List<SagaExecution> findByConditions(String sagaType, String businessId,
                                        SagaExecution.SagaStatus status,
                                        LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 根据时间范围查找执行实例
     */
    List<SagaExecution> findByTimeRange(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 查找需要重试的执行实例
     */
    List<SagaExecution> findRetryableExecutions();

    /**
     * 查找超时的执行实例
     */
    List<SagaExecution> findTimeoutExecutions();

    /**
     * 查找需要人工介入的执行实例
     */
    List<SagaExecution> findManualInterventionRequired();

    /**
     * 删除执行实例
     */
    void deleteById(String sagaId);

    /**
     * 批量删除执行实例
     */
    void deleteByIds(List<String> sagaIds);

    /**
     * 根据时间范围删除执行实例
     */
    int deleteByTimeRange(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 统计执行实例数量
     */
    long countByStatus(SagaExecution.SagaStatus status);

    /**
     * 统计指定时间范围内的执行实例数量
     */
    long countByTimeRange(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 获取执行统计信息
     */
    SagaExecutionStatistics getStatistics(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * Saga执行统计信息
     */
    interface SagaExecutionStatistics {
        long getTotalCount();
        long getCompletedCount();
        long getFailedCount();
        long getAbortedCount();
        long getCompensatingCount();
        double getSuccessRate();
        double getFailureRate();
        double getAverageExecutionDuration();
    }
}