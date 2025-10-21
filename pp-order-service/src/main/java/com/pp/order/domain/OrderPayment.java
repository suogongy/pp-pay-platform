package com.pp.order.domain;

import com.pp.order.domain.Order.PaymentStatus;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单支付实体
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class OrderPayment {

    /**
     * 支付记录ID
     */
    private String orderPaymentId;

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 支付交易ID
     */
    private String paymentTransactionId;

    /**
     * 支付金额
     */
    private BigDecimal paymentAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 支付状态
     */
    private PaymentStatus status;

    /**
     * 实际支付金额
     */
    private BigDecimal paidAmount;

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
     * 失败时间
     */
    private LocalDateTime failedAt;

    /**
     * 失败原因
     */
    private String failureReason;

    /**
     * 备注信息
     */
    private String remarks;

    /**
     * 扩展信息（JSON格式）
     */
    private String metadata;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 构造函数
     */
    public OrderPayment(String orderPaymentId, String orderId, String paymentTransactionId,
                         BigDecimal paymentAmount, String currency, PaymentStatus status) {
        this.orderPaymentId = orderPaymentId;
        this.orderId = orderId;
        this.paymentTransactionId = paymentTransactionId;
        this.paymentAmount = paymentAmount;
        this.currency = currency;
        this.status = status;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 构造函数 - 从数据库重建
     */
    protected OrderPayment() {
    }

    /**
     * 标记支付成功
     */
    public void markAsSuccess(BigDecimal paidAmount, String paymentMethod, String paymentChannel,
                               String thirdPartyTransactionId, String remarks) {
        this.status = PaymentStatus.SUCCESS;
        this.paidAmount = paidAmount;
        this.paymentMethod = paymentMethod;
        this.paymentChannel = paymentChannel;
        this.thirdPartyTransactionId = thirdPartyTransactionId;
        this.paidAt = LocalDateTime.now();
        this.remarks = remarks;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 标记支付失败
     */
    public void markAsFailed(String failureReason) {
        this.status = PaymentStatus.FAILED;
        this.failureReason = failureReason;
        this.failedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 取消支付
     */
    public void cancel(String remarks) {
        this.status = PaymentStatus.CANCELLED;
        this.remarks = remarks;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新支付方式
     */
    public void updatePaymentMethod(String paymentMethod, String paymentChannel) {
        this.paymentMethod = paymentMethod;
        this.paymentChannel = paymentChannel;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新扩展信息
     */
    public void updateMetadata(String metadata) {
        this.metadata = metadata;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 检查支付是否成功
     */
    public boolean isSuccessful() {
        return this.status == PaymentStatus.SUCCESS;
    }

    /**
     * 检查支付是否失败
     */
    public boolean isFailed() {
        return this.status == PaymentStatus.FAILED;
    }

    /**
     * 检查支付是否取消
     */
    public boolean isCancelled() {
        return this.status == PaymentStatus.CANCELLED;
    }

    /**
     * 检查支付是否处理中
     */
    public boolean isPending() {
        return this.status == PaymentStatus.PENDING;
    }

    /**
     * 检查支付金额是否匹配
     */
    public boolean isAmountMatched(BigDecimal expectedAmount) {
        if (this.paidAmount == null || expectedAmount == null) {
            return false;
        }
        return this.paidAmount.compareTo(expectedAmount) == 0;
    }

    /**
     * 检查支付是否在指定时间范围内完成
     */
    public boolean isPaidWithinTimeRange(LocalDateTime startTime, LocalDateTime endTime) {
        if (this.paidAt == null) {
            return false;
        }
        return !this.paidAt.isBefore(startTime) && !this.paidAt.isAfter(endTime);
    }

    /**
     * 获取支付处理时长（毫秒）
     */
    public long getProcessingDurationMillis() {
        if (this.paidAt == null || this.createdAt == null) {
            return -1;
        }
        return java.time.Duration.between(this.createdAt, this.paidAt).toMillis();
    }

    /**
     * 获取支付状态描述
     */
    public String getStatusDescription() {
        return this.status != null ? this.status.getDescription() : "未知";
    }

    /**
     * 检查支付记录是否有效
     */
    public boolean isValid() {
        return orderPaymentId != null && orderId != null && paymentTransactionId != null
                && paymentAmount != null && paymentAmount.compareTo(BigDecimal.ZERO) > 0
                && currency != null && !currency.trim().isEmpty()
                && status != null;
    }
}