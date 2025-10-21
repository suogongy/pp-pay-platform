package com.pp.payment.domain;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 支付方式实体
 *
 * 职责：
 * - 存储支付方式信息
 * - 管理支付方式的绑定和状态
 * - 支持多种支付方式类型
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@TableName("payment_method")
public class PaymentMethod implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 支付方式ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private String id;

    /**
     * 商户ID
     */
    @TableField("merchant_id")
    private Long merchantId;

    /**
     * 客户ID
     */
    @TableField("customer_id")
    private String customerId;

    /**
     * 支付方式类型
     */
    @TableField("method_type")
    private PaymentMethodType methodType;

    /**
     * 支付方式名称
     */
    @TableField("method_name")
    private String methodName;

    /**
     * 支付提供商
     */
    @TableField("provider")
    private String provider;

    /**
     * 卡号后4位（脱敏存储）
     */
    @TableField("card_number_last4")
    private String cardNumberLast4;

    /**
     * 卡品牌
     */
    @TableField("card_brand")
    private String cardBrand;

    /**
     * 卡有效期月份
     */
    @TableField("card_expiry_month")
    private Integer cardExpiryMonth;

    /**
     * 卡有效期年份
     */
    @TableField("card_expiry_year")
    private Integer cardExpiryYear;

    /**
     * 第三方支付用户ID
     */
    @TableField("third_party_user_id")
    private String thirdPartyUserId;

    /**
     * 第三方支付账户ID
     */
    @TableField("third_party_account_id")
    private String thirdPartyAccountId;

    /**
     * 状态
     */
    @TableField("status")
    private PaymentMethodStatus status;

    /**
     * 是否默认支付方式
     */
    @TableField("is_default")
    private Boolean isDefault = false;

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
     * 最后使用时间
     */
    @TableField("last_used_at")
    private LocalDateTime lastUsedAt;

    /**
     * 扩展信息
     */
    @TableField("metadata")
    private String metadata;

    /**
     * 支付方式类型枚举
     */
    public enum PaymentMethodType {
        ALIPAY("支付宝"),
        WECHAT("微信支付"),
        BANK_CARD("银行卡"),
        UNION_PAY("银联支付"),
        PAYPAL("PayPal"),
        APPLE_PAY("Apple Pay"),
        GOOGLE_PAY("Google Pay"),
        DIGITAL_WALLET("数字钱包"),
        BANK_TRANSFER("银行转账"),
        CRYPTOCURRENCY("加密货币");

        private final String description;

        PaymentMethodType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 支付方式状态枚举
     */
    public enum PaymentMethodStatus {
        ACTIVE("激活"),
        INACTIVE("未激活"),
        EXPIRED("已过期"),
        DISABLED("已禁用"),
        PENDING("待验证");

        private final String description;

        PaymentMethodStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 创建银行卡支付方式
     */
    public static PaymentMethod createBankCard(Long merchantId, String customerId,
                                              String methodName, String cardBrand,
                                              String cardNumberLast4,
                                              Integer expiryMonth, Integer expiryYear) {
        PaymentMethod paymentMethod = new PaymentMethod();
        paymentMethod.id = generatePaymentMethodId();
        paymentMethod.merchantId = merchantId;
        paymentMethod.customerId = customerId;
        paymentMethod.methodType = PaymentMethodType.BANK_CARD;
        paymentMethod.methodName = methodName;
        paymentMethod.provider = "BANK";
        paymentMethod.cardBrand = cardBrand;
        paymentMethod.cardNumberLast4 = cardNumberLast4;
        paymentMethod.cardExpiryMonth = expiryMonth;
        paymentMethod.cardExpiryYear = expiryYear;
        paymentMethod.status = PaymentMethodStatus.ACTIVE;
        paymentMethod.createdAt = LocalDateTime.now();
        paymentMethod.updatedAt = LocalDateTime.now();

        return paymentMethod;
    }

    /**
     * 创建第三方支付方式（支付宝、微信等）
     */
    public static PaymentMethod createThirdPartyPayment(Long merchantId, String customerId,
                                                       PaymentMethodType methodType,
                                                       String provider, String methodName,
                                                       String thirdPartyUserId,
                                                       String thirdPartyAccountId) {
        PaymentMethod paymentMethod = new PaymentMethod();
        paymentMethod.id = generatePaymentMethodId();
        paymentMethod.merchantId = merchantId;
        paymentMethod.customerId = customerId;
        paymentMethod.methodType = methodType;
        paymentMethod.provider = provider;
        paymentMethod.methodName = methodName;
        paymentMethod.thirdPartyUserId = thirdPartyUserId;
        paymentMethod.thirdPartyAccountId = thirdPartyAccountId;
        paymentMethod.status = PaymentMethodStatus.ACTIVE;
        paymentMethod.createdAt = LocalDateTime.now();
        paymentMethod.updatedAt = LocalDateTime.now();

        return paymentMethod;
    }

    /**
     * 激活支付方式
     */
    public void activate() {
        this.status = PaymentMethodStatus.ACTIVE;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 禁用支付方式
     */
    public void disable() {
        this.status = PaymentMethodStatus.DISABLED;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 标记为默认支付方式
     */
    public void setAsDefault() {
        this.isDefault = true;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 取消默认支付方式
     */
    public void unsetAsDefault() {
        this.isDefault = false;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新最后使用时间
     */
    public void updateLastUsedTime() {
        this.lastUsedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 检查银行卡是否过期
     */
    public boolean isCardExpired() {
        if (methodType != PaymentMethodType.BANK_CARD) {
            return false;
        }

        if (cardExpiryMonth == null || cardExpiryYear == null) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiryDate = LocalDateTime.of(cardExpiryYear, cardExpiryMonth, 1, 0, 0)
                .plusMonths(1).minusDays(1);

        return now.isAfter(expiryDate);
    }

    /**
     * 检查是否可用
     */
    public boolean isAvailable() {
        return status == PaymentMethodStatus.ACTIVE &&
               !isCardExpired();
    }

    /**
     * 获取显示名称（脱敏处理）
     */
    public String getDisplayName() {
        switch (methodType) {
            case BANK_CARD:
                return cardBrand + " **** " + cardNumberLast4;
            case ALIPAY:
                return "支付宝 (" + thirdPartyUserId + ")";
            case WECHAT:
                return "微信支付";
            default:
                return methodName;
        }
    }

    /**
     * 生成支付方式ID
     */
    private static String generatePaymentMethodId() {
        return "PM" + System.currentTimeMillis() +
               String.format("%04d", (int)(Math.random() * 10000));
    }
}