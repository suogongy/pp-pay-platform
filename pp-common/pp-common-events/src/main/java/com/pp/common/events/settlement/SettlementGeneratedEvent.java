package com.pp.common.events.settlement;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 结算生成事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementGeneratedEvent {

    /**
     * 事件ID
     */
    private String eventId;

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
     * 操作员
     */
    private String operator;

    /**
     * 对账报告ID
     */
    private String reconciliationReportId;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredAt;

    /**
     * 事件版本
     */
    private String version;

    /**
     * 事件来源
     */
    private String source;

    /**
     * 相关数据（JSON格式）
     */
    private String metadata;
}