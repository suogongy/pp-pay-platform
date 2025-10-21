package com.pp.payment.domain;

import com.baomidou.mybatisplus.annotation.*;
import com.pp.common.data.entity.AggregateRoot;
import com.pp.common.events.payment.PaymentCreatedEvent;
import com.pp.common.events.payment.PaymentCompletedEvent;
import com.pp.common.events.payment.PaymentFailedEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 支付交易聚合根
 *
 * 职责：
 * - 管理支付交易的完整生命周期
 * - 确保支付状态转换的业务规则
 * - 发布支付相关的领域事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("payment_transaction")
public class PaymentTransaction extends AggregateRoot implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 交易ID - 聚合根标识
     */
    @TableId(value = "transaction_id", type = IdType.ASSIGN_ID)
    private String transactionId;

    /**
     * 订单ID
     */
    @TableField("order_id")
    private String orderId;

    /**
     * 商户ID
     */
    @TableField("merchant_id")
    private Long merchantId;

    /**
     * 客户ID
     */
    @TableField("customer_id")
    private String customerId;

    /**
     * 交易金额
     */
    @TableField("amount")
    private BigDecimal amount;

    /**
     * 货币类型
     */
    @TableField("currency")
    private String currency = "CNY";

    /**
     * 实际金额（含手续费）
     */
    @TableField("actual_amount")
    private BigDecimal actualAmount;

    /**
     * 手续费
     */
    @TableField("fee_amount")
    private BigDecimal feeAmount;

    /**
     * 支付方式
     */
    @TableField("payment_method")
    private String paymentMethod;

    /**
     * 支付渠道ID
     */
    @TableField("channel_id")
    private String channelId;

    /**
     * 渠道交易ID
     */
    @TableField("channel_transaction_id")
    private String channelTransactionId;

    /**
     * 渠道订单ID
     */
    @TableField("channel_order_id")
    private String channelOrderId;

    /**
     * 交易状态
     */
    @TableField("status")
    private PaymentStatus status;

    /**
     * 子状态
     */
    @TableField("sub_status")
    private String subStatus;

    /**
     * 失败原因
     */
    @TableField("failure_reason")
    private String failureReason;

    /**
     * 创建时间
     */
    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    /**
     * 过期时间
     */
    @TableField("expired_at")
    private LocalDateTime expiredAt;

    /**
     * 完成时间
     */
    @TableField("completed_at")
    private LocalDateTime completedAt;

    /**
     * 扩展元数据
     */
    @TableField("metadata")
    private String metadata;

    /**
     * 客户端IP
     */
    @TableField("client_ip")
    private String clientIp;

    /**
     * 用户代理
     */
    @TableField("user_agent")
    private String userAgent;

    /**
     * 设备信息
     */
    @TableField("device_info")
    private String deviceInfo;

    /**
     * 风险评分
     */
    @TableField("risk_score")
    private Integer riskScore;

    /**
     * 操作员ID
     */
    @TableField("operator_id")
    private String operatorId;

    /**
     * 备注
     */
    @TableField("remark")
    private String remark;

    /**
     * 逻辑删除标记
     */
    @TableLogic
    @TableField("deleted")
    private Integer deleted;

    /**
     * 支付交易状态枚举
     */
    public enum PaymentStatus {
        PENDING("待处理"),
        PROCESSING("处理中"),
        SUCCESS("成功"),
        FAILED("失败"),
        CANCELLED("已取消"),
        EXPIRED("已过期"),
        REFUNDING("退款中"),
        REFUNDED("已退款"),
        PARTIAL_REFUND("部分退款");

        private final String description;

        PaymentStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 创建支付交易
     */
    public static PaymentTransaction create(String orderId, Long merchantId,
                                          BigDecimal amount, String paymentMethod,
                                          String channelId, String customerId) {
        PaymentTransaction transaction = new PaymentTransaction();
        transaction.transactionId = generateId();
        transaction.orderId = orderId;
        transaction.merchantId = merchantId;
        transaction.customerId = customerId;
        transaction.amount = amount;
        transaction.paymentMethod = paymentMethod;
        transaction.channelId = channelId;
        transaction.status = PaymentStatus.PENDING;
        transaction.createdAt = LocalDateTime.now();
        transaction.updatedAt = LocalDateTime.now();

        // 设置默认过期时间为30分钟
        transaction.expiredAt = LocalDateTime.now().plusMinutes(30);

        // 发布支付创建事件
        PaymentCreatedEvent event = new PaymentCreatedEvent();
        event.setAggregateId(transaction.transactionId);
        event.setAggregateType("PaymentTransaction");
        event.setOrderId(orderId);
        event.setMerchantId(merchantId);
        event.setAmount(amount);
        event.setPaymentMethod(paymentMethod);
        event.setChannelId(channelId);

        transaction.addDomainEvent(event);

        return transaction;
    }

    /**
     * 开始处理支付
     */
    public void beginProcessing() {
        validateStatusTransition(PaymentStatus.PROCESSING);
        this.status = PaymentStatus.PROCESSING;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 完成支付
     */
    public void complete(String channelTransactionId, BigDecimal actualAmount, BigDecimal feeAmount) {
        validateStatusTransition(PaymentStatus.SUCCESS);

        this.status = PaymentStatus.SUCCESS;
        this.channelTransactionId = channelTransactionId;
        this.actualAmount = actualAmount;
        this.feeAmount = feeAmount;
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布支付完成事件
        PaymentCompletedEvent event = new PaymentCompletedEvent();
        event.setAggregateId(this.transactionId);
        event.setAggregateType("PaymentTransaction");
        event.setOrderId(this.orderId);
        event.setMerchantId(this.merchantId);
        event.setAmount(this.amount);
        event.setActualAmount(actualAmount);
        event.setFeeAmount(feeAmount);
        event.setChannelTransactionId(channelTransactionId);
        event.setCompletedAt(this.completedAt);

        this.addDomainEvent(event);
    }

    /**
     * 支付失败
     */
    public void fail(String failureReason) {
        validateStatusTransition(PaymentStatus.FAILED);

        this.status = PaymentStatus.FAILED;
        this.failureReason = failureReason;
        this.updatedAt = LocalDateTime.now();

        // 发布支付失败事件
        PaymentFailedEvent event = new PaymentFailedEvent();
        event.setAggregateId(this.transactionId);
        event.setAggregateType("PaymentTransaction");
        event.setOrderId(this.orderId);
        event.setMerchantId(this.merchantId);
        event.setAmount(this.amount);
        event.setFailureReason(failureReason);
        event.setFailedAt(LocalDateTime.now());

        this.addDomainEvent(event);
    }

    /**
     * 取消支付
     */
    public void cancel(String reason) {
        validateStatusTransition(PaymentStatus.CANCELLED);

        this.status = PaymentStatus.CANCELLED;
        this.failureReason = reason;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 标记为过期
     */
    public void expire() {
        if (this.status == PaymentStatus.PENDING) {
            this.status = PaymentStatus.EXPIRED;
            this.updatedAt = LocalDateTime.now();
        }
    }

    /**
     * 开始退款
     */
    public void beginRefund() {
        if (this.status == PaymentStatus.SUCCESS) {
            this.status = PaymentStatus.REFUNDING;
            this.updatedAt = LocalDateTime.now();
        }
    }

    /**
     * 完成退款
     */
    public void completeRefund() {
        if (this.status == PaymentStatus.REFUNDING) {
            this.status = PaymentStatus.REFUNDED;
            this.updatedAt = LocalDateTime.now();
        }
    }

    /**
     * 部分退款
     */
    public void partialRefund() {
        if (this.status == PaymentStatus.REFUNDING) {
            this.status = PaymentStatus.PARTIAL_REFUND;
            this.updatedAt = LocalDateTime.now();
        }
    }

    /**
     * 检查是否已过期
     */
    public boolean isExpired() {
        return LocalDateTime.now().isAfter(this.expiredAt);
    }

    /**
     * 检查是否可以取消
     */
    public boolean isCancellable() {
        return this.status == PaymentStatus.PENDING || this.status == PaymentStatus.PROCESSING;
    }

    /**
     * 检查是否可以退款
     */
    public boolean isRefundable() {
        return this.status == PaymentStatus.SUCCESS;
    }

    /**
     * 验证状态转换是否合法
     */
    private void validateStatusTransition(PaymentStatus newStatus) {
        if (!isValidTransition(this.status, newStatus)) {
            throw new IllegalStateException(
                String.format("Invalid status transition from %s to %s",
                             this.status, newStatus));
        }
    }

    /**
     * 检查状态转换是否合法
     */
    private boolean isValidTransition(PaymentStatus from, PaymentStatus to) {
        switch (from) {
            case PENDING:
                return to == PaymentStatus.PROCESSING ||
                       to == PaymentStatus.CANCELLED ||
                       to == PaymentStatus.EXPIRED ||
                       to == PaymentStatus.FAILED;
            case PROCESSING:
                return to == PaymentStatus.SUCCESS ||
                       to == PaymentStatus.FAILED ||
                       to == PaymentStatus.CANCELLED;
            case SUCCESS:
                return to == PaymentStatus.REFUNDING ||
                       to == PaymentStatus.REFUNDED ||
                       to == PaymentStatus.PARTIAL_REFUND;
            case REFUNDING:
                return to == PaymentStatus.REFUNDED ||
                       to == PaymentStatus.PARTIAL_REFUND ||
                       to == PaymentStatus.FAILED;
            case FAILED:
            case CANCELLED:
            case EXPIRED:
            case REFUNDED:
            case PARTIAL_REFUND:
                return false; // 终态，不允许转换
            default:
                return false;
        }
    }

    /**
     * 生成唯一ID
     */
    private static String generateId() {
        return "PAY" + System.currentTimeMillis() +
               String.format("%04d", (int)(Math.random() * 10000));
    }
}