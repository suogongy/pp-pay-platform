package com.pp.common.events.order;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单退款请求事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderRefundRequestedEvent {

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
     * 退款ID
     */
    private String refundId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 退款金额
     */
    private BigDecimal refundAmount;

    /**
     * 退款原因
     */
    private String refundReason;

    /**
     * 申请时间
     */
    private LocalDateTime requestedAt;

    /**
     * 币种
     */
    private String currency;

    /**
     * 构造函数
     */
    public OrderRefundRequestedEvent(String orderId, String refundId, Long merchantId, String userId,
                                       BigDecimal refundAmount, String refundReason, String currency) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.refundId = refundId;
        this.merchantId = merchantId;
        this.userId = userId;
        this.refundAmount = refundAmount;
        this.refundReason = refundReason;
        this.requestedAt = LocalDateTime.now();
        this.currency = currency;
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-REFUND-REQUESTED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderRefundRequested";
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