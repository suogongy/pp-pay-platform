package com.pp.common.events;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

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
    private String eventId;

    /**
     * 事件版本
     */
    private Integer version;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredOn;

    /**
     * 聚合根ID
     */
    private String aggregateId;

    /**
     * 聚合根类型
     */
    private String aggregateType;

    public DomainEvent() {
        this.eventId = UUID.randomUUID().toString();
        this.version = 1;
        this.occurredOn = LocalDateTime.now();
    }

    /**
     * 获取事件类型名称
     */
    public String getEventType() {
        return this.getClass().getSimpleName();
    }
}