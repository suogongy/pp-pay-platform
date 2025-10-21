package com.pp.payment.eventsourcing;

import com.pp.common.events.payment.PaymentDomainEvent;
import com.pp.payment.domain.PaymentTransaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 支付事件溯源服务
 *
 * 负责支付聚合根的事件溯源管理，包括事件保存、快照管理、聚合重建等
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class PaymentEventSourcingService {

    @Autowired
    private PaymentEventStore eventStore;

    @Autowired
    private PaymentSnapshotService snapshotService;

    @Autowired
    private PaymentAggregateRebuilder aggregateRebuilder;

    /**
     * 保存支付领域事件
     */
    @Transactional
    public void saveEvents(PaymentTransaction aggregate, List<PaymentDomainEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        try {
            log.debug("保存支付聚合事件: aggregateId={}, eventCount={}",
                aggregate.getTransactionId(), events.size());

            // 保存事件到事件存储
            eventStore.saveEvents(events);

            // 检查是否需要保存快照
            if (snapshotService.shouldSaveSnapshot(aggregate.getTransactionId(), aggregate.getVersion())) {
                snapshotService.saveSnapshot(aggregate);
            }

            log.debug("保存支付聚合事件成功: aggregateId={}, eventCount={}",
                aggregate.getTransactionId(), events.size());
        } catch (Exception e) {
            log.error("保存支付聚合事件失败: aggregateId={}", aggregate.getTransactionId(), e);
            throw new RuntimeException("保存事件失败", e);
        }
    }

    /**
     * 从事件存储重建支付聚合
     */
    public PaymentTransaction rebuildAggregate(String transactionId) {
        try {
            log.debug("从事件存储重建支付聚合: transactionId={}", transactionId);

            // 首先尝试从快照重建
            PaymentTransaction aggregate = rebuildFromSnapshot(transactionId);

            // 如果没有快照，创建空聚合
            if (aggregate == null) {
                log.debug("未找到快照，创建新聚合: transactionId={}", transactionId);
                aggregate = createEmptyAggregate(transactionId);
            }

            // 从快照版本之后的事件开始重放
            int fromVersion = aggregate.getVersion() + 1;
            List<PaymentDomainEvent> events = eventStore.getEventsByAggregateId(transactionId);

            // 过滤版本大于快照版本的事件
            List<PaymentDomainEvent> eventsToReplay = events.stream()
                .filter(event -> event.getEventVersion() >= fromVersion)
                .toList();

            if (!eventsToReplay.isEmpty()) {
                log.debug("重放事件: transactionId={}, fromVersion={}, eventCount={}",
                    transactionId, fromVersion, eventsToReplay.size());

                // 重放事件
                aggregateRebuilder.replayEvents(aggregate, eventsToReplay);
            }

            log.debug("支付聚合重建完成: transactionId={}, finalVersion={}",
                transactionId, aggregate.getVersion());

            return aggregate;
        } catch (Exception e) {
            log.error("重建支付聚合失败: transactionId={}", transactionId, e);
            throw new RuntimeException("重建聚合失败", e);
        }
    }

    /**
     * 异步重建支付聚合
     */
    public CompletableFuture<PaymentTransaction> rebuildAggregateAsync(String transactionId) {
        return CompletableFuture.supplyAsync(() -> rebuildAggregate(transactionId))
            .exceptionally(throwable -> {
                log.error("异步重建支付聚合失败: transactionId={}", transactionId, throwable);
                throw new RuntimeException("异步重建聚合失败", throwable);
            });
    }

    /**
     * 获取聚合的所有事件
     */
    public List<PaymentDomainEvent> getAggregateEvents(String transactionId) {
        try {
            log.debug("查询聚合事件: transactionId={}", transactionId);
            return eventStore.getEventsByAggregateId(transactionId);
        } catch (Exception e) {
            log.error("查询聚合事件失败: transactionId={}", transactionId, e);
            throw new RuntimeException("查询事件失败", e);
        }
    }

    /**
     * 根据事件类型获取事件
     */
    public List<PaymentDomainEvent> getEventsByType(String eventType) {
        try {
            log.debug("查询类型事件: eventType={}", eventType);
            return eventStore.getEventsByType(eventType);
        } catch (Exception e) {
            log.error("查询类型事件失败: eventType={}", eventType, e);
            throw new RuntimeException("查询事件失败", e);
        }
    }

    /**
     * 标记事件已发布
     */
    public void markEventPublished(String eventId) {
        try {
            eventStore.markEventPublished(eventId);
        } catch (Exception e) {
            log.error("标记事件已发布失败: eventId={}", eventId, e);
            throw new RuntimeException("标记事件状态失败", e);
        }
    }

    /**
     * 标记事件发布失败
     */
    public void markEventPublishFailed(String eventId) {
        try {
            eventStore.markEventPublishFailed(eventId);
        } catch (Exception e) {
            log.error("标记事件发布失败失败: eventId={}", eventId, e);
            throw new RuntimeException("标记事件状态失败", e);
        }
    }

    /**
     * 从快照重建聚合
     */
    private PaymentTransaction rebuildFromSnapshot(String transactionId) {
        try {
            PaymentSnapshotService.PaymentSnapshot snapshot = snapshotService.getSnapshot(transactionId);
            if (snapshot == null) {
                return null;
            }

            log.debug("从快照重建聚合: transactionId={}, version={}", transactionId, snapshot.getVersion());
            return aggregateRebuilder.rebuildFromSnapshot(transactionId, snapshot);
        } catch (Exception e) {
            log.warn("从快照重建聚合失败: transactionId={}", transactionId, e);
            return null;
        }
    }

    /**
     * 创建空聚合
     */
    private PaymentTransaction createEmptyAggregate(String transactionId) {
        PaymentTransaction aggregate = new PaymentTransaction();
        aggregate.setTransactionId(transactionId);
        aggregate.setVersion(0);
        return aggregate;
    }

    /**
     * 聚合事件统计信息
     */
    public AggregateEventStatistics getAggregateStatistics(String transactionId) {
        try {
            List<PaymentDomainEvent> events = getAggregateEvents(transactionId);

            AggregateEventStatistics statistics = new AggregateEventStatistics();
            statistics.setTransactionId(transactionId);
            statistics.setTotalEvents(events.size());
            statistics.setFirstEventTime(events.isEmpty() ? null : events.get(0).getCreatedAt());
            statistics.setLastEventTime(events.isEmpty() ? null : events.get(events.size() - 1).getCreatedAt());
            statistics.setCurrentVersion(events.isEmpty() ? 0 : events.get(events.size() - 1).getEventVersion());

            // 按事件类型统计
            statistics.setEventTypes(events.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                    PaymentDomainEvent::getEventType,
                    java.util.stream.Collectors.counting()
                )));

            return statistics;
        } catch (Exception e) {
            log.error("获取聚合事件统计失败: transactionId={}", transactionId, e);
            throw new RuntimeException("获取统计信息失败", e);
        }
    }

    /**
     * 聚合事件统计信息类
     */
    public static class AggregateEventStatistics {
        private String transactionId;
        private int totalEvents;
        private int currentVersion;
        private java.time.Instant firstEventTime;
        private java.time.Instant lastEventTime;
        private java.util.Map<String, Long> eventTypes;

        // Getters and Setters
        public String getTransactionId() {
            return transactionId;
        }

        public void setTransactionId(String transactionId) {
            this.transactionId = transactionId;
        }

        public int getTotalEvents() {
            return totalEvents;
        }

        public void setTotalEvents(int totalEvents) {
            this.totalEvents = totalEvents;
        }

        public int getCurrentVersion() {
            return currentVersion;
        }

        public void setCurrentVersion(int currentVersion) {
            this.currentVersion = currentVersion;
        }

        public java.time.Instant getFirstEventTime() {
            return firstEventTime;
        }

        public void setFirstEventTime(java.time.Instant firstEventTime) {
            this.firstEventTime = firstEventTime;
        }

        public java.time.Instant getLastEventTime() {
            return lastEventTime;
        }

        public void setLastEventTime(java.time.Instant lastEventTime) {
            this.lastEventTime = lastEventTime;
        }

        public java.util.Map<String, Long> getEventTypes() {
            return eventTypes;
        }

        public void setEventTypes(java.util.Map<String, Long> eventTypes) {
            this.eventTypes = eventTypes;
        }
    }
}