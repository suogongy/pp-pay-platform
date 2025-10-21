/**
 * 对账DTO
 *
 * @author PP Team
 * @version 1.0.0
 */

package com.pp.settlement.dto;

import com.pp.settlement.domain.Reconciliation;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 对账DTO
 */
@Data
@Builder
public class ReconciliationDTO {

    /**
     * 对账ID
     */
    private String reconciliationId;

    /**
     * 对账单号
     */
    private String reconciliationNo;

    /**
     * 对账日期
     */
    private String reconciliationDate;

    /**
     * 对账类型
     */
    private Reconciliation.ReconciliationType reconciliationType;

    /**
     * 类型描述
     */
    private String typeDescription;

    /**
     * 数据源
     */
    private String dataSource;

    /**
     * 系统交易笔数
     */
    private Integer systemCount;

    /**
     * 渠道交易笔数
     */
    private Integer channelCount;

    /**
     * 匹配笔数
     */
    private Integer matchCount;

    /**
     * 差异笔数
     */
    private Integer mismatchCount;

    /**
     * 系统交易总金额
     */
    private BigDecimal systemAmount;

    /**
     * 渠道交易总金额
     */
    private BigDecimal channelAmount;

    /**
     * 匹配总金额
     */
    private BigDecimal matchAmount;

    /**
     * 差异总金额
     */
    private BigDecimal mismatchAmount;

    /**
     * 对账状态
     */
    private Reconciliation.ReconciliationStatus status;

    /**
     * 状态描述
     */
    private String statusDescription;

    /**
     * 币种
     */
    private String currency;

    /**
     * 对账周期开始时间
     */
    private LocalDateTime reconciliationPeriodStart;

    /**
     * 对账周期结束时间
     */
    private LocalDateTime reconciliationPeriodEnd;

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
     * 失败原因
     */
    private String failureReason;

    /**
     * 操作员ID
     */
    private String operatorId;

    /**
     * 操作员姓名
     */
    private String operatorName;

    /**
     * 备注
     */
    private String remark;

    /**
     * 匹配率
     */
    private Double matchRate;

    /**
     * 金额匹配率
     */
    private Double amountMatchRate;

    /**
     * 是否有差异
     */
    private Boolean hasMismatches;

    /**
     * 是否需要审核
     */
    private Boolean requiresReview;

    /**
     * 差异列表（简要）
     */
    private java.util.List<DifferenceSummaryDTO> differenceSummaries;
}