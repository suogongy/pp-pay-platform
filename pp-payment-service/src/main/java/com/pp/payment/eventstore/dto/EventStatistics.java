package com.pp.payment.eventstore.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 事件统计信息DTO
 *
 * 用于展示事件存储的统计数据
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class EventStatistics {

    /**
     * 总事件数量
     */
    private long totalEvents;

    /**
     * 按事件类型统计
     */
    private Map<String, Long> eventsByType;

    /**
     * 按聚合类型统计
     */
    private Map<String, Long> eventsByAggregateType;

    /**
     * 按状态统计
     */
    private Map<String, Long> eventsByStatus;

    /**
     * 按时间分布统计
     */
    private Map<String, Long> eventsByTimeSlot;

    /**
     * 平均事件大小（字节）
     */
    private double averageEventSize;

    /**
     * 总数据大小（字节）
     */
    private long totalDataSize;

    /**
     * 最旧事件时间
     */
    private LocalDateTime oldestEventTime;

    /**
     * 最新事件时间
     */
    private LocalDateTime newestEventTime;

    /**
     * 事件处理成功率
     */
    private double processingSuccessRate;

    /**
     * 平均处理时间（毫秒）
     */
    private double averageProcessingTimeMs;

    /**
     * 重试事件数量
     */
    private long retryEventCount;

    /**
     * 失败事件数量
     */
    private long failedEventCount;

    /**
     * 待处理事件数量
     */
    private long pendingEventCount;

    /**
     * 每小时事件数量
     */
    private double eventsPerHour;

    /**
     * 峰值小时事件数量
     */
    private long peakHourEventCount;

    /**
     * 峰值小时时间
     */
    private String peakHourTimeSlot;
}