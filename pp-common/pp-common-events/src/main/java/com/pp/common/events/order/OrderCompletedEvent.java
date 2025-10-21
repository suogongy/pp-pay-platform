package com.pp.common.events.order;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 订单完成事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderCompletedEvent {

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
     * 商户ID
     */
    private Long merchantId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 订单金额
     */
    private java.math.BigDecimal orderAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 支付交易ID
     */
    private String paymentTransactionId;

    /**
     * 支付渠道
     */
    private String paymentChannel;

    /**
     * 完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 构造函数
     */
    public OrderCompletedEvent(String orderId, Long merchantId, String userId,
                               java.math.BigDecimal orderAmount, String currency,
                               String paymentTransactionId, String paymentChannel) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.merchantId = merchantId;
        this.userId = userId;
        this.orderAmount = orderAmount;
        this.currency = currency;
        this.paymentTransactionId = paymentTransactionId;
        this.paymentChannel = paymentChannel;
        this.completedAt = LocalDateTime.now();
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-COMPLETED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderCompleted";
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