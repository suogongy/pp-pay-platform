package com.pp.common.dto.payment;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 退款请求DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class RefundRequestDTO {

    /**
     * 原交易ID
     */
    @NotBlank(message = "原交易ID不能为空")
    @Size(max = 64, message = "原交易ID长度不能超过64")
    private String originalTransactionId;

    /**
     * 退款金额
     */
    @NotNull(message = "退款金额不能为空")
    @DecimalMin(value = "0.01", message = "退款金额必须大于0")
    private BigDecimal refundAmount;

    /**
     * 退款货币
     */
    @Size(min = 3, max = 3, message = "退款货币长度必须为3")
    private String refundCurrency = "CNY";

    /**
     * 退款原因
     */
    @NotBlank(message = "退款原因不能为空")
    @Size(max = 512, message = "退款原因长度不能超过512")
    private String refundReason;

    /**
     * 操作员ID
     */
    @Size(max = 64, message = "操作员ID长度不能超过64")
    private String operatorId;

    /**
     * 操作员类型
     */
    @Size(max = 20, message = "操作员类型长度不能超过20")
    private String operatorType;

    /**
     * 退款类型
     */
    private String refundType; // FULL, PARTIAL

    /**
     * 商户备注
     */
    @Size(max = 500, message = "商户备注长度不能超过500")
    private String merchantRemark;

    /**
     * 扩展信息
     */
    @Size(max = 2000, message = "扩展信息长度不能超过2000")
    private String metadata;

    /**
     * 验证签名
     */
    private String signature;

    /**
     * 签名时间戳
     */
    private String timestamp;

    /**
     * 签名版本
     */
    private String signVersion = "v1";
}