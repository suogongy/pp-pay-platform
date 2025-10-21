package com.pp.common.events.order;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单支付开始事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderPaymentStartedEvent {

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
     * 支付金额
     */
    private BigDecimal paymentAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 支付开始时间
     */
    private LocalDateTime paymentStartedAt;

    /**
     * 构造函数
     */
    public OrderPaymentStartedEvent(String orderId, String paymentTransactionId,
                                       BigDecimal paymentAmount, String currency) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.paymentTransactionId = paymentTransactionId;
        this.paymentAmount = paymentAmount;
        this.currency = currency;
        this.paymentStartedAt = LocalDateTime.now();
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-PAYMENT-STARTED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderPaymentStarted";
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