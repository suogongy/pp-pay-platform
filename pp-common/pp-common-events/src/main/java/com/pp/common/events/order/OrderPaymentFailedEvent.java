package com.pp.common.events.order;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 订单支付失败事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderPaymentFailedEvent {

    /**
     * 事件ID
     */
    private String eventId;

    /**
     * 事件时间
     */
    private LocalDateTime eventTime;

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 支付交易ID
     */
    private String paymentTransactionId;

    /**
     * 失败原因
     */
    private String failureReason;

    /**
     * 失败时间
     */
    private LocalDateTime failedAt;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 构造函数
     */
    public OrderPaymentFailedEvent(String orderId, String paymentTransactionId,
                                        String failureReason) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.paymentTransactionId = paymentTransactionId;
        this.failureReason = failureReason;
        this.failedAt = LocalDateTime.now();
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-PAYMENT-FAILED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderPaymentFailed";
    }

    /**
     * 获取事件版本
     */
    public String getEventVersion() {
        return "1.0";
    }

    /**
     * 获取聚合根ID
     */
    public String getAggregateId() {
        return orderId;
    }

    /**
     * 获取聚合根类型
     */
    public String getAggregateType() {
        return "Order";
    }
}