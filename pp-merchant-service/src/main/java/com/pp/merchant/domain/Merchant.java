package com.pp.merchant.domain;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 商户聚合根
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class Merchant extends AggregateRoot {

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 商户编号
     */
    private String merchantNo;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 营业执照号
     */
    private String businessLicense;

    /**
     * 联系人
     */
    private String contactPerson;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 联系邮箱
     */
    private String contactEmail;

    /**
     * 经营地址
     */
    private String businessAddress;

    /**
     * 商户状态
     */
    private MerchantStatus status;

    /**
     * 风险等级
     */
    private RiskLevel riskLevel;

    /**
     * 手续费率
     */
    private BigDecimal feeRate;

    /**
     * 日交易限额
     */
    private BigDecimal dailyLimit;

    /**
     * 单笔交易限额
     */
    private BigDecimal singleLimit;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 激活时间
     */
    private LocalDateTime activatedAt;

    /**
     * 备注
     */
    private String remark;

    /**
     * 商户状态枚举
     */
    public enum MerchantStatus {
        PENDING("待审核"),
        ACTIVE("已激活"),
        SUSPENDED("已暂停"),
        REJECTED("已拒绝");

        private final String description;

        MerchantStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 风险等级枚举
     */
    public enum RiskLevel {
        LOW("低"),
        MEDIUM("中"),
        HIGH("高");

        private final String description;

        RiskLevel(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 创建商户
     */
    public static Merchant create(String merchantName, String businessLicense,
                                  String contactPerson, String contactPhone,
                                  String contactEmail, String businessAddress) {
        Merchant merchant = new Merchant();
        merchant.merchantNo = generateMerchantNo();
        merchant.merchantName = merchantName;
        merchant.businessLicense = businessLicense;
        merchant.contactPerson = contactPerson;
        merchant.contactPhone = contactPhone;
        merchant.contactEmail = contactEmail;
        merchant.businessAddress = businessAddress;
        merchant.status = MerchantStatus.PENDING;
        merchant.riskLevel = RiskLevel.LOW;
        merchant.feeRate = new BigDecimal("0.0060"); // 默认千分之六
        merchant.dailyLimit = new BigDecimal("100000.00"); // 默认日限额10万
        merchant.singleLimit = new BigDecimal("10000.00"); // 默认单笔限额1万
        merchant.createdAt = LocalDateTime.now();
        merchant.updatedAt = LocalDateTime.now();

        // 发布商户注册事件
        merchant.addDomainEvent(new MerchantRegisteredEvent(merchant));

        return merchant;
    }

    /**
     * 激活商户
     */
    public void activate(String operatorId) {
        if (this.status != MerchantStatus.PENDING) {
            throw new IllegalStateException("只有待审核状态的商户才能激活");
        }

        this.status = MerchantStatus.ACTIVE;
        this.activatedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布商户激活事件
        addDomainEvent(new MerchantActivatedEvent(this.merchantId, operatorId));
    }

    /**
     * 暂停商户
     */
    public void suspend(String reason, String operatorId) {
        if (this.status != MerchantStatus.ACTIVE) {
            throw new IllegalStateException("只有已激活的商户才能暂停");
        }

        this.status = MerchantStatus.SUSPENDED;
        this.updatedAt = LocalDateTime.now();

        // 发布商户暂停事件
        addDomainEvent(new MerchantSuspendedEvent(this.merchantId, reason, operatorId));
    }

    /**
     * 拒绝商户申请
     */
    public void reject(String reason, String operatorId) {
        if (this.status != MerchantStatus.PENDING) {
            throw new IllegalStateException("只有待审核状态的商户才能拒绝");
        }

        this.status = MerchantStatus.REJECTED;
        this.updatedAt = LocalDateTime.now();
        this.remark = reason;

        // 发布商户拒绝事件
        addDomainEvent(new MerchantRejectedEvent(this.merchantId, reason, operatorId));
    }

    /**
     * 更新商户信息
     */
    public void updateInfo(String merchantName, String contactPerson,
                          String contactPhone, String contactEmail,
                          String businessAddress) {
        this.merchantName = merchantName;
        this.contactPerson = contactPerson;
        this.contactPhone = contactPhone;
        this.contactEmail = contactEmail;
        this.businessAddress = businessAddress;
        this.updatedAt = LocalDateTime.now();

        // 发布商户信息更新事件
        addDomainEvent(new MerchantUpdatedEvent(this.merchantId));
    }

    /**
     * 调整交易限额
     */
    public void adjustLimits(BigDecimal dailyLimit, BigDecimal singleLimit, String operatorId) {
        if (dailyLimit != null && dailyLimit.compareTo(BigDecimal.ZERO) > 0) {
            this.dailyLimit = dailyLimit;
        }
        if (singleLimit != null && singleLimit.compareTo(BigDecimal.ZERO) > 0) {
            this.singleLimit = singleLimit;
        }
        this.updatedAt = LocalDateTime.now();

        // 发布限额调整事件
        addDomainEvent(new MerchantLimitAdjustedEvent(this.merchantId, dailyLimit, singleLimit, operatorId));
    }

    /**
     * 生成商户编号
     */
    private static String generateMerchantNo() {
        return "M" + System.currentTimeMillis() + String.format("%04d", (int)(Math.random() * 10000));
    }

    /**
     * 检查商户是否可以进行支付交易
     */
    public boolean canProcessPayment() {
        return this.status == MerchantStatus.ACTIVE;
    }

    /**
     * 检查交易金额是否超过限额
     */
    public boolean isAmountWithinLimit(BigDecimal amount) {
        return amount.compareTo(singleLimit) <= 0;
    }
}