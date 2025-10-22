package com.pp.settlement.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 对账报告实体
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ReconciliationReport {

    /**
     * 对账报告ID
     */
    private String reportId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 对账日期
     */
    private LocalDateTime reconciliationDate;

    /**
     * 对账开始时间
     */
    private LocalDateTime startTime;

    /**
     * 对账结束时间
     */
    private LocalDateTime endTime;

    /**
     * 报告状态
     */
    private ReportStatus status;

    /**
     * 对账类型
     */
    private ReconciliationType reconciliationType;

    /**
     * 支付系统总交易数
     */
    private Long paymentSystemTotalCount;

    /**
     * 支付系统总金额
     */
    private BigDecimal paymentSystemTotalAmount;

    /**
     * 银行系统总交易数
     */
    private Long bankSystemTotalCount;

    /**
     * 银行系统总金额
     */
    private BigDecimal bankSystemTotalAmount;

    /**
     * 匹配交易数
     */
    private Long matchedTransactionCount;

    /**
     * 匹配交易金额
     */
    private BigDecimal matchedAmount;

    /**
     * 差异交易数
     */
    private Long discrepancyTransactionCount;

    /**
     * 差异交易金额
     */
    private BigDecimal discrepancyAmount;

    /**
     * 匹配率
     */
    private BigDecimal matchRate;

    /**
     * 对账差异列表
     */
    private List<ReconciliationDiscrepancy> discrepancies;

    /**
     * 对账摘要
     */
    private ReconciliationSummary summary;

    /**
     * 处理开始时间
     */
    private LocalDateTime processStartTime;

    /**
     * 处理完成时间
     */
    private LocalDateTime processEndTime;

    /**
     * 处理耗时（毫秒）
     */
    private Long processingDuration;

    /**
     * 错误信息
     */
    private String errorMessage;

    /**
     * 操作员
     */
    private String operator;

    /**
     * 备注信息
     */
    private String remarks;

    /**
     * 报告文件路径
     */
    private String reportFilePath;

    /**
     * 对账规则配置
     */
    private String reconciliationRules;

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
     * 构造函数 - 创建新的对账报告
     */
    public ReconciliationReport(Long merchantId, LocalDateTime reconciliationDate,
                               LocalDateTime startTime, LocalDateTime endTime,
                               ReconciliationType reconciliationType, String operator) {
        this.reportId = generateReportId();
        this.merchantId = merchantId;
        this.reconciliationDate = reconciliationDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.reconciliationType = reconciliationType;
        this.status = ReportStatus.PENDING;
        this.operator = operator;
        this.discrepancies = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.version = 1;

        // 初始化数值字段
        this.paymentSystemTotalCount = 0L;
        this.paymentSystemTotalAmount = BigDecimal.ZERO;
        this.bankSystemTotalCount = 0L;
        this.bankSystemTotalAmount = BigDecimal.ZERO;
        this.matchedTransactionCount = 0L;
        this.matchedAmount = BigDecimal.ZERO;
        this.discrepancyTransactionCount = 0L;
        this.discrepancyAmount = BigDecimal.ZERO;
        this.matchRate = BigDecimal.ZERO;
    }

    /**
     * 开始处理对账
     */
    public void startProcessing() {
        if (this.status != ReportStatus.PENDING) {
            throw new IllegalStateException("对账报告状态不允许开始处理: " + this.status);
        }

        this.status = ReportStatus.PROCESSING;
        this.processStartTime = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 设置支付系统统计
     */
    public void setPaymentSystemStats(Long totalCount, BigDecimal totalAmount) {
        this.paymentSystemTotalCount = totalCount;
        this.paymentSystemTotalAmount = totalAmount;
        this.updatedAt = LocalDateTime.now();
        updateMatchRate();
    }

    /**
     * 设置银行系统统计
     */
    public void setBankSystemStats(Long totalCount, BigDecimal totalAmount) {
        this.bankSystemTotalCount = totalCount;
        this.bankSystemTotalAmount = totalAmount;
        this.updatedAt = LocalDateTime.now();
        updateMatchRate();
    }

    /**
     * 添加匹配交易统计
     */
    public void addMatchedTransactions(Long count, BigDecimal amount) {
        this.matchedTransactionCount = (this.matchedTransactionCount != null ? this.matchedTransactionCount : 0) + count;
        this.matchedAmount = (this.matchedAmount != null ? this.matchedAmount : BigDecimal.ZERO).add(amount);
        this.updatedAt = LocalDateTime.now();
        updateMatchRate();
    }

    /**
     * 添加差异记录
     */
    public void addDiscrepancy(ReconciliationDiscrepancy discrepancy) {
        this.discrepancies.add(discrepancy);
        this.discrepancyTransactionCount = (long) this.discrepancies.size();
        this.discrepancyAmount = this.discrepancies.stream()
                .map(ReconciliationDiscrepancy::getDiscrepancyAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 完成对账处理
     */
    public void completeProcessing(String reportFilePath) {
        if (this.status != ReportStatus.PROCESSING) {
            throw new IllegalStateException("对账报告状态不允许完成处理: " + this.status);
        }

        this.status = ReportStatus.COMPLETED;
        this.processEndTime = LocalDateTime.now();
        this.processingDuration = calculateProcessingDuration();
        this.reportFilePath = reportFilePath;
        this.updatedAt = LocalDateTime.now();

        // 生成对账摘要
        generateSummary();
    }

    /**
     * 处理失败
     */
    public void failProcessing(String errorMessage) {
        if (this.status != ReportStatus.PROCESSING) {
            throw new IllegalStateException("对账报告状态不允许失败处理: " + this.status);
        }

        this.status = ReportStatus.FAILED;
        this.processEndTime = LocalDateTime.now();
        this.processingDuration = calculateProcessingDuration();
        this.errorMessage = errorMessage;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 取消对账
     */
    public void cancel(String reason) {
        if (this.status == ReportStatus.COMPLETED) {
            throw new IllegalStateException("已完成的对账报告不能取消");
        }

        ReportStatus previousStatus = this.status;
        this.status = ReportStatus.CANCELLED;
        this.errorMessage = reason;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 重新处理对账
     */
    public void reprocess(String operator) {
        if (this.status != ReportStatus.FAILED) {
            throw new IllegalStateException("只有失败的对账报告才能重新处理");
        }

        this.status = ReportStatus.PENDING;
        this.errorMessage = null;
        this.operator = operator;
        this.processStartTime = null;
        this.processEndTime = null;
        this.processingDuration = null;
        this.discrepancies.clear();
        this.resetStatistics();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新匹配率
     */
    private void updateMatchRate() {
        if (paymentSystemTotalCount != null && paymentSystemTotalCount > 0) {
            Long matchedCount = matchedTransactionCount != null ? matchedTransactionCount : 0;
            this.matchRate = BigDecimal.valueOf(matchedCount)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(paymentSystemTotalCount), 2, RoundingMode.HALF_UP);
        } else {
            this.matchRate = BigDecimal.ZERO;
        }
    }

    /**
     * 重置统计信息
     */
    private void resetStatistics() {
        this.paymentSystemTotalCount = 0L;
        this.paymentSystemTotalAmount = BigDecimal.ZERO;
        this.bankSystemTotalCount = 0L;
        this.bankSystemTotalAmount = BigDecimal.ZERO;
        this.matchedTransactionCount = 0L;
        this.matchedAmount = BigDecimal.ZERO;
        this.discrepancyTransactionCount = 0L;
        this.discrepancyAmount = BigDecimal.ZERO;
        this.matchRate = BigDecimal.ZERO;
    }

    /**
     * 计算处理耗时
     */
    private Long calculateProcessingDuration() {
        if (processStartTime != null && processEndTime != null) {
            return java.time.Duration.between(processStartTime, processEndTime).toMillis();
        }
        return null;
    }

    /**
     * 生成对账摘要
     */
    private void generateSummary() {
        this.summary = ReconciliationSummary.builder()
                .totalTransactions(paymentSystemTotalCount != null ? paymentSystemTotalCount : 0L)
                .totalAmount(paymentSystemTotalAmount != null ? paymentSystemTotalAmount : BigDecimal.ZERO)
                .matchedTransactions(matchedTransactionCount != null ? matchedTransactionCount : 0L)
                .matchedAmount(matchedAmount != null ? matchedAmount : BigDecimal.ZERO)
                .discrepancyTransactions(discrepancyTransactionCount != null ? discrepancyTransactionCount : 0L)
                .discrepancyAmount(discrepancyAmount != null ? discrepancyAmount : BigDecimal.ZERO)
                .matchRate(matchRate != null ? matchRate : BigDecimal.ZERO)
                .discrepancyTypes(getDiscrepancyTypes())
                .highRiskDiscrepancies(getHighRiskDiscrepancyCount())
                .build();
    }

    /**
     * 获取差异类型统计
     */
    private List<DiscrepancyTypeSummary> getDiscrepancyTypes() {
        return this.discrepancies.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        ReconciliationDiscrepancy::getDiscrepancyType,
                        java.util.stream.Collectors.collectingAndThen(
                                java.util.stream.Collectors.counting(),
                                count -> DiscrepancyTypeSummary.builder()
                                        .discrepancyType(ReconciliationDiscrepancy.DiscrepancyType.AMOUNT_MISMATCH) // 需要根据实际情况设置
                                        .count(count.intValue())
                                        .build()
                        )
                ))
                .values()
                .stream()
                .toList();
    }

    /**
     * 获取高风险差异数量
     */
    private Long getHighRiskDiscrepancyCount() {
        return this.discrepancies.stream()
                .filter(d -> d.getRiskLevel() == ReconciliationDiscrepancy.RiskLevel.HIGH)
                .count();
    }

    /**
     * 生成报告ID
     */
    private String generateReportId() {
        return "RR-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 是否有差异
     */
    public boolean hasDiscrepancies() {
        return discrepancyTransactionCount != null && discrepancyTransactionCount > 0;
    }

    /**
     * 是否高风险
     */
    public boolean isHighRisk() {
        return matchRate != null && matchRate.compareTo(BigDecimal.valueOf(95)) < 0;
    }

    /**
     * 是否可以重新处理
     */
    public boolean canReprocess() {
        return status == ReportStatus.FAILED;
    }

    /**
     * 是否可以取消
     */
    public boolean canCancel() {
        return status != ReportStatus.COMPLETED && status != ReportStatus.CANCELLED;
    }

    // ========== 枚举定义 ==========

    /**
     * 报告状态枚举
     */
    public enum ReportStatus {
        PENDING("待处理"),
        PROCESSING("处理中"),
        COMPLETED("已完成"),
        FAILED("处理失败"),
        CANCELLED("已取消");

        private final String description;

        ReportStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 对账类型枚举
     */
    public enum ReconciliationType {
        DAILY("日对账"),
        WEEKLY("周对账"),
        MONTHLY("月对账"),
        CUSTOM("自定义对账"),
        MANUAL("手动对账"),
        REAL_TIME("实时对账");

        private final String description;

        ReconciliationType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    // ========== 内部类定义 ==========

    /**
     * 对账摘要
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReconciliationSummary {
        private Long totalTransactions;
        private BigDecimal totalAmount;
        private Long matchedTransactions;
        private BigDecimal matchedAmount;
        private Long discrepancyTransactions;
        private BigDecimal discrepancyAmount;
        private BigDecimal matchRate;
        private List<DiscrepancyTypeSummary> discrepancyTypes;
        private Long highRiskDiscrepancies;
    }

    /**
     * 差异类型摘要
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DiscrepancyTypeSummary {
        private ReconciliationDiscrepancy.DiscrepancyType discrepancyType;
        private Integer count;
    }
}