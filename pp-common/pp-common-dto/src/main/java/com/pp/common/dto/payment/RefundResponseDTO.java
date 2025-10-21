package com.pp.common.dto.payment;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 退款响应DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class RefundResponseDTO {

    /**
     * 响应代码
     */
    private String code;

    /**
     * 响应消息
     */
    private String message;

    /**
     * 退款ID
     */
    private String refundId;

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
     * 退款状态
     */
    private String status;

    /**
     * 渠道退款ID
     */
    private String channelRefundId;

    /**
     * 渠道状态
     */
    private String channelStatus;

    /**
     * 操作员ID
     */
    private String operatorId;

    /**
     * 操作员类型
     */
    private String operatorType;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 失败原因
     */
    private String failureReason;

    /**
     * 扩展信息
     */
    private String metadata;

    /**
     * 签名
     */
    private String signature;

    /**
     * 签名时间戳
     */
    private String timestamp;

    /**
     * 构建成功响应
     */
    public static RefundResponseDTO success(String refundId, String originalTransactionId) {
        RefundResponseDTO response = new RefundResponseDTO();
        response.setCode("SUCCESS");
        response.setMessage("退款申请成功");
        response.setRefundId(refundId);
        response.setOriginalTransactionId(originalTransactionId);
        return response;
    }

    /**
     * 构建失败响应
     */
    public static RefundResponseDTO failure(String code, String message) {
        RefundResponseDTO response = new RefundResponseDTO();
        response.setCode(code);
        response.setMessage(message);
        return response;
    }

    /**
     * 构建处理中响应
     */
    public static RefundResponseDTO processing(String refundId, String originalTransactionId) {
        RefundResponseDTO response = new RefundResponseDTO();
        response.setCode("PROCESSING");
        response.setMessage("退款处理中");
        response.setRefundId(refundId);
        response.setOriginalTransactionId(originalTransactionId);
        return response;
    }
}