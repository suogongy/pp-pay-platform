package com.pp.common.events.payment;

import com.pp.common.events.DomainEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 退款请求事件
 *
 * 当发起退款请求时发布此事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RefundRequestedEvent extends DomainEvent {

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

    public RefundRequestedEvent() {
        super();
    }
}