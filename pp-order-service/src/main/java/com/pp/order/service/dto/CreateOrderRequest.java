package com.pp.order.service.dto;

import lombok.Data;

import javax.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 创建订单请求
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class CreateOrderRequest {

    /**
     * 商户ID
     */
    @NotNull(message = "商户ID不能为空")
    private Long merchantId;

    /**
     * 商户订单号
     */
    @NotBlank(message = "商户订单号不能为空")
    @Size(max = 128, message = "商户订单号长度不能超过128个字符")
    private String merchantOrderId;

    /**
     * 用户ID
     */
    @NotBlank(message = "用户ID不能为空")
    @Size(max = 64, message = "用户ID长度不能超过64个字符")
    private String userId;

    /**
     * 订单标题
     */
    @NotBlank(message = "订单标题不能为空")
    @Size(max = 256, message = "订单标题长度不能超过256个字符")
    private String subject;

    /**
     * 订单描述
     */
    @Size(max = 1000, message = "订单描述长度不能超过1000个字符")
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
    @Size(min = 3, max = 3, message = "币种长度必须为3个字符")
    private String currency;

    /**
     * 订单过期时间
     */
    @NotNull(message = "订单过期时间不能为空")
    @Future(message = "订单过期时间必须是未来时间")
    private LocalDateTime expiredAt;

    /**
     * 扩展元数据
     */
    @Size(max = 2000, message = "扩展元数据长度不能超过2000个字符")
    private String metadata;

    /**
     * 订单项列表
     */
    @Valid
    private List<CreateOrderItemRequest> orderItems;
}