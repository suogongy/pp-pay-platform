package com.pp.common.dto.merchant;

import lombok.Data;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商户信息DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class MerchantDTO implements Serializable {

    private static final long serialVersionUID = 1L;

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
    private String status;

    /**
     * 风险等级
     */
    private String riskLevel;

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
}