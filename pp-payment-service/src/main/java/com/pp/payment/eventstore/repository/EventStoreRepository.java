package com.pp.payment.eventstore.repository;

import com.pp.payment.event.DomainEvent;
import com.pp.payment.eventstore.dto.AggregateInfo;
import com.pp.payment.eventstore.dto.EventStatistics;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 事件存储Repository接口
 *
 * 定义事件存储的数据访问方法
 * 支持分片数据库的事件存储和查询
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface EventStoreRepository {

    /**
     * 保存事件
     */
    void save(DomainEvent event);

    /**
     * 批量保存事件
     */
    void saveAll(List<DomainEvent> events);

    /**
     * 根据聚合ID查询事件
     */
    List<DomainEvent> findByAggregateId(String aggregateId, Long fromVersion, Long toVersion, int limit);

    /**
     * 根据事件类型查询事件
     */
    List<DomainEvent> findByEventType(String eventType, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 根据关联ID查询事件
     */
    List<DomainEvent> findByCorrelationId(String correlationId);

    /**
     * 获取聚合根的最新版本号
     */
    long getLatestVersion(String aggregateId);

    /**
     * 检查聚合根是否存在
     */
    boolean existsByAggregateId(String aggregateId);

    /**
     * 获取事件统计信息
     */
    EventStatistics getStatistics(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 获取聚合根信息
     */
    List<AggregateInfo> getAggregateInfos(List<String> aggregateIds);

    /**
     * 查找需要创建快照的聚合根
     */
    List<String> findAggregatesNeedingSnapshot();

    /**
     * 删除指定时间之前的事件
     */
    int deleteEventsBefore(LocalDateTime beforeTime);

    /**
     * 导出事件数据
     */
    void exportEvents(String filePath, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 导入事件数据
     */
    void importEvents(String filePath);

    /**
     * 根据时间范围查询事件
     */
    List<DomainEvent> findByTimeRange(LocalDateTime startTime, LocalDateTime endTime, int limit);

    /**
     * 根据商户ID查询事件
     */
    List<DomainEvent> findByMerchantId(Long merchantId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 聚合根事件计数
     */
    long countEventsByAggregateId(String aggregateId);

    /**
     * 获取最近的事件
     */
    List<DomainEvent> findRecentEvents(int limit);

    /**
     * 根据状态查询事件
     */
    List<DomainEvent> findByEventStatus(String status, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 获取分片信息
     */
    List<String> getShardInfo();
}