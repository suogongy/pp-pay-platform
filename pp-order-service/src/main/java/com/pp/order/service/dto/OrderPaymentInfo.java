package com.pp.order.service.dto;

import com.pp.order.domain.Order;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单支付信息
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderPaymentInfo {

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 订单金额
     */
    private BigDecimal orderAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 订单状态
     */
    private Order.OrderStatus status;

    /**
     * 已支付金额
     */
    private BigDecimal paidAmount;

    /**
     * 支付交易ID
     */
    private String paymentTransactionId;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 过期时间
     */
    private LocalDateTime expiredAt;

    /**
     * 完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 是否已过期
     */
    private boolean isExpired;

    /**
     * 是否已支付
     */
    private boolean isPaid;

    /**
     * 是否可以取消
     */
    private boolean canCancel;

    /**
     * 剩余过期时间（秒）
     */
    private Long remainingSeconds;

    /**
     * 支付进度百分比
     */
    private Double paymentProgress;

    /**
     * 订单状态描述
     */
    private String statusDescription;

    /**
     * 获取剩余过期时间
     */
    public Long getRemainingSeconds() {
        if (expiredAt == null) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isAfter(expiredAt)) {
            return 0L;
        }
        return java.time.Duration.between(now, expiredAt).getSeconds();
    }

    /**
     * 获取支付进度
     */
    public Double getPaymentProgress() {
        if (orderAmount == null || orderAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        if (paidAmount == null) {
            return 0.0;
        }
        return paidAmount.divide(orderAmount, 4, BigDecimal.ROUND_HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue();
    }

    /**
     * 获取状态描述
     */
    public String getStatusDescription() {
        return status != null ? status.getDescription() : "未知";
    }
}