package com.pp.common.dto.order;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 支付请求DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class PaymentRequest {

    /**
     * 订单ID
     */
    @NotBlank(message = "订单ID不能为空")
    private String orderId;

    /**
     * 支付金额
     */
    private BigDecimal paymentAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 支付方式
     */
    @NotBlank(message = "支付方式不能为空")
    private String paymentMethod; // ALIPAY, WECHAT, BANK_CARD, etc.

    /**
     * 支付渠道
     */
    private String paymentChannel;

    /**
     * 用户IP
     */
    @Size(max = 45, message = "用户IP长度不能超过45位")
    private String userIp;

    /**
     * 用户设备信息
     */
    @Size(max = 512, message = "用户设备信息长度不能超过512位")
    private String deviceInfo;

    /**
     * 回调URL
     */
    @Size(max = 512, message = "回调URL长度不能超过512位")
    private String returnUrl;

    /**
     * 通知URL
     */
    @Size(max = 512, message = "通知URL长度不能超过512位")
    private String notifyUrl;

    /**
     * 扩展参数
     */
    @Size(max = 2048, message = "扩展参数长度不能超过2048位")
    private String extraParams;

    /**
     * 商品信息
     */
    private ProductInfo productInfo;

    /**
     * 商品信息DTO
     */
    @Data
    public static class ProductInfo {

        /**
         * 商品名称
         */
        @Size(max = 256, message = "商品名称长度不能超过256位")
        private String productName;

        /**
         * 商品描述
         */
        @Size(max = 1024, message = "商品描述长度不能超过1024位")
        private String productDescription;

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