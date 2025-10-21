package com.pp.common.events.payment;

import com.pp.common.events.DomainEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付失败事件
 *
 * 当支付交易失败时发布此事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PaymentFailedEvent extends DomainEvent {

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
     * 失败原因
     */
    private String failureReason;

    /**
     * 失败时间
     */
    private LocalDateTime failedAt;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 是否可重试
     */
    private Boolean retryable;

    /**
     * 扩展元数据
     */
    private String metadata;

    public PaymentFailedEvent() {
        super();
    }
}