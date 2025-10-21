package com.pp.common.events.order;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 订单取消事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderCancelledEvent {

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
     * 取消原因
     */
    private String cancelReason;

    /**
     * 取消时间
     */
    private LocalDateTime cancelledAt;

    /**
     * 订单金额
     */
    private java.math.BigDecimal orderAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 构造函数
     */
    public OrderCancelledEvent(String orderId, Long merchantId, String userId,
                                 String cancelReason, LocalDateTime cancelledAt,
                                 java.math.BigDecimal orderAmount, String currency) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.merchantId = merchantId;
        this.userId = userId;
        this.cancelReason = cancelReason;
        this.cancelledAt = cancelledAt;
        this.orderAmount = orderAmount;
        this.currency = currency;
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-CANCELLED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderCancelled";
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