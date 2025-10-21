package com.pp.common.events.order;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单项添加事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemAddedEvent {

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
     * 订单项ID
     */
    private String orderItemId;

    /**
     * 商品ID
     */
    private String productId;

    /**
     * 数量
     */
    private Integer quantity;

    /**
     * 总价
     */
    private BigDecimal totalPrice;

    /**
     * 添加时间
     */
    private LocalDateTime addedAt;

    /**
     * 构造函数
     */
    public OrderItemAddedEvent(String orderId, String orderItemId, String productId,
                               Integer quantity, BigDecimal totalPrice) {
        this.eventId = generateEventId();
        this.eventTime = LocalDateTime.now();
        this.orderId = orderId;
        this.orderItemId = orderItemId;
        this.productId = productId;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.addedAt = LocalDateTime.now();
    }

    /**
     * 生成事件ID
     */
    private String generateEventId() {
        return "ORDER-ITEM-ADDED-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
    }

    /**
     * 获取事件类型
     */
    public String getEventType() {
        return "OrderItemAdded";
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