package com.pp.common.saga;

import com.pp.common.saga.events.SagaEvent;

/**
 * Saga事件发布器接口
 * 负责发布Saga相关事件
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface SagaEventPublisher {

    /**
     * 发布Saga事件
     */
    void publishEvent(SagaEvent event);

    /**
     * 异步发布Saga事件
     */
    void publishEventAsync(SagaEvent event);

    /**
     * 发布事件到指定主题
     */
    void publishEventToTopic(String topic, SagaEvent event);

    /**
     * 批量发布事件
     */
    void publishEvents(java.util.List<SagaEvent> events);

    /**
     * 检查发布器是否可用
     */
    boolean isAvailable();
}