package com.pp.user.domain;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 聚合根基类
 *
 * 提供领域事件管理功能
 *
 * @author PP Payment Platform
 */
@Data
public abstract class AggregateRoot {

    /**
     * 领域事件列表
     */
    private List<DomainEvent> domainEvents = new ArrayList<>();

    /**
     * 添加领域事件
     *
     * @param event 领域事件
     */
    protected void addDomainEvent(DomainEvent event) {
        if (event != null) {
            domainEvents.add(event);
        }
    }

    /**
     * 获取未提交的领域事件
     *
     * @return 领域事件列表
     */
    public List<DomainEvent> getUncommittedEvents() {
        return new ArrayList<>(domainEvents);
    }

    /**
     * 标记事件为已提交
     */
    public void markEventsAsCommitted() {
        domainEvents.clear();
    }

    /**
     * 获取聚合根ID
     *
     * @return 聚合根ID
     */
    public abstract String getId();
}