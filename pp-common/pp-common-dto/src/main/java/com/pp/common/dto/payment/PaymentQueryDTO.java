package com.pp.common.dto.payment;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付查询DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class PaymentQueryDTO {

    /**
     * 交易ID
     */
    private String transactionId;

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 商户订单ID
     */
    private String merchantOrderId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 客户ID
     */
    private String customerId;

    /**
     * 支付状态
     */
    private String status;

    /**
     * 支付方式
     */
    private String paymentMethod;

    /**
     * 支付渠道ID
     */
    private String channelId;

    /**
     * 最小金额
     */
    private BigDecimal minAmount;

    /**
     * 最大金额
     */
    private BigDecimal maxAmount;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 页码
     */
    private Integer page = 1;

    /**
     * 页大小
     */
    private Integer size = 20;

    /**
     * 排序字段
     */
    private String sortBy = "createdAt";

    /**
     * 排序方向
     */
    private String sortDirection = "DESC";

    /**
     * 验证签名
     */
    private String signature;

    /**
     * 签名时间戳
     */
    private String timestamp;
}