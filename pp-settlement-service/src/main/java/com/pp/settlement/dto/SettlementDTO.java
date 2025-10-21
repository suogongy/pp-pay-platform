/**
 * 结算DTO
 *
 * @author PP Team
 * @version 1.0.0
 */

package com.pp.settlement.dto;

import com.pp.settlement.domain.Settlement;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 结算DTO
 */
@Data
@Builder
public class SettlementDTO {

    /**
     * 结算ID
     */
    private String settlementId;

    /**
     * 结算单号
     */
    private String settlementNo;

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
    private String settlementDate;

    /**
     * 总交易金额
     */
    private BigDecimal totalAmount;

    /**
     * 总手续费
     */
    private BigDecimal totalFee;

    /**
     * 净结算金额
     */
    private BigDecimal netAmount;

    /**
     * 退款金额
     */
    private BigDecimal refundAmount;

    /**
     * 撤单金额
     */
    private BigDecimal chargebackAmount;

    /**
     * 实际结算金额
     */
    private BigDecimal actualAmount;

    /**
     * 结算状态
     */
    private Settlement.SettlementStatus status;

    /**
     * 状态描述
     */
    private String statusDescription;

    /**
     * 币种
     */
    private String currency;

    /**
     * 结算周期开始时间
     */
    private LocalDateTime settlementPeriodStart;

    /**
     * 结算周期结束时间
     */
    private LocalDateTime settlementPeriodEnd;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 处理时间
     */
    private LocalDateTime processedAt;

    /**
     * 完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 交易笔数
     */
    private Integer transactionCount;

    /**
     * 成功笔数
     */
    private Integer successCount;

    /**
     * 失败笔数
     */
    private Integer failedCount;

    /**
     * 退款笔数
     */
    private Integer refundCount;

    /**
     * 失败原因
     */
    private String failureReason;

    /**
     * 渠道批次ID
     */
    private String channelBatchId;

    /**
     * 渠道响应码
     */
    private String channelResponseCode;

    /**
     * 渠道响应消息
     */
    private String channelResponseMessage;

    /**
     * 扩展信息
     */
    private String metadata;
}