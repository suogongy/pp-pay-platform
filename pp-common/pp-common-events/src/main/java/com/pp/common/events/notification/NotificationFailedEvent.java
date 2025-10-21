/**
 * 通知发送失败事件
 *
 * 当通知发送失败时触发此事件
 */

package com.pp.common.events.notification;

import com.pp.common.events.DomainEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 通知发送失败事件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NotificationFailedEvent extends DomainEvent {

    /**
     * 通知ID
     */
    private String notificationId;

    /**
     * 投递记录ID
     */
    private String deliveryRecordId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 投递渠道
     */
    private String deliveryChannel;

    /**
     * 接收者地址
     */
    private String recipientAddress;

    /**
     * 失败时间
     */
    private LocalDateTime failedAt;

    /**
     * 失败原因
     */
    private String failureReason;

    /**
     * 错误代码
     */
    private String errorCode;

    /**
     * 错误详情
     */
    private String errorDetails;

    /**
     * 尝试次数
     */
    private Integer attemptCount;

    /**
     * 最大尝试次数
     */
    private Integer maxAttempts;

    /**
     * 下次重试时间
     */
    private LocalDateTime nextRetryAt;

    /**
     * 是否最终失败
     */
    private Boolean finallyFailed;

    /**
     * 扩展属性
     */
    private java.util.Map<String, Object> metadata;

    public NotificationFailedEvent() {
        super();
        this.setEventType("NotificationFailed");
        this.setEventVersion(1);
    }

    public NotificationFailedEvent(String notificationId, String deliveryRecordId,
                                  Long merchantId, String deliveryChannel, String recipientAddress,
                                  LocalDateTime failedAt, String failureReason, String errorCode,
                                  String errorDetails, Integer attemptCount, Integer maxAttempts,
                                  LocalDateTime nextRetryAt, Boolean finallyFailed,
                                  java.util.Map<String, Object> metadata) {
        this();
        this.notificationId = notificationId;
        this.deliveryRecordId = deliveryRecordId;
        this.merchantId = merchantId;
        this.deliveryChannel = deliveryChannel;
        this.recipientAddress = recipientAddress;
        this.failedAt = failedAt;
        this.failureReason = failureReason;
        this.errorCode = errorCode;
        this.errorDetails = errorDetails;
        this.attemptCount = attemptCount;
        this.maxAttempts = maxAttempts;
        this.nextRetryAt = nextRetryAt;
        this.finallyFailed = finallyFailed;
        this.metadata = metadata;
        this.setAggregateId(notificationId);
        this.setAggregateType("Notification");
        this.setOccurredAt(LocalDateTime.now());
    }
}