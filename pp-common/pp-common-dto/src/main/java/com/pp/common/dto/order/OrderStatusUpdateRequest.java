package com.pp.common.dto.order;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 订单状态更新请求DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class OrderStatusUpdateRequest {

    /**
     * 订单ID
     */
    @NotBlank(message = "订单ID不能为空")
    private String orderId;

    /**
     * 新的订单状态
     */
    @NotBlank(message = "订单状态不能为空")
    private String newStatus;

    /**
     * 状态变更原因
     */
    @Size(max = 512, message = "状态变更原因长度不能超过512位")
    private String reason;

    /**
     * 支付交易ID（支付相关状态变更时需要）
     */
    private String paymentTransactionId;

    /**
     * 支付渠道（支付相关状态变更时需要）
     */
    private String paymentChannel;

    /**
     * 失败原因（支付失败时需要）
     */
    private String failureReason;

    /**
     * 操作人员
     */
    @Size(max = 64, message = "操作人员长度不能超过64位")
    private String operator;

    /**
     * 版本号（用于乐观锁）
     */
    private Long version;

    /**
     * 扩展参数
     */
    @Size(max = 2048, message = "扩展参数长度不能超过2048位")
    private String extraParams;
}