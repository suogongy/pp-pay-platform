package com.pp.common.saga.events;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Saga事件基类
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public abstract class SagaEvent {

    /**
     * 事件ID
     */
    private final String eventId;

    /**
     * 事件时间
     */
    private final LocalDateTime eventTime;

    /**
     * Saga实例ID
     */
    private final String sagaId;

    /**
     * 事件类型
     */
    private final String eventType;

    /**
     * 事件版本
     */
    private final String eventVersion;

    /**
     * 事件源
     */
    private final String source;

    protected SagaEvent(String sagaId, String source) {
        this.eventId = java.util.UUID.randomUUID().toString();
        this.eventTime = LocalDateTime.now();
        this.sagaId = sagaId;
        this.eventType = this.getClass().getSimpleName();
        this.eventVersion = "1.0";
        this.source = source;
    }
}