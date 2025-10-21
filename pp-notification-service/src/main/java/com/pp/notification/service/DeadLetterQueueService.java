/**
 * 死信队列服务
 *
 * 负责管理无法投递的通知记录
 */

package com.pp.notification.service;

import com.pp.notification.domain.DeliveryRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 死信队列服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeadLetterQueueService {

    // 简单的内存存储，生产环境应该使用数据库或Redis
    private final Map<String, DeadLetterRecord> deadLetterQueue = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    /**
     * 添加记录到死信队列
     */
    @Transactional
    public void addToDeadLetterQueue(DeliveryRecord record, String reason) {
        try {
            DeadLetterRecord deadLetterRecord = new DeadLetterRecord(
                generateId(),
                record.getRecordId(),
                record.getNotificationId(),
                record.getDeliveryChannel(),
                record.getRecipientAddress(),
                record.getAttemptCount(),
                record.getMaxAttempts(),
                record.getResponseCode(),
                record.getResponseMessage(),
                record.getErrorDetails(),
                reason,
                LocalDateTime.now()
            );

            deadLetterQueue.put(deadLetterRecord.getId(), deadLetterRecord);

            log.info("Added record to dead letter queue: recordId={}, reason={}",
                    record.getRecordId(), reason);

            // TODO: 发送告警通知
            sendDeadLetterAlert(deadLetterRecord);

        } catch (Exception e) {
            log.error("Failed to add record to dead letter queue: {}", record.getRecordId(), e);
        }
    }

    /**
     * 从死信队列重新处理记录
     */
    @Transactional
    public boolean reprocessFromDeadLetterQueue(String deadLetterId) {
        try {
            DeadLetterRecord record = deadLetterQueue.get(deadLetterId);
            if (record == null) {
                log.warn("Dead letter record not found: {}", deadLetterId);
                return false;
            }

            log.info("Reprocessing record from dead letter queue: deadLetterId={}, recordId={}",
                    deadLetterId, record.getOriginalRecordId());

            // TODO: 实现重新处理逻辑
            // 1. 重置原始投递记录状态
            // 2. 重新尝试投递
            // 3. 根据结果更新死信记录状态

            // 模拟重新处理
            boolean success = Math.random() > 0.5; // 50%成功率

            if (success) {
                record.setStatus(DeadLetterStatus.REPROCESSED);
                record.setReprocessedAt(LocalDateTime.now());
                log.info("Successfully reprocessed record from dead letter queue: {}", deadLetterId);
            } else {
                record.setRetryCount(record.getRetryCount() + 1);
                log.warn("Failed to reprocess record from dead letter queue: {}", deadLetterId);
            }

            deadLetterQueue.put(deadLetterId, record);

            return success;

        } catch (Exception e) {
            log.error("Failed to reprocess from dead letter queue: {}", deadLetterId, e);
            return false;
        }
    }

    /**
     * 获取死信队列大小
     */
    public long getDeadLetterQueueSize() {
        return deadLetterQueue.size();
    }

    /**
     * 获取死信记录列表
     */
    public List<DeadLetterRecord> getDeadLetterRecords(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);

        return deadLetterQueue.values().stream()
                .sorted((r1, r2) -> r2.getCreatedAt().compareTo(r1.getCreatedAt()))
                .skip(pageable.getOffset())
                .limit(pageable.getPageSize())
                .toList();
    }

    /**
     * 获取死信记录详情
     */
    public DeadLetterRecord getDeadLetterRecord(String deadLetterId) {
        return deadLetterQueue.get(deadLetterId);
    }

    /**
     * 清理过期的死信记录
     */
    @Transactional
    public int cleanupExpiredRecords(int daysToKeep) {
        try {
            LocalDateTime cutoffDate = LocalDateTime.now().minusDays(daysToKeep);

            List<String> expiredIds = deadLetterQueue.values().stream()
                    .filter(record -> record.getCreatedAt().isBefore(cutoffDate))
                    .map(DeadLetterRecord::getId)
                    .toList();

            for (String id : expiredIds) {
                deadLetterQueue.remove(id);
            }

            log.info("Cleaned up {} expired dead letter records older than {} days",
                    expiredIds.size(), daysToKeep);

            return expiredIds.size();

        } catch (Exception e) {
            log.error("Failed to cleanup expired dead letter records", e);
            return 0;
        }
    }

    /**
     * 获取死信队列统计信息
     */
    public DeadLetterStatistics getDeadLetterStatistics() {
        Map<DeadLetterStatus, Long> statusCount = new ConcurrentHashMap<>();
        Map<String, Long> channelCount = new ConcurrentHashMap<>();

        deadLetterQueue.values().forEach(record -> {
            statusCount.merge(record.getStatus(), 1L, Long::sum);
            channelCount.merge(record.getDeliveryChannel().name(), 1L, Long::sum);
        });

        return new DeadLetterStatistics(
            deadLetterQueue.size(),
            statusCount,
            channelCount,
            LocalDateTime.now()
        );
    }

    /**
     * 批量重新处理死信记录
     */
    @Async
    public CompletableFuture<Integer> batchReprocessDeadLetterRecords(List<String> deadLetterIds) {
        return CompletableFuture.supplyAsync(() -> {
            int successCount = 0;

            for (String deadLetterId : deadLetterIds) {
                try {
                    if (reprocessFromDeadLetterQueue(deadLetterId)) {
                        successCount++;
                    }
                } catch (Exception e) {
                    log.error("Failed to reprocess dead letter record in batch: {}", deadLetterId, e);
                }
            }

            log.info("Batch reprocess completed: {} successful out of {}", successCount, deadLetterIds.size());
            return successCount;
        });
    }

    /**
     * 发送死信告警
     */
    private void sendDeadLetterAlert(DeadLetterRecord record) {
        try {
            log.warn("Dead letter alert: recordId={}, channel={}, reason={}, attempts={}",
                    record.getOriginalRecordId(),
                    record.getDeliveryChannel(),
                    record.getReason(),
                    record.getAttemptCount());

            // TODO: 实现告警通知逻辑
            // 1. 发送邮件给管理员
            // 2. 发送钉钉消息
            // 3. 记录监控系统

        } catch (Exception e) {
            log.error("Failed to send dead letter alert for record: {}", record.getOriginalRecordId(), e);
        }
    }

    /**
     * 生成死信记录ID
     */
    private String generateId() {
        return "DL_" + System.currentTimeMillis() + "_" + idGenerator.getAndIncrement();
    }

    /**
     * 死信记录实体
     */
    public static class DeadLetterRecord {
        private final String id;
        private final String originalRecordId;
        private final String notificationId;
        private final DeliveryRecord.DeliveryChannel deliveryChannel;
        private final String recipientAddress;
        private final Integer attemptCount;
        private final Integer maxAttempts;
        private final String responseCode;
        private final String responseMessage;
        private final String errorDetails;
        private final String reason;
        private final LocalDateTime createdAt;
        private DeadLetterStatus status = DeadLetterStatus.PENDING;
        private Integer retryCount = 0;
        private LocalDateTime reprocessedAt;

        public DeadLetterRecord(String id, String originalRecordId, String notificationId,
                               DeliveryRecord.DeliveryChannel deliveryChannel, String recipientAddress,
                               Integer attemptCount, Integer maxAttempts, String responseCode,
                               String responseMessage, String errorDetails, String reason,
                               LocalDateTime createdAt) {
            this.id = id;
            this.originalRecordId = originalRecordId;
            this.notificationId = notificationId;
            this.deliveryChannel = deliveryChannel;
            this.recipientAddress = recipientAddress;
            this.attemptCount = attemptCount;
            this.maxAttempts = maxAttempts;
            this.responseCode = responseCode;
            this.responseMessage = responseMessage;
            this.errorDetails = errorDetails;
            this.reason = reason;
            this.createdAt = createdAt;
        }

        // Getters
        public String getId() { return id; }
        public String getOriginalRecordId() { return originalRecordId; }
        public String getNotificationId() { return notificationId; }
        public DeliveryRecord.DeliveryChannel getDeliveryChannel() { return deliveryChannel; }
        public String getRecipientAddress() { return recipientAddress; }
        public Integer getAttemptCount() { return attemptCount; }
        public Integer getMaxAttempts() { return maxAttempts; }
        public String getResponseCode() { return responseCode; }
        public String getResponseMessage() { return responseMessage; }
        public String getErrorDetails() { return errorDetails; }
        public String getReason() { return reason; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public DeadLetterStatus getStatus() { return status; }
        public Integer getRetryCount() { return retryCount; }
        public LocalDateTime getReprocessedAt() { return reprocessedAt; }

        public void setStatus(DeadLetterStatus status) { this.status = status; }
        public void setRetryCount(Integer retryCount) { this.retryCount = retryCount; }
        public void setReprocessedAt(LocalDateTime reprocessedAt) { this.reprocessedAt = reprocessedAt; }
    }

    /**
     * 死信状态枚举
     */
    public enum DeadLetterStatus {
        PENDING("pending", "待处理"),
        REPROCESSED("reprocessed", "已重新处理"),
        IGNORED("ignored", "已忽略");

        private final String code;
        private final String description;

        DeadLetterStatus(String code, String description) {
            this.code = code;
            this.description = description;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
    }

    /**
     * 死信队列统计信息
     */
    public record DeadLetterStatistics(
        long totalCount,
        Map<DeadLetterStatus, Long> statusCount,
        Map<String, Long> channelCount,
        LocalDateTime generatedAt
    ) {}
}