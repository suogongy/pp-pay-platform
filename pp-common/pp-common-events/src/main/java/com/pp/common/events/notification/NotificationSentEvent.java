/**
 * 通知发送事件
 *
 * 当通知开始发送时触发此事件
 */

package com.pp.common.events.notification;

import com.pp.common.events.DomainEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 通知发送事件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NotificationSentEvent extends DomainEvent {

    /**
     * 通知ID
     */
    private String notificationId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 事件ID
     */
    private String eventId;

    /**
     * 通知类型
     */
    private String notificationType;

    /**
     * 接收者类型
     */
    private String recipientType;

    /**
     * 接收者地址
     */
    private String recipientAddress;

    /**
     * 通知主题
     */
    private String subject;

    /**
     * 通知内容
     */
    private String content;

    /**
     * 投递渠道
     */
    private java.util.List<String> deliveryChannels;

    /**
     * 通知优先级
     */
    private String priority;

    /**
     * 计划发送时间
     */
    private LocalDateTime scheduledAt;

    /**
     * 扩展属性
     */
    private java.util.Map<String, Object> metadata;

    public NotificationSentEvent() {
        super();
        this.setEventType("NotificationSent");
        this.setEventVersion(1);
    }

    public NotificationSentEvent(String notificationId, Long merchantId, String eventId,
                                String notificationType, String recipientType, String recipientAddress,
                                String subject, String content, java.util.List<String> deliveryChannels,
                                String priority, LocalDateTime scheduledAt,
                                java.util.Map<String, Object> metadata) {
        this();
        this.notificationId = notificationId;
        this.merchantId = merchantId;
        this.eventId = eventId;
        this.notificationType = notificationType;
        this.recipientType = recipientType;
        this.recipientAddress = recipientAddress;
        this.subject = subject;
        this.content = content;
        this.deliveryChannels = deliveryChannels;
        this.priority = priority;
        this.scheduledAt = scheduledAt;
        this.metadata = metadata;
        this.setAggregateId(notificationId);
        this.setAggregateType("Notification");
        this.setOccurredAt(LocalDateTime.now());
    }
}