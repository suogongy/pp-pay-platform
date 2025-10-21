package com.pp.payment.query;

import com.pp.payment.domain.PaymentTransaction;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 支付交易列表查询
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class PaymentTransactionListQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 交易状态
     */
    private PaymentTransaction.PaymentStatus status;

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
    private java.math.BigDecimal minAmount;

    /**
     * 最大金额
     */
    private java.math.BigDecimal maxAmount;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 客户ID
     */
    private String customerId;

    /**
     * 页码
     */
    private int page = 1;

    /**
     * 页大小
     */
    private int size = 20;

    /**
     * 排序字段
     */
    private String sortBy = "createdAt";

    /**
     * 排序方向
     */
    private String sortDirection = "DESC";

    /**
     * 是否包含已删除记录
     */
    private Boolean includeDeleted = false;
}