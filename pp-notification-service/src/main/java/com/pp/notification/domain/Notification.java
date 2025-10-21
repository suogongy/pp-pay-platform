/**
 * 通知聚合根
 *
 * 负责管理通知的完整生命周期，包括创建、发送、重试和状态跟踪
 */

package com.pp.notification.domain;

import com.pp.common.events.notification.*;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 通知聚合根
 */
@Slf4j
@Data
public class Notification {

    // 通知基本信息
    private String notificationId;
    private String eventId;
    private Long merchantId;

    // 通知内容
    private NotificationType notificationType;
    private RecipientType recipientType;
    private String recipientAddress;
    private String subject;
    private String content;
    private String templateId;
    private String templateData;

    // 状态信息
    private NotificationStatus status;
    private NotificationPriority priority;

    // 发送信息
    private Integer sendAttempts;
    private Integer maxAttempts;
    private LocalDateTime nextRetryAt;
    private LocalDateTime sentAt;

    // 时间信息
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 领域事件
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    /**
     * 通知类型枚举
     */
    public enum NotificationType {
        PAYMENT_CREATED,      // 支付创建通知
        PAYMENT_COMPLETED,    // 支付完成通知
        PAYMENT_FAILED,       // 支付失败通知
        PAYMENT_CANCELLED,    // 支付取消通知
        REFUND_CREATED,       // 退款创建通知
        REFUND_COMPLETED,     // 退款完成通知
        REFUND_FAILED,        // 退款失败通知
        MERCHANT_ACTIVATED,   // 商户激活通知
        MERCHANT_SUSPENDED,   // 商户暂停通知
        RISK_ALERT,           // 风险告警通知
        SETTLEMENT_COMPLETED, // 结算完成通知
        SYSTEM_ALERT          // 系统告警通知
    }

    /**
     * 接收者类型枚举
     */
    public enum RecipientType {
        MERCHANT,    // 商户
        CUSTOMER,    // 客户
        ADMIN,       // 管理员
        SYSTEM       // 系统
    }

    /**
     * 通知状态枚举
     */
    public enum NotificationStatus {
        PENDING,     // 待发送
        SENDING,     // 发送中
        SENT,        // 已发送
        DELIVERED,   // 已送达
        FAILED,      // 发送失败
        CANCELLED     // 已取消
    }

    /**
     * 通知优先级枚举
     */
    public enum NotificationPriority {
        LOW,         // 低优先级
        NORMAL,      // 普通优先级
        HIGH,        // 高优先级
        URGENT       // 紧急
    }

    /**
     * 默认构造函数
     */
    public Notification() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.sendAttempts = 0;
        this.maxAttempts = 3;
        this.status = NotificationStatus.PENDING;
        this.priority = NotificationPriority.NORMAL;
    }

    /**
     * 创建通知
     */
    public static Notification create(
            String eventId,
            Long merchantId,
            NotificationType notificationType,
            RecipientType recipientType,
            String recipientAddress,
            String subject,
            String content
    ) {
        Notification notification = new Notification();
        notification.notificationId = generateNotificationId();
        notification.eventId = eventId;
        notification.merchantId = merchantId;
        notification.notificationType = notificationType;
        notification.recipientType = recipientType;
        notification.recipientAddress = recipientAddress;
        notification.subject = subject;
        notification.content = content;
        notification.status = NotificationStatus.PENDING;

        // 添加领域事件
        notification.addDomainEvent(new NotificationCreatedEvent(
                notification.notificationId,
                notification.eventId,
                notification.merchantId,
                notification.notificationType,
                notification.recipientType,
                notification.recipientAddress,
                notification.createdAt
        ));

        log.info("Created notification: {} for event: {}", notification.notificationId, eventId);
        return notification;
    }

    /**
     * 创建模板通知
     */
    public static Notification createFromTemplate(
            String eventId,
            Long merchantId,
            NotificationType notificationType,
            RecipientType recipientType,
            String recipientAddress,
            String templateId,
            String templateData
    ) {
        Notification notification = new Notification();
        notification.notificationId = generateNotificationId();
        notification.eventId = eventId;
        notification.merchantId = merchantId;
        notification.notificationType = notificationType;
        notification.recipientType = recipientType;
        notification.recipientAddress = recipientAddress;
        notification.templateId = templateId;
        notification.templateData = templateData;
        notification.status = NotificationStatus.PENDING;

        // 添加领域事件
        notification.addDomainEvent(new NotificationCreatedEvent(
                notification.notificationId,
                notification.eventId,
                notification.merchantId,
                notification.notificationType,
                notification.recipientType,
                notification.recipientAddress,
                notification.createdAt
        ));

        log.info("Created template notification: {} for event: {}", notification.notificationId, eventId);
        return notification;
    }

    /**
     * 开始发送通知
     */
    public void startSending() {
        if (this.status != NotificationStatus.PENDING) {
            throw new IllegalStateException("Notification can only be sent from PENDING status");
        }

        this.status = NotificationStatus.SENDING;
        this.sendAttempts++;
        this.updatedAt = LocalDateTime.now();

        // 添加领域事件
        addDomainEvent(new NotificationSendingEvent(
                this.notificationId,
                this.eventId,
                this.merchantId,
                this.sendAttempts,
                this.updatedAt
        ));

        log.info("Started sending notification: {}, attempt: {}", this.notificationId, this.sendAttempts);
    }

    /**
     * 标记通知为已发送
     */
    public void markAsSent(String deliveryChannel, String responseCode, String responseMessage) {
        if (this.status != NotificationStatus.SENDING) {
            throw new IllegalStateException("Notification can only be marked as sent from SENDING status");
        }

        this.status = NotificationStatus.SENT;
        this.sentAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 添加领域事件
        addDomainEvent(new NotificationSentEvent(
                this.notificationId,
                this.eventId,
                this.merchantId,
                deliveryChannel,
                responseCode,
                responseMessage,
                this.sentAt
        ));

        log.info("Marked notification as sent: {}", this.notificationId);
    }

    /**
     * 标记通知为已送达
     */
    public void markAsDelivered(String deliveryChannel, String deliveryAddress) {
        if (this.status != NotificationStatus.SENT) {
            throw new IllegalStateException("Notification can only be marked as delivered from SENT status");
        }

        this.status = NotificationStatus.DELIVERED;
        this.updatedAt = LocalDateTime.now();

        // 添加领域事件
        addDomainEvent(new NotificationDeliveredEvent(
                this.notificationId,
                this.eventId,
                this.merchantId,
                deliveryChannel,
                deliveryAddress,
                this.updatedAt
        ));

        log.info("Marked notification as delivered: {}", this.notificationId);
    }

    /**
     * 标记通知发送失败
     */
    public void markAsFailed(String failureReason, String errorCode) {
        this.status = NotificationStatus.FAILED;
        this.updatedAt = LocalDateTime.now();

        // 检查是否需要重试
        if (this.sendAttempts < this.maxAttempts) {
            scheduleRetry();
        } else {
            // 达到最大重试次数，标记为最终失败
            addDomainEvent(new NotificationFailedEvent(
                    this.notificationId,
                    this.eventId,
                    this.merchantId,
                    failureReason,
                    errorCode,
                    this.sendAttempts,
                    this.updatedAt
            ));
        }

        log.warn("Marked notification as failed: {}, reason: {}, attempts: {}",
                this.notificationId, failureReason, this.sendAttempts);
    }

    /**
     * 取消通知
     */
    public void cancel(String cancelReason) {
        if (this.status == NotificationStatus.DELIVERED || this.status == NotificationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel delivered or already cancelled notification");
        }

        this.status = NotificationStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();

        // 添加领域事件
        addDomainEvent(new NotificationCancelledEvent(
                this.notificationId,
                this.eventId,
                this.merchantId,
                cancelReason,
                this.updatedAt
        ));

        log.info("Cancelled notification: {}, reason: {}", this.notificationId, cancelReason);
    }

    /**
     * 设置高优先级
     */
    public void setHighPriority() {
        this.priority = NotificationPriority.HIGH;
        this.updatedAt = LocalDateTime.now();

        // 如果是待发送状态，立即安排发送
        if (this.status == NotificationStatus.PENDING) {
            this.nextRetryAt = LocalDateTime.now();
        }

        log.info("Set high priority for notification: {}", this.notificationId);
    }

    /**
     * 设置紧急优先级
     */
    public void setUrgentPriority() {
        this.priority = NotificationPriority.URGENT;
        this.updatedAt = LocalDateTime.now();

        // 如果是待发送状态，立即安排发送
        if (this.status == NotificationStatus.PENDING) {
            this.nextRetryAt = LocalDateTime.now();
        }

        log.info("Set urgent priority for notification: {}", this.notificationId);
    }

    /**
     * 安排重试
     */
    private void scheduleRetry() {
        // 指数退避策略计算下次重试时间
        long delayMinutes = (long) Math.pow(2, this.sendAttempts);
        this.nextRetryAt = LocalDateTime.now().plusMinutes(delayMinutes);
        this.status = NotificationStatus.PENDING;

        log.info("Scheduled retry for notification: {}, next retry at: {}",
                this.notificationId, this.nextRetryAt);
    }

    /**
     * 检查是否可以重试
     */
    public boolean canRetry() {
        return this.status == NotificationStatus.FAILED &&
               this.sendAttempts < this.maxAttempts &&
               this.nextRetryAt != null &&
               this.nextRetryAt.isBefore(LocalDateTime.now());
    }

    /**
     * 检查是否超时
     */
    public boolean isExpired() {
        // 通知超过24小时未发送成功视为过期
        return this.createdAt.plusHours(24).isBefore(LocalDateTime.now());
    }

    /**
     * 更新通知内容
     */
    public void updateContent(String subject, String content) {
        if (this.status != NotificationStatus.PENDING) {
            throw new IllegalStateException("Can only update content for PENDING notifications");
        }

        this.subject = subject;
        this.content = content;
        this.updatedAt = LocalDateTime.now();

        log.info("Updated content for notification: {}", this.notificationId);
    }

    /**
     * 增加发送尝试次数
     */
    public void incrementSendAttempts() {
        this.sendAttempts++;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 添加领域事件
     */
    private void addDomainEvent(DomainEvent event) {
        this.domainEvents.add(event);
    }

    /**
     * 获取领域事件
     */
    public List<DomainEvent> getDomainEvents() {
        return new ArrayList<>(this.domainEvents);
    }

    /**
     * 清除领域事件
     */
    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    /**
     * 生成通知ID
     */
    private static String generateNotificationId() {
        return "NOTIF_" + System.currentTimeMillis() + "_" +
               UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 从事件重建通知聚合根
     */
    public static Notification fromEvents(List<DomainEvent> events) {
        if (events == null || events.isEmpty()) {
            throw new IllegalArgumentException("Events list cannot be null or empty");
        }

        Notification notification = new Notification();

        for (DomainEvent event : events) {
            if (event instanceof NotificationCreatedEvent) {
                NotificationCreatedEvent createdEvent = (NotificationCreatedEvent) event;
                notification.notificationId = createdEvent.getNotificationId();
                notification.eventId = createdEvent.getEventId();
                notification.merchantId = createdEvent.getMerchantId();
                notification.notificationType = NotificationType.valueOf(createdEvent.getNotificationType());
                notification.recipientType = RecipientType.valueOf(createdEvent.getRecipientType());
                notification.recipientAddress = createdEvent.getRecipientAddress();
                notification.createdAt = createdEvent.getOccurredAt();
                notification.updatedAt = createdEvent.getOccurredAt();
                notification.status = NotificationStatus.PENDING;
            } else if (event instanceof NotificationSendingEvent) {
                NotificationSendingEvent sendingEvent = (NotificationSendingEvent) event;
                notification.status = NotificationStatus.SENDING;
                notification.sendAttempts = sendingEvent.getSendAttempts();
                notification.updatedAt = sendingEvent.getOccurredAt();
            } else if (event instanceof NotificationSentEvent) {
                NotificationSentEvent sentEvent = (NotificationSentEvent) event;
                notification.status = NotificationStatus.SENT;
                notification.sentAt = sentEvent.getSentAt();
                notification.updatedAt = sentEvent.getOccurredAt();
            } else if (event instanceof NotificationDeliveredEvent) {
                NotificationDeliveredEvent deliveredEvent = (NotificationDeliveredEvent) event;
                notification.status = NotificationStatus.DELIVERED;
                notification.updatedAt = deliveredEvent.getOccurredAt();
            } else if (event instanceof NotificationFailedEvent) {
                NotificationFailedEvent failedEvent = (NotificationFailedEvent) event;
                notification.status = NotificationStatus.FAILED;
                notification.sendAttempts = failedEvent.getSendAttempts();
                notification.updatedAt = failedEvent.getOccurredAt();
            } else if (event instanceof NotificationCancelledEvent) {
                NotificationCancelledEvent cancelledEvent = (NotificationCancelledEvent) event;
                notification.status = NotificationStatus.CANCELLED;
                notification.updatedAt = cancelledEvent.getOccurredAt();
            }
        }

        return notification;
    }

    @Override
    public String toString() {
        return "Notification{" +
                "notificationId='" + notificationId + '\'' +
                ", eventId='" + eventId + '\'' +
                ", merchantId=" + merchantId +
                ", notificationType=" + notificationType +
                ", recipientType=" + recipientType +
                ", recipientAddress='" + recipientAddress + '\'' +
                ", status=" + status +
                ", priority=" + priority +
                ", sendAttempts=" + sendAttempts +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}