package com.pp.common.events.payment;

import com.pp.common.events.DomainEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 支付创建事件
 *
 * 当支付交易被创建时发布此事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PaymentCreatedEvent extends DomainEvent {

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
     * 客户端IP
     */
    private String clientIp;

    /**
     * 用户代理
     */
    private String userAgent;

    /**
     * 设备信息
     */
    private String deviceInfo;

    /**
     * 扩展元数据
     */
    private String metadata;

    public PaymentCreatedEvent() {
        super();
    }
}