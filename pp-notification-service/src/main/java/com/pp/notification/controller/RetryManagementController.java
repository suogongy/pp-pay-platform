/**
 * 重试管理控制器
 *
 * 提供重试和死信队列管理的REST API
 */

package com.pp.notification.controller;

import com.pp.common.dto.PageResult;
import com.pp.common.dto.Result;
import com.pp.notification.dto.DeliveryRecordDto;
import com.pp.notification.service.DeadLetterQueueService;
import com.pp.notification.service.RetryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 重试管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/retry")
@RequiredArgsConstructor
public class RetryManagementController {

    private final RetryService retryService;
    private final DeadLetterQueueService deadLetterQueueService;

    /**
     * 手动重试投递记录
     */
    @PostMapping("/delivery/{recordId}")
    public ResponseEntity<Result<Boolean>> retryDelivery(@PathVariable String recordId,
                                                        @RequestParam(required = false) String reason) {
        try {
            boolean success = retryService.retryDeliveryRecord(recordId, reason);
            return ResponseEntity.ok(Result.success(success));
        } catch (Exception e) {
            log.error("Failed to retry delivery: {}", recordId, e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("重试投递失败: " + e.getMessage()));
        }
    }

    /**
     * 批量重试投递记录
     */
    @PostMapping("/delivery/batch")
    public ResponseEntity<Result<Integer>> batchRetryDeliveries(@Valid @RequestBody DeliveryRecordDto.BatchRetryDeliveryRequest request) {
        try {
            int successCount = retryService.batchRetryDeliveryRecords(request.getRecordIds(), request.getReason());
            return ResponseEntity.ok(Result.success(successCount));
        } catch (Exception e) {
            log.error("Failed to batch retry deliveries", e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("批量重试投递失败: " + e.getMessage()));
        }
    }

    /**
     * 重试通知的所有失败记录
     */
    @PostMapping("/notification/{notificationId}")
    public ResponseEntity<Result<Integer>> retryNotificationDeliveries(@PathVariable String notificationId,
                                                                      @RequestParam(required = false) String reason) {
        try {
            int successCount = retryService.retryNotificationDeliveries(notificationId, reason);
            return ResponseEntity.ok(Result.success(successCount));
        } catch (Exception e) {
            log.error("Failed to retry notification deliveries: {}", notificationId, e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("重试通知投递失败: " + e.getMessage()));
        }
    }

    /**
     * 将记录移入死信队列
     */
    @PostMapping("/dead-letter/move/{recordId}")
    public ResponseEntity<Result<Boolean>> moveToDeadLetterQueue(@PathVariable String recordId,
                                                               @RequestParam(required = false) String reason) {
        try {
            boolean success = retryService.moveToDeadLetterQueue(recordId, reason != null ? reason : "手动移入死信队列");
            return ResponseEntity.ok(Result.success(success));
        } catch (Exception e) {
            log.error("Failed to move record to dead letter queue: {}", recordId, e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("移入死信队列失败: " + e.getMessage()));
        }
    }

    /**
     * 从死信队列重新处理记录
     */
    @PostMapping("/dead-letter/reprocess/{deadLetterId}")
    public ResponseEntity<Result<Boolean>> reprocessFromDeadLetterQueue(@PathVariable String deadLetterId) {
        try {
            boolean success = retryService.reprocessFromDeadLetterQueue(deadLetterId);
            return ResponseEntity.ok(Result.success(success));
        } catch (Exception e) {
            log.error("Failed to reprocess from dead letter queue: {}", deadLetterId, e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("从死信队列重新处理失败: " + e.getMessage()));
        }
    }

    /**
     * 批量从死信队列重新处理记录
     */
    @PostMapping("/dead-letter/batch-reprocess")
    public ResponseEntity<Result<Integer>> batchReprocessDeadLetterRecords(@RequestBody List<String> deadLetterIds) {
        try {
            return ResponseEntity.ok(Result.success(0)); // TODO: 实现批量重新处理
        } catch (Exception e) {
            log.error("Failed to batch reprocess dead letter records", e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("批量从死信队列重新处理失败: " + e.getMessage()));
        }
    }

    /**
     * 获取重试统计信息
     */
    @GetMapping("/statistics")
    public ResponseEntity<Result<RetryService.RetryStatistics>> getRetryStatistics() {
        try {
            RetryService.RetryStatistics statistics = retryService.getRetryStatistics();
            return ResponseEntity.ok(Result.success(statistics));
        } catch (Exception e) {
            log.error("Failed to get retry statistics", e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("获取重试统计失败: " + e.getMessage()));
        }
    }

    /**
     * 获取死信队列记录列表
     */
    @GetMapping("/dead-letter")
    public ResponseEntity<Result<PageResult<DeadLetterQueueService.DeadLetterRecord>>> getDeadLetterRecords(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        try {
            List<DeadLetterQueueService.DeadLetterRecord> records = deadLetterQueueService.getDeadLetterRecords(page, size);
            long totalCount = deadLetterQueueService.getDeadLetterQueueSize();

            PageResult<DeadLetterQueueService.DeadLetterRecord> result = new PageResult<>(
                    records, page, size, totalCount, (int) Math.ceil((double) totalCount / size)
            );

            return ResponseEntity.ok(Result.success(result));
        } catch (Exception e) {
            log.error("Failed to get dead letter records", e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("获取死信队列记录失败: " + e.getMessage()));
        }
    }

    /**
     * 获取死信记录详情
     */
    @GetMapping("/dead-letter/{deadLetterId}")
    public ResponseEntity<Result<DeadLetterQueueService.DeadLetterRecord>> getDeadLetterRecord(@PathVariable String deadLetterId) {
        try {
            DeadLetterQueueService.DeadLetterRecord record = deadLetterQueueService.getDeadLetterRecord(deadLetterId);
            if (record == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(Result.success(record));
        } catch (Exception e) {
            log.error("Failed to get dead letter record: {}", deadLetterId, e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("获取死信记录详情失败: " + e.getMessage()));
        }
    }

    /**
     * 获取死信队列统计信息
     */
    @GetMapping("/dead-letter/statistics")
    public ResponseEntity<Result<DeadLetterQueueService.DeadLetterStatistics>> getDeadLetterStatistics() {
        try {
            DeadLetterQueueService.DeadLetterStatistics statistics = deadLetterQueueService.getDeadLetterStatistics();
            return ResponseEntity.ok(Result.success(statistics));
        } catch (Exception e) {
            log.error("Failed to get dead letter statistics", e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("获取死信队列统计失败: " + e.getMessage()));
        }
    }

    /**
     * 清理过期的死信记录
     */
    @DeleteMapping("/dead-letter/cleanup")
    public ResponseEntity<Result<Integer>> cleanupExpiredDeadLetterRecords(@RequestParam(defaultValue = "7") int daysToKeep) {
        try {
            int cleanedCount = deadLetterQueueService.cleanupExpiredRecords(daysToKeep);
            return ResponseEntity.ok(Result.success(cleanedCount));
        } catch (Exception e) {
            log.error("Failed to cleanup expired dead letter records", e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("清理过期死信记录失败: " + e.getMessage()));
        }
    }

    /**
     * 手动触发重试处理
     */
    @PostMapping("/process")
    public ResponseEntity<Result<Map<String, Integer>>> manualProcessRetry() {
        try {
            // 这里可以手动触发重试处理
            Map<String, Integer> result = Map.of(
                "retryable_processed", 0,
                "timeout_processed", 0
            );

            // TODO: 实现手动触发重试逻辑

            return ResponseEntity.ok(Result.success(result));
        } catch (Exception e) {
            log.error("Failed to manual process retry", e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("手动触发重试处理失败: " + e.getMessage()));
        }
    }

    /**
     * 获取重试配置信息
     */
    @GetMapping("/config")
    public ResponseEntity<Result<Map<String, Object>>> getRetryConfig() {
        try {
            Map<String, Object> config = Map.of(
                "max_retry_attempts", 3,
                "retry_delay_seconds", 60,
                "timeout_minutes", 30,
                "dead_letter_retention_days", 7,
                "retry_intervals", List.of(1, 5, 15, 30, 60) // 分钟
            );

            return ResponseEntity.ok(Result.success(config));
        } catch (Exception e) {
            log.error("Failed to get retry config", e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("获取重试配置失败: " + e.getMessage()));
        }
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<Result<Map<String, Object>>> healthCheck() {
        try {
            RetryService.RetryStatistics retryStats = retryService.getRetryStatistics();
            DeadLetterQueueService.DeadLetterStatistics deadLetterStats = deadLetterQueueService.getDeadLetterStatistics();

            Map<String, Object> health = Map.of(
                "status", "UP",
                "retry_service", Map.of(
                    "retryable_count", retryStats.retryableCount(),
                    "failed_count", retryStats.failedCount(),
                    "timeout_count", retryStats.timeoutCount()
                ),
                "dead_letter_queue", Map.of(
                    "total_count", deadLetterStats.totalCount(),
                    "pending_count", deadLetterStats.statusCount().getOrDefault(DeadLetterQueueService.DeadLetterStatus.PENDING, 0L),
                    "reprocessed_count", deadLetterStats.statusCount().getOrDefault(DeadLetterQueueService.DeadLetterStatus.REPROCESSED, 0L)
                ),
                "timestamp", System.currentTimeMillis()
            );

            return ResponseEntity.ok(Result.success(health));
        } catch (Exception e) {
            log.error("Health check failed", e);
            return ResponseEntity.internalServerError()
                    .body(Result.error("健康检查失败"));
        }
    }
}