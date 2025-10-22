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
 * 结算批次聚合根
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class SettlementBatch extends AbstractAggregateRoot<String> {

    /**
     * 结算批次ID
     */
    private String batchId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 结算日期
     */
    private LocalDateTime settlementDate;

    /**
     * 结算开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结算结束时间
     */
    private LocalDateTime endTime;

    /**
     * 批次状态
     */
    private BatchStatus status;

    /**
     * 总交易笔数
     */
    private Long totalTransactionCount;

    /**
     * 总交易金额
     */
    private BigDecimal totalAmount;

    /**
     * 成功交易笔数
     */
    private Long successTransactionCount;

    /**
     * 成功交易金额
     */
    private BigDecimal successAmount;

    /**
     * 失败交易笔数
     */
    private Long failedTransactionCount;

    /**
     * 失败交易金额
     */
    private BigDecimal failedAmount;

    /**
     * 退款交易笔数
     */
    private Long refundTransactionCount;

    /**
     * 退款交易金额
     */
    private BigDecimal refundAmount;

    /**
     * 手续费总额
     */
    private BigDecimal totalFee;

    /**
     * 结算金额（扣除手续费）
     */
    private BigDecimal settlementAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 结算类型
     */
    private SettlementType settlementType;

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
     * 结算明细列表
     */
    private List<SettlementDetail> settlementDetails;

    /**
     * 对账报告ID
     */
    private String reconciliationReportId;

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
     * 构造函数 - 创建新的结算批次
     */
    public SettlementBatch(Long merchantId, LocalDateTime settlementDate,
                           LocalDateTime startTime, LocalDateTime endTime,
                           SettlementType settlementType, String operator) {
        this.batchId = generateBatchId();
        this.merchantId = merchantId;
        this.settlementDate = settlementDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.settlementType = settlementType;
        this.status = BatchStatus.PENDING;
        this.currency = "CNY";
        this.operator = operator;
        this.settlementDetails = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.version = 1;

        // 初始化金额字段
        this.totalTransactionCount = 0L;
        this.totalAmount = BigDecimal.ZERO;
        this.successTransactionCount = 0L;
        this.successAmount = BigDecimal.ZERO;
        this.failedTransactionCount = 0L;
        this.failedAmount = BigDecimal.ZERO;
        this.refundTransactionCount = 0L;
        this.refundAmount = BigDecimal.ZERO;
        this.totalFee = BigDecimal.ZERO;
        this.settlementAmount = BigDecimal.ZERO;

        // 发布结算批次创建事件
        registerEvent(new SettlementBatchCreatedEvent(
            batchId,
            merchantId,
            settlementDate,
            startTime,
            endTime,
            settlementType
        ));
    }

    /**
     * 开始处理结算批次
     */
    public void startProcessing() {
        if (this.status != BatchStatus.PENDING) {
            throw new IllegalStateException("结算批次状态不允许开始处理: " + this.status);
        }

        this.status = BatchStatus.PROCESSING;
        this.processStartTime = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        registerEvent(new SettlementBatchProcessingStartedEvent(
            batchId,
            merchantId,
            processStartTime
        ));
    }

    /**
     * 添加结算明细
     */
    public void addSettlementDetail(SettlementDetail detail) {
        if (this.status != BatchStatus.PROCESSING) {
            throw new IllegalStateException("结算批次状态不允许添加明细: " + this.status);
        }

        this.settlementDetails.add(detail);

        // 更新汇总统计
        updateBatchStatistics(detail);

        this.updatedAt = LocalDateTime.now();

        registerEvent(new SettlementDetailAddedEvent(
            batchId,
            detail.getDetailId(),
            detail.getTransactionId(),
            detail.getAmount()
        ));
    }

    /**
     * 完成结算批次处理
     */
    public void completeProcessing(String reconciliationReportId) {
        if (this.status != BatchStatus.PROCESSING) {
            throw new IllegalStateException("结算批次状态不允许完成处理: " + this.status);
        }

        this.status = BatchStatus.COMPLETED;
        this.processEndTime = LocalDateTime.now();
        this.processingDuration = calculateProcessingDuration();
        this.reconciliationReportId = reconciliationReportId;
        this.updatedAt = LocalDateTime.now();

        // 计算最终结算金额
        calculateFinalSettlementAmount();

        registerEvent(new SettlementBatchCompletedEvent(
            batchId,
            merchantId,
            settlementAmount,
            processEndTime,
            reconciliationReportId
        ));
    }

    /**
     * 处理失败
     */
    public void failProcessing(String errorMessage) {
        if (this.status != BatchStatus.PROCESSING) {
            throw new IllegalStateException("结算批次状态不允许失败处理: " + this.status);
        }

        this.status = BatchStatus.FAILED;
        this.processEndTime = LocalDateTime.now();
        this.processingDuration = calculateProcessingDuration();
        this.errorMessage = errorMessage;
        this.updatedAt = LocalDateTime.now();

        registerEvent(new SettlementBatchFailedEvent(
            batchId,
            merchantId,
            errorMessage,
            processEndTime
        ));
    }

    /**
     * 取消结算批次
     */
    public void cancel(String reason) {
        if (this.status == BatchStatus.COMPLETED) {
            throw new IllegalStateException("已完成的结算批次不能取消");
        }

        BatchStatus previousStatus = this.status;
        this.status = BatchStatus.CANCELLED;
        this.errorMessage = reason;
        this.updatedAt = LocalDateTime.now();

        registerEvent(new SettlementBatchCancelledEvent(
            batchId,
            merchantId,
            reason,
            previousStatus
        ));
    }

    /**
     * 重新处理
     */
    public void reprocess(String operator) {
        if (this.status != BatchStatus.FAILED) {
            throw new IllegalStateException("只有失败的结算批次才能重新处理");
        }

        this.status = BatchStatus.PENDING;
        this.errorMessage = null;
        this.operator = operator;
        this.processStartTime = null;
        this.processEndTime = null;
        this.processingDuration = null;
        this.settlementDetails.clear();
        this.resetStatistics();
        this.updatedAt = LocalDateTime.now();

        registerEvent(new SettlementBatchReprocessedEvent(
            batchId,
            merchantId,
            operator
        ));
    }

    /**
     * 更新批次统计信息
     */
    private void updateBatchStatistics(SettlementDetail detail) {
        this.totalTransactionCount = (this.totalTransactionCount != null ? this.totalTransactionCount : 0) + 1;
        this.totalAmount = (this.totalAmount != null ? this.totalAmount : BigDecimal.ZERO).add(detail.getAmount());

        if (detail.getStatus() == SettlementStatus.SUCCESS) {
            this.successTransactionCount = (this.successTransactionCount != null ? this.successTransactionCount : 0) + 1;
            this.successAmount = (this.successAmount != null ? this.successAmount : BigDecimal.ZERO).add(detail.getAmount());
        } else if (detail.getStatus() == SettlementStatus.FAILED) {
            this.failedTransactionCount = (this.failedTransactionCount != null ? this.failedTransactionCount : 0) + 1;
            this.failedAmount = (this.failedAmount != null ? this.failedAmount : BigDecimal.ZERO).add(detail.getAmount());
        } else if (detail.getStatus() == SettlementStatus.REFUND) {
            this.refundTransactionCount = (this.refundTransactionCount != null ? this.refundTransactionCount : 0) + 1;
            this.refundAmount = (this.refundAmount != null ? this.refundAmount : BigDecimal.ZERO).add(detail.getAmount());
        }

        // 更新手续费
        if (detail.getFee() != null) {
            this.totalFee = (this.totalFee != null ? this.totalFee : BigDecimal.ZERO).add(detail.getFee());
        }
    }

    /**
     * 重置统计信息
     */
    private void resetStatistics() {
        this.totalTransactionCount = 0L;
        this.totalAmount = BigDecimal.ZERO;
        this.successTransactionCount = 0L;
        this.successAmount = BigDecimal.ZERO;
        this.failedTransactionCount = 0L;
        this.failedAmount = BigDecimal.ZERO;
        this.refundTransactionCount = 0L;
        this.refundAmount = BigDecimal.ZERO;
        this.totalFee = BigDecimal.ZERO;
        this.settlementAmount = BigDecimal.ZERO;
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
     * 计算最终结算金额
     */
    private void calculateFinalSettlementAmount() {
        // 结算金额 = 成功金额 - 手续费
        BigDecimal successAmt = this.successAmount != null ? this.successAmount : BigDecimal.ZERO;
        BigDecimal feeAmt = this.totalFee != null ? this.totalFee : BigDecimal.ZERO;
        this.settlementAmount = successAmt.subtract(feeAmt);
    }

    /**
     * 生成批次ID
     */
    private String generateBatchId() {
        return "SB-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 获取成功率
     */
    public BigDecimal getSuccessRate() {
        if (totalTransactionCount == null || totalTransactionCount == 0) {
            return BigDecimal.ZERO;
        }
        Long successCount = successTransactionCount != null ? successTransactionCount : 0;
        return BigDecimal.valueOf(successCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalTransactionCount), 2, RoundingMode.HALF_UP);
    }

    /**
     * 获取失败率
     */
    public BigDecimal getFailureRate() {
        if (totalTransactionCount == null || totalTransactionCount == 0) {
            return BigDecimal.ZERO;
        }
        Long failedCount = failedTransactionCount != null ? failedTransactionCount : 0;
        return BigDecimal.valueOf(failedCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalTransactionCount), 2, RoundingMode.HALF_UP);
    }

    /**
     * 是否可以重新处理
     */
    public boolean canReprocess() {
        return status == BatchStatus.FAILED;
    }

    /**
     * 是否可以取消
     */
    public boolean canCancel() {
        return status != BatchStatus.COMPLETED && status != BatchStatus.CANCELLED;
    }

    // ========== 枚举定义 ==========

    /**
     * 批次状态枚举
     */
    public enum BatchStatus {
        PENDING("待处理"),
        PROCESSING("处理中"),
        COMPLETED("已完成"),
        FAILED("处理失败"),
        CANCELLED("已取消");

        private final String description;

        BatchStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 结算类型枚举
     */
    public enum SettlementType {
        DAILY("日结算"),
        WEEKLY("周结算"),
        MONTHLY("月结算"),
        CUSTOM("自定义结算"),
        MANUAL("手动结算");

        private final String description;

        SettlementType(String description) {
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
        SUCCESS("结算成功"),
        FAILED("结算失败"),
        REFUND("已退款"),
        PENDING("待结算");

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
     * 结算批次创建事件
     */
    @Data
    @AllArgsConstructor
    public static class SettlementBatchCreatedEvent {
        private String batchId;
        private Long merchantId;
        private LocalDateTime settlementDate;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private SettlementType settlementType;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 结算批次处理开始事件
     */
    @Data
    @AllArgsConstructor
    public static class SettlementBatchProcessingStartedEvent {
        private String batchId;
        private Long merchantId;
        private LocalDateTime processStartTime;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 结算明细添加事件
     */
    @Data
    @AllArgsConstructor
    public static class SettlementDetailAddedEvent {
        private String batchId;
        private String detailId;
        private String transactionId;
        private BigDecimal amount;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 结算批次完成事件
     */
    @Data
    @AllArgsConstructor
    public static class SettlementBatchCompletedEvent {
        private String batchId;
        private Long merchantId;
        private BigDecimal settlementAmount;
        private LocalDateTime processEndTime;
        private String reconciliationReportId;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 结算批次失败事件
     */
    @Data
    @AllArgsConstructor
    public static class SettlementBatchFailedEvent {
        private String batchId;
        private Long merchantId;
        private String errorMessage;
        private LocalDateTime processEndTime;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 结算批次取消事件
     */
    @Data
    @AllArgsConstructor
    public static class SettlementBatchCancelledEvent {
        private String batchId;
        private Long merchantId;
        private String reason;
        private BatchStatus previousStatus;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 结算批次重新处理事件
     */
    @Data
    @AllArgsConstructor
    public static class SettlementBatchReprocessedEvent {
        private String batchId;
        private Long merchantId;
        private String operator;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }
}