package com.pp.common.events.order;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 订单过期事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderExpiredEvent {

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
     * 原过期时间
     */
    private LocalDateTime originalExpiredAt;

    /**
     * 过期时间
     */
    private LocalDateTime expiredAt;

    /**
     * 过期原因
     */
    private String expirationReason;

    /**
     * 构造函数
     */
    public OrderExpiredEvent(String orderId, Long merchantId, String userId,
                            java.math.BigDecimal orderAmount, String currency,
                            LocalDateTime originalExpiredAt, String expirationReason) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.merchantId = merchantId;
        this.userId = userId;
        this.orderAmount = orderAmount;
        this.currency = currency;
        this.originalExpiredAt = originalExpiredAt;
        this.expiredAt = LocalDateTime.now();
        this.expirationReason = expirationReason;
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-EXPIRED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderExpired";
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