package com.pp.common.dto.order;

import lombok.Data;

import javax.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

/**
 * 创建订单请求DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class CreateOrderRequest {

    /**
     * 商户订单号
     */
    @NotBlank(message = "商户订单号不能为空")
    @Size(max = 64, message = "商户订单号长度不能超过64位")
    private String merchantOrderId;

    /**
     * 商户ID
     */
    @NotNull(message = "商户ID不能为空")
    private Long merchantId;

    /**
     * 用户ID
     */
    @NotBlank(message = "用户ID不能为空")
    @Size(max = 64, message = "用户ID长度不能超过64位")
    private String userId;

    /**
     * 订单标题
     */
    @NotBlank(message = "订单标题不能为空")
    @Size(max = 256, message = "订单标题长度不能超过256位")
    private String subject;

    /**
     * 订单描述
     */
    @Size(max = 1024, message = "订单描述长度不能超过1024位")
    private String description;

    /**
     * 订单金额
     */
    @NotNull(message = "订单金额不能为空")
    @DecimalMin(value = "0.01", message = "订单金额必须大于0")
    @Digits(integer = 13, fraction = 2, message = "订单金额格式不正确")
    private BigDecimal orderAmount;

    /**
     * 币种
     */
    @NotBlank(message = "币种不能为空")
    @Size(max = 8, message = "币种长度不能超过8位")
    private String currency = "CNY";

    /**
     * 过期时间（分钟）
     */
    @Min(value = 1, message = "过期时间至少为1分钟")
    @Max(value = 1440, message = "过期时间不能超过1440分钟")
    private Integer expireMinutes = 30;

    /**
     * 通知URL
     */
    @Size(max = 512, message = "通知URL长度不能超过512位")
    private String notifyUrl;

    /**
     * 返回URL
     */
    @Size(max = 512, message = "返回URL长度不能超过512位")
    private String returnUrl;

    /**
     * 客户端IP
     */
    @Size(max = 45, message = "客户端IP长度不能超过45位")
    private String clientIp;

    /**
     * 扩展参数
     */
    @Size(max = 2048, message = "扩展参数长度不能超过2048位")
    private String extraParams;

    /**
     * 订单项列表
     */
    @Valid
    private List<OrderItemRequest> orderItems;

    /**
     * 订单项请求DTO
     */
    @Data
    public static class OrderItemRequest {

        /**
         * 商品ID
         */
        @NotBlank(message = "商品ID不能为空")
        @Size(max = 64, message = "商品ID长度不能超过64位")
        private String productId;

        /**
         * 商品名称
         */
        @NotBlank(message = "商品名称不能为空")
        @Size(max = 256, message = "商品名称长度不能超过256位")
        private String productName;

        /**
         * 商品描述
         */
        @Size(max = 1024, message = "商品描述长度不能超过1024位")
        private String productDescription;

        /**
         * 单价
         */
        @NotNull(message = "商品单价不能为空")
        @DecimalMin(value = "0.01", message = "商品单价必须大于0")
        @Digits(integer = 13, fraction = 2, message = "商品单价格式不正确")
        private BigDecimal unitPrice;

        /**
         * 数量
         */
        @NotNull(message = "商品数量不能为空")
        @Min(value = 1, message = "商品数量必须大于0")
        private Integer quantity;

        /**
         * 商品图片URL
         */
        @Size(max = 512, message = "商品图片URL长度不能超过512位")
        private String productImageUrl;

        /**
         * 商品分类
         */
        @Size(max = 128, message = "商品分类长度不能超过128位")
        private String productCategory;
    }
}