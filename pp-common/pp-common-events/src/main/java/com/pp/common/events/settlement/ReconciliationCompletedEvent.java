package com.pp.common.events.settlement;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 对账完成事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReconciliationCompletedEvent {

    /**
     * 事件ID
     */
    private String eventId;

    /**
     * 对账ID
     */
    private String reconciliationId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 对账日期
     */
    private LocalDateTime reconciliationDate;

    /**
     * 对账类型
     */
    private String reconciliationType;

    /**
     * 系统交易总数
     */
    private Long systemTransactionCount;

    /**
     * 系统交易总金额
     */
    private BigDecimal systemTotalAmount;

    /**
     * 渠道交易总数
     */
    private Long channelTransactionCount;

    /**
     * 渠道交易总金额
     */
    private BigDecimal channelTotalAmount;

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
    private Long differenceTransactionCount;

    /**
     * 差异交易金额
     */
    private BigDecimal differenceAmount;

    /**
     * 成功率
     */
    private BigDecimal successRate;

    /**
     * 对账状态
     */
    private String reconciliationStatus;

    /**
     * 对账开始时间
     */
    private LocalDateTime startTime;

    /**
     * 对账结束时间
     */
    private LocalDateTime endTime;

    /**
     * 处理耗时（毫秒）
     */
    private Long processingDuration;

    /**
     * 操作员
     */
    private String operator;

    /**
     * 备注
     */
    private String remarks;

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

    /**
     * 差异明细列表
     */
    private List<DifferenceDetail> differenceDetails;

    /**
     * 差异明细
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DifferenceDetail {
        /**
         * 差异ID
         */
        private String differenceId;

        /**
         * 交易ID
         */
        private String transactionId;

        /**
         * 差异类型
         */
        private String differenceType;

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
         * 差异状态
         */
        private String status;

        /**
         * 描述
         */
        private String description;
    }
}