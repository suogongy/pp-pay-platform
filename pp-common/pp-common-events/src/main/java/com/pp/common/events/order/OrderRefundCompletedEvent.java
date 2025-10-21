package com.pp.common.events.order;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单退款完成事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderRefundCompletedEvent {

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
     * 退款完成时间
     */
    private LocalDateTime refundedAt;

    /**
     * 币种
     */
    private String currency;

    /**
     * 退款方式
     */
    private String refundMethod;

    /**
     * 退款渠道
     */
    private String refundChannel;

    /**
     * 第三方退款交易号
     */
    private String thirdPartyRefundId;

    /**
     * 退款状态
     */
    private String refundStatus;

    /**
     * 构造函数
     */
    public OrderRefundCompletedEvent(String orderId, String refundId, Long merchantId, String userId,
                                       BigDecimal refundAmount, String currency) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.refundId = refundId;
        this.merchantId = merchantId;
        this.userId = userId;
        this.refundAmount = refundAmount;
        this.refundedAt = LocalDateTime.now();
        this.currency = currency;
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-REFUND-COMPLETED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderRefundCompleted";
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