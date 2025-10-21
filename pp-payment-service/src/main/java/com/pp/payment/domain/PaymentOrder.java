package com.pp.payment.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付订单实体
 *
 * 职责：
 * - 存储订单基本信息
 * - 关联支付交易
 * - 维护订单状态
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@TableName("payment_order")
public class PaymentOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 订单ID
     */
    @TableId(value = "order_id", type = IdType.ASSIGN_ID)
    private String orderId;

    /**
     * 商户ID
     */
    @TableField("merchant_id")
    private Long merchantId;

    /**
     * 商户订单ID
     */
    @TableField("merchant_order_id")
    private String merchantOrderId;

    /**
     * 订单标题
     */
    @TableField("subject")
    private String subject;

    /**
     * 订单描述
     */
    @TableField("description")
    private String description;

    /**
     * 订单金额
     */
    @TableField("order_amount")
    private BigDecimal orderAmount;

    /**
     * 货币类型
     */
    @TableField("currency")
    private String currency = "CNY";

    /**
     * 商品信息（JSON格式）
     */
    @TableField("product_info")
    private String productInfo;

    /**
     * 商品数量
     */
    @TableField("quantity")
    private Integer quantity = 1;

    /**
     * 异步通知URL
     */
    @TableField("notify_url")
    private String notifyUrl;

    /**
     * 同步返回URL
     */
    @TableField("return_url")
    private String returnUrl;

    /**
     * 订单状态
     */
    @TableField("status")
    private OrderStatus status;

    /**
     * 关联的支付交易ID
     */
    @TableField("payment_transaction_id")
    private String paymentTransactionId;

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
     * 扩展元数据
     */
    @TableField("metadata")
    private String metadata;

    /**
     * 订单状态枚举
     */
    public enum OrderStatus {
        UNPAID("未支付"),
        PAYING("支付中"),
        PAID("已支付"),
        CANCELLED("已取消"),
        EXPIRED("已过期"),
        REFUNDING("退款中"),
        REFUNDED("已退款"),
        PARTIAL_REFUND("部分退款");

        private final String description;

        OrderStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 创建支付订单
     */
    public static PaymentOrder create(Long merchantId, String merchantOrderId,
                                     String subject, String description,
                                     BigDecimal orderAmount, String notifyUrl,
                                     String returnUrl) {
        PaymentOrder order = new PaymentOrder();
        order.orderId = generateOrderId();
        order.merchantId = merchantId;
        order.merchantOrderId = merchantOrderId;
        order.subject = subject;
        order.description = description;
        order.orderAmount = orderAmount;
        order.notifyUrl = notifyUrl;
        order.returnUrl = returnUrl;
        order.status = OrderStatus.UNPAID;
        order.createdAt = LocalDateTime.now();
        order.updatedAt = LocalDateTime.now();

        // 设置默认过期时间为2小时
        order.expiredAt = LocalDateTime.now().plusHours(2);

        return order;
    }

    /**
     * 开始支付
     */
    public void beginPayment(String transactionId) {
        if (this.status != OrderStatus.UNPAID) {
            throw new IllegalStateException("只有未支付的订单才能开始支付");
        }

        this.status = OrderStatus.PAYING;
        this.paymentTransactionId = transactionId;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 支付成功
     */
    public void paymentSuccess() {
        if (this.status != OrderStatus.PAYING) {
            throw new IllegalStateException("只有支付中的订单才能标记为支付成功");
        }

        this.status = OrderStatus.PAID;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 取消订单
     */
    public void cancel() {
        if (this.status == OrderStatus.PAID || this.status == OrderStatus.REFUNDED) {
            throw new IllegalStateException("已支付或已退款的订单不能取消");
        }

        this.status = OrderStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 标记为过期
     */
    public void expire() {
        if (this.status == OrderStatus.UNPAID) {
            this.status = OrderStatus.EXPIRED;
            this.updatedAt = LocalDateTime.now();
        }
    }

    /**
     * 开始退款
     */
    public void beginRefund() {
        if (this.status == OrderStatus.PAID) {
            this.status = OrderStatus.REFUNDING;
            this.updatedAt = LocalDateTime.now();
        }
    }

    /**
     * 完成退款
     */
    public void completeRefund() {
        if (this.status == OrderStatus.REFUNDING) {
            this.status = OrderStatus.REFUNDED;
            this.updatedAt = LocalDateTime.now();
        }
    }

    /**
     * 部分退款
     */
    public void partialRefund() {
        if (this.status == OrderStatus.REFUNDING) {
            this.status = OrderStatus.PARTIAL_REFUND;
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
        return this.status == OrderStatus.UNPAID ||
               this.status == OrderStatus.PAYING ||
               this.status == OrderStatus.EXPIRED;
    }

    /**
     * 检查是否可以退款
     */
    public boolean isRefundable() {
        return this.status == OrderStatus.PAID ||
               this.status == OrderStatus.PARTIAL_REFUND;
    }

    /**
     * 生成订单ID
     */
    private static String generateOrderId() {
        return "ORD" + System.currentTimeMillis() +
               String.format("%04d", (int)(Math.random() * 10000));
    }
}