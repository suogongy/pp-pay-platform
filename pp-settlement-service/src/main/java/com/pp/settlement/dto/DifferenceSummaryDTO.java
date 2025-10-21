/**
 * 差异汇总DTO
 *
 * @author PP Team
 * @version 1.0.0
 */

package com.pp.settlement.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 差异汇总DTO
 */
@Data
@Builder
public class DifferenceSummaryDTO {

    /**
     * 差异ID
     */
    private String differenceId;

    /**
     * 差异类型
     */
    private String differenceType;

    /**
     * 交易ID
     */
    private String transactionId;

    /**
     * 商户订单ID
     */
    private String merchantOrderId;

    /**
     * 系统金额
     */
    private BigDecimal systemAmount;

    /**
     * 渠道金额
     */
    private BigDecimal channelAmount;

    /**
     * 差异金额
     */
    private BigDecimal differenceAmount;

    /**
     * 差异原因
     */
    private String differenceReason;

    /**
     * 处理状态
     */
    private String handleStatus;

    /**
     * 发现时间
     */
    private java.time.LocalDateTime discoveredAt;
}