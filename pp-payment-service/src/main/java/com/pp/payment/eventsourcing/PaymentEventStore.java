package com.pp.payment.eventsourcing;

import com.pp.common.events.payment.PaymentDomainEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

/**
 * 支付事件存储
 *
 * 负责支付领域事件的持久化和查询，实现事件溯源模式
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Repository
public class PaymentEventStore {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 保存领域事件
    private static final String SAVE_EVENT_SQL =
        "INSERT INTO domain_event (event_id, aggregate_id, aggregate_type, event_type, " +
        "event_version, event_data, metadata, status, created_at) " +
        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

    // 查询聚合根的所有事件
    private static final String GET_EVENTS_BY_AGGREGATE_SQL =
        "SELECT event_id, aggregate_id, aggregate_type, event_type, event_version, " +
        "event_data, metadata, status, created_at, updated_at, published_at " +
        "FROM domain_event WHERE aggregate_id = ? ORDER BY created_at ASC";

    // 查询事件类型
    private static final String GET_EVENTS_BY_TYPE_SQL =
        "SELECT event_id, aggregate_id, aggregate_type, event_type, event_version, " +
        "event_data, metadata, status, created_at, updated_at, published_at " +
        "FROM domain_event WHERE event_type = ? ORDER BY created_at ASC";

    // 更新事件状态
    private static final String UPDATE_EVENT_STATUS_SQL =
        "UPDATE domain_event SET status = ?, updated_at = ?, published_at = ? " +
        "WHERE event_id = ?";

    /**
     * 保存领域事件
     */
    public void saveEvent(PaymentDomainEvent event) {
        try {
            log.debug("保存支付领域事件: eventId={}, aggregateId={}, eventType={}",
                event.getEventId(), event.getAggregateId(), event.getEventType());

            jdbcTemplate.update(SAVE_EVENT_SQL,
                event.getEventId(),
                event.getAggregateId(),
                event.getAggregateType(),
                event.getEventType(),
                event.getEventVersion(),
                event.getEventDataJson(),
                event.getMetadataJson(),
                "PENDING",
                Instant.now()
            );

            log.debug("支付领域事件保存成功: eventId={}", event.getEventId());
        } catch (Exception e) {
            log.error("保存支付领域事件失败: eventId={}", event.getEventId(), e);
            throw new RuntimeException("保存事件失败", e);
        }
    }

    /**
     * 批量保存领域事件
     */
    public void saveEvents(List<PaymentDomainEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        try {
            log.debug("批量保存支付领域事件: count={}", events.size());

            jdbcTemplate.batchUpdate(SAVE_EVENT_SQL, events.stream().map(event -> new Object[]{
                event.getEventId(),
                event.getAggregateId(),
                event.getAggregateType(),
                event.getEventType(),
                event.getEventVersion(),
                event.getEventDataJson(),
                event.getMetadataJson(),
                "PENDING",
                Instant.now()
            }).toArray(Object[][]::new));

            log.debug("批量保存支付领域事件成功: count={}", events.size());
        } catch (Exception e) {
            log.error("批量保存支付领域事件失败: count={}", events.size(), e);
            throw new RuntimeException("批量保存事件失败", e);
        }
    }

    /**
     * 获取聚合根的所有事件
     */
    public List<PaymentDomainEvent> getEventsByAggregateId(String aggregateId) {
        try {
            log.debug("查询聚合根事件: aggregateId={}", aggregateId);

            List<PaymentDomainEvent> events = jdbcTemplate.query(
                GET_EVENTS_BY_AGGREGATE_SQL,
                new EventRowMapper(),
                aggregateId
            );

            log.debug("查询聚合根事件成功: aggregateId={}, count={}", aggregateId, events.size());
            return events;
        } catch (Exception e) {
            log.error("查询聚合根事件失败: aggregateId={}", aggregateId, e);
            throw new RuntimeException("查询事件失败", e);
        }
    }

    /**
     * 根据事件类型查询事件
     */
    public List<PaymentDomainEvent> getEventsByType(String eventType) {
        try {
            log.debug("查询事件类型: eventType={}", eventType);

            List<PaymentDomainEvent> events = jdbcTemplate.query(
                GET_EVENTS_BY_TYPE_SQL,
                new EventRowMapper(),
                eventType
            );

            log.debug("查询事件类型成功: eventType={}, count={}", eventType, events.size());
            return events;
        } catch (Exception e) {
            log.error("查询事件类型失败: eventType={}", eventType, e);
            throw new RuntimeException("查询事件失败", e);
        }
    }

    /**
     * 标记事件为已发布
     */
    public void markEventPublished(String eventId) {
        try {
            log.debug("标记事件已发布: eventId={}", eventId);

            int updated = jdbcTemplate.update(UPDATE_EVENT_STATUS_SQL,
                "PUBLISHED",
                Instant.now(),
                Instant.now(),
                eventId
            );

            if (updated == 0) {
                log.warn("事件标记失败，可能不存在: eventId={}", eventId);
            } else {
                log.debug("事件标记已发布成功: eventId={}", eventId);
            }
        } catch (Exception e) {
            log.error("标记事件已发布失败: eventId={}", eventId, e);
            throw new RuntimeException("标记事件状态失败", e);
        }
    }

    /**
     * 标记事件为发布失败
     */
    public void markEventPublishFailed(String eventId) {
        try {
            log.debug("标记事件发布失败: eventId={}", eventId);

            int updated = jdbcTemplate.update(UPDATE_EVENT_STATUS_SQL,
                "FAILED",
                Instant.now(),
                null,
                eventId
            );

            if (updated == 0) {
                log.warn("事件标记失败，可能不存在: eventId={}", eventId);
            } else {
                log.debug("事件标记发布失败成功: eventId={}", eventId);
            }
        } catch (Exception e) {
            log.error("标记事件发布失败失败: eventId={}", eventId, e);
            throw new RuntimeException("标记事件状态失败", e);
        }
    }

    /**
     * 事件行映射器
     */
    private static class EventRowMapper implements RowMapper<PaymentDomainEvent> {
        @Override
        public PaymentDomainEvent mapRow(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
            PaymentDomainEvent event = new PaymentDomainEvent();
            event.setEventId(rs.getString("event_id"));
            event.setAggregateId(rs.getString("aggregate_id"));
            event.setAggregateType(rs.getString("aggregate_type"));
            event.setEventType(rs.getString("event_type"));
            event.setEventVersion(rs.getInt("event_version"));
            event.setEventDataJson(rs.getString("event_data"));
            event.setMetadataJson(rs.getString("metadata"));
            event.setStatus(rs.getString("status"));
            event.setCreatedAt(rs.getTimestamp("created_at").toInstant());

            java.sql.Timestamp updatedAt = rs.getTimestamp("updated_at");
            if (updatedAt != null) {
                event.setUpdatedAt(updatedAt.toInstant());
            }

            java.sql.Timestamp publishedAt = rs.getTimestamp("published_at");
            if (publishedAt != null) {
                event.setPublishedAt(publishedAt.toInstant());
            }

            return event;
        }
    }
}