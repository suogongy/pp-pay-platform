package com.pp.common.saga;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Saga协调器
 * 负责协调分布式事务的执行和补偿
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class SagaOrchestrator {

    private final SagaDefinitionRegistry definitionRegistry;
    private final SagaExecutionRepository executionRepository;
    private final SagaEventPublisher eventPublisher;
    private final ExecutorService executorService;
    private final Map<String, SagaExecution> runningExecutions;

    public SagaOrchestrator(SagaDefinitionRegistry definitionRegistry,
                          SagaExecutionRepository executionRepository,
                          SagaEventPublisher eventPublisher) {
        this.definitionRegistry = definitionRegistry;
        this.executionRepository = executionRepository;
        this.eventPublisher = eventPublisher;
        this.executorService = Executors.newCachedThreadPool();
        this.runningExecutions = new ConcurrentHashMap<>();
    }

    /**
     * 启动Saga实例
     */
    public SagaExecution startSaga(String sagaType, SagaContext context) {
        log.info("启动Saga实例: sagaType={}, sagaId={}", sagaType, context.getSagaId());

        try {
            // 获取Saga定义
            SagaDefinition definition = definitionRegistry.getDefinition(sagaType);
            if (definition == null) {
                throw new IllegalArgumentException("未找到Saga定义: " + sagaType);
            }

            // 创建Saga执行实例
            SagaExecution execution = new SagaExecution(
                    context.getSagaId(),
                    sagaType,
                    definition,
                    context
            );

            // 保存执行实例
            executionRepository.save(execution);
            runningExecutions.put(context.getSagaId(), execution);

            // 发布Saga启动事件
            eventPublisher.publishEvent(new SagaStartedEvent(execution));

            // 异步执行Saga步骤
            executeNextStep(execution);

            return execution;

        } catch (Exception e) {
            log.error("启动Saga失败: sagaType={}, sagaId={}", sagaType, context.getSagaId(), e);
            throw e;
        }
    }

    /**
     * 处理步骤完成事件
     */
    public void handleStepCompleted(SagaStepCompletedEvent event) {
        log.info("处理Saga步骤完成: sagaId={}, stepId={}", event.getSagaId(), event.getStepId());

        SagaExecution execution = getExecution(event.getSagaId());
        if (execution == null) {
            log.warn("未找到Saga执行实例: sagaId={}", event.getSagaId());
            return;
        }

        try {
            // 标记步骤完成
            execution.markStepCompleted(event.getStepId(), event.getResult());

            // 保存执行状态
            executionRepository.save(execution);

            // 执行下一步或完成Saga
            if (execution.hasMoreSteps()) {
                executeNextStep(execution);
            } else {
                completeSaga(execution);
            }

        } catch (Exception e) {
            log.error("处理步骤完成失败: sagaId={}, stepId={}", event.getSagaId(), event.getStepId(), e);
            handleStepFailed(new SagaStepFailedEvent(event.getSagaId(), event.getStepId(), e.getMessage()));
        }
    }

    /**
     * 处理步骤失败事件
     */
    public void handleStepFailed(SagaStepFailedEvent event) {
        log.error("处理Saga步骤失败: sagaId={}, stepId={}, error={}",
                event.getSagaId(), event.getStepId(), event.getErrorMessage());

        SagaExecution execution = getExecution(event.getSagaId());
        if (execution == null) {
            log.warn("未找到Saga执行实例: sagaId={}", event.getSagaId());
            return;
        }

        try {
            // 标记步骤失败
            execution.markStepFailed(event.getStepId(), event.getErrorMessage());

            // 保存执行状态
            executionRepository.save(execution);

            // 启动补偿流程
            startCompensation(execution);

        } catch (Exception e) {
            log.error("处理步骤失败异常: sagaId={}, stepId={}", event.getSagaId(), event.getStepId(), e);
        }
    }

    /**
     * 处理补偿完成事件
     */
    public void handleCompensationCompleted(SagaCompensationCompletedEvent event) {
        log.info("处理Saga补偿完成: sagaId={}, stepId={}", event.getSagaId(), event.getStepId());

        SagaExecution execution = getExecution(event.getSagaId());
        if (execution == null) {
            log.warn("未找到Saga执行实例: sagaId={}", event.getSagaId());
            return;
        }

        try {
            // 标记补偿完成
            execution.markCompensationCompleted(event.getStepId());

            // 保存执行状态
            executionRepository.save(execution);

            // 检查是否所有补偿都已完成
            if (execution.isCompensationCompleted()) {
                abortSaga(execution);
            }

        } catch (Exception e) {
            log.error("处理补偿完成失败: sagaId={}, stepId={}", event.getSagaId(), event.getStepId(), e);
        }
    }

    /**
     * 处理补偿失败事件
     */
    public void handleCompensationFailed(SagaCompensationFailedEvent event) {
        log.error("处理Saga补偿失败: sagaId={}, stepId={}, error={}",
                event.getSagaId(), event.getStepId(), event.getErrorMessage());

        SagaExecution execution = getExecution(event.getSagaId());
        if (execution == null) {
            log.warn("未找到Saga执行实例: sagaId={}", event.getSagaId());
            return;
        }

        try {
            // 标记补偿失败
            execution.markCompensationFailed(event.getStepId(), event.getErrorMessage());

            // 保存执行状态
            executionRepository.save(execution);

            // 补偿失败需要人工介入
            escalateForManualIntervention(execution, event);

        } catch (Exception e) {
            log.error("处理补偿失败异常: sagaId={}, stepId={}", event.getSagaId(), event.getStepId(), e);
        }
    }

    /**
     * 手动重试Saga
     */
    public void retrySaga(String sagaId, String operator) {
        log.info("手动重试Saga: sagaId={}, operator={}", sagaId, operator);

        SagaExecution execution = getExecution(sagaId);
        if (execution == null) {
            throw new IllegalArgumentException("未找到Saga执行实例: " + sagaId);
        }

        if (execution.getStatus() != SagaExecution.SagaStatus.FAILED) {
            throw new IllegalStateException("只能重试失败的Saga实例");
        }

        try {
            // 重置执行状态
            execution.resetForRetry();

            // 保存执行状态
            executionRepository.save(execution);

            // 重新执行
            executeNextStep(execution);

        } catch (Exception e) {
            log.error("重试Saga失败: sagaId={}", sagaId, e);
            throw e;
        }
    }

    /**
     * 手动补偿Saga
     */
    public void compensateSaga(String sagaId, String operator) {
        log.info("手动补偿Saga: sagaId={}, operator={}", sagaId, operator);

        SagaExecution execution = getExecution(sagaId);
        if (execution == null) {
            throw new IllegalArgumentException("未找到Saga执行实例: " + sagaId);
        }

        try {
            startCompensation(execution);

        } catch (Exception e) {
            log.error("手动补偿Saga失败: sagaId={}", sagaId, e);
            throw e;
        }
    }

    // ========== 私有方法 ==========

    /**
     * 获取执行实例
     */
    private SagaExecution getExecution(String sagaId) {
        // 先从内存中查找
        SagaExecution execution = runningExecutions.get(sagaId);
        if (execution == null) {
            // 从数据库中查找
            execution = executionRepository.findById(sagaId);
            if (execution != null) {
                runningExecutions.put(sagaId, execution);
            }
        }
        return execution;
    }

    /**
     * 执行下一步
     */
    private void executeNextStep(SagaExecution execution) {
        executorService.submit(() -> {
            try {
                SagaStep nextStep = execution.getNextStep();
                if (nextStep == null) {
                    return;
                }

                log.info("执行Saga步骤: sagaId={}, stepId={}, stepName={}",
                        execution.getSagaId(), nextStep.getStepId(), nextStep.getStepName());

                // 执行步骤
                SagaStepResult result = executeStep(execution, nextStep);

                if (result.isSuccess()) {
                    // 发布步骤完成事件
                    eventPublisher.publishEvent(new SagaStepCompletedEvent(
                            execution.getSagaId(),
                            nextStep.getStepId(),
                            result.getData()
                    ));
                } else {
                    // 发布步骤失败事件
                    eventPublisher.publishEvent(new SagaStepFailedEvent(
                            execution.getSagaId(),
                            nextStep.getStepId(),
                            result.getErrorMessage()
                    ));
                }

            } catch (Exception e) {
                log.error("执行Saga步骤异常: sagaId={}", execution.getSagaId(), e);
                eventPublisher.publishEvent(new SagaStepFailedEvent(
                        execution.getSagaId(),
                        "UNKNOWN",
                        e.getMessage()
                ));
            }
        });
    }

    /**
     * 执行单个步骤
     */
    private SagaStepResult executeStep(SagaExecution execution, SagaStep step) {
        try {
            // 获取步骤处理器
            SagaStepHandler handler = getStepHandler(step.getHandlerType());
            if (handler == null) {
                return SagaStepResult.failed("未找到步骤处理器: " + step.getHandlerType());
            }

            // 执行步骤
            return handler.handle(execution.getContext(), step.getParameters());

        } catch (Exception e) {
            log.error("执行步骤失败: sagaId={}, stepId={}", execution.getSagaId(), step.getStepId(), e);
            return SagaStepResult.failed(e.getMessage());
        }
    }

    /**
     * 获取步骤处理器
     */
    private SagaStepHandler getStepHandler(String handlerType) {
        // 这里应该从Spring容器中获取对应的处理器
        // 暂时返回null，需要实现处理器注册机制
        return null;
    }

    /**
     * 完成Saga
     */
    private void completeSaga(SagaExecution execution) {
        log.info("Saga执行完成: sagaId={}", execution.getSagaId());

        execution.markCompleted();
        executionRepository.save(execution);

        // 发布Saga完成事件
        eventPublisher.publishEvent(new SagaCompletedEvent(execution));

        // 从内存中移除
        runningExecutions.remove(execution.getSagaId());
    }

    /**
     * 中止Saga
     */
    private void abortSaga(SagaExecution execution) {
        log.info("Saga执行中止: sagaId={}", execution.getSagaId());

        execution.markAborted();
        executionRepository.save(execution);

        // 发布Saga中止事件
        eventPublisher.publishEvent(new SagaAbortedEvent(execution));

        // 从内存中移除
        runningExecutions.remove(execution.getSagaId());
    }

    /**
     * 启动补偿流程
     */
    private void startCompensation(SagaExecution execution) {
        log.info("启动Saga补偿: sagaId={}", execution.getSagaId());

        execution.markCompensating();
        executionRepository.save(execution);

        // 发布补偿启动事件
        eventPublisher.publishEvent(new SagaCompensationStartedEvent(execution));

        // 按相反顺序执行补偿
        List<SagaStep> completedSteps = execution.getCompletedSteps();
        for (int i = completedSteps.size() - 1; i >= 0; i--) {
            SagaStep step = completedSteps.get(i);
            executeCompensation(execution, step);
        }
    }

    /**
     * 执行补偿
     */
    private void executeCompensation(SagaExecution execution, SagaStep step) {
        executorService.submit(() -> {
            try {
                log.info("执行Saga补偿: sagaId={}, stepId={}", execution.getSagaId(), step.getStepId());

                // 获取补偿处理器
                SagaStepHandler handler = getStepHandler(step.getCompensationHandlerType());
                if (handler == null) {
                    log.warn("未找到补偿处理器: {}", step.getCompensationHandlerType());
                    return;
                }

                // 执行补偿
                SagaStepResult result = handler.handle(execution.getContext(), step.getCompensationParameters());

                if (result.isSuccess()) {
                    // 发布补偿完成事件
                    eventPublisher.publishEvent(new SagaCompensationCompletedEvent(
                            execution.getSagaId(),
                            step.getStepId()
                    ));
                } else {
                    // 发布补偿失败事件
                    eventPublisher.publishEvent(new SagaCompensationFailedEvent(
                            execution.getSagaId(),
                            step.getStepId(),
                            result.getErrorMessage()
                    ));
                }

            } catch (Exception e) {
                log.error("执行Saga补偿异常: sagaId={}, stepId={}", execution.getSagaId(), step.getStepId(), e);
                eventPublisher.publishEvent(new SagaCompensationFailedEvent(
                        execution.getSagaId(),
                        step.getStepId(),
                        e.getMessage()
                ));
            }
        });
    }

    /**
     * 升级为人工介入
     */
    private void escalateForManualIntervention(SagaExecution execution, SagaCompensationFailedEvent event) {
        log.error("Saga补偿失败，需要人工介入: sagaId={}, stepId={}",
                execution.getSagaId(), event.getStepId());

        execution.markRequiresManualIntervention();
        executionRepository.save(execution);

        // 发布人工介入事件
        eventPublisher.publishEvent(new SagaRequiresManualInterventionEvent(execution, event));
    }
}