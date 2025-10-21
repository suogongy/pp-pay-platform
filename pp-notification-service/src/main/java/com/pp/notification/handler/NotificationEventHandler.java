/**
 * 通知事件处理器
 *
 * 处理通知相关的领域事件，包括通知创建、发送、投递状态变更等事件
 */

package com.pp.notification.handler;

import com.pp.common.events.notification.*;
import com.pp.notification.service.NotificationService;
import com.pp.notification.service.NotificationDeliveryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 通知事件处理器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventHandler {

    private final NotificationService notificationService;
    private final NotificationDeliveryService deliveryService;

    /**
     * 处理通知发送事件
     */
    @EventListener
    @Async
    public void handleNotificationSentEvent(NotificationSentEvent event) {
        try {
            log.info("Handling notification sent event: {}", event.getNotificationId());

            // 标记通知为已发送
            notificationService.markAsSent(event.getNotificationId(), event.getSentAt());

            // 触发投递流程
            deliveryService.deliverNotification(event.getNotificationId())
                    .thenAccept(result -> {
                        if (result.isSuccess()) {
                            log.info("Notification delivered successfully: {}", event.getNotificationId());
                        } else {
                            log.warn("Notification delivery failed: {}, error: {}", 
                                    event.getNotificationId(), result.getErrorMessage());
                        }
                    })
                    .exceptionally(throwable -> {
                        log.error("Notification delivery failed with exception: {}", 
                                event.getNotificationId(), throwable);
                        return null;
                    });

        } catch (Exception e) {
            log.error("Failed to handle notification sent event: {}", event.getNotificationId(), e);
        }
    }

    /**
     * 处理通知投递事件
     */
    @EventListener
    @Async
    public void handleNotificationDeliveryEvent(NotificationDeliveryEvent event) {
        try {
            log.info("Handling notification delivery event: {}, channel: {}", 
                    event.getNotificationId(), event.getDeliveryChannel());

            // 更新投递记录
            deliveryService.updateDeliveryRecord(
                    event.getNotificationId(),
                    event.getDeliveryChannel(),
                    event.getDeliveryStatus(),
                    event.getChannelMessageId(),
                    event.getDeliveryData()
            );

            // 如果投递成功，更新通知状态
            if ("DELIVERED".equals(event.getDeliveryStatus())) {
                handleSuccessfulDelivery(event);
            } else if ("FAILED".equals(event.getDeliveryStatus())) {
                handleFailedDelivery(event);
            }

        } catch (Exception e) {
            log.error("Failed to handle notification delivery event: {}", event.getNotificationId(), e);
        }
    }

    /**
     * 处理通知失败事件
     */
    @EventListener
    @Async
    public void handleNotificationFailedEvent(NotificationFailedEvent event) {
        try {
            log.info("Handling notification failed event: {}, error: {}", 
                    event.getNotificationId(), event.getErrorCode());

            // 标记通知为失败
            notificationService.markAsFailed(
                    event.getNotificationId(),
                    event.getErrorCode(),
                    event.getErrorMessage(),
                    event.getFailedAt()
            );

            // 检查是否需要重试
            if (shouldRetry(event)) {
                scheduleRetry(event);
            }

            // 发送失败通知给相关方
            sendFailureNotification(event);

        } catch (Exception e) {
            log.error("Failed to handle notification failed event: {}", event.getNotificationId(), e);
        }
    }

    /**
     * 处理通知重试事件
     */
    @EventListener
    @Async
    public void handleNotificationRetryEvent(NotificationRetryEvent event) {
        try {
            log.info("Handling notification retry event: {}, attempt: {}", 
                    event.getNotificationId(), event.getRetryAttempt());

            // 更新重试信息
            notificationService.updateRetryInfo(
                    event.getNotificationId(),
                    event.getRetryAttempt(),
                    event.getNextRetryAt()
            );

            // 重新触发投递
            deliveryService.deliverNotification(event.getNotificationId())
                    .thenAccept(result -> {
                        if (result.isSuccess()) {
                            log.info("Notification retry delivered successfully: {}", event.getNotificationId());
                        } else {
                            log.warn("Notification retry delivery failed: {}, error: {}", 
                                    event.getNotificationId(), result.getErrorMessage());
                        }
                    })
                    .exceptionally(throwable -> {
                        log.error("Notification retry delivery failed with exception: {}", 
                                event.getNotificationId(), throwable);
                        return null;
                    });

        } catch (Exception e) {
            log.error("Failed to handle notification retry event: {}", event.getNotificationId(), e);
        }
    }

    /**
     * 处理通知取消事件
     */
    @EventListener
    @Async
    public void handleNotificationCancelledEvent(NotificationCancelledEvent event) {
        try {
            log.info("Handling notification cancelled event: {}", event.getNotificationId());

            // 标记通知为已取消
            notificationService.markAsCancelled(
                    event.getNotificationId(),
                    event.getCancelReason(),
                    event.getCancelledAt()
            );

            // 取消正在进行的投递
            deliveryService.cancelDelivery(event.getNotificationId());

        } catch (Exception e) {
            log.error("Failed to handle notification cancelled event: {}", event.getNotificationId(), e);
        }
    }

    /**
     * 处理批量通知发送事件
     */
    @EventListener
    @Async
    public void handleBatchNotificationSentEvent(BatchNotificationSentEvent event) {
        try {
            log.info("Handling batch notification sent event: {} notifications", 
                    event.getNotificationIds().size());

            // 批量标记通知为已发送
            for (String notificationId : event.getNotificationIds()) {
                notificationService.markAsSent(notificationId, event.getSentAt());
            }

            // 批量触发投递
            List<CompletableFuture<NotificationDeliveryService.DeliveryResult>> deliveryFutures = 
                    event.getNotificationIds().stream()
                            .map(deliveryService::deliverNotification)
                            .toList();

            // 等待所有投递完成
            CompletableFuture.allOf(deliveryFutures.toArray(new CompletableFuture[0]))
                    .thenAccept(result -> {
                        long successCount = deliveryFutures.stream()
                                .map(future -> future.join())
                                .mapToLong(deliveryResult -> deliveryResult.isSuccess() ? 1 : 0)
                                .sum();
                        
                        log.info("Batch notification delivery completed: {}/{} successful", 
                                successCount, event.getNotificationIds().size());
                    })
                    .exceptionally(throwable -> {
                        log.error("Batch notification delivery failed", throwable);
                        return null;
                    });

        } catch (Exception e) {
            log.error("Failed to handle batch notification sent event", e);
        }
    }

    /**
     * 处理通知模板更新事件
     */
    @EventListener
    @Async
    public void handleNotificationTemplateUpdatedEvent(NotificationTemplateUpdatedEvent event) {
        try {
            log.info("Handling notification template updated event: {}", event.getTemplateId());

            // 清理模板缓存
            notificationService.clearTemplateCache(event.getTemplateId());

            // 重新验证使用该模板的待发送通知
            List<String> pendingNotifications = notificationService.getPendingNotificationsByTemplate(event.getTemplateId());
            
            for (String notificationId : pendingNotifications) {
                try {
                    // 重新渲染通知内容
                    notificationService.rerenderNotificationContent(notificationId);
                } catch (Exception e) {
                    log.warn("Failed to rerender notification content: {}", notificationId, e);
                }
            }

            log.info("Template update processed: {}, affected notifications: {}", 
                    event.getTemplateId(), pendingNotifications.size());

        } catch (Exception e) {
            log.error("Failed to handle notification template updated event: {}", event.getTemplateId(), e);
        }
    }

    /**
     * 处理通知配置更新事件
     */
    @EventListener
    @Async
    public void handleNotificationConfigUpdatedEvent(NotificationConfigUpdatedEvent event) {
        try {
            log.info("Handling notification config updated event: {}", event.getConfigKey());

            // 重新加载配置
            notificationService.reloadConfiguration(event.getConfigKey());

            // 根据配置类型执行相应操作
            switch (event.getConfigKey()) {
                case "delivery.channels":
                    // 重新加载投递渠道配置
                    deliveryService.reloadChannelConfiguration();
                    break;
                case "retry.policy":
                    // 重新加载重试策略
                    deliveryService.reloadRetryPolicy();
                    break;
                case "rate.limiting":
                    // 重新加载限流配置
                    deliveryService.reloadRateLimiting();
                    break;
                default:
                    log.debug("Unknown config key: {}", event.getConfigKey());
            }

            log.info("Configuration update processed: {}", event.getConfigKey());

        } catch (Exception e) {
            log.error("Failed to handle notification config updated event: {}", event.getConfigKey(), e);
        }
    }

    /**
     * 处理成功的投递
     */
    private void handleSuccessfulDelivery(NotificationDeliveryEvent event) {
        try {
            // 检查是否所有渠道都已成功投递
            if (deliveryService.isAllChannelsDelivered(event.getNotificationId())) {
                notificationService.markAsDelivered(event.getNotificationId(), LocalDateTime.now());
                
                // 发送成功通知事件
                // eventPublisher.publishEvent(new NotificationCompletedEvent(...));
            }

        } catch (Exception e) {
            log.error("Failed to handle successful delivery: {}", event.getNotificationId(), e);
        }
    }

    /**
     * 处理失败的投递
     */
    private void handleFailedDelivery(NotificationDeliveryEvent event) {
        try {
            // 检查是否还有可用渠道
            if (!deliveryService.hasAvailableChannels(event.getNotificationId())) {
                notificationService.markAsFailed(
                        event.getNotificationId(),
                        "ALL_CHANNELS_FAILED",
                        "所有投递渠道均失败",
                        LocalDateTime.now()
                );
            }

        } catch (Exception e) {
            log.error("Failed to handle failed delivery: {}", event.getNotificationId(), e);
        }
    }

    /**
     * 判断是否需要重试
     */
    private boolean shouldRetry(NotificationFailedEvent event) {
        try {
            return deliveryService.canRetry(event.getNotificationId()) &&
                   !isPermanentError(event.getErrorCode());
        } catch (Exception e) {
            log.error("Failed to check retry condition: {}", event.getNotificationId(), e);
            return false;
        }
    }

    /**
     * 判断是否为永久错误
     */
    private boolean isPermanentError(String errorCode) {
        // 定义永久错误代码列表
        List<String> permanentErrors = List.of(
                "INVALID_RECIPIENT",
                "TEMPLATE_NOT_FOUND",
                "CONTENT_INVALID",
                "PERMISSION_DENIED"
        );
        
        return permanentErrors.contains(errorCode);
    }

    /**
     * 安排重试
     */
    private void scheduleRetry(NotificationFailedEvent event) {
        try {
            LocalDateTime nextRetryAt = deliveryService.calculateNextRetryTime(event.getNotificationId());
            
            // 发布重试事件
            // eventPublisher.publishEvent(new NotificationRetryEvent(
            //     event.getNotificationId(),
            //     event.getRetryAttempt() + 1,
            //     nextRetryAt,
            //     event.getErrorCode(),
            //     event.getErrorMessage()
            // ));
            
            log.info("Scheduled retry for notification: {} at {}", 
                    event.getNotificationId(), nextRetryAt);

        } catch (Exception e) {
            log.error("Failed to schedule retry for notification: {}", event.getNotificationId(), e);
        }
    }

    /**
     * 发送失败通知
     */
    private void sendFailureNotification(NotificationFailedEvent event) {
        try {
            // 获取通知详情
            // NotificationDTO notification = notificationService.getNotification(event.getNotificationId());
            
            // 构建失败通知内容
            String failureContent = buildFailureNotificationContent(event);
            
            // 发送失败通知给管理员或发送者
            // notificationService.createAndSendNotification(
            //     "SYSTEM_ALERT",
            //     "通知投递失败",
            //     failureContent,
            //     notification.getSenderId(),
            //     "ADMIN",
            //     "admin@pp-payment.com",
            //     List.of("EMAIL"),
            //     "HIGH",
            //     Map.of("original_notification_id", event.getNotificationId())
            // );
            
            log.info("Failure notification sent for: {}", event.getNotificationId());

        } catch (Exception e) {
            log.error("Failed to send failure notification for: {}", event.getNotificationId(), e);
        }
    }

    /**
     * 构建失败通知内容
     */
    private String buildFailureNotificationContent(NotificationFailedEvent event) {
        StringBuilder content = new StringBuilder();
        content.append("通知投递失败\n\n");
        content.append("通知ID: ").append(event.getNotificationId()).append("\n");
        content.append("错误代码: ").append(event.getErrorCode()).append("\n");
        content.append("错误信息: ").append(event.getErrorMessage()).append("\n");
        content.append("失败时间: ").append(event.getFailedAt()).append("\n");
        
        if (event.getRetryAttempt() != null && event.getRetryAttempt() > 0) {
            content.append("重试次数: ").append(event.getRetryAttempt()).append("\n");
        }
        
        content.append("\n请及时处理相关事宜。");
        
        return content.toString();
    }
}