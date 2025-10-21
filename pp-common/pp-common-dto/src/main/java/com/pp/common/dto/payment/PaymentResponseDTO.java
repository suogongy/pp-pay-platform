package com.pp.common.dto.payment;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付响应DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class PaymentResponseDTO {

    /**
     * 响应代码
     */
    private String code;

    /**
     * 响应消息
     */
    private String message;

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
     * 支付金额
     */
    private BigDecimal amount;

    /**
     * 货币类型
     */
    private String currency;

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
     * 渠道交易ID
     */
    private String channelTransactionId;

    /**
     * 实际金额
     */
    private BigDecimal actualAmount;

    /**
     * 手续费
     */
    private BigDecimal feeAmount;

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
     * 过期时间
     */
    private LocalDateTime expiredAt;

    /**
     * 失败原因
     */
    private String failureReason;

    /**
     * 支付跳转URL
     */
    private String paymentUrl;

    /**
     * 二维码内容
     */
    private String qrCode;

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
    public static PaymentResponseDTO success(String transactionId, String orderId) {
        PaymentResponseDTO response = new PaymentResponseDTO();
        response.setCode("SUCCESS");
        response.setMessage("支付请求成功");
        response.setTransactionId(transactionId);
        response.setOrderId(orderId);
        return response;
    }

    /**
     * 构建失败响应
     */
    public static PaymentResponseDTO failure(String code, String message) {
        PaymentResponseDTO response = new PaymentResponseDTO();
        response.setCode(code);
        response.setMessage(message);
        return response;
    }

    /**
     * 构建处理中响应
     */
    public static PaymentResponseDTO processing(String transactionId, String orderId) {
        PaymentResponseDTO response = new PaymentResponseDTO();
        response.setCode("PROCESSING");
        response.setMessage("支付处理中");
        response.setTransactionId(transactionId);
        response.setOrderId(orderId);
        return response;
    }
}