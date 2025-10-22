package com.pp.settlement.repository.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 结算统计DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementStatisticsDTO {

    /**
     * 结算批次数量
     */
    private Long batchCount;

    /**
     * 总交易金额
     */
    private BigDecimal totalAmount;

    /**
     * 总结算金额
     */
    private BigDecimal totalSettlementAmount;

    /**
     * 总手续费
     */
    private BigDecimal totalFee;

    /**
     * 总交易笔数
     */
    private Long totalTransactionCount;

    /**
     * 总成功交易笔数
     */
    private Long totalSuccessTransactionCount;

    /**
     * 成功率
     */
    public BigDecimal getSuccessRate() {
        if (totalTransactionCount == null || totalTransactionCount == 0) {
            return BigDecimal.ZERO;
        }
        Long successCount = totalSuccessTransactionCount != null ? totalSuccessTransactionCount : 0;
        return BigDecimal.valueOf(successCount)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalTransactionCount), 2, BigDecimal.ROUND_HALF_UP);
    }

    /**
     * 平均手续费率
     */
    public BigDecimal getAverageFeeRate() {
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal feeAmt = totalFee != null ? totalFee : BigDecimal.ZERO;
        return feeAmt.divide(totalAmount, 4, BigDecimal.ROUND_HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }
}