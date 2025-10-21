package com.pp.common.dto.payment;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 支付请求DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class PaymentRequestDTO {

    /**
     * 订单ID
     */
    @NotBlank(message = "订单ID不能为空")
    @Size(max = 64, message = "订单ID长度不能超过64")
    private String orderId;

    /**
     * 商户订单ID
     */
    @Size(max = 128, message = "商户订单ID长度不能超过128")
    private String merchantOrderId;

    /**
     * 商户ID
     */
    @NotNull(message = "商户ID不能为空")
    private Long merchantId;

    /**
     * 客户ID
     */
    @Size(max = 64, message = "客户ID长度不能超过64")
    private String customerId;

    /**
     * 支付金额
     */
    @NotNull(message = "支付金额不能为空")
    @DecimalMin(value = "0.01", message = "支付金额必须大于0")
    private BigDecimal amount;

    /**
     * 货币类型
     */
    @Size(min = 3, max = 3, message = "货币类型长度必须为3")
    private String currency = "CNY";

    /**
     * 支付方式
     */
    @NotBlank(message = "支付方式不能为空")
    @Size(max = 32, message = "支付方式长度不能超过32")
    private String paymentMethod;

    /**
     * 支付渠道ID
     */
    @NotBlank(message = "支付渠道ID不能为空")
    @Size(max = 32, message = "支付渠道ID长度不能超过32")
    private String channelId;

    /**
     * 订单标题
     */
    @NotBlank(message = "订单标题不能为空")
    @Size(max = 256, message = "订单标题长度不能超过256")
    private String subject;

    /**
     * 订单描述
     */
    @Size(max = 1000, message = "订单描述长度不能超过1000")
    private String description;

    /**
     * 异步通知URL
     */
    @Size(max = 512, message = "异步通知URL长度不能超过512")
    private String notifyUrl;

    /**
     * 同步返回URL
     */
    @Size(max = 512, message = "同步返回URL长度不能超过512")
    private String returnUrl;

    /**
     * 客户端IP
     */
    @Size(max = 45, message = "客户端IP长度不能超过45")
    private String clientIp;

    /**
     * 用户代理
     */
    @Size(max = 500, message = "用户代理长度不能超过500")
    private String userAgent;

    /**
     * 设备信息
     */
    @Size(max = 1000, message = "设备信息长度不能超过1000")
    private String deviceInfo;

    /**
     * 过期时间（时间戳）
     */
    private Long expireTime;

    /**
     * 扩展信息
     */
    @Size(max = 2000, message = "扩展信息长度不能超过2000")
    private String metadata;

    /**
     * 验证签名
     */
    private String signature;

    /**
     * 签名时间戳
     */
    private String timestamp;

    /**
     * 签名版本
     */
    private String signVersion = "v1";
}