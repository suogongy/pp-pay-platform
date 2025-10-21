/**
 * 重试服务
 *
 * 负责处理失败通知的重试逻辑和死信队列管理
 */

package com.pp.notification.service;

import com.pp.notification.domain.DeliveryRecord;
import com.pp.notification.domain.Notification;
import com.pp.notification.repository.DeliveryRecordRepository;
import com.pp.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * 重试服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RetryService {

    private final DeliveryRecordRepository deliveryRecordRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryService deliveryService;
    private final DeadLetterQueueService deadLetterQueueService;

    /**
     * 处理可重试的投递记录
     */
    @Scheduled(fixedDelay = 60000) // 每分钟执行一次
    @Async
    public CompletableFuture<Integer> processRetryableDeliveries() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Starting to process retryable deliveries");

                // 查询可重试的投递记录
                List<DeliveryRecord> retryableRecords = deliveryRecordRepository.findRetryableRecords();

                int retriedCount = 0;
                int failedCount = 0;

                for (DeliveryRecord record : retryableRecords) {
                    try {
                        if (processRetryableRecord(record)) {
                            retriedCount++;
                        } else {
                            failedCount++;
                        }
                    } catch (Exception e) {
                        log.error("Failed to process retryable record: {}", record.getRecordId(), e);
                        failedCount++;
                    }
                }

                log.info("Retry processing completed: {} retried, {} failed", retriedCount, failedCount);
                return retriedCount;

            } catch (Exception e) {
                log.error("Failed to process retryable deliveries", e);
                return 0;
            }
        });
    }

    /**
     * 处理超时的投递记录
     */
    @Scheduled(fixedDelay = 300000) // 每5分钟执行一次
    @Async
    public CompletableFuture<Integer> processTimeoutDeliveries() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Starting to process timeout deliveries");

                // 查询超时的投递记录（超过30分钟仍在处理中）
                List<DeliveryRecord> timeoutRecords = deliveryRecordRepository.findAll().stream()
                        .filter(record -> record.getDeliveryStatus() == DeliveryRecord.DeliveryStatus.ATTEMPTING &&
                                record.getLastAttemptAt() != null &&
                                record.getLastAttemptAt().plusMinutes(30).isBefore(LocalDateTime.now()))
                        .toList();

                int handledCount = 0;

                for (DeliveryRecord record : timeoutRecords) {
                    try {
                        if (processTimeoutRecord(record)) {
                            handledCount++;
                        }
                    } catch (Exception e) {
                        log.error("Failed to process timeout record: {}", record.getRecordId(), e);
                    }
                }

                log.info("Timeout processing completed: {} handled", handledCount);
                return handledCount;

            } catch (Exception e) {
                log.error("Failed to process timeout deliveries", e);
                return 0;
            }
        });
    }

    /**
     * 清理过期的死信记录
     */
    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2点执行
    @Async
    public CompletableFuture<Integer> cleanupExpiredDeadLetterRecords() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Starting to cleanup expired dead letter records");

                int cleanedCount = deadLetterQueueService.cleanupExpiredRecords(7); // 清理7天前的记录

                log.info("Dead letter cleanup completed: {} records cleaned", cleanedCount);
                return cleanedCount;

            } catch (Exception e) {
                log.error("Failed to cleanup expired dead letter records", e);
                return 0;
            }
        });
    }

    /**
     * 手动重试投递记录
     */
    @Transactional
    public boolean retryDeliveryRecord(String recordId, String reason) {
        try {
            DeliveryRecord record = deliveryRecordRepository.findById(recordId).orElse(null);
            if (record == null) {
                log.warn("Delivery record not found: {}", recordId);
                return false;
            }

            if (!record.canRetry()) {
                log.warn("Delivery record cannot be retried: {}", recordId);
                return false;
            }

            return processRetryableRecord(record);

        } catch (Exception e) {
            log.error("Failed to retry delivery record: {}", recordId, e);
            return false;
        }
    }

    /**
     * 批量重试投递记录
     */
    @Transactional
    public int batchRetryDeliveryRecords(List<String> recordIds, String reason) {
        int successCount = 0;

        for (String recordId : recordIds) {
            try {
                if (retryDeliveryRecord(recordId, reason)) {
                    successCount++;
                }
            } catch (Exception e) {
                log.error("Failed to retry delivery record in batch: {}", recordId, e);
            }
        }

        return successCount;
    }

    /**
     * 重新投递通知的所有失败记录
     */
    @Transactional
    public int retryNotificationDeliveries(String notificationId, String reason) {
        try {
            List<DeliveryRecord> records = deliveryRecordRepository.findByNotificationId(notificationId);
            List<String> failedRecordIds = records.stream()
                    .filter(DeliveryRecord::canRetry)
                    .map(DeliveryRecord::getRecordId)
                    .toList();

            return batchRetryDeliveryRecords(failedRecordIds, reason);

        } catch (Exception e) {
            log.error("Failed to retry notification deliveries: {}", notificationId, e);
            return 0;
        }
    }

    /**
     * 将记录移入死信队列
     */
    @Transactional
    public boolean moveToDeadLetterQueue(String recordId, String reason) {
        try {
            DeliveryRecord record = deliveryRecordRepository.findById(recordId).orElse(null);
            if (record == null) {
                log.warn("Delivery record not found: {}", recordId);
                return false;
            }

            // 将记录移入死信队列
            deadLetterQueueService.addToDeadLetterQueue(record, reason);

            // 标记记录为已移入死信队列
            record.markAsMovedToDeadLetter(reason);
            deliveryRecordRepository.save(record);

            log.info("Moved delivery record to dead letter queue: {}, reason: {}", recordId, reason);
            return true;

        } catch (Exception e) {
            log.error("Failed to move record to dead letter queue: {}", recordId, e);
            return false;
        }
    }

    /**
     * 从死信队列重新处理记录
     */
    @Transactional
    public boolean reprocessFromDeadLetterQueue(String deadLetterId) {
        try {
            return deadLetterQueueService.reprocessFromDeadLetterQueue(deadLetterId);

        } catch (Exception e) {
            log.error("Failed to reprocess from dead letter queue: {}", deadLetterId, e);
            return false;
        }
    }

    /**
     * 处理单个可重试记录
     */
    private boolean processRetryableRecord(DeliveryRecord record) {
        try {
            log.info("Processing retryable record: {}", record.getRecordId());

            // 检查是否到了重试时间
            if (record.getNextRetryAt() != null && record.getNextRetryAt().isAfter(LocalDateTime.now())) {
                log.debug("Record not yet ready for retry: {}", record.getRecordId());
                return false;
            }

            // 获取关联的通知
            Notification notification = notificationRepository.findById(record.getNotificationId()).orElse(null);
            if (notification == null) {
                log.warn("Notification not found for record: {}", record.getRecordId());
                moveToDeadLetterQueue(record.getRecordId(), "关联通知不存在");
                return false;
            }

            // 重置投递记录状态
            record.resetForRetry();
            deliveryRecordRepository.save(record);

            // 重新投递
            CompletableFuture<Boolean> retryResult = deliveryService.deliverToChannel(
                    notification,
                    NotificationDeliveryService.DeliveryChannel.valueOf(record.getDeliveryChannel().name())
            );

            boolean success = retryResult.get();
            if (success) {
                log.info("Successfully retried delivery: {}", record.getRecordId());
            } else {
                log.warn("Retry failed for delivery: {}", record.getRecordId());
            }

            return success;

        } catch (Exception e) {
            log.error("Failed to process retryable record: {}", record.getRecordId(), e);
            return false;
        }
    }

    /**
     * 处理超时记录
     */
    private boolean processTimeoutRecord(DeliveryRecord record) {
        try {
            log.info("Processing timeout record: {}", record.getRecordId());

            // 标记为超时
            record.markAsTimeout();
            deliveryRecordRepository.save(record);

            // 获取关联的通知
            Notification notification = notificationRepository.findById(record.getNotificationId()).orElse(null);
            if (notification != null) {
                deliveryService.updateNotificationStatus(notification, record);
            }

            // 检查是否还可以重试
            if (record.canRetry()) {
                log.info("Scheduling retry for timeout record: {}", record.getRecordId());
                return processRetryableRecord(record);
            } else {
                log.warn("Moving timeout record to dead letter queue: {}", record.getRecordId());
                moveToDeadLetterQueue(record.getRecordId(), "投递超时且达到最大重试次数");
                return false;
            }

        } catch (Exception e) {
            log.error("Failed to process timeout record: {}", record.getRecordId(), e);
            return false;
        }
    }

    /**
     * 获取重试统计信息
     */
    public RetryStatistics getRetryStatistics() {
        try {
            long totalRetryable = deliveryRecordRepository.findRetryableRecords().size();
            long totalFailed = deliveryRecordRepository.findFinallyFailedRecords().size();
            long totalTimeout = deliveryRecordRepository.findAll().stream()
                    .filter(r -> r.getDeliveryStatus() == DeliveryRecord.DeliveryStatus.ATTEMPTING &&
                            r.getLastAttemptAt() != null &&
                            r.getLastAttemptAt().plusMinutes(30).isBefore(LocalDateTime.now()))
                    .count();

            return new RetryStatistics(
                totalRetryable,
                totalFailed,
                totalTimeout,
                deadLetterQueueService.getDeadLetterQueueSize()
            );

        } catch (Exception e) {
            log.error("Failed to get retry statistics", e);
            return new RetryStatistics(0, 0, 0, 0);
        }
    }

    /**
     * 重试统计信息
     */
    public record RetryStatistics(
        long retryableCount,
        long failedCount,
        long timeoutCount,
        long deadLetterQueueSize
    ) {}
}