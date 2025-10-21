package com.pp.payment.eventstore.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聚合根信息DTO
 *
 * 用于展示聚合根的基本信息和状态
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class AggregateInfo {

    /**
     * 聚合根ID
     */
    private String aggregateId;

    /**
     * 聚合根类型
     */
    private String aggregateType;

    /**
     * 当前版本号
     */
    private Long currentVersion;

    /**
     * 事件数量
     */
    private Long eventCount;

    /**
     * 最后更新时间
     */
    private LocalDateTime lastUpdated;

    /**
     * 创建时间
     */
    private LocalDateTime created;

    /**
     * 聚合根状态
     */
    private String status;

    /**
     * 是否有未处理事件
     */
    private boolean hasUnprocessedEvents;

    /**
     * 最后事件类型
     */
    private String lastEventType;

    /**
     * 数据大小（字节）
     */
    private Long dataSize;

    /**
     * 快照版本
     */
    private Long snapshotVersion;

    /**
     * 快照创建时间
     */
    private LocalDateTime snapshotCreatedAt;

    /**
     * 是否需要快照
     */
    private boolean needsSnapshot;

    /**
     * 活跃程度（事件频率）
     */
    private Double activityScore;

    /**
     * 商户ID（如果适用）
     */
    private Long merchantId;

    /**
     * 关联的业务ID
     */
    private String businessId;
}