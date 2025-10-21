package com.pp.order.service.dto;

import lombok.Data;

import javax.validation.constraints.*;
import java.math.BigDecimal;

/**
 * 创建订单项请求
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class CreateOrderItemRequest {

    /**
     * 商品ID
     */
    @NotBlank(message = "商品ID不能为空")
    @Size(max = 64, message = "商品ID长度不能超过64个字符")
    private String productId;

    /**
     * 商品名称
     */
    @NotBlank(message = "商品名称不能为空")
    @Size(max = 256, message = "商品名称长度不能超过256个字符")
    private String productName;

    /**
     * 单价
     */
    @NotNull(message = "单价不能为空")
    @DecimalMin(value = "0.01", message = "单价必须大于0")
    @Digits(integer = 13, fraction = 2, message = "单价格式不正确")
    private BigDecimal unitPrice;

    /**
     * 数量
     */
    @NotNull(message = "数量不能为空")
    @Min(value = 1, message = "数量必须大于0")
    @Max(value = 999999, message = "数量不能超过999999")
    private Integer quantity;

    /**
     * 总价
     */
    @NotNull(message = "总价不能为空")
    @DecimalMin(value = "0.01", message = "总价必须大于0")
    @Digits(integer = 13, fraction = 2, message = "总价格式不正确")
    private BigDecimal totalPrice;
}