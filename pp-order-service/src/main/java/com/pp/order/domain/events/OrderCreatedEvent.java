package com.pp.order.domain.events;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单创建事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreatedEvent {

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
     * 商户订单号
     */
    private String merchantOrderId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 订单金额
     */
    private BigDecimal orderAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 订单创建时间
     */
    private LocalDateTime orderCreatedAt;

    /**
     * 构造函数
     */
    public OrderCreatedEvent(String orderId, Long merchantId, String merchantOrderId,
                             String userId, BigDecimal orderAmount, String currency,
                             LocalDateTime orderCreatedAt) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.merchantId = merchantId;
        this.merchantOrderId = merchantOrderId;
        this.userId = userId;
        this.orderAmount = orderAmount;
        this.currency = currency;
        this.orderCreatedAt = orderCreatedAt;
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-CREATED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderCreated";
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