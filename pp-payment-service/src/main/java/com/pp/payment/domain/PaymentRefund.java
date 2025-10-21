package com.pp.payment.domain;

import com.baomidou.mybatisplus.annotation.*;
import com.pp.common.events.payment.RefundRequestedEvent;
import com.pp.common.events.payment.RefundCompletedEvent;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付退款实体
 *
 * 职责：
 * - 管理退款流程和状态
 * - 记录退款相关信息
 * - 发布退款相关事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@TableName("payment_refund")
public class PaymentRefund implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 退款ID
     */
    @TableId(value = "refund_id", type = IdType.ASSIGN_ID)
    private String refundId;

    /**
     * 原交易ID
     */
    @TableField("original_transaction_id")
    private String originalTransactionId;

    /**
     * 商户ID
     */
    @TableField("merchant_id")
    private Long merchantId;

    /**
     * 退款金额
     */
    @TableField("refund_amount")
    private BigDecimal refundAmount;

    /**
     * 退款原因
     */
    @TableField("refund_reason")
    private String refundReason;

    /**
     * 退款货币
     */
    @TableField("refund_currency")
    private String refundCurrency = "CNY";

    /**
     * 退款状态
     */
    @TableField("status")
    private RefundStatus status;

    /**
     * 失败原因
     */
    @TableField("failure_reason")
    private String failureReason;

    /**
     * 渠道退款ID
     */
    @TableField("channel_refund_id")
    private String channelRefundId;

    /**
     * 渠道状态
     */
    @TableField("channel_status")
    private String channelStatus;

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
     * 完成时间
     */
    @TableField("completed_at")
    private LocalDateTime completedAt;

    /**
     * 操作员ID
     */
    @TableField("operator_id")
    private String operatorId;

    /**
     * 操作员类型
     */
    @TableField("operator_type")
    private String operatorType;

    /**
     * 扩展信息
     */
    @TableField("metadata")
    private String metadata;

    /**
     * 退款状态枚举
     */
    public enum RefundStatus {
        PENDING("待处理"),
        PROCESSING("处理中"),
        SUCCESS("成功"),
        FAILED("失败"),
        CANCELLED("已取消");

        private final String description;

        RefundStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 操作员类型枚举
     */
    public enum OperatorType {
        MERCHANT("商户"),
        CUSTOMER("客户"),
        SYSTEM("系统"),
        ADMIN("管理员");

        private final String description;

        OperatorType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 创建退款
     */
    public static PaymentRefund create(String originalTransactionId, Long merchantId,
                                     BigDecimal refundAmount, String refundReason,
                                     String operatorId, OperatorType operatorType) {
        PaymentRefund refund = new PaymentRefund();
        refund.refundId = generateRefundId();
        refund.originalTransactionId = originalTransactionId;
        refund.merchantId = merchantId;
        refund.refundAmount = refundAmount;
        refund.refundReason = refundReason;
        refund.status = RefundStatus.PENDING;
        refund.operatorId = operatorId;
        refund.operatorType = operatorType.name();
        refund.createdAt = LocalDateTime.now();
        refund.updatedAt = LocalDateTime.now();

        // 发布退款请求事件
        RefundRequestedEvent event = new RefundRequestedEvent();
        event.setAggregateId(refund.refundId);
        event.setAggregateType("PaymentRefund");
        event.setOriginalTransactionId(originalTransactionId);
        event.setMerchantId(merchantId);
        event.setRefundAmount(refundAmount);
        event.setRefundReason(refundReason);
        event.setOperatorId(operatorId);
        event.setOperatorType(operatorType.name());

        return refund;
    }

    /**
     * 开始处理退款
     */
    public void beginProcessing() {
        validateStatusTransition(RefundStatus.PROCESSING);
        this.status = RefundStatus.PROCESSING;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 完成退款
     */
    public void complete(String channelRefundId, String channelStatus) {
        validateStatusTransition(RefundStatus.SUCCESS);

        this.status = RefundStatus.SUCCESS;
        this.channelRefundId = channelRefundId;
        this.channelStatus = channelStatus;
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布退款完成事件
        RefundCompletedEvent event = new RefundCompletedEvent();
        event.setAggregateId(this.refundId);
        event.setAggregateType("PaymentRefund");
        event.setOriginalTransactionId(this.originalTransactionId);
        event.setMerchantId(this.merchantId);
        event.setRefundAmount(this.refundAmount);
        event.setChannelRefundId(channelRefundId);
        event.setCompletedAt(this.completedAt);

        // Note: 需要实现事件发布机制
        // this.addDomainEvent(event);
    }

    /**
     * 退款失败
     */
    public void fail(String failureReason) {
        validateStatusTransition(RefundStatus.FAILED);

        this.status = RefundStatus.FAILED;
        this.failureReason = failureReason;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 取消退款
     */
    public void cancel(String reason) {
        validateStatusTransition(RefundStatus.CANCELLED);

        this.status = RefundStatus.CANCELLED;
        this.failureReason = reason;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 检查是否可以取消
     */
    public boolean isCancellable() {
        return this.status == RefundStatus.PENDING ||
               this.status == RefundStatus.PROCESSING;
    }

    /**
     * 检查是否已完成（成功或失败）
     */
    public boolean isCompleted() {
        return this.status == RefundStatus.SUCCESS ||
               this.status == RefundStatus.FAILED ||
               this.status == RefundStatus.CANCELLED;
    }

    /**
     * 检查退款金额是否有效
     */
    public boolean isValidRefundAmount(BigDecimal originalAmount) {
        return refundAmount != null &&
               refundAmount.compareTo(BigDecimal.ZERO) > 0 &&
               refundAmount.compareTo(originalAmount) <= 0;
    }

    /**
     * 验证状态转换是否合法
     */
    private void validateStatusTransition(RefundStatus newStatus) {
        if (!isValidTransition(this.status, newStatus)) {
            throw new IllegalStateException(
                String.format("Invalid refund status transition from %s to %s",
                             this.status, newStatus));
        }
    }

    /**
     * 检查状态转换是否合法
     */
    private boolean isValidTransition(RefundStatus from, RefundStatus to) {
        switch (from) {
            case PENDING:
                return to == RefundStatus.PROCESSING ||
                       to == RefundStatus.CANCELLED ||
                       to == RefundStatus.FAILED;
            case PROCESSING:
                return to == RefundStatus.SUCCESS ||
                       to == RefundStatus.FAILED ||
                       to == RefundStatus.CANCELLED;
            case SUCCESS:
            case FAILED:
            case CANCELLED:
                return false; // 终态，不允许转换
            default:
                return false;
        }
    }

    /**
     * 生成退款ID
     */
    private static String generateRefundId() {
        return "REF" + System.currentTimeMillis() +
               String.format("%04d", (int)(Math.random() * 10000));
    }
}