/**
 * 通知重试事件
 *
 * 当通知需要重试时触发此事件
 */

package com.pp.common.events.notification;

import com.pp.common.events.DomainEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 通知重试事件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NotificationRetryEvent extends DomainEvent {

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
     * 重试时间
     */
    private LocalDateTime retryAt;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * 最大重试次数
     */
    private Integer maxRetries;

    /**
     * 重试原因
     */
    private String retryReason;

    /**
     * 上次失败原因
     */
    private String lastFailureReason;

    /**
     * 重试间隔（秒）
     */
    private Long retryIntervalSeconds;

    /**
     * 重试策略
     */
    private String retryStrategy;

    /**
     * 扩展属性
     */
    private java.util.Map<String, Object> metadata;

    public NotificationRetryEvent() {
        super();
        this.setEventType("NotificationRetry");
        this.setEventVersion(1);
    }

    public NotificationRetryEvent(String notificationId, String deliveryRecordId,
                                 Long merchantId, String deliveryChannel, String recipientAddress,
                                 LocalDateTime retryAt, Integer retryCount, Integer maxRetries,
                                 String retryReason, String lastFailureReason, Long retryIntervalSeconds,
                                 String retryStrategy, java.util.Map<String, Object> metadata) {
        this();
        this.notificationId = notificationId;
        this.deliveryRecordId = deliveryRecordId;
        this.merchantId = merchantId;
        this.deliveryChannel = deliveryChannel;
        this.recipientAddress = recipientAddress;
        this.retryAt = retryAt;
        this.retryCount = retryCount;
        this.maxRetries = maxRetries;
        this.retryReason = retryReason;
        this.lastFailureReason = lastFailureReason;
        this.retryIntervalSeconds = retryIntervalSeconds;
        this.retryStrategy = retryStrategy;
        this.metadata = metadata;
        this.setAggregateId(notificationId);
        this.setAggregateType("Notification");
        this.setOccurredAt(LocalDateTime.now());
    }
}