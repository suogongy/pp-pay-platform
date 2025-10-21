package com.pp.common.events.payment;

import com.pp.common.events.DomainEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款完成事件
 *
 * 当退款成功完成时发布此事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RefundCompletedEvent extends DomainEvent {

    /**
     * 退款ID
     */
    private String refundId;

    /**
     * 原交易ID
     */
    private String originalTransactionId;

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 客户ID
     */
    private String customerId;

    /**
     * 退款金额
     */
    private BigDecimal refundAmount;

    /**
     * 退款货币
     */
    private String refundCurrency;

    /**
     * 退款原因
     */
    private String refundReason;

    /**
     * 渠道退款ID
     */
    private String channelRefundId;

    /**
     * 渠道状态
     */
    private String channelStatus;

    /**
     * 退款完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 操作员ID
     */
    private String operatorId;

    /**
     * 操作员类型
     */
    private String operatorType;

    /**
     * 退款类型
     */
    private String refundType; // FULL, PARTIAL

    /**
     * 扩展元数据
     */
    private String metadata;

    public RefundCompletedEvent() {
        super();
    }
}