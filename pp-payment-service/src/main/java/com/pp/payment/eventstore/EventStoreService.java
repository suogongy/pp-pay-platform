package com.pp.payment.eventstore;

import com.alibaba.fastjson.JSON;
import com.pp.payment.aggregate.PaymentTransactionAggregate;
import com.pp.payment.aggregate.PaymentTransactionSnapshot;
import com.pp.payment.event.DomainEvent;
import com.pp.payment.eventstore.repository.EventStoreRepository;
import com.pp.payment.eventstore.repository.SnapshotRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * 事件存储服务
 *
 * 负责领域事件的持久化存储、查询和快照管理
 * 实现事件溯源模式的核心功能
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class EventStoreService {

    @Autowired
    private EventStoreRepository eventStoreRepository;

    @Autowired
    private SnapshotRepository snapshotRepository;

    @Value("${payment.eventstore.max-events-per-load:100}")
    private int maxEventsPerLoad;

    @Value("${payment.eventstore.snapshot-frequency:10}")
    private int snapshotFrequency;

    @Value("${payment.eventstore.async-save:true}")
    private boolean asyncSave;

    @Value("${payment.eventstore.max-snapshot-age:24}")
    private int maxSnapshotAgeHours;

    // 异步处理线程池
    private final Executor asyncExecutor = Executors.newFixedThreadPool(5);

    /**
     * 保存事件到事件存储
     */
    @Transactional
    public void saveEvents(List<DomainEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        log.debug("保存 {} 个事件到事件存储", events.size());

        try {
            // 保存事件
            for (DomainEvent event : events) {
                eventStoreRepository.save(event);
            }

            // 检查是否需要创建快照
            DomainEvent lastEvent = events.get(events.size() - 1);
            if (shouldCreateSnapshot(lastEvent)) {
                createSnapshotAsync(lastEvent.getAggregateId());
            }

            log.debug("事件保存成功: aggregateId={}, count={}",
                     lastEvent.getAggregateId(), events.size());

        } catch (Exception e) {
            log.error("保存事件失败: aggregateId={}, count={}",
                     events.get(0).getAggregateId(), events.size(), e);
            throw new RuntimeException("事件保存失败", e);
        }
    }

    /**
     * 异步保存事件
     */
    public CompletableFuture<Void> saveEventsAsync(List<DomainEvent> events) {
        if (asyncSave) {
            return CompletableFuture.runAsync(() -> saveEvents(events), asyncExecutor);
        } else {
            saveEvents(events);
            return CompletableFuture.completedFuture(null);
        }
    }

    /**
     * 根据聚合ID获取事件流
     */
    public List<DomainEvent> getEventsByAggregateId(String aggregateId) {
        return getEventsByAggregateId(aggregateId, null, null);
    }

    /**
     * 根据聚合ID和版本范围获取事件流
     */
    public List<DomainEvent> getEventsByAggregateId(String aggregateId,
                                                   Long fromVersion,
                                                   Long toVersion) {
        log.debug("获取事件流: aggregateId={}, fromVersion={}, toVersion={}",
                 aggregateId, fromVersion, toVersion);

        try {
            List<DomainEvent> events = eventStoreRepository.findByAggregateId(
                aggregateId, fromVersion, toVersion, maxEventsPerLoad);

            log.debug("获取事件流成功: aggregateId={}, count={}", aggregateId, events.size());
            return events;

        } catch (Exception e) {
            log.error("获取事件流失败: aggregateId={}", aggregateId, e);
            throw new RuntimeException("获取事件流失败", e);
        }
    }

    /**
     * 根据事件类型获取事件
     */
    public List<DomainEvent> getEventsByType(String eventType,
                                            LocalDateTime startTime,
                                            LocalDateTime endTime) {
        log.debug("根据类型获取事件: eventType={}, startTime={}, endTime={}",
                 eventType, startTime, endTime);

        try {
            List<DomainEvent> events = eventStoreRepository.findByEventType(
                eventType, startTime, endTime);

            log.debug("根据类型获取事件成功: eventType={}, count={}", eventType, events.size());
            return events;

        } catch (Exception e) {
            log.error("根据类型获取事件失败: eventType={}", eventType, e);
            throw new RuntimeException("获取事件失败", e);
        }
    }

    /**
     * 根据关联ID获取事件
     */
    public List<DomainEvent> getEventsByCorrelationId(String correlationId) {
        log.debug("根据关联ID获取事件: correlationId={}", correlationId);

        try {
            List<DomainEvent> events = eventStoreRepository.findByCorrelationId(correlationId);

            log.debug("根据关联ID获取事件成功: correlationId={}, count={}", correlationId, events.size());
            return events;

        } catch (Exception e) {
            log.error("根据关联ID获取事件失败: correlationId={}", correlationId, e);
            throw new RuntimeException("获取事件失败", e);
        }
    }

    /**
     * 从事件存储重建聚合根
     */
    public PaymentTransactionAggregate rebuildAggregate(String aggregateId) {
        log.debug("重建聚合根: aggregateId={}", aggregateId);

        try {
            // 首先尝试从最新快照开始重建
            PaymentTransactionSnapshot latestSnapshot = getLatestSnapshot(aggregateId);
            List<DomainEvent> events;

            if (latestSnapshot != null && !latestSnapshot.isExpired(maxSnapshotAgeHours)) {
                log.debug("从快照重建聚合根: aggregateId={}, snapshotVersion={}",
                         aggregateId, latestSnapshot.getVersion());

                // 获取快照之后的事件
                events = getEventsByAggregateId(aggregateId, latestSnapshot.getVersion() + 1, null);

                // 从快照重建聚合根
                return PaymentTransactionAggregate.fromSnapshot(latestSnapshot, events);
            } else {
                // 从头开始重建
                log.debug("从头开始重建聚合根: aggregateId={}", aggregateId);
                events = getEventsByAggregateId(aggregateId);
                return PaymentTransactionAggregate.fromEvents(events);
            }

        } catch (Exception e) {
            log.error("重建聚合根失败: aggregateId={}", aggregateId, e);
            throw new RuntimeException("重建聚合根失败", e);
        }
    }

    /**
     * 获取最新快照
     */
    public PaymentTransactionSnapshot getLatestSnapshot(String aggregateId) {
        try {
            return snapshotRepository.findLatestByAggregateId(aggregateId);
        } catch (Exception e) {
            log.error("获取最新快照失败: aggregateId={}", aggregateId, e);
            return null;
        }
    }

    /**
     * 创建快照
     */
    @Transactional
    public void createSnapshot(String aggregateId) {
        log.debug("创建快照: aggregateId={}", aggregateId);

        try {
            // 重建聚合根
            PaymentTransactionAggregate aggregate = rebuildAggregate(aggregateId);

            // 创建快照
            PaymentTransactionSnapshot snapshot = aggregate.createSnapshot();
            snapshot.setSnapshotCreatedAt(LocalDateTime.now());

            // 保存快照
            snapshotRepository.save(snapshot);

            log.debug("快照创建成功: aggregateId={}, version={}",
                     aggregateId, snapshot.getVersion());

        } catch (Exception e) {
            log.error("创建快照失败: aggregateId={}", aggregateId, e);
            throw new RuntimeException("创建快照失败", e);
        }
    }

    /**
     * 异步创建快照
     */
    public CompletableFuture<Void> createSnapshotAsync(String aggregateId) {
        return CompletableFuture.runAsync(() -> createSnapshot(aggregateId), asyncExecutor);
    }

    /**
     * 清理过期数据
     */
    @Transactional
    public void cleanupExpiredData() {
        log.info("开始清理过期事件数据");

        try {
            // 清理过期的事件（保留最近1年的数据）
            LocalDateTime oneYearAgo = LocalDateTime.now().minusYears(1);
            int deletedEvents = eventStoreRepository.deleteEventsBefore(oneYearAgo);
            log.info("清理过期事件完成: 删除 {} 条记录", deletedEvents);

            // 清理过期的快照（保留最近6个月的数据）
            LocalDateTime sixMonthsAgo = LocalDateTime.now().minusMonths(6);
            int deletedSnapshots = snapshotRepository.deleteSnapshotsBefore(sixMonthsAgo);
            log.info("清理过期快照完成: 删除 {} 条记录", deletedSnapshots);

        } catch (Exception e) {
            log.error("清理过期数据失败", e);
            throw new RuntimeException("清理过期数据失败", e);
        }
    }

    /**
     * 获取事件统计信息
     */
    public EventStatistics getEventStatistics(LocalDateTime startTime,
                                            LocalDateTime endTime) {
        log.debug("获取事件统计信息: startTime={}, endTime={}", startTime, endTime);

        try {
            return eventStoreRepository.getStatistics(startTime, endTime);
        } catch (Exception e) {
            log.error("获取事件统计信息失败", e);
            throw new RuntimeException("获取事件统计信息失败", e);
        }
    }

    /**
     * 检查是否需要创建快照
     */
    private boolean shouldCreateSnapshot(DomainEvent event) {
        return event.getVersion() != null &&
               event.getVersion() % snapshotFrequency == 0;
    }

    /**
     * 聚合根版本检查
     */
    public long getAggregateVersion(String aggregateId) {
        try {
            return eventStoreRepository.getLatestVersion(aggregateId);
        } catch (Exception e) {
            log.error("获取聚合根版本失败: aggregateId={}", aggregateId, e);
            return 0;
        }
    }

    /**
     * 检查聚合根是否存在
     */
    public boolean aggregateExists(String aggregateId) {
        try {
            return eventStoreRepository.existsByAggregateId(aggregateId);
        } catch (Exception e) {
            log.error("检查聚合根存在性失败: aggregateId={}", aggregateId, e);
            return false;
        }
    }

    /**
     * 批量获取聚合根信息
     */
    public List<AggregateInfo> getAggregateInfos(List<String> aggregateIds) {
        log.debug("批量获取聚合根信息: count={}", aggregateIds.size());

        try {
            return eventStoreRepository.getAggregateInfos(aggregateIds);
        } catch (Exception e) {
            log.error("批量获取聚合根信息失败", e);
            throw new RuntimeException("获取聚合根信息失败", e);
        }
    }

    /**
     * 重新计算和修复快照
     */
    @Transactional
    public void repairSnapshots() {
        log.info("开始修复快照");

        try {
            // 获取所有需要修复的聚合根ID
            List<String> aggregateIds = eventStoreRepository.findAggregatesNeedingSnapshot();

            for (String aggregateId : aggregateIds) {
                try {
                    createSnapshot(aggregateId);
                } catch (Exception e) {
                    log.error("修复快照失败: aggregateId={}", aggregateId, e);
                }
            }

            log.info("快照修复完成: 处理 {} 个聚合根", aggregateIds.size());

        } catch (Exception e) {
            log.error("修复快照失败", e);
            throw new RuntimeException("修复快照失败", e);
        }
    }

    /**
     * 导出事件数据
     */
    public void exportEvents(String filePath, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("导出事件数据: filePath={}, startTime={}, endTime={}",
                filePath, startTime, endTime);

        try {
            eventStoreRepository.exportEvents(filePath, startTime, endTime);
            log.info("事件数据导出完成");
        } catch (Exception e) {
            log.error("导出事件数据失败", e);
            throw new RuntimeException("导出事件数据失败", e);
        }
    }

    /**
     * 导入事件数据
     */
    @Transactional
    public void importEvents(String filePath) {
        log.info("导入事件数据: filePath={}", filePath);

        try {
            eventStoreRepository.importEvents(filePath);
            log.info("事件数据导入完成");
        } catch (Exception e) {
            log.error("导入事件数据失败", e);
            throw new RuntimeException("导入事件数据失败", e);
        }
    }
}