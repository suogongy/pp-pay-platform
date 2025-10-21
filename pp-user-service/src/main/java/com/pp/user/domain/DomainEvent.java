package com.pp.user.domain;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 领域事件基类
 *
 * @author PP Payment Platform
 */
@Data
public abstract class DomainEvent {

    /**
     * 事件ID
     */
    private String eventId;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredAt;

    /**
     * 事件版本
     */
    private Integer version;

    public DomainEvent() {
        this.eventId = UUID.randomUUID().toString();
        this.occurredAt = LocalDateTime.now();
        this.version = 1;
    }

    /**
     * 获取事件类型
     *
     * @return 事件类型
     */
    public abstract String getEventType();
}