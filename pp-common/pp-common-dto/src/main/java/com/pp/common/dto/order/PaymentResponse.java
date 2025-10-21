package com.pp.common.dto.order;

import lombok.Data;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 支付响应DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
public class PaymentResponse {

    /**
     * 支付交易ID
     */
    private String paymentTransactionId;

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 支付状态
     */
    private String paymentStatus;

    /**
     * 支付状态描述
     */
    private String paymentStatusDescription;

    /**
     * 支付金额
     */
    private BigDecimal paymentAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 支付方式
     */
    private String paymentMethod;

    /**
     * 支付渠道
     */
    private String paymentChannel;

    /**
     * 第三方交易号
     */
    private String thirdPartyTransactionId;

    /**
     * 支付时间
     */
    private LocalDateTime paidAt;

    /**
     * 过期时间
     */
    private LocalDateTime expiredAt;

    /**
     * 支付URL（用于跳转支付）
     */
    private String paymentUrl;

    /**
     * 二维码内容（用于扫码支付）
     */
    private String qrCode;

    /**
     * 预支付ID（用于移动端支付）
     */
    private String prepayId;

    /**
     * 支付参数（用于移动端支付）
     */
    private Map<String, String> paymentParams;

    /**
     * 支付失败原因
     */
    private String failureReason;

    /**
     * 错误码
     */
    private String errorCode;

    /**
     * 错误消息
     */
    private String errorMessage;

    /**
     * 扩展参数
     */
    private String extraParams;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 支付进度（百分比）
     */
    private BigDecimal paymentProgress;

    /**
     * 剩余支付时间（秒）
     */
    private Long remainingPaymentTimeSeconds;

    /**
     * 是否需要重试
     */
    private Boolean needRetry;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * 最大重试次数
     */
    private Integer maxRetryCount;
}