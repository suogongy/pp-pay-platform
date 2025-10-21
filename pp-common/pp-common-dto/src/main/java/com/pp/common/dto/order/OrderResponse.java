package com.pp.common.dto.order;

import lombok.Data;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单响应DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
public class OrderResponse {

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 商户订单号
     */
    private String merchantOrderId;

    /**
     * 商户ID
     */
    private Long merchantId;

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
    private String status;

    /**
     * 订单状态描述
     */
    private String statusDescription;

    /**
     * 支付交易ID
     */
    private String paymentTransactionId;

    /**
     * 过期时间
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
     * 通知URL
     */
    private String notifyUrl;

    /**
     * 返回URL
     */
    private String returnUrl;

    /**
     * 扩展参数
     */
    private String extraParams;

    /**
     * 订单项列表
     */
    private List<OrderItemResponse> orderItems;

    /**
     * 支付信息
     */
    private OrderPaymentInfo paymentInfo;

    /**
     * 订单项响应DTO
     */
    @Data
    @Builder
    public static class OrderItemResponse {

        /**
         * 订单项ID
         */
        private String orderItemId;

        /**
         * 商品ID
         */
        private String productId;

        /**
         * 商品名称
         */
        private String productName;

        /**
         * 商品描述
         */
        private String productDescription;

        /**
         * 单价
         */
        private BigDecimal unitPrice;

        /**
         * 数量
         */
        private Integer quantity;

        /**
         * 总价
         */
        private BigDecimal totalPrice;

        /**
         * 商品图片URL
         */
        private String productImageUrl;

        /**
         * 商品分类
         */
        private String productCategory;

        /**
         * 创建时间
         */
        private LocalDateTime createdAt;
    }

    /**
     * 订单支付信息DTO
     */
    @Data
    @Builder
    public static class OrderPaymentInfo {

        /**
         * 支付交易ID
         */
        private String paymentTransactionId;

        /**
         * 支付状态
         */
        private String paymentStatus;

        /**
         * 支付渠道
         */
        private String paymentChannel;

        /**
         * 支付金额
         */
        private BigDecimal paymentAmount;

        /**
         * 支付币种
         */
        private String paymentCurrency;

        /**
         * 支付时间
         */
        private LocalDateTime paidAt;

        /**
         * 支付方式
         */
        private String paymentMethod;

        /**
         * 第三方交易号
         */
        private String thirdPartyTransactionId;

        /**
         * 支付失败原因
         */
        private String failureReason;

        /**
         * 退款信息
         */
        private List<RefundInfo> refunds;

        /**
         * 退款信息DTO
         */
        @Data
        @Builder
        public static class RefundInfo {

            /**
             * 退款ID
             */
            private String refundId;

            /**
             * 退款金额
             */
            private BigDecimal refundAmount;

            /**
             * 退款币种
             */
            private String refundCurrency;

            /**
             * 退款状态
             */
            private String refundStatus;

            /**
             * 退款原因
             */
            private String refundReason;

            /**
             * 退款时间
             */
            private String refundChannel;

            /**
             * 退款时间
             */
            private LocalDateTime refundedAt;
        }
    }
}