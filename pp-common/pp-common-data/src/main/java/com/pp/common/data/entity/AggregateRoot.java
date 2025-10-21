package com.pp.common.data.entity;

import com.pp.common.events.DomainEvent;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 聚合根基类
 *
 * @author PP Team
 * @version 1.0.0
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
        domainEvents.add(event);
    }

    /**
     * 清空领域事件
     */
    public void clearDomainEvents() {
        domainEvents.clear();
    }

    /**
     * 获取领域事件
     *
     * @return 领域事件列表
     */
    public List<DomainEvent> getDomainEvents() {
        return domainEvents;
    }

    /**
     * 获取聚合根ID
     *
     * @return 聚合根ID
     */
    public abstract String getAggregateId();
}