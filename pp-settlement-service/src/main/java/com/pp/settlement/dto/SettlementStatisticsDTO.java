package com.pp.settlement.dto;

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
     * 批次数量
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
     * 平均处理时长（毫秒）
     */
    private Long averageProcessingDuration;
}