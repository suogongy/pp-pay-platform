package com.pp.risk.domain;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 领域事件基类
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public abstract class DomainEvent {

    /**
     * 事件ID
     */
    private final String eventId;

    /**
     * 事件时间
     */
    private final LocalDateTime eventTime;

    /**
     * 事件类型
     */
    private final String eventType;

    /**
     * 事件版本
     */
    private final String eventVersion;

    protected DomainEvent() {
        this.eventId = java.util.UUID.randomUUID().toString();
        this.eventTime = LocalDateTime.now();
        this.eventType = this.getClass().getSimpleName();
        this.eventVersion = "1.0";
    }
}