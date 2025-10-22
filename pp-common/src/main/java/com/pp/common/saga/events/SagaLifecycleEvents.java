package com.pp.common.saga.events;

import com.pp.common.saga.SagaExecution;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Map;

/**
 * Saga生命周期事件
 *
 * @author PP Team
 * @version 1.0.0
 */
public class SagaLifecycleEvents {

    /**
     * Saga启动事件
     */
    @Getter
    @AllArgsConstructor
    public static class SagaStartedEvent extends SagaEvent {
        private final SagaExecution execution;
        private final Map<String, Object> metadata;

        public SagaStartedEvent(SagaExecution execution) {
            super(execution.getSagaId(), "SagaOrchestrator");
            this.execution = execution;
            this.metadata = Map.of("sagaType", execution.getSagaType(), "stepCount", execution.getDefinition().getStepCount());
        }
    }

    /**
     * Saga完成事件
     */
    @Getter
    @AllArgsConstructor
    public static class SagaCompletedEvent extends SagaEvent {
        private final SagaExecution execution;
        private final Map<String, Object> metadata;

        public SagaCompletedEvent(SagaExecution execution) {
            super(execution.getSagaId(), "SagaOrchestrator");
            this.execution = execution;
            this.metadata = Map.of(
                    "executionDuration", execution.getExecutionDuration(),
                    "completedSteps", execution.getCompletedSteps().size(),
                    "successRate", execution.getProgress()
            );
        }
    }

    /**
     * Saga中止事件
     */
    @Getter
    @AllArgsConstructor
    public static class SagaAbortedEvent extends SagaEvent {
        private final SagaExecution execution;
        private final Map<String, Object> metadata;

        public SagaAbortedEvent(SagaExecution execution) {
            super(execution.getSagaId(), "SagaOrchestrator");
            this.execution = execution;
            this.metadata = Map.of(
                    "executionDuration", execution.getExecutionDuration(),
                    "completedSteps", execution.getCompletedSteps().size(),
                    "compensatedSteps", execution.getCompensatedSteps().size(),
                    "errorMessage", execution.getErrorMessage()
            );
        }
    }

    /**
     * Saga补偿开始事件
     */
    @Getter
    @AllArgsConstructor
    public static class SagaCompensationStartedEvent extends SagaEvent {
        private final SagaExecution execution;
        private final Map<String, Object> metadata;

        public SagaCompensationStartedEvent(SagaExecution execution) {
            super(execution.getSagaId(), "SagaOrchestrator");
            this.execution = execution;
            this.metadata = Map.of(
                    "compensatingSteps", execution.getCompletedSteps().size(),
                    "compensationStrategy", execution.getDefinition().getCompensationStrategy()
            );
        }
    }

    /**
     * Saga需要人工介入事件
     */
    @Getter
    @AllArgsConstructor
    public static class SagaRequiresManualInterventionEvent extends SagaEvent {
        private final SagaExecution execution;
        private final SagaCompensationFailedEvent failedEvent;
        private final Map<String, Object> metadata;

        public SagaRequiresManualInterventionEvent(SagaExecution execution, SagaCompensationFailedEvent failedEvent) {
            super(execution.getSagaId(), "SagaOrchestrator");
            this.execution = execution;
            this.failedEvent = failedEvent;
            this.metadata = Map.of(
                    "failedStepId", failedEvent.getStepId(),
                    "errorMessage", failedEvent.getErrorMessage(),
                    "requiresManualAction", true
            );
        }
    }
}