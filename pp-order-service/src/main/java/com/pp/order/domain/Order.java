package com.pp.order.domain;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.domain.AbstractAggregateRoot;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

/**
 * 订单聚合根
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class Order extends AbstractAggregateRoot<String> {

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 商户订单号
     */
    private String merchantOrderId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 订单标题
     */
    private String subject;

    /**
     * 订单描述
     */
    private String description;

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
    private OrderStatus status;

    /**
     * 支付交易ID
     */
    private String paymentTransactionId;

    /**
     * 订单过期时间
     */
    private LocalDateTime expiredAt;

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
     * 取消时间
     */
    private LocalDateTime cancelledAt;

    /**
     * 取消原因
     */
    private String cancelReason;

    /**
     * 扩展元数据
     */
    private String metadata;

    /**
     * 订单项列表
     */
    private List<OrderItem> orderItems;

    /**
     * 订单支付记录
     */
    private List<OrderPayment> orderPayments;

    /**
     * 构造函数 - 创建新订单
     */
    public Order(String orderId, Long merchantId, String merchantOrderId, String userId,
                 String subject, String description, BigDecimal orderAmount, String currency,
                 LocalDateTime expiredAt, String metadata) {
        this.orderId = orderId;
        this.merchantId = merchantId;
        this.merchantOrderId = merchantOrderId;
        this.userId = userId;
        this.subject = subject;
        this.description = description;
        this.orderAmount = orderAmount;
        this.currency = currency;
        this.status = OrderStatus.PENDING;
        this.expiredAt = expiredAt;
        this.metadata = metadata;
        this.orderItems = new ArrayList<>();
        this.orderPayments = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布订单创建事件
        registerEvent(new OrderCreatedEvent(
            orderId,
            merchantId,
            merchantOrderId,
            userId,
            orderAmount,
            currency,
            createdAt
        ));
    }

    /**
     * 构造函数 - 从数据库重建
     */
    protected Order() {
        this.orderItems = new ArrayList<>();
        this.orderPayments = new ArrayList<>();
    }

    /**
     * 添加订单项
     */
    public void addOrderItem(String productId, String productName, BigDecimal unitPrice,
                             int quantity, BigDecimal totalPrice) {
        OrderItem orderItem = new OrderItem(
            generateOrderItemId(),
            this.orderId,
            productId,
            productName,
            unitPrice,
            quantity,
            totalPrice
        );
        
        this.orderItems.add(orderItem);
        this.updatedAt = LocalDateTime.now();

        registerEvent(new OrderItemAddedEvent(
            this.orderId,
            orderItem.getOrderItemId(),
            productId,
            quantity,
            totalPrice
        ));
    }

    /**
     * 开始支付
     */
    public void startPayment(String paymentTransactionId) {
        if (this.status != OrderStatus.PENDING) {
            throw new IllegalStateException("订单状态不允许支付");
        }

        if (this.isExpired()) {
            throw new IllegalStateException("订单已过期");
        }

        this.paymentTransactionId = paymentTransactionId;
        this.status = OrderStatus.PAYING;
        this.updatedAt = LocalDateTime.now();

        OrderPayment orderPayment = new OrderPayment(
            generateOrderPaymentId(),
            this.orderId,
            paymentTransactionId,
            this.orderAmount,
            this.currency,
            PaymentStatus.PENDING
        );
        
        this.orderPayments.add(orderPayment);

        registerEvent(new OrderPaymentStartedEvent(
            this.orderId,
            paymentTransactionId,
            this.orderAmount,
            this.currency
        ));
    }

    /**
     * 支付成功
     */
    public void paymentSuccess(String paymentTransactionId, BigDecimal paidAmount) {
        if (this.status != OrderStatus.PAYING) {
            throw new IllegalStateException("订单状态不允许支付确认");
        }

        if (!paymentTransactionId.equals(this.paymentTransactionId)) {
            throw new IllegalArgumentException("支付交易ID不匹配");
        }

        this.status = OrderStatus.PAID;
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 更新支付记录状态
        this.orderPayments.stream()
            .filter(payment -> payment.getPaymentTransactionId().equals(paymentTransactionId))
            .forEach(payment -> {
                payment.setPaidAmount(paidAmount);
                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setPaidAt(LocalDateTime.now());
            });

        registerEvent(new OrderPaidEvent(
            this.orderId,
            paymentTransactionId,
            paidAmount,
            this.completedAt
        ));
    }

    /**
     * 支付失败
     */
    public void paymentFailed(String paymentTransactionId, String failureReason) {
        if (this.status != OrderStatus.PAYING) {
            throw new IllegalStateException("订单状态不允许支付失败处理");
        }

        this.status = OrderStatus.PAYMENT_FAILED;
        this.updatedAt = LocalDateTime.now();

        // 更新支付记录状态
        this.orderPayments.stream()
            .filter(payment -> payment.getPaymentTransactionId().equals(paymentTransactionId))
            .forEach(payment -> {
                payment.setStatus(PaymentStatus.FAILED);
                payment.setFailureReason(failureReason);
                payment.setFailedAt(LocalDateTime.now());
            });

        registerEvent(new OrderPaymentFailedEvent(
            this.orderId,
            paymentTransactionId,
            failureReason
        ));
    }

    /**
     * 取消订单
     */
    public void cancel(String cancelReason) {
        if (!this.canCancel()) {
            throw new IllegalStateException("订单状态不允许取消");
        }

        this.status = OrderStatus.CANCELLED;
        this.cancelReason = cancelReason;
        this.cancelledAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        registerEvent(new OrderCancelledEvent(
            this.orderId,
            cancelReason,
            this.cancelledAt
        ));
    }

    /**
     * 申请退款
     */
    public void requestRefund(String refundId, BigDecimal refundAmount, String refundReason) {
        if (this.status != OrderStatus.PAID) {
            throw new IllegalStateException("只有已支付的订单才能申请退款");
        }

        registerEvent(new OrderRefundRequestedEvent(
            this.orderId,
            refundId,
            refundAmount,
            refundReason
        ));
    }

    /**
     * 退款成功
     */
    public void refundSuccess(String refundId, BigDecimal refundAmount) {
        if (this.status != OrderStatus.PAID) {
            throw new IllegalStateException("只有已支付的订单才能处理退款");
        }

        registerEvent(new OrderRefundCompletedEvent(
            this.orderId,
            refundId,
            refundAmount
        ));
    }

    /**
     * 检查订单是否可以取消
     */
    public boolean canCancel() {
        return this.status == OrderStatus.PENDING || this.status == OrderStatus.PAYMENT_FAILED;
    }

    /**
     * 检查订单是否已过期
     */
    public boolean isExpired() {
        return this.expiredAt != null && LocalDateTime.now().isAfter(this.expiredAt);
    }

    /**
     * 检查订单是否已支付
     */
    public boolean isPaid() {
        return this.status == OrderStatus.PAID;
    }

    /**
     * 获取订单项总金额
     */
    public BigDecimal getItemsTotalAmount() {
        return this.orderItems.stream()
            .map(OrderItem::getTotalPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 获取已支付金额
     */
    public BigDecimal getPaidAmount() {
        return this.orderPayments.stream()
            .filter(payment -> payment.getStatus() == PaymentStatus.SUCCESS)
            .map(OrderPayment::getPaidAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 生成订单项ID
     */
    private String generateOrderItemId() {
        return "OI-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 生成订单支付记录ID
     */
    private String generateOrderPaymentId() {
        return "OP-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 订单状态枚举
     */
    public enum OrderStatus {
        PENDING("待支付"),
        PAYING("支付中"),
        PAID("已支付"),
        PAYMENT_FAILED("支付失败"),
        CANCELLED("已取消"),
        REFUNDING("退款中"),
        REFUNDED("已退款"),
        COMPLETED("已完成");

        private final String description;

        OrderStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 支付状态枚举
     */
    public enum PaymentStatus {
        PENDING("待支付"),
        SUCCESS("支付成功"),
        FAILED("支付失败"),
        CANCELLED("已取消");

        private final String description;

        PaymentStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}