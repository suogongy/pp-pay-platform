package com.pp.settlement.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 对账差异实体
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReconciliationDiscrepancy {

    /**
     * 差异ID
     */
    private String discrepancyId;

    /**
     * 对账报告ID
     */
    private String reportId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 交易ID（支付系统）
     */
    private String paymentTransactionId;

    /**
     * 交易ID（银行系统）
     */
    private String bankTransactionId;

    /**
     * 差异类型
     */
    private DiscrepancyType discrepancyType;

    /**
     * 差异描述
     */
    private String description;

    /**
     * 差异金额
     */
    private BigDecimal discrepancyAmount;

    /**
     * 支付系统金额
     */
    private BigDecimal paymentAmount;

    /**
     * 银行系统金额
     */
    private BigDecimal bankAmount;

    /**
     * 支付系统状态
     */
    private String paymentStatus;

    /**
     * 银行系统状态
     */
    private String bankStatus;

    /**
     * 交易时间（支付系统）
     */
    private LocalDateTime paymentTransactionTime;

    /**
     * 交易时间（银行系统）
     */
    private LocalDateTime bankTransactionTime;

    /**
     * 支付渠道
     */
    private String paymentChannel;

    /**
     * 差异风险等级
     */
    private RiskLevel riskLevel;

    /**
     * 差异状态
     */
    private DiscrepancyStatus status;

    /**
     * 处理建议
     */
    private String resolutionSuggestion;

    /**
     * 处理备注
     */
    private String resolutionNotes;

    /**
     * 处理人
     */
    private String resolvedBy;

    /**
     * 处理时间
     */
    private LocalDateTime resolvedAt;

    /**
     * 预计处理时间
     */
    private LocalDateTime estimatedResolutionTime;

    /**
     * 自动修复标志
     */
    private Boolean autoResolvable;

    /**
     * 重复差异标志
     */
    private Boolean isRecurring;

    /**
     * 差异来源
     */
    private DiscrepancySource discrepancySource;

    /**
     * 相关证据文件路径
     */
    private String evidenceFilePath;

    /**
     * 审计日志
     */
    private String auditLog;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 版本号
     */
    private Integer version;

    /**
     * 构造函数 - 创建新的差异记录
     */
    public ReconciliationDiscrepancy(String reportId, Long merchantId,
                                     String paymentTransactionId, String bankTransactionId,
                                     DiscrepancyType discrepancyType, String description,
                                     BigDecimal paymentAmount, BigDecimal bankAmount,
                                     String paymentChannel) {
        this.discrepancyId = generateDiscrepancyId();
        this.reportId = reportId;
        this.merchantId = merchantId;
        this.paymentTransactionId = paymentTransactionId;
        this.bankTransactionId = bankTransactionId;
        this.discrepancyType = discrepancyType;
        this.description = description;
        this.paymentAmount = paymentAmount;
        this.bankAmount = bankAmount;
        this.paymentChannel = paymentChannel;
        this.status = DiscrepancyStatus.PENDING;
        this.autoResolvable = false;
        this.isRecurring = false;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.version = 1;

        // 计算差异金额
        calculateDiscrepancyAmount();

        // 自动评估风险等级
        assessRiskLevel();

        // 生成处理建议
        generateResolutionSuggestion();

        // 识别差异来源
        identifyDiscrepancySource();
    }

    /**
     * 开始处理差异
     */
    public void startProcessing(String operator) {
        if (this.status != DiscrepancyStatus.PENDING) {
            throw new IllegalStateException("差异状态不允许开始处理: " + this.status);
        }

        this.status = DiscrepancyStatus.IN_PROGRESS;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 完成差异处理
     */
    public void resolve(String resolutionNotes, String resolvedBy) {
        if (this.status != DiscrepancyStatus.IN_PROGRESS) {
            throw new IllegalStateException("差异状态不允许完成处理: " + this.status);
        }

        this.status = DiscrepancyStatus.RESOLVED;
        this.resolutionNotes = resolutionNotes;
        this.resolvedBy = resolvedBy;
        this.resolvedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 添加审计日志
        addAuditLog("差异已解决", resolvedBy);
    }

    /**
     * 标记差异为已忽略
     */
    public void ignore(String reason, String operator) {
        if (this.status != DiscrepancyStatus.PENDING && this.status != DiscrepancyStatus.IN_PROGRESS) {
            throw new IllegalStateException("差异状态不允许忽略: " + this.status);
        }

        this.status = DiscrepancyStatus.IGNORED;
        this.resolutionNotes = reason;
        this.resolvedBy = operator;
        this.resolvedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 添加审计日志
        addAuditLog("差异已忽略: " + reason, operator);
    }

    /**
     * 转交给人工处理
     */
    public void escalateToManual(String reason, String operator) {
        this.status = DiscrepancyStatus.ESCALATED;
        this.resolutionNotes = reason;
        this.resolvedBy = operator;
        this.resolvedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 添加审计日志
        addAuditLog("差异已升级为人工处理: " + reason, operator);
    }

    /**
     * 重新打开差异
     */
    public void reopen(String reason, String operator) {
        if (this.status != DiscrepancyStatus.RESOLVED && this.status != DiscrepancyStatus.IGNORED) {
            throw new IllegalStateException("差异状态不允许重新打开: " + this.status);
        }

        this.status = DiscrepancyStatus.PENDING;
        this.resolutionNotes = "重新打开原因: " + reason;
        this.resolvedBy = operator;
        this.resolvedAt = null;
        this.updatedAt = LocalDateTime.now();

        // 添加审计日志
        addAuditLog("差异已重新打开: " + reason, operator);
    }

    /**
     * 更新差异处理进度
     */
    public void updateProgress(String notes, String operator) {
        this.resolutionNotes = notes;
        this.updatedAt = LocalDateTime.now();

        // 添加审计日志
        addAuditLog("更新处理进度: " + notes, operator);
    }

    /**
     * 计算差异金额
     */
    private void calculateDiscrepancyAmount() {
        if (paymentAmount != null && bankAmount != null) {
            this.discrepancyAmount = paymentAmount.subtract(bankAmount).abs();
        } else {
            this.discrepancyAmount = BigDecimal.ZERO;
        }
    }

    /**
     * 自动评估风险等级
     */
    private void assessRiskLevel() {
        // 基于差异金额和类型评估风险等级
        if (discrepancyAmount == null) {
            this.riskLevel = RiskLevel.LOW;
            return;
        }

        BigDecimal amount = discrepancyAmount;
        DiscrepancyType type = discrepancyType;

        // 金额阈值（可根据实际业务调整）
        BigDecimal highThreshold = BigDecimal.valueOf(10000); // 1万元以上为高风险
        BigDecimal mediumThreshold = BigDecimal.valueOf(1000);  // 1千元以上为中风险

        if (amount.compareTo(highThreshold) >= 0) {
            this.riskLevel = RiskLevel.HIGH;
        } else if (amount.compareTo(mediumThreshold) >= 0) {
            this.riskLevel = RiskLevel.MEDIUM;
        } else {
            this.riskLevel = RiskLevel.LOW;
        }

        // 某些差异类型自动升级为高风险
        if (type == DiscrepancyType.MISSING_TRANSACTION ||
            type == DiscrepancyType.DUPLICATE_TRANSACTION ||
            type == DiscrepancyType.STATUS_MISMATCH) {
            this.riskLevel = RiskLevel.HIGH;
        }

        // 检查是否为重复差异
        checkIfRecurring();
    }

    /**
     * 生成处理建议
     */
    private void generateResolutionSuggestion() {
        switch (discrepancyType) {
            case AMOUNT_MISMATCH:
                this.resolutionSuggestion = "核对交易原始凭证，联系支付渠道确认正确金额";
                this.autoResolvable = false;
                break;
            case MISSING_TRANSACTION:
                this.resolutionSuggestion = "检查支付系统和银行系统的交易流水，联系相关方确认交易状态";
                this.autoResolvable = false;
                break;
            case DUPLICATE_TRANSACTION:
                this.resolutionSuggestion = "确认是否为重复扣款，如属实需安排退款";
                this.autoResolvable = false;
                break;
            case STATUS_MISMATCH:
                this.resolutionSuggestion = "核实交易的实际状态，更新系统记录";
                this.autoResolvable = true;
                break;
            case TIMING_MISMATCH:
                this.resolutionSuggestion = "检查交易时间戳，确认是否为系统时间差异";
                this.autoResolvable = true;
                break;
            case CURRENCY_MISMATCH:
                this.resolutionSuggestion = "确认交易币种和汇率设置";
                this.autoResolvable = true;
                break;
            default:
                this.resolutionSuggestion = "需要人工核查具体情况";
                this.autoResolvable = false;
        }
    }

    /**
     * 识别差异来源
     */
    private void identifyDiscrepancySource() {
        // 基于差异类型和渠道识别来源
        if (discrepancyType == DiscrepancyType.AMOUNT_MISMATCH) {
            this.discrepancySource = DiscrepancySource.PAYMENT_GATEWAY;
        } else if (discrepancyType == DiscrepancyType.MISSING_TRANSACTION ||
                   discrepancyType == DiscrepancyType.DUPLICATE_TRANSACTION) {
            this.discrepancySource = DiscrepancySource.BANK_SYSTEM;
        } else if (discrepancyType == DiscrepancyType.STATUS_MISMATCH) {
            this.discrepancySource = DiscrepancySource.INTERNAL_SYSTEM;
        } else {
            this.discrepancySource = DiscrepancySource.UNKNOWN;
        }
    }

    /**
     * 检查是否为重复差异
     */
    private void checkIfRecurring() {
        // 这里可以查询历史记录，判断是否为重复差异
        // 暂时设置为false，实际实现需要查询数据库
        this.isRecurring = false;
    }

    /**
     * 添加审计日志
     */
    private void addAuditLog(String action, String operator) {
        String logEntry = String.format("[%s] %s - 操作人: %s",
                LocalDateTime.now().toString(), action, operator);

        if (this.auditLog == null || this.auditLog.isEmpty()) {
            this.auditLog = logEntry;
        } else {
            this.auditLog += "\n" + logEntry;
        }
    }

    /**
     * 生成差异ID
     */
    private String generateDiscrepancyId() {
        return "RD-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 获取差异描述
     */
    public String getDiscrepancyDescription() {
        StringBuilder sb = new StringBuilder();
        sb.append("差异类型: ").append(discrepancyType != null ? discrepancyType.getDescription() : "未知");
        sb.append(", 差异金额: ").append(discrepancyAmount != null ? discrepancyAmount.toString() : "0");

        if (paymentTransactionId != null) {
            sb.append(", 支付交易ID: ").append(paymentTransactionId);
        }
        if (bankTransactionId != null) {
            sb.append(", 银行交易ID: ").append(bankTransactionId);
        }

        return sb.toString();
    }

    /**
     * 是否需要立即处理
     */
    public boolean requiresImmediateAttention() {
        return riskLevel == RiskLevel.HIGH ||
               (discrepancyAmount != null && discrepancyAmount.compareTo(BigDecimal.valueOf(50000)) >= 0);
    }

    /**
     * 是否可以自动处理
     */
    public boolean isAutoResolvable() {
        return autoResolvable != null && autoResolvable &&
               (riskLevel == RiskLevel.LOW || riskLevel == RiskLevel.MEDIUM);
    }

    /**
     * 计算处理优先级分数
     */
    public Integer calculatePriorityScore() {
        int score = 0;

        // 风险等级分数
        if (riskLevel == RiskLevel.HIGH) {
            score += 100;
        } else if (riskLevel == RiskLevel.MEDIUM) {
            score += 50;
        } else {
            score += 10;
        }

        // 金额分数
        if (discrepancyAmount != null) {
            if (discrepancyAmount.compareTo(BigDecimal.valueOf(10000)) >= 0) {
                score += 50;
            } else if (discrepancyAmount.compareTo(BigDecimal.valueOf(1000)) >= 0) {
                score += 25;
            } else {
                score += 5;
            }
        }

        // 差异类型分数
        if (discrepancyType == DiscrepancyType.MISSING_TRANSACTION ||
            discrepancyType == DiscrepancyType.DUPLICATE_TRANSACTION) {
            score += 30;
        }

        // 重复差异加分
        if (isRecurring != null && isRecurring) {
            score += 20;
        }

        return score;
    }

    // ========== 枚举定义 ==========

    /**
     * 差异类型枚举
     */
    public enum DiscrepancyType {
        AMOUNT_MISMATCH("金额不匹配"),
        MISSING_TRANSACTION("交易缺失"),
        DUPLICATE_TRANSACTION("重复交易"),
        STATUS_MISMATCH("状态不匹配"),
        TIMING_MISMATCH("时间不匹配"),
        CURRENCY_MISMATCH("币种不匹配"),
        CHANNEL_MISMATCH("渠道不匹配"),
        MERCHANT_MISMATCH("商户不匹配"),
        CUSTOMER_MISMATCH("客户不匹配"),
        REFUND_MISMATCH("退款不匹配"),
        FEE_MISMATCH("手续费不匹配"),
        OTHER("其他差异");

        private final String description;

        DiscrepancyType(String description) {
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
        LOW("低风险"),
        MEDIUM("中风险"),
        HIGH("高风险"),
        CRITICAL("严重风险");

        private final String description;

        RiskLevel(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 差异状态枚举
     */
    public enum DiscrepancyStatus {
        PENDING("待处理"),
        IN_PROGRESS("处理中"),
        RESOLVED("已解决"),
        IGNORED("已忽略"),
        ESCALATED("已升级"),
        CLOSED("已关闭");

        private final String description;

        DiscrepancyStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 差异来源枚举
     */
    public enum DiscrepancySource {
        PAYMENT_GATEWAY("支付网关"),
        BANK_SYSTEM("银行系统"),
        INTERNAL_SYSTEM("内部系统"),
        MERCHANT("商户系统"),
        CUSTOMER("客户操作"),
        UNKNOWN("未知来源");

        private final String description;

        DiscrepancySource(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}