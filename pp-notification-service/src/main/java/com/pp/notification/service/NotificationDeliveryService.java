/**
 * 通知投递服务
 *
 * 负责通知的实际投递、重试机制和状态跟踪
 */

package com.pp.notification.service;

import com.pp.notification.domain.DeliveryRecord;
import com.pp.notification.domain.Notification;
import com.pp.notification.repository.DeliveryRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * 通知投递服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDeliveryService {

    private final DeliveryRecordRepository deliveryRecordRepository;
    private final NotificationRepository notificationRepository;
    private final EmailDeliveryService emailDeliveryService;
    private final SmsDeliveryService smsDeliveryService;
    private final WebhookDeliveryService webhookDeliveryService;
    private final DingTalkDeliveryService dingTalkDeliveryService;
    private final WechatDeliveryService wechatDeliveryService;
    private final PushDeliveryService pushDeliveryService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 投递通知
     */
    @Async
    public CompletableFuture<Boolean> deliverNotification(Notification notification) {
        try {
            log.info("Starting delivery for notification: {}", notification.getNotificationId());

            // 根据通知类型确定投递渠道
            List<DeliveryChannel> channels = determineDeliveryChannels(notification);

            // 为每个渠道创建投递记录
            for (DeliveryChannel channel : channels) {
                DeliveryRecord record = DeliveryRecord.create(
                        notification.getNotificationId(),
                        DeliveryRecord.DeliveryChannel.valueOf(channel.name()),
                        notification.getRecipientAddress()
                );
                deliveryRecordRepository.save(record);
            }

            // 并行投递到所有渠道
            CompletableFuture<Boolean>[] deliveryFutures = channels.stream()
                    .map(channel -> deliverToChannel(notification, channel))
                    .toArray(CompletableFuture[]::new);

            // 等待所有投递完成
            CompletableFuture<Void> allDeliveries = CompletableFuture.allOf(deliveryFutures);

            return allDeliveries.thenApply(v -> {
                // 至少一个渠道投递成功即为成功
                boolean anySuccess = false;
                for (CompletableFuture<Boolean> future : deliveryFutures) {
                    try {
                        if (future.get()) {
                            anySuccess = true;
                            break;
                        }
                    } catch (Exception e) {
                        log.error("Error checking delivery result", e);
                    }
                }
                return anySuccess;
            });

        } catch (Exception e) {
            log.error("Failed to deliver notification: {}", notification.getNotificationId(), e);
            return CompletableFuture.completedFuture(false);
        }
    }

    /**
     * 投递到指定渠道
     */
    private CompletableFuture<Boolean> deliverToChannel(Notification notification, DeliveryChannel channel) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                DeliveryRecord record = deliveryRecordRepository
                        .findByNotificationIdAndDeliveryChannel(
                                notification.getNotificationId(),
                                DeliveryRecord.DeliveryChannel.valueOf(channel.name()))
                        .orElseThrow(() -> new IllegalStateException(
                                "Delivery record not found for channel: " + channel));

                record.startAttempt();
                deliveryRecordRepository.save(record);

                boolean success = false;
                String responseCode = null;
                String responseMessage = null;
                String providerResponse = null;

                // 根据渠道选择投递服务
                switch (channel) {
                    case EMAIL:
                        EmailDeliveryResult emailResult = emailDeliveryService.sendEmail(
                                notification.getRecipientAddress(),
                                notification.getSubject(),
                                notification.getContent()
                        );
                        success = emailResult.isSuccess();
                        responseCode = emailResult.getResponseCode();
                        responseMessage = emailResult.getResponseMessage();
                        providerResponse = emailResult.getProviderResponse();
                        break;

                    case SMS:
                        SmsDeliveryResult smsResult = smsDeliveryService.sendSms(
                                notification.getRecipientAddress(),
                                notification.getContent()
                        );
                        success = smsResult.isSuccess();
                        responseCode = smsResult.getResponseCode();
                        responseMessage = smsResult.getResponseMessage();
                        providerResponse = smsResult.getProviderResponse();
                        break;

                    case WEBHOOK:
                        WebhookDeliveryResult webhookResult = webhookDeliveryService.sendWebhook(
                                notification.getRecipientAddress(),
                                notification.getContent()
                        );
                        success = webhookResult.isSuccess();
                        responseCode = webhookResult.getResponseCode();
                        responseMessage = webhookResult.getResponseMessage();
                        providerResponse = webhookResult.getProviderResponse();
                        break;

                    case DINGTALK:
                        DingTalkDeliveryResult dingtalkResult = dingTalkDeliveryService.sendMessage(
                                notification.getRecipientAddress(),
                                notification.getSubject(),
                                notification.getContent()
                        );
                        success = dingtalkResult.isSuccess();
                        responseCode = dingtalkResult.getResponseCode();
                        responseMessage = dingtalkResult.getResponseMessage();
                        providerResponse = dingtalkResult.getProviderResponse();
                        break;

                    case WECHAT:
                        WechatDeliveryResult wechatResult = wechatDeliveryService.sendMessage(
                                notification.getRecipientAddress(),
                                notification.getSubject(),
                                notification.getContent()
                        );
                        success = wechatResult.isSuccess();
                        responseCode = wechatResult.getResponseCode();
                        responseMessage = wechatResult.getResponseMessage();
                        providerResponse = wechatResult.getProviderResponse();
                        break;

                    case PUSH:
                        PushDeliveryService.PushDeliveryResult pushResult = pushDeliveryService.sendAppPush(
                                notification.getRecipientAddress(),
                                notification.getSubject(),
                                notification.getContent(),
                                null
                        );
                        success = pushResult.isSuccess();
                        responseCode = pushResult.getResponseCode();
                        responseMessage = pushResult.getResponseMessage();
                        providerResponse = pushResult.getProviderResponse();
                        break;

                    default:
                        log.warn("Unsupported delivery channel: {}", channel);
                        return false;
                }

                // 更新投递记录
                if (success) {
                    record.markAsSuccess(responseCode, responseMessage, providerResponse);
                    log.info("Successfully delivered notification: {} via channel: {}",
                            notification.getNotificationId(), channel);
                } else {
                    record.markAsFailed(responseMessage, responseCode, providerResponse);
                    log.warn("Failed to deliver notification: {} via channel: {}, error: {}",
                            notification.getNotificationId(), channel, responseMessage);
                }

                deliveryRecordRepository.save(record);

                // 更新通知状态
                updateNotificationStatus(notification, record);

                return success;

            } catch (Exception e) {
                log.error("Error delivering notification: {} via channel: {}",
                        notification.getNotificationId(), channel, e);
                return false;
            }
        });
    }

    /**
     * 更新通知状态
     */
    private void updateNotificationStatus(Notification notification, DeliveryRecord record) {
        try {
            boolean needsUpdate = false;

            // 如果有投递记录成功，标记通知为已发送
            if (record.isSuccessful() && notification.getStatus() == Notification.NotificationStatus.SENDING) {
                notification.markAsSent(record.getDeliveryChannel().name(), record.getResponseCode(), record.getResponseMessage());
                needsUpdate = true;
            }

            // 如果所有投递记录都失败，标记通知为失败
            List<DeliveryRecord> allRecords = deliveryRecordRepository.findByNotificationId(notification.getNotificationId());
            boolean allFailed = allRecords.stream().allMatch(DeliveryRecord::isFinallyFailed);
            if (allFailed && notification.getStatus() == Notification.Status.SENDING) {
                notification.markAsFailed("All delivery channels failed", "DELIVERY_FAILED");
                needsUpdate = true;
            }

            if (needsUpdate) {
                notificationRepository.save(notification);
            }

        } catch (Exception e) {
            log.error("Error updating notification status: {}", notification.getNotificationId(), e);
        }
    }

    /**
     * 重试失败的通知
     */
    @Async
    public CompletableFuture<Integer> retryFailedNotifications() {
        return CompletableFuture.supplyAsync(() -> {
            int retriedCount = 0;

            // 查询可以重试的投递记录
            List<DeliveryRecord> retryableRecords = deliveryRecordRepository.findAll().stream()
                    .filter(DeliveryRecord::canRetry)
                    .toList();

            for (DeliveryRecord record : retryableRecords) {
                try {
                    // 获取关联的通知
                    Notification notification = notificationRepository.findById(record.getNotificationId())
                            .orElse(null);

                    if (notification == null) {
                        log.warn("Notification not found for delivery record: {}", record.getRecordId());
                        continue;
                    }

                    // 重置投递记录状态
                    record.resetForRetry();
                    deliveryRecordRepository.save(record);

                    // 重新投递
                    CompletableFuture<Boolean> deliveryResult = deliverToChannel(notification,
                            DeliveryChannel.valueOf(record.getDeliveryChannel().name()));

                    if (deliveryResult.get()) {
                        retriedCount++;
                        log.info("Successfully retried delivery: {}", record.getRecordId());
                    }

                } catch (Exception e) {
                    log.error("Failed to retry delivery: {}", record.getRecordId(), e);
                }
            }

            log.info("Retried {} failed deliveries", retriedCount);
            return retriedCount;
        });
    }

    /**
     * 处理超时的投递
     */
    @Async
    public CompletableFuture<Integer> handleTimeoutDeliveries() {
        return CompletableFuture.supplyAsync(()() {
            int handledCount = 0;

            // 查询超时的投递记录
            List<DeliveryRecord> timeoutRecords = deliveryRecordRepository.findAll().stream()
                    .filter(record -> record.getDeliveryStatus() == DeliveryRecord.DeliveryStatus.ATTEMPTING &&
                            record.getLastAttemptAt().plusMinutes(30).isBefore(LocalDateTime.now()))
                    .toList();

            for (DeliveryRecord record : timeoutRecords) {
                try {
                    record.markAsTimeout();
                    deliveryRecordRepository.save(record);

                    // 获取关联的通知
                    Notification notification = notificationRepository.findById(record.getNotificationId())
                            .orElse(null);

                    if (notification != null) {
                        updateNotificationStatus(notification, record);
                    }

                    handledCount++;
                    log.info("Handled timeout delivery: {}", record.getRecordId());

                } catch (Exception e) {
                    log.error("Failed to handle timeout delivery: {}", record.getRecordId(), e);
                }
            }

            log.info("Handled {} timeout deliveries", handledCount);
            return handledCount;
        });
    }

    /**
     * 批量投递通知
     */
    @Async
    public CompletableFuture<Integer> deliverBatchNotifications(List<Notification> notifications) {
        return CompletableFuture.supplyAsync(() -> {
            int successCount = 0;

            for (Notification notification : notifications) {
                try {
                    CompletableFuture<Boolean> result = deliverNotification(notification);
                    if (result.get(30, TimeUnit.SECONDS)) {
                        successCount++;
                    }
                } catch (Exception e) {
                    log.error("Failed to deliver notification in batch: {}", notification.getNotificationId(), e);
                }
            }

            log.info("Batch delivered notifications: {}/{}", successCount, notifications.size());
            return successCount;
        });
    }

    /**
     * 获取投递记录
     */
    public List<DeliveryRecord> getDeliveryRecords(String notificationId) {
        return deliveryRecordRepository.findByNotificationId(notificationId);
    }

    /**
     * 获取通知的投递统计
     */
    public DeliveryStatistics getDeliveryStatistics(String notificationId) {
        List<DeliveryRecord> records = deliveryRecordRepository.findByNotificationId(notificationId);

        DeliveryStatistics statistics = new DeliveryStatistics();
        statistics.setNotificationId(notificationId);
        statistics.setTotalAttempts(records.size());

        // 统计各状态数量
        long successCount = records.stream().filter(DeliveryRecord::isSuccessful).count();
        statistics.setSuccessCount(successCount);

        long failedCount = records.stream().filter(DeliveryRecord::isFinallyFailed).count();
        statistics.setFailedCount(failedCount);

        long pendingCount = records.stream()
                .filter(r -> r.getDeliveryStatus() == DeliveryRecord.DeliveryStatus.PENDING)
                .count();
        statistics.setPendingCount(pendingCount);

        // 计算成功率
        if (statistics.getTotalAttempts() > 0) {
            statistics.setSuccessRate((double) successCount / statistics.getTotalAttempts() * 100);
        }

        // 统计各渠道数量
        Map<String, Long> channelStats = records.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        r -> r.getDeliveryChannel().name(),
                        java.util.stream.Collectors.counting()
                ));
        statistics.setChannelStatistics(channelStats);

        // 计算平均投递时间
        long totalDuration = records.stream()
                .filter(DeliveryRecord::isSuccessful)
                .mapToLong(DeliveryRecord::getDeliveryDurationMillis)
                .sum();
        if (successCount > 0) {
            statistics.setAverageDeliveryDuration(totalDuration / successCount);
        }

        return statistics;
    }

    /**
     * 确定投递渠道
     */
    private List<DeliveryChannel> determineDeliveryChannels(Notification notification) {
        // 根据通知类型和接收者类型确定投递渠道
        List<DeliveryChannel> channels = new java.util.ArrayList<>();

        switch (notification.getRecipientType()) {
            case MERCHANT:
                // 商户通知：邮件 + Webhook
                channels.add(DeliveryChannel.EMAIL);
                channels.add(DeliveryChannel.WEBHOOK);
                break;

            case CUSTOMER:
                // 客户通知：短信 + 推送
                channels.add(DeliveryChannel.SMS);
                channels.add(DeliveryChannel.PUSH);
                break;

            case ADMIN:
                // 管理员通知：邮件 + 钉钉
                channels.add(DeliveryChannel.EMAIL);
                channels.add(DeliveryChannel.DINGTALK);
                break;

            case SYSTEM:
                // 系统通知：邮件 + 钉钉
                channels.add(DeliveryChannel.EMAIL);
                channels.add(DeliveryChannel.DINGTALK);
                break;
        }

        // 根据通知优先级调整渠道
        if (notification.getPriority() == Notification.NotificationPriority.URGENT) {
            // 紧急通知添加短信渠道
            if (!channels.contains(DeliveryChannel.SMS)) {
                channels.add(DeliveryChannel.SMS);
            }
        }

        return channels;
    }

    /**
     * 投递渠道枚举
     */
    private enum DeliveryChannel {
        EMAIL, SMS, WEBHOOK, DINGTALK, WECHAT, PUSH
    }

    /**
     * 投递统计类
     */
    @lombok.Data
    public static class DeliveryStatistics {
        private String notificationId;
        private Integer totalAttempts;
        private Long successCount;
        private Long failedCount;
        private Long pendingCount;
        private Double successRate;
        private Map<String, Long> channelStatistics;
        private Long averageDeliveryDuration;
    }

    /**
     * 邮件投递结果
     */
    @lombok.Data
    public static class EmailDeliveryResult {
        private boolean success;
        private String responseCode;
        private String responseMessage;
        private String providerResponse;
    }

    /**
     * 短信投递结果
     */
    @lombok.Data
    public static class SmsDeliveryResult {
        private boolean success;
        private String responseCode;
        private String responseMessage;
        private String providerResponse;
    }

    /**
     * Webhook投递结果
     */
    @lombok.Data
    public static class WebhookDeliveryResult {
        private boolean success;
        private String responseCode;
        private String responseMessage;
        private String providerResponse;
    }

    /**
     * 钉钉投递结果
     */
    @lombok.Data
    public static class DingTalkDeliveryResult {
        private boolean success;
        private String responseCode;
        private String responseMessage;
        private String providerResponse;
    }

    /**
     * 微信投递结果
     */
    @lombok.Data
    public static class WechatDeliveryResult {
        private boolean success;
        private String responseCode;
        private String responseMessage;
        private String providerResponse;
    }

    /**
     * 推送投递结果
     */
    @lombok.Data
    public static class PushDeliveryResult {
        private boolean success;
        private String responseCode;
        private String responseMessage;
        private String providerResponse;
    }
}