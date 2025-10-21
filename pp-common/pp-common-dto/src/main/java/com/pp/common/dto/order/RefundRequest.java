package com.pp.common.dto.order;

import lombok.Data;

import javax.validation.constraints.*;
import java.math.BigDecimal;

/**
 * 退款请求DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class RefundRequest {

    /**
     * 订单ID
     */
    @NotBlank(message = "订单ID不能为空")
    private String orderId;

    /**
     * 退款金额
     */
    @NotNull(message = "退款金额不能为空")
    @DecimalMin(value = "0.01", message = "退款金额必须大于0")
    @Digits(integer = 13, fraction = 2, message = "退款金额格式不正确")
    private BigDecimal refundAmount;

    /**
     * 币种
     */
    @NotBlank(message = "币种不能为空")
    @Size(max = 8, message = "币种长度不能超过8位")
    private String currency;

    /**
     * 退款原因
     */
    @NotBlank(message = "退款原因不能为空")
    @Size(max = 512, message = "退款原因长度不能超过512位")
    private String refundReason;

    /**
     * 退款类型
     */
    @NotBlank(message = "退款类型不能为空")
    private String refundType; // FULL_REFUND, PARTIAL_REFUND

    /**
     * 商户退款单号
     */
    @Size(max = 64, message = "商户退款单号长度不能超过64位")
    private String merchantRefundId;

    /**
     * 扩展参数
     */
    @Size(max = 2048, message = "扩展参数长度不能超过2048位")
    private String extraParams;

    /**
     * 操作人员
     */
    @Size(max = 64, message = "操作人员长度不能超过64位")
    private String operator;
}