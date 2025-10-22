package com.pp.settlement.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 创建结算批次请求
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSettlementBatchRequest {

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
     * 结算类型
     */
    private String settlementType;

    /**
     * 操作员
     */
    private String operator;

    /**
     * 备注信息
     */
    private String remarks;
}