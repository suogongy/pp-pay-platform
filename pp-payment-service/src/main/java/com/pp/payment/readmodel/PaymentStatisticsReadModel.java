package com.pp.payment.readmodel;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付统计读模型
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class PaymentStatisticsReadModel implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 统计开始时间
     */
    private LocalDateTime startTime;

    /**
     * 统计结束时间
     */
    private LocalDateTime endTime;

    /**
     * 总交易数量
     */
    private Long totalTransactions;

    /**
     * 成功交易数量
     */
    private Long successfulTransactions;

    /**
     * 失败交易数量
     */
    private Long failedTransactions;

    /**
     * 待处理交易数量
     */
    private Long pendingTransactions;

    /**
     * 总交易金额
     */
    private BigDecimal totalAmount;

    /**
     * 成功交易金额
     */
    private BigDecimal successfulAmount;

    /**
     * 失败交易金额
     */
    private BigDecimal failedAmount;

    /**
     * 平均交易金额
     */
    private BigDecimal averageAmount;

    /**
     * 成功率
     */
    private Double successRate;

    /**
     * 平均处理时间（毫秒）
     */
    private Double averageProcessingTimeMs;

    /**
     * 计算成功率
     */
    public void calculateSuccessRate() {
        if (totalTransactions != null && totalTransactions > 0) {
            this.successRate = (successfulTransactions.doubleValue() / totalTransactions.doubleValue()) * 100;
        } else {
            this.successRate = 0.0;
        }
    }

    /**
     * 计算平均交易金额
     */
    public void calculateAverageAmount() {
        if (totalTransactions != null && totalTransactions > 0 && successfulAmount != null) {
            this.averageAmount = successfulAmount.divide(BigDecimal.valueOf(totalTransactions), 2, BigDecimal.ROUND_HALF_UP);
        } else {
            this.averageAmount = BigDecimal.ZERO;
        }
    }
}