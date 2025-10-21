package com.pp.user.infrastructure.persistence;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 领域事件数据实体
 *
 * 对应数据库表：domain_events
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "domain_events", indexes = {
        @Index(name = "idx_aggregate_id", columnList = "aggregate_id"),
        @Index(name = "idx_event_type", columnList = "event_type"),
        @Index(name = "idx_created_at", columnList = "created_at"),
        @Index(name = "idx_processed", columnList = "processed")
})
public class DomainEventEntity {

    /**
     * 事件ID
     */
    @Id
    @Column(name = "event_id", length = 64)
    private String eventId;

    /**
     * 聚合根ID
     */
    @Column(name = "aggregate_id", length = 64, nullable = false)
    private String aggregateId;

    /**
     * 聚合根类型
     */
    @Column(name = "aggregate_type", length = 50, nullable = false)
    private String aggregateType;

    /**
     * 事件类型
     */
    @Column(name = "event_type", length = 100, nullable = false)
    private String eventType;

    /**
     * 事件版本
     */
    @Column(name = "event_version", nullable = false)
    private Integer eventVersion;

    /**
     * 事件数据（JSON格式）
     */
    @Column(name = "event_data", columnDefinition = "TEXT", nullable = false)
    private String eventData;

    /**
     * 事件元数据（JSON格式）
     */
    @Column(name = "event_metadata", columnDefinition = "TEXT")
    private String eventMetadata;

    /**
     * 因果事件ID
     */
    @Column(name = "causation_id", length = 64)
    private String causationId;

    /**
     * 关联ID
     */
    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    /**
     * 是否已处理
     */
    @Column(name = "processed", nullable = false)
    private Boolean processed;

    /**
     * 处理时间
     */
    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    /**
     * 处理错误信息
     */
    @Column(name = "processing_error", columnDefinition = "TEXT")
    private String processingError;

    /**
     * 重试次数
     */
    @Column(name = "retry_count", nullable = false)
    private Integer retryCount;

    /**
     * 创建时间
     */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (processed == null) {
            processed = false;
        }
        if (retryCount == null) {
            retryCount = 0;
        }
    }
}