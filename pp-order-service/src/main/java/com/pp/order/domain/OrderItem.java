package com.pp.order.domain;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单项实体
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class OrderItem {

    /**
     * 订单项ID
     */
    private String orderItemId;

    /**
     * 订单ID
     */
    private String orderId;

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
     * 商品图片URL
     */
    private String productImageUrl;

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
     * 商品分类
     */
    private String productCategory;

    /**
     * 商品规格
     */
    private String productSpecification;

    /**
     * 商品属性（JSON格式）
     */
    private String productAttributes;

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
    public OrderItem(String orderItemId, String orderId, String productId, String productName,
                     BigDecimal unitPrice, Integer quantity, BigDecimal totalPrice) {
        this.orderItemId = orderItemId;
        this.orderId = orderId;
        this.productId = productId;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 构造函数 - 从数据库重建
     */
    protected OrderItem() {
    }

    /**
     * 更新商品信息
     */
    public void updateProductInfo(String productName, String productDescription,
                                  String productImageUrl, String productCategory,
                                  String productSpecification, String productAttributes) {
        this.productName = productName;
        this.productDescription = productDescription;
        this.productImageUrl = productImageUrl;
        this.productCategory = productCategory;
        this.productSpecification = productSpecification;
        this.productAttributes = productAttributes;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新价格和数量
     */
    public void updatePriceAndQuantity(BigDecimal unitPrice, Integer quantity) {
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.totalPrice = unitPrice.multiply(BigDecimal.valueOf(quantity));
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 计算总价
     */
    public BigDecimal calculateTotalPrice() {
        if (unitPrice != null && quantity != null) {
            return unitPrice.multiply(BigDecimal.valueOf(quantity));
        }
        return BigDecimal.ZERO;
    }

    /**
     * 检查数量是否有效
     */
    public boolean isValidQuantity() {
        return quantity != null && quantity > 0;
    }

    /**
     * 检查价格是否有效
     */
    public boolean isValidPrice() {
        return unitPrice != null && unitPrice.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * 检查订单项是否有效
     */
    public boolean isValid() {
        return orderItemId != null && orderId != null && productId != null
                && productName != null && !productName.trim().isEmpty()
                && isValidQuantity() && isValidPrice();
    }
}