package com.pp.order.service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 订单统计信息
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatistics {

    /**
     * 商户总订单数
     */
    private Long totalOrders;

    /**
     * 商户已支付金额
     */
    private BigDecimal paidAmount;

    /**
     * 商户待支付金额
     */
    private BigDecimal pendingAmount;

    /**
     * 商户近期已支付金额
     */
    private BigDecimal recentPaidAmount;

    /**
     * 用户总订单数
     */
    private Long userTotalOrders;

    /**
     * 用户已支付金额
     */
    private BigDecimal userPaidAmount;

    /**
     * 用户近期已支付金额
     */
    private BigDecimal userRecentPaidAmount;

    /**
     * 统计时间范围开始时间
     */
    private String timeRangeStart;

    /**
     * 统计时间范围结束时间
     */
    private String timeRangeEnd;
}