/**
 * 通知送达事件
 *
 * 当通知成功送达时触发此事件
 */

package com.pp.common.events.notification;

import com.pp.common.events.DomainEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 通知送达事件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class NotificationDeliveredEvent extends DomainEvent {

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
     * 送达时间
     */
    private LocalDateTime deliveredAt;

    /**
     * 响应代码
     */
    private String responseCode;

    /**
     * 响应消息
     */
    private String responseMessage;

    /**
     * 服务商响应
     */
    private String providerResponse;

    /**
     * 投递耗时（毫秒）
     */
    private Long deliveryDurationMillis;

    /**
     * 尝试次数
     */
    private Integer attemptCount;

    /**
     * 扩展属性
     */
    private java.util.Map<String, Object> metadata;

    public NotificationDeliveredEvent() {
        super();
        this.setEventType("NotificationDelivered");
        this.setEventVersion(1);
    }

    public NotificationDeliveredEvent(String notificationId, String deliveryRecordId,
                                     Long merchantId, String deliveryChannel, String recipientAddress,
                                     LocalDateTime deliveredAt, String responseCode, String responseMessage,
                                     String providerResponse, Long deliveryDurationMillis, Integer attemptCount,
                                     java.util.Map<String, Object> metadata) {
        this();
        this.notificationId = notificationId;
        this.deliveryRecordId = deliveryRecordId;
        this.merchantId = merchantId;
        this.deliveryChannel = deliveryChannel;
        this.recipientAddress = recipientAddress;
        this.deliveredAt = deliveredAt;
        this.responseCode = responseCode;
        this.responseMessage = responseMessage;
        this.providerResponse = providerResponse;
        this.deliveryDurationMillis = deliveryDurationMillis;
        this.attemptCount = attemptCount;
        this.metadata = metadata;
        this.setAggregateId(notificationId);
        this.setAggregateType("Notification");
        this.setOccurredAt(LocalDateTime.now());
    }
}