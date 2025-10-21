package com.pp.common.dto.order;

import lombok.Data;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款响应DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
public class RefundResponse {

    /**
     * 退款ID
     */
    private String refundId;

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 商户退款单号
     */
    private String merchantRefundId;

    /**
     * 退款金额
     */
    private BigDecimal refundAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 退款状态
     */
    private String refundStatus;

    /**
     * 退款状态描述
     */
    private String refundStatusDescription;

    /**
     * 退款原因
     */
    private String refundReason;

    /**
     * 退款类型
     */
    private String refundType;

    /**
     * 退款渠道
     */
    private String refundChannel;

    /**
     * 第三方退款单号
     */
    private String thirdPartyRefundId;

    /**
     * 退款失败原因
     */
    private String failureReason;

    /**
     * 退款时间
     */
    private LocalDateTime refundedAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 扩展参数
     */
    private String extraParams;

    /**
     * 操作人员
     */
    private String operator;

    /**
     * 原订单金额
     */
    private BigDecimal originalOrderAmount;

    /**
     * 退款手续费
     */
    private BigDecimal refundFee;

    /**
     * 实际退款金额
     */
    private BigDecimal actualRefundAmount;

    /**
     * 退款进度（百分比）
     */
    private BigDecimal refundProgress;
}