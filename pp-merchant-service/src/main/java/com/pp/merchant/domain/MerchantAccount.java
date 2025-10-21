package com.pp.merchant.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商户账户实体
 *
 * 管理商户的资金账户信息
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MerchantAccount {

    /**
     * 账户ID
     */
    private Long accountId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 可用余额
     */
    private BigDecimal availableBalance;

    /**
     * 冻结余额
     */
    private BigDecimal frozenBalance;

    /**
     * 总收入
     */
    private BigDecimal totalIncome;

    /**
     * 总支出
     */
    private BigDecimal totalPayout;

    /**
     * 待结算金额
     */
    private BigDecimal pendingAmount;

    /**
     * 最后结算时间
     */
    private LocalDateTime lastSettlementAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 冻结资金
     *
     * @param amount 冻结金额
     */
    public void freezeBalance(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("冻结金额必须大于0");
        }

        if (availableBalance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("可用余额不足");
        }

        this.availableBalance = this.availableBalance.subtract(amount);
        this.frozenBalance = this.frozenBalance.add(amount);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 解冻资金
     *
     * @param amount 解冻金额
     */
    public void unfreezeBalance(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("解冻金额必须大于0");
        }

        if (frozenBalance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("冻结余额不足");
        }

        this.frozenBalance = this.frozenBalance.subtract(amount);
        this.availableBalance = this.availableBalance.add(amount);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 增加收入
     *
     * @param amount 收入金额
     */
    public void addIncome(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("收入金额必须大于0");
        }

        this.availableBalance = this.availableBalance.add(amount);
        this.totalIncome = this.totalIncome.add(amount);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 扣减支出
     *
     * @param amount 支出金额
     */
    public void deductPayout(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("支出金额必须大于0");
        }

        if (availableBalance.compareTo(amount) < 0) {
            throw new IllegalArgumentException("可用余额不足");
        }

        this.availableBalance = this.availableBalance.subtract(amount);
        this.totalPayout = this.totalPayout.add(amount);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 增加待结算金额
     *
     * @param amount 待结算金额
     */
    public void addPendingAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("待结算金额必须大于0");
        }

        this.pendingAmount = this.pendingAmount.add(amount);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 结算待结算金额
     *
     * @param amount 结算金额
     */
    public void settlePendingAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("结算金额必须大于0");
        }

        if (pendingAmount.compareTo(amount) < 0) {
            throw new IllegalArgumentException("待结算金额不足");
        }

        this.pendingAmount = this.pendingAmount.subtract(amount);
        this.availableBalance = this.availableBalance.add(amount);
        this.lastSettlementAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 获取总余额（可用余额 + 冻结余额）
     *
     * @return 总余额
     */
    public BigDecimal getTotalBalance() {
        return availableBalance.add(frozenBalance);
    }

    /**
     * 检查可用余额是否足够
     *
     * @param amount 检查金额
     * @return 是否足够
     */
    public boolean hasSufficientAvailableBalance(BigDecimal amount) {
        return availableBalance.compareTo(amount) >= 0;
    }
}