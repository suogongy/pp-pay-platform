package com.pp.common.saga.events;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Map;

/**
 * Saga步骤事件
 *
 * @author PP Team
 * @version 1.0.0
 */
public class SagaStepEvents {

    /**
     * 步骤完成事件
     */
    @Getter
    @AllArgsConstructor
    public static class SagaStepCompletedEvent extends SagaEvent {
        private final String stepId;
        private final Map<String, Object> result;
        private final Map<String, Object> metadata;

        public SagaStepCompletedEvent(String sagaId, String stepId, Map<String, Object> result) {
            super(sagaId, "SagaOrchestrator");
            this.stepId = stepId;
            this.result = result;
            this.metadata = Map.of("stepStatus", "COMPLETED");
        }
    }

    /**
     * 步骤失败事件
     */
    @Getter
    @AllArgsConstructor
    public static class SagaStepFailedEvent extends SagaEvent {
        private final String stepId;
        private final String errorMessage;
        private final Map<String, Object> metadata;

        public SagaStepFailedEvent(String sagaId, String stepId, String errorMessage) {
            super(sagaId, "SagaOrchestrator");
            this.stepId = stepId;
            this.errorMessage = errorMessage;
            this.metadata = Map.of("stepStatus", "FAILED", "retryable", true);
        }
    }

    /**
     * 补偿完成事件
     */
    @Getter
    @AllArgsConstructor
    public static class SagaCompensationCompletedEvent extends SagaEvent {
        private final String stepId;
        private final Map<String, Object> metadata;

        public SagaCompensationCompletedEvent(String sagaId, String stepId) {
            super(sagaId, "SagaOrchestrator");
            this.stepId = stepId;
            this.metadata = Map.of("compensationStatus", "COMPLETED");
        }
    }

    /**
     * 补偿失败事件
     */
    @Getter
    @AllArgsConstructor
    public static class SagaCompensationFailedEvent extends SagaEvent {
        private final String stepId;
        private final String errorMessage;
        private final Map<String, Object> metadata;

        public SagaCompensationFailedEvent(String sagaId, String stepId, String errorMessage) {
            super(sagaId, "SagaOrchestrator");
            this.stepId = stepId;
            this.errorMessage = errorMessage;
            this.metadata = Map.of(
                    "compensationStatus", "FAILED",
                    "requiresManualIntervention", true
            );
        }
    }

    /**
     * 步骤重试事件
     */
    @Getter
    @AllArgsConstructor
    public static class SagaStepRetryEvent extends SagaEvent {
        private final String stepId;
        private final Integer retryCount;
        private final String originalErrorMessage;
        private final Map<String, Object> metadata;

        public SagaStepRetryEvent(String sagaId, String stepId, Integer retryCount, String originalErrorMessage) {
            super(sagaId, "SagaOrchestrator");
            this.stepId = stepId;
            this.retryCount = retryCount;
            this.originalErrorMessage = originalErrorMessage;
            this.metadata = Map.of(
                    "retryCount", retryCount,
                    "originalError", originalErrorMessage,
                    "retryStatus", "INITIATED"
            );
        }
    }
}