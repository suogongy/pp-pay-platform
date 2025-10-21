package com.pp.common.events.order;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单创建事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderCreatedEvent {

    /**
     * 事件ID
     */
    private String eventId;

    /**
     * 事件时间
     */
    private LocalDateTime eventTime;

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
     * 过期时间
     */
    private LocalDateTime expiredAt;

    /**
     * 通知URL
     */
    private String notifyUrl;

    /**
     * 返回URL
     */
    private String returnUrl;

    /**
     * 客户端IP
     */
    private String clientIp;

    /**
     * 扩展参数
     */
    private String extraParams;

    /**
     * 订单项列表
     */
    private List<OrderItemInfo> orderItems;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 订单项信息
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OrderItemInfo {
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
    }

    /**
     * 构造函数
     */
    public OrderCreatedEvent(String orderId, String merchantOrderId, Long merchantId, String userId,
                            String subject, String description, BigDecimal orderAmount, String currency,
                            String status, LocalDateTime expiredAt, String notifyUrl, String returnUrl,
                            String clientIp, String extraParams, List<OrderItemInfo> orderItems) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.merchantOrderId = merchantOrderId;
        this.merchantId = merchantId;
        this.userId = userId;
        this.subject = subject;
        this.description = description;
        this.orderAmount = orderAmount;
        this.currency = currency;
        this.status = status;
        this.expiredAt = expiredAt;
        this.notifyUrl = notifyUrl;
        this.returnUrl = returnUrl;
        this.clientIp = clientIp;
        this.extraParams = extraParams;
        this.orderItems = orderItems;
        this.createdAt = LocalDateTime.now();
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-CREATED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderCreated";
    }

    /**
     * 获取事件版本
     */
    public String getEventVersion() {
        return "1.0";
    }

    /**
     * 获取聚合根ID
     */
    public String getAggregateId() {
        return orderId;
    }

    /**
     * 获取聚合根类型
     */
    public String getAggregateType() {
        return "Order";
    }
}