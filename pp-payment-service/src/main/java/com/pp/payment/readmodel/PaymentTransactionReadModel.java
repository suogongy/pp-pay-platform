package com.pp.payment.readmodel;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付交易读模型
 *
 * 用于CQRS查询端的优化数据模型
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class PaymentTransactionReadModel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 交易ID
     */
    private String transactionId;

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 客户ID
     */
    private String customerId;

    /**
     * 交易金额
     */
    private BigDecimal amount;

    /**
     * 货币类型
     */
    private String currency;

    /**
     * 实际金额
     */
    private BigDecimal actualAmount;

    /**
     * 手续费
     */
    private BigDecimal feeAmount;

    /**
     * 支付方式
     */
    private String paymentMethod;

    /**
     * 支付方式显示名称
     */
    private String paymentMethodDisplayName;

    /**
     * 支付渠道ID
     */
    private String channelId;

    /**
     * 支付渠道名称
     */
    private String channelName;

    /**
     * 渠道交易ID
     */
    private String channelTransactionId;

    /**
     * 交易状态
     */
    private String status;

    /**
     * 状态显示名称
     */
    private String statusDisplayName;

    /**
     * 子状态
     */
    private String subStatus;

    /**
     * 失败原因
     */
    private String failureReason;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 过期时间
     */
    private LocalDateTime expiredAt;

    /**
     * 完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 处理时长（毫秒）
     */
    private Long processingDurationMs;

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
     * 风险评分
     */
    private Integer riskScore;

    /**
     * 风险等级
     */
    private String riskLevel;

    /**
     * 订单标题
     */
    private String orderSubject;

    /**
     * 订单描述
     */
    private String orderDescription;

    /**
     * 扩展元数据
     */
    private String metadata;

    /**
     * 是否已过期
     */
    private Boolean isExpired;

    /**
     * 是否可取消
     */
    private Boolean isCancellable;

    /**
     * 是否可退款
     */
    private Boolean isRefundable;

    /**
     * 计算处理时长
     */
    public void calculateProcessingDuration() {
        if (createdAt != null && completedAt != null) {
            this.processingDurationMs = java.time.Duration.between(createdAt, completedAt).toMillis();
        }
    }

    /**
     * 设置风险等级
     */
    public void setRiskLevelByScore(Integer riskScore) {
        this.riskScore = riskScore;
        if (riskScore == null) {
            this.riskLevel = "UNKNOWN";
        } else if (riskScore <= 30) {
            this.riskLevel = "LOW";
        } else if (riskScore <= 70) {
            this.riskLevel = "MEDIUM";
        } else {
            this.riskLevel = "HIGH";
        }
    }
}