package com.pp.common.events.payment;

import com.pp.common.events.DomainEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付完成事件
 *
 * 当支付交易成功完成时发布此事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PaymentCompletedEvent extends DomainEvent {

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
     * 支付金额
     */
    private BigDecimal amount;

    /**
     * 实际金额（含手续费）
     */
    private BigDecimal actualAmount;

    /**
     * 手续费
     */
    private BigDecimal feeAmount;

    /**
     * 货币类型
     */
    private String currency;

    /**
     * 支付方式
     */
    private String paymentMethod;

    /**
     * 支付渠道ID
     */
    private String channelId;

    /**
     * 渠道交易ID
     */
    private String channelTransactionId;

    /**
     * 渠道订单ID
     */
    private String channelOrderId;

    /**
     * 支付完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 风险评分
     */
    private Integer riskScore;

    /**
     * 扩展元数据
     */
    private String metadata;

    public PaymentCompletedEvent() {
        super();
    }
}