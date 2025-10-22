package com.pp.common.dto.settlement;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 结算批次DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementBatchDTO {

    /**
     * 结算批次ID
     */
    private String batchId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 商户名称
     */
    private String merchantName;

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
    private String status;

    /**
     * 状态描述
     */
    private String statusDesc;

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
    private String settlementType;

    /**
     * 结算类型描述
     */
    private String settlementTypeDesc;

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
     * 成功率
     */
    public BigDecimal getSuccessRate() {
        if (totalTransactionCount == null || totalTransactionCount == 0) {
            return BigDecimal.ZERO;
        }
        Long successCount = successTransactionCount != null ? successTransactionCount : 0;
        return BigDecimal.valueOf(successCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalTransactionCount), 2, BigDecimal.ROUND_HALF_UP);
    }

    /**
     * 失败率
     */
    public BigDecimal getFailureRate() {
        if (totalTransactionCount == null || totalTransactionCount == 0) {
            return BigDecimal.ZERO;
        }
        Long failedCount = failedTransactionCount != null ? failedTransactionCount : 0;
        return BigDecimal.valueOf(failedCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalTransactionCount), 2, BigDecimal.ROUND_HALF_UP);
    }

    /**
     * 手续费率
     */
    public BigDecimal getFeeRate() {
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal feeAmt = totalFee != null ? totalFee : BigDecimal.ZERO;
        return feeAmt.divide(totalAmount, 4, BigDecimal.ROUND_HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    /**
     * 格式化处理耗时
     */
    public String getFormattedProcessingDuration() {
        if (processingDuration == null) {
            return "-";
        }

        long seconds = processingDuration / 1000;
        long minutes = seconds / 60;
        long hours = minutes / 60;

        if (hours > 0) {
            return String.format("%d小时%d分钟", hours, minutes % 60);
        } else if (minutes > 0) {
            return String.format("%d分钟%d秒", minutes, seconds % 60);
        } else {
            return String.format("%d秒", seconds);
        }
    }

    /**
     * 是否可以重新处理
     */
    public boolean canReprocess() {
        return "FAILED".equals(status);
    }

    /**
     * 是否可以取消
     */
    public boolean canCancel() {
        return !"COMPLETED".equals(status) && !"CANCELLED".equals(status);
    }
}