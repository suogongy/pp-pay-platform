package com.pp.order.domain.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单支付成功事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderPaidEvent {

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
    private BigDecimal paidAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 支付完成时间
     */
    private LocalDateTime paidAt;

    /**
     * 构造函数
     */
    public OrderPaidEvent(String orderId, String paymentTransactionId,
                           BigDecimal paidAmount, LocalDateTime paidAt) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.paymentTransactionId = paymentTransactionId;
        this.paidAmount = paidAmount;
        this.paidAt = paidAt;
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-PAID-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderPaid";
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