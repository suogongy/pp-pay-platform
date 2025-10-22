package com.pp.settlement.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.AbstractAggregateRoot;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 商户账户实体
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class MerchantAccount extends AbstractAggregateRoot<String> {

    /**
     * 账户ID
     */
    private String accountId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 账户类型
     */
    private AccountType accountType;

    /**
     * 账户编号
     */
    private String accountNumber;

    /**
     * 账户名称
     */
    private String accountName;

    /**
     * 开户银行
     */
    private String bankName;

    /**
     * 银行分支
     */
    private String bankBranch;

    /**
     * 账户状态
     */
    private AccountStatus status;

    /**
     * 币种
     */
    private String currency;

    /**
     * 当前余额
     */
    private BigDecimal currentBalance;

    /**
     * 可用余额
     */
    private BigDecimal availableBalance;

    /**
     * 冻结金额
     */
    private BigDecimal frozenAmount;

    /**
     * 待结算金额
     */
    private BigDecimal pendingSettlementAmount;

    /**
     * 累计收入金额
     */
    private BigDecimal totalIncomeAmount;

    /**
     * 累计支出金额
     */
    private BigDecimal totalExpenseAmount;

    /**
     * 当日收入金额
     */
    private BigDecimal dailyIncomeAmount;

    /**
     * 当日支出金额
     */
    private BigDecimal dailyExpenseAmount;

    /**
     * 风险准备金
     */
    private BigDecimal riskReserveAmount;

    /**
     * 手续费率（百分比）
     */
    private BigDecimal feeRate;

    /**
     * 最小结算金额
     */
    private BigDecimal minSettlementAmount;

    /**
     * 结算周期（天）
     */
    private Integer settlementCycle;

    /**
     * 最后结算时间
     */
    private LocalDateTime lastSettlementTime;

    /**
     * 下次结算时间
     */
    private LocalDateTime nextSettlementTime;

    /**
     * 最后交易时间
     */
    private LocalDateTime lastTransactionTime;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 账户持有者信息
     */
    private AccountHolder accountHolder;

    /**
     * 账户限制信息
     */
    private AccountLimit accountLimit;

    /**
     * 结算历史记录
     */
    private List<SettlementRecord> settlementRecords;

    /**
     * 账户变动记录
     */
    private List<AccountTransaction> accountTransactions;

    /**
     * 版本号
     */
    private Integer version;

    /**
     * 构造函数 - 创建新的商户账户
     */
    public MerchantAccount(Long merchantId, AccountType accountType,
                           String accountNumber, String accountName,
                           String bankName, String currency,
                           AccountHolder accountHolder) {
        this.accountId = generateAccountId();
        this.merchantId = merchantId;
        this.accountType = accountType;
        this.accountNumber = accountNumber;
        this.accountName = accountName;
        this.bankName = bankName;
        this.currency = currency;
        this.status = AccountStatus.ACTIVE;
        this.currentBalance = BigDecimal.ZERO;
        this.availableBalance = BigDecimal.ZERO;
        this.frozenAmount = BigDecimal.ZERO;
        this.pendingSettlementAmount = BigDecimal.ZERO;
        this.totalIncomeAmount = BigDecimal.ZERO;
        this.totalExpenseAmount = BigDecimal.ZERO;
        this.dailyIncomeAmount = BigDecimal.ZERO;
        this.dailyExpenseAmount = BigDecimal.ZERO;
        this.riskReserveAmount = BigDecimal.ZERO;
        this.feeRate = BigDecimal.valueOf(0.006); // 默认0.6%
        this.minSettlementAmount = BigDecimal.valueOf(100); // 默认100元
        this.settlementCycle = 1; // 默认每日结算
        this.accountHolder = accountHolder;
        this.settlementRecords = new ArrayList<>();
        this.accountTransactions = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.version = 1;

        // 设置默认账户限制
        this.accountLimit = AccountLimit.builder()
                .dailyTransactionLimit(BigDecimal.valueOf(1000000))
                .monthlyTransactionLimit(BigDecimal.valueOf(30000000))
                .singleTransactionLimit(BigDecimal.valueOf(100000))
                .build();

        // 计算下次结算时间
        calculateNextSettlementTime();

        // 发布账户创建事件
        registerEvent(new MerchantAccountCreatedEvent(
            accountId,
            merchantId,
            accountType,
            accountNumber,
            currency,
            createdAt
        ));
    }

    /**
     * 增加可用余额
     */
    public void addAvailableBalance(BigDecimal amount, String transactionType, String description) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("增加金额必须大于0");
        }

        if (status != AccountStatus.ACTIVE) {
            throw new IllegalStateException("账户状态不允许操作: " + status);
        }

        this.availableBalance = this.availableBalance.add(amount);
        this.currentBalance = this.currentBalance.add(amount);
        this.totalIncomeAmount = this.totalIncomeAmount.add(amount);
        this.dailyIncomeAmount = this.dailyIncomeAmount.add(amount);
        this.lastTransactionTime = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 创建账户交易记录
        AccountTransaction transaction = AccountTransaction.builder()
                .transactionId(generateTransactionId())
                .accountId(accountId)
                .transactionType(transactionType)
                .amount(amount)
                .balanceBefore(currentBalance.subtract(amount))
                .balanceAfter(currentBalance)
                .description(description)
                .transactionTime(LocalDateTime.now())
                .build();
        this.accountTransactions.add(transaction);

        // 发布余额增加事件
        registerEvent(new AccountBalanceIncreasedEvent(
            accountId,
            merchantId,
            amount,
            currentBalance,
            transactionType,
            description
        ));
    }

    /**
     * 减少可用余额
     */
    public void deductAvailableBalance(BigDecimal amount, String transactionType, String description) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("扣减金额必须大于0");
        }

        if (status != AccountStatus.ACTIVE) {
            throw new IllegalStateException("账户状态不允许操作: " + status);
        }

        if (availableBalance.compareTo(amount) < 0) {
            throw new IllegalStateException("可用余额不足，无法扣减");
        }

        this.availableBalance = this.availableBalance.subtract(amount);
        this.currentBalance = this.currentBalance.subtract(amount);
        this.totalExpenseAmount = this.totalExpenseAmount.add(amount);
        this.dailyExpenseAmount = this.dailyExpenseAmount.add(amount);
        this.lastTransactionTime = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 创建账户交易记录
        AccountTransaction transaction = AccountTransaction.builder()
                .transactionId(generateTransactionId())
                .accountId(accountId)
                .transactionType(transactionType)
                .amount(amount.negate())
                .balanceBefore(currentBalance.add(amount))
                .balanceAfter(currentBalance)
                .description(description)
                .transactionTime(LocalDateTime.now())
                .build();
        this.accountTransactions.add(transaction);

        // 发布余额扣减事件
        registerEvent(new AccountBalanceDeductedEvent(
            accountId,
            merchantId,
            amount,
            currentBalance,
            transactionType,
            description
        ));
    }

    /**
     * 冻结金额
     */
    public void freezeAmount(BigDecimal amount, String reason) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("冻结金额必须大于0");
        }

        if (status != AccountStatus.ACTIVE) {
            throw new IllegalStateException("账户状态不允许操作: " + status);
        }

        if (availableBalance.compareTo(amount) < 0) {
            throw new IllegalStateException("可用余额不足，无法冻结");
        }

        this.availableBalance = this.availableBalance.subtract(amount);
        this.frozenAmount = this.frozenAmount.add(amount);
        this.updatedAt = LocalDateTime.now();

        // 发布金额冻结事件
        registerEvent(new AmountFrozenEvent(
            accountId,
            merchantId,
            amount,
            reason
        ));
    }

    /**
     * 解冻金额
     */
    public void unfreezeAmount(BigDecimal amount, String reason) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("解冻金额必须大于0");
        }

        if (frozenAmount.compareTo(amount) < 0) {
            throw new IllegalStateException("冻结金额不足，无法解冻");
        }

        this.frozenAmount = this.frozenAmount.subtract(amount);
        this.availableBalance = this.availableBalance.add(amount);
        this.updatedAt = LocalDateTime.now();

        // 发布金额解冻事件
        registerEvent(new AmountUnfrozenEvent(
            accountId,
            merchantId,
            amount,
            reason
        ));
    }

    /**
     * 添加待结算金额
     */
    public void addPendingSettlementAmount(BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("待结算金额必须大于0");
        }

        this.pendingSettlementAmount = this.pendingSettlementAmount.add(amount);
        this.updatedAt = LocalDateTime.now();

        // 发布待结算金额增加事件
        registerEvent(new PendingSettlementAddedEvent(
            accountId,
            merchantId,
            amount,
            pendingSettlementAmount
        ));
    }

    /**
     * 完成结算
     */
    public void completeSettlement(BigDecimal settlementAmount, BigDecimal feeAmount, String settlementBatchId) {
        if (pendingSettlementAmount.compareTo(settlementAmount) < 0) {
            throw new IllegalStateException("待结算金额不足");
        }

        // 扣除待结算金额
        this.pendingSettlementAmount = this.pendingSettlementAmount.subtract(settlementAmount);

        // 扣除手续费
        BigDecimal netAmount = settlementAmount.subtract(feeAmount);

        // 更新余额
        this.currentBalance = this.currentBalance.add(netAmount);
        this.availableBalance = this.availableBalance.add(netAmount);
        this.totalIncomeAmount = this.totalIncomeAmount.add(netAmount);
        this.dailyIncomeAmount = this.dailyIncomeAmount.add(netAmount);

        // 更新结算时间
        this.lastSettlementTime = LocalDateTime.now();
        this.lastTransactionTime = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 计算下次结算时间
        calculateNextSettlementTime();

        // 创建结算记录
        SettlementRecord settlementRecord = SettlementRecord.builder()
                .settlementId(settlementBatchId)
                .accountId(accountId)
                .settlementAmount(settlementAmount)
                .feeAmount(feeAmount)
                .netAmount(netAmount)
                .settlementTime(LocalDateTime.now())
                .status(SettlementStatus.COMPLETED)
                .build();
        this.settlementRecords.add(settlementRecord);

        // 发布结算完成事件
        registerEvent(new SettlementCompletedEvent(
            accountId,
            merchantId,
            settlementAmount,
            feeAmount,
            netAmount,
            settlementBatchId,
            currentBalance
        ));
    }

    /**
     * 冻结账户
     */
    public void freezeAccount(String reason) {
        if (status != AccountStatus.ACTIVE) {
            throw new IllegalStateException("只有活跃账户可以冻结");
        }

        AccountStatus previousStatus = this.status;
        this.status = AccountStatus.FROZEN;
        this.updatedAt = LocalDateTime.now();

        // 发布账户冻结事件
        registerEvent(new AccountFrozenEvent(
            accountId,
            merchantId,
            reason,
            previousStatus
        ));
    }

    /**
     * 解冻账户
     */
    public void unfreezeAccount(String reason) {
        if (status != AccountStatus.FROZEN) {
            throw new IllegalStateException("只有冻结账户可以解冻");
        }

        this.status = AccountStatus.ACTIVE;
        this.updatedAt = LocalDateTime.now();

        // 发布账户解冻事件
        registerEvent(new AccountUnfrozenEvent(
            accountId,
            merchantId,
            reason
        ));
    }

    /**
     * 关闭账户
     */
    public void closeAccount(String reason) {
        if (status == AccountStatus.CLOSED) {
            throw new IllegalStateException("账户已关闭");
        }

        if (currentBalance.compareTo(BigDecimal.ZERO) > 0 ||
            frozenAmount.compareTo(BigDecimal.ZERO) > 0 ||
            pendingSettlementAmount.compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalStateException("账户还有余额或待处理款项，无法关闭");
        }

        AccountStatus previousStatus = this.status;
        this.status = AccountStatus.CLOSED;
        this.updatedAt = LocalDateTime.now();

        // 发布账户关闭事件
        registerEvent(new AccountClosedEvent(
            accountId,
            merchantId,
            reason,
            previousStatus
        ));
    }

    /**
     * 重置日统计
     */
    public void resetDailyStatistics() {
        this.dailyIncomeAmount = BigDecimal.ZERO;
        this.dailyExpenseAmount = BigDecimal.ZERO;
        this.updatedAt = LocalDateTime.now();

        // 发布日统计重置事件
        registerEvent(new DailyStatisticsResetEvent(
            accountId,
            merchantId,
            LocalDateTime.now()
        ));
    }

    /**
     * 更新账户信息
     */
    public void updateAccountInfo(String accountName, String bankBranch, AccountHolder accountHolder) {
        this.accountName = accountName;
        this.bankBranch = bankBranch;
        this.accountHolder = accountHolder;
        this.updatedAt = LocalDateTime.now();

        // 发布账户信息更新事件
        registerEvent(new AccountInfoUpdatedEvent(
            accountId,
            merchantId,
            accountName,
            bankBranch
        ));
    }

    /**
     * 更新结算配置
     */
    public void updateSettlementConfig(BigDecimal feeRate, BigDecimal minSettlementAmount, Integer settlementCycle) {
        this.feeRate = feeRate;
        this.minSettlementAmount = minSettlementAmount;
        this.settlementCycle = settlementCycle;
        this.updatedAt = LocalDateTime.now();

        // 重新计算下次结算时间
        calculateNextSettlementTime();

        // 发布结算配置更新事件
        registerEvent(new SettlementConfigUpdatedEvent(
            accountId,
            merchantId,
            feeRate,
            minSettlementAmount,
            settlementCycle
        ));
    }

    /**
     * 计算下次结算时间
     */
    private void calculateNextSettlementTime() {
        if (lastSettlementTime != null && settlementCycle != null) {
            this.nextSettlementTime = lastSettlementTime.plusDays(settlementCycle);
        } else {
            this.nextSettlementTime = LocalDateTime.now().plusDays(settlementCycle != null ? settlementCycle : 1);
        }
    }

    /**
     * 计算手续费
     */
    public BigDecimal calculateFee(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return amount.multiply(feeRate != null ? feeRate : BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 检查是否可以结算
     */
    public boolean canSettle() {
        return status == AccountStatus.ACTIVE &&
               pendingSettlementAmount.compareTo(minSettlementAmount != null ? minSettlementAmount : BigDecimal.ZERO) >= 0;
    }

    /**
     * 检查账户是否活跃
     */
    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }

    /**
     * 获取账户余额信息
     */
    public AccountBalanceInfo getBalanceInfo() {
        return AccountBalanceInfo.builder()
                .currentBalance(currentBalance)
                .availableBalance(availableBalance)
                .frozenAmount(frozenAmount)
                .pendingSettlementAmount(pendingSettlementAmount)
                .totalIncomeAmount(totalIncomeAmount)
                .totalExpenseAmount(totalExpenseAmount)
                .dailyIncomeAmount(dailyIncomeAmount)
                .dailyExpenseAmount(dailyExpenseAmount)
                .build();
    }

    /**
     * 生成账户ID
     */
    private String generateAccountId() {
        return "MA-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 生成交易ID
     */
    private String generateTransactionId() {
        return "TX-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    // ========== 枚举定义 ==========

    /**
     * 账户类型枚举
     */
    public enum AccountType {
        SETTLEMENT("结算账户"),
        RESERVE("准备金账户"),
        FEE("手续费账户"),
        REFUND("退款账户"),
        TEMPORARY("临时账户");

        private final String description;

        AccountType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 账户状态枚举
     */
    public enum AccountStatus {
        ACTIVE("活跃"),
        FROZEN("冻结"),
        SUSPENDED("暂停"),
        CLOSED("关闭"),
        UNDER_REVIEW("审核中");

        private final String description;

        AccountStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 结算状态枚举
     */
    public enum SettlementStatus {
        PENDING("待结算"),
        PROCESSING("处理中"),
        COMPLETED("已完成"),
        FAILED("失败"),
        CANCELLED("已取消");

        private final String description;

        SettlementStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    // ========== 事件类 ==========

    /**
     * 商户账户创建事件
     */
    @Data
    @AllArgsConstructor
    public static class MerchantAccountCreatedEvent {
        private String accountId;
        private Long merchantId;
        private AccountType accountType;
        private String accountNumber;
        private String currency;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 账户余额增加事件
     */
    @Data
    @AllArgsConstructor
    public static class AccountBalanceIncreasedEvent {
        private String accountId;
        private Long merchantId;
        private BigDecimal amount;
        private BigDecimal newBalance;
        private String transactionType;
        private String description;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 账户余额扣减事件
     */
    @Data
    @AllArgsConstructor
    public static class AccountBalanceDeductedEvent {
        private String accountId;
        private Long merchantId;
        private BigDecimal amount;
        private BigDecimal newBalance;
        private String transactionType;
        private String description;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 金额冻结事件
     */
    @Data
    @AllArgsConstructor
    public static class AmountFrozenEvent {
        private String accountId;
        private Long merchantId;
        private BigDecimal amount;
        private String reason;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 金额解冻事件
     */
    @Data
    @AllArgsConstructor
    public static class AmountUnfrozenEvent {
        private String accountId;
        private Long merchantId;
        private BigDecimal amount;
        private String reason;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 待结算金额增加事件
     */
    @Data
    @AllArgsConstructor
    public static class PendingSettlementAddedEvent {
        private String accountId;
        private Long merchantId;
        private BigDecimal amount;
        private BigDecimal totalPendingAmount;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 结算完成事件
     */
    @Data
    @AllArgsConstructor
    public static class SettlementCompletedEvent {
        private String accountId;
        private Long merchantId;
        private BigDecimal settlementAmount;
        private BigDecimal feeAmount;
        private BigDecimal netAmount;
        private String settlementBatchId;
        private BigDecimal newBalance;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 账户冻结事件
     */
    @Data
    @AllArgsConstructor
    public static class AccountFrozenEvent {
        private String accountId;
        private Long merchantId;
        private String reason;
        private AccountStatus previousStatus;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 账户解冻事件
     */
    @Data
    @AllArgsConstructor
    public static class AccountUnfrozenEvent {
        private String accountId;
        private Long merchantId;
        private String reason;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 账户关闭事件
     */
    @Data
    @AllArgsConstructor
    public static class AccountClosedEvent {
        private String accountId;
        private Long merchantId;
        private String reason;
        private AccountStatus previousStatus;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 日统计重置事件
     */
    @Data
    @AllArgsConstructor
    public static class DailyStatisticsResetEvent {
        private String accountId;
        private Long merchantId;
        private LocalDateTime resetTime;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 账户信息更新事件
     */
    @Data
    @AllArgsConstructor
    public static class AccountInfoUpdatedEvent {
        private String accountId;
        private Long merchantId;
        private String accountName;
        private String bankBranch;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 结算配置更新事件
     */
    @Data
    @AllArgsConstructor
    public static class SettlementConfigUpdatedEvent {
        private String accountId;
        private Long merchantId;
        private BigDecimal feeRate;
        private BigDecimal minSettlementAmount;
        private Integer settlementCycle;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    // ========== 内部类定义 ==========

    /**
     * 账户持有者信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccountHolder {
        private String holderName;
        private String holderType; // INDIVIDUAL, ENTERPRISE
        private String idNumber;
        private String contactPhone;
        private String contactEmail;
        private String contactAddress;
    }

    /**
     * 账户限制信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccountLimit {
        private BigDecimal dailyTransactionLimit;
        private BigDecimal monthlyTransactionLimit;
        private BigDecimal singleTransactionLimit;
        private Integer dailyTransactionCountLimit;
    }

    /**
     * 结算记录
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SettlementRecord {
        private String settlementId;
        private String accountId;
        private BigDecimal settlementAmount;
        private BigDecimal feeAmount;
        private BigDecimal netAmount;
        private LocalDateTime settlementTime;
        private SettlementStatus status;
        private String remarks;
    }

    /**
     * 账户交易记录
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccountTransaction {
        private String transactionId;
        private String accountId;
        private String transactionType;
        private BigDecimal amount;
        private BigDecimal balanceBefore;
        private BigDecimal balanceAfter;
        private String description;
        private LocalDateTime transactionTime;
        private String referenceId;
    }

    /**
     * 账户余额信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccountBalanceInfo {
        private BigDecimal currentBalance;
        private BigDecimal availableBalance;
        private BigDecimal frozenAmount;
        private BigDecimal pendingSettlementAmount;
        private BigDecimal totalIncomeAmount;
        private BigDecimal totalExpenseAmount;
        private BigDecimal dailyIncomeAmount;
        private BigDecimal dailyExpenseAmount;
    }
}