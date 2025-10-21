/**
 * 通知服务
 *
 * 负责通知的创建、管理和调度处理
 */

package com.pp.notification.service;

import com.pp.common.events.notification.*;
import com.pp.notification.domain.DeliveryRecord;
import com.pp.notification.domain.Notification;
import com.pp.notification.domain.NotificationTemplate;
import com.pp.notification.repository.NotificationRepository;
import com.pp.notification.repository.NotificationTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 通知服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationTemplateRepository templateRepository;
    private final NotificationDeliveryService deliveryService;
    private final NotificationEventPublisher eventPublisher;
    private final ApplicationEventPublisher applicationEventPublisher;

    /**
     * 创建通知
     */
    @Transactional
    public Notification createNotification(
            String eventId,
            Long merchantId,
            Notification.NotificationType notificationType,
            Notification.RecipientType recipientType,
            String recipientAddress,
            String subject,
            String content
    ) {
        // 创建通知
        Notification notification = Notification.create(
                eventId,
                merchantId,
                notificationType,
                recipientType,
                recipientAddress,
                subject,
                content
        );

        // 保存通知
        Notification savedNotification = notificationRepository.save(notification);

        // 发布通知创建事件
        applicationEventPublisher.publishEvent(new NotificationCreatedEvent(
                savedNotification.getNotificationId(),
                savedNotification.getEventId(),
                savedNotification.getMerchantId(),
                savedNotification.getNotificationType().name(),
                savedNotification.getRecipientType().name(),
                savedNotification.getRecipientAddress(),
                savedNotification.getCreatedAt()
        ));

        log.info("Created notification: {} for event: {} and merchant: {}",
                savedNotification.getNotificationId(), eventId, merchantId);

        return savedNotification;
    }

    /**
     * 基于模板创建通知
     */
    @Transactional
    public Notification createNotificationFromTemplate(
            String eventId,
            Long merchantId,
            Notification.NotificationType notificationType,
            Notification.RecipientType recipientType,
            String recipientAddress,
            String templateCode,
            Map<String, Object> templateData
    ) {
        // 查找模板
        NotificationTemplate template = templateRepository.findByTemplateCodeAndStatus(
                templateCode, NotificationTemplate.TemplateStatus.ACTIVE)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Template not found or inactive: " + templateCode));

        // 验证模板变量
        if (!template.validateVariables(templateData)) {
            throw new IllegalArgumentException("Template variables validation failed");
        }

        // 渲染模板内容
        String subject = template.renderSubject(templateData);
        String content = template.renderContent(templateData);

        // 创建通知
        Notification notification = Notification.createFromTemplate(
                eventId,
                merchantId,
                notificationType,
                recipientType,
                recipientAddress,
                template.getTemplateId(),
                objectMapper.writeValueAsString(templateData)
        );

        notification.setSubject(subject);
        notification.setContent(content);

        // 保存通知
        Notification savedNotification = notificationRepository.save(notification);

        // 增加模板使用次数
        template.incrementUsageCount();
        templateRepository.save(template);

        // 发布通知创建事件
        applicationEventPublisher.publishEvent(new NotificationCreatedEvent(
                savedNotification.getNotificationId(),
                savedNotification.getEventId(),
                savedNotification.getMerchantId(),
                savedNotification.getNotificationType().name(),
                savedNotification.getRecipientType().name(),
                savedNotification.getRecipientAddress(),
                savedNotification.getCreatedAt()
        ));

        log.info("Created notification from template: {} for event: {}",
                savedNotification.getNotificationId(), eventId);

        return savedNotification;
    }

    /**
     * 发送通知
     */
    @Transactional
    public void sendNotification(String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));

        if (notification.getStatus() != Notification.NotificationStatus.PENDING) {
            throw new IllegalStateException("Notification is not in pending status: " + notificationId);
        }

        // 开始发送
        notification.startSending();
        notificationRepository.save(notification);

        // 委托给投递服务处理
        deliveryService.deliverNotification(notification);

        log.info("Started sending notification: {}", notificationId);
    }

    /**
     * 批量发送通知
     */
    @Transactional
    public void sendNotifications(List<String> notificationIds) {
        for (String notificationId : notificationIds) {
            try {
                sendNotification(notificationId);
            } catch (Exception e) {
                log.error("Failed to send notification: {}", notificationId, e);
                // 继续处理其他通知
            }
        }
    }

    /**
     * 重试失败的通知
     */
    @Transactional
    public void retryFailedNotifications() {
        List<Notification> failedNotifications = notificationRepository
                .findByStatus(Notification.NotificationStatus.FAILED);

        for (Notification notification : failedNotifications) {
            if (notification.canRetry()) {
                try {
                    // 重置状态为待发送
                    notification.setStatus(Notification.NotificationStatus.PENDING);
                    notificationRepository.save(notification);

                    // 重新发送
                    sendNotification(notification.getNotificationId());

                    log.info("Retrying failed notification: {}", notification.getNotificationId());
                } catch (Exception e) {
                    log.error("Failed to retry notification: {}", notification.getNotificationId(), e);
                }
            }
        }
    }

    /**
     * 取消通知
     */
    @Transactional
    public void cancelNotification(String notificationId, String cancelReason) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));

        notification.cancel(cancelReason);
        notificationRepository.save(notification);

        // 发布通知取消事件
        applicationEventPublisher.publishEvent(new NotificationCancelledEvent(
                notification.getNotificationId(),
                notification.getEventId(),
                notification.getMerchantId(),
                cancelReason,
                notification.getUpdatedAt()
        ));

        log.info("Cancelled notification: {} with reason: {}", notificationId, cancelReason);
    }

    /**
     * 设置高优先级
     */
    @Transactional
    public void setHighPriority(String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));

        notification.setHighPriority();
        notificationRepository.save(notification);

        // 如果通知处于待发送状态，立即尝试发送
        if (notification.getStatus() == Notification.NotificationStatus.PENDING) {
            sendNotification(notificationId);
        }

        log.info("Set high priority for notification: {}", notificationId);
    }

    /**
     * 设置紧急优先级
     */
    @Transactional
    public void setUrgentPriority(String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));

        notification.setUrgentPriority();
        notificationRepository.save(notification);

        // 立即尝试发送
        if (notification.getStatus() == Notification.NotificationStatus.PENDING) {
            sendNotification(notificationId);
        }

        log.info("Set urgent priority for notification: {}", notificationId);
    }

    /**
     * 查询通知详情
     */
    public Notification getNotification(String notificationId) {
        return notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
    }

    /**
     * 查询商户通知
     */
    public List<Notification> getMerchantNotifications(Long merchantId, Notification.NotificationStatus status, int page, int size) {
        return notificationRepository.findByMerchantIdAndStatus(merchantId, status, page, size);
    }

    /**
     * 查询事件相关通知
     */
    public List<Notification> getEventNotifications(String eventId) {
        return notificationRepository.findByEventId(eventId);
    }

    /**
     * 查询待发送通知
     */
    public List<Notification> getPendingNotifications() {
        return notificationRepository.findByStatusOrderByPriority(
                Notification.NotificationStatus.PENDING);
    }

    /**
     * 查询过期通知
     */
    public List<Notification> getExpiredNotifications() {
        return notificationRepository.findExpiredNotifications();
    }

    /**
     * 清理过期通知
     */
    @Transactional
    public void cleanupExpiredNotifications() {
        List<Notification> expiredNotifications = getExpiredNotifications();
        int cleanedCount = 0;

        for (Notification notification : expiredNotifications) {
            try {
                // 标记为取消
                notification.cancel("Notification expired");
                notificationRepository.save(notification);
                cleanedCount++;
            } catch (Exception e) {
                log.error("Failed to cleanup expired notification: {}", notification.getNotificationId(), e);
            }
        }

        log.info("Cleaned up {} expired notifications", cleanedCount);
    }

    /**
     * 获取通知统计
     */
    public NotificationStatistics getNotificationStatistics(Long merchantId, LocalDateTime startTime, LocalDateTime endTime) {
        List<Notification> notifications = notificationRepository.findByMerchantIdAndCreatedAtBetween(
                merchantId, startTime, endTime);

        NotificationStatistics statistics = new NotificationStatistics();
        statistics.setMerchantId(merchantId);
        statistics.setStartTime(startTime);
        statistics.setEndTime(endTime);
        statistics.setTotalNotifications(notifications.size());

        // 统计各状态数量
        long pendingCount = notifications.stream()
                .filter(n -> n.getStatus() == Notification.NotificationStatus.PENDING)
                .count();
        statistics.setPendingCount(pendingCount);

        long sentCount = notifications.stream()
                .filter(n -> n.getStatus() == Notification.NotificationStatus.SENT)
                .count();
        statistics.setSentCount(sentCount);

        long deliveredCount = notifications.stream()
                .filter(n -> n.getStatus() == Notification.NotificationStatus.DELIVERED)
                .count();
        statistics.setDeliveredCount(deliveredCount);

        long failedCount = notifications.stream()
                .filter(n -> n.getStatus() == Notification.NotificationStatus.FAILED)
                .count();
        statistics.setFailedCount(failedCount);

        // 计算成功率
        long totalProcessed = sentCount + deliveredCount + failedCount;
        if (totalProcessed > 0) {
            statistics.setSuccessRate((double) (deliveredCount) / totalProcessed * 100);
        }

        // 统计各类型数量
        Map<Notification.NotificationType, Long> typeStats = notifications.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        Notification::getNotificationType,
                        java.util.stream.Collectors.counting()
                ));
        statistics.setTypeStatistics(typeStats);

        return statistics;
    }

    /**
     * 处理通知状态更新
     */
    @Transactional
    public void handleNotificationStatusUpdate(String notificationId, Notification.NotificationStatus status, String message) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));

        switch (status) {
            case SENT:
                notification.markAsSent("SYSTEM", "SUCCESS", message);
                break;
            case DELIVERED:
                notification.markAsDelivered("SYSTEM", notification.getRecipientAddress());
                break;
            case FAILED:
                notification.markAsFailed(message, "SYSTEM_ERROR");
                break;
            default:
                throw new IllegalArgumentException("Unsupported status update: " + status);
        }

        notificationRepository.save(notification);

        // 发布状态更新事件
        switch (status) {
            case SENT:
                applicationEventPublisher.publishEvent(new NotificationSentEvent(
                        notification.getNotificationId(),
                        notification.getEventId(),
                        notification.getMerchantId(),
                        "SYSTEM",
                        "SUCCESS",
                        message,
                        notification.getSentAt()
                ));
                break;
            case DELIVERED:
                applicationEventPublisher.publishEvent(new NotificationDeliveredEvent(
                        notification.getNotificationId(),
                        notification.getEventId(),
                        notification.getMerchantId(),
                        "SYSTEM",
                        notification.getRecipientAddress(),
                        notification.getUpdatedAt()
                ));
                break;
            case FAILED:
                applicationEventPublisher.publishEvent(new NotificationFailedEvent(
                        notification.getNotificationId(),
                        notification.getEventId(),
                        notification.getMerchantId(),
                        message,
                        "SYSTEM_ERROR",
                        notification.getSendAttempts(),
                        notification.getUpdatedAt()
                ));
                break;
        }

        log.info("Updated notification status: {} to {} with message: {}", notificationId, status, message);
    }

    /**
     * 创建通知模板
     */
    @Transactional
    public NotificationTemplate createTemplate(
            String templateName,
            String templateCode,
            NotificationTemplate.NotificationType templateType,
            NotificationTemplate.TemplateCategory category,
            String subjectTemplate,
            String contentTemplate,
            String creatorId
    ) {
        // 检查模板代码是否已存在
        if (templateRepository.existsByTemplateCode(templateCode)) {
            throw new IllegalArgumentException("Template code already exists: " + templateCode);
        }

        NotificationTemplate template = NotificationTemplate.create(
                templateName,
                templateCode,
                templateType,
                category,
                subjectTemplate,
                contentTemplate,
                creatorId
        );

        return templateRepository.save(template);
    }

    /**
     * 获取通知模板
     */
    public NotificationTemplate getTemplate(String templateId) {
        return templateRepository.findById(templateId)
                .orElseThrow(() -> new IllegalArgumentException("Template not found: " + templateId));
    }

    /**
     * 获取激活的模板
     */
    public List<NotificationTemplate> getActiveTemplates(NotificationTemplate.NotificationType templateType) {
        return templateRepository.findByTemplateTypeAndStatus(templateType, NotificationTemplate.TemplateStatus.ACTIVE);
    }

    /**
     * 通知统计类
     */
    @lombok.Data
    public static class NotificationStatistics {
        private Long merchantId;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer totalNotifications;
        private Long pendingCount;
        private Long sentCount;
        private Long deliveredCount;
        private Long failedCount;
        private Double successRate;
        private Map<Notification.NotificationType, Long> typeStatistics;
    }

    // JSON处理工具（临时使用，应该注入）
    private static final com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
}