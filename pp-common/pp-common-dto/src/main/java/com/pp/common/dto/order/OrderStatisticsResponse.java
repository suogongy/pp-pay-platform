package com.pp.common.dto.order;

import lombok.Data;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 订单统计响应DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
public class OrderStatisticsResponse {

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 统计日期范围
     */
    private LocalDate startDate;

    /**
     * 统计结束日期
     */
    private LocalDate endDate;

    /**
     * 总订单数量
     */
    private Long totalOrderCount;

    /**
     * 总订单金额
     */
    private BigDecimal totalOrderAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 按状态统计的订单数量
     */
    private Map<String, Long> orderCountByStatus;

    /**
     * 按状态统计的订单金额
     */
    private Map<String, BigDecimal> orderAmountByStatus;

    /**
     * 按日期统计的订单数量
     */
    private List<DailyOrderCount> dailyOrderCounts;

    /**
     * 按日期统计的订单金额
     */
    private List<DailyOrderAmount> dailyOrderAmounts;

    /**
     * 支付渠道统计
     */
    private List<PaymentChannelStatistics> paymentChannelStatistics;

    /**
     * 平均订单金额
     */
    private BigDecimal averageOrderAmount;

    /**
     * 最大订单金额
     */
    private BigDecimal maxOrderAmount;

    /**
     * 最小订单金额
     */
    private BigDecimal minOrderAmount;

    /**
     * 取消率
     */
    private BigDecimal cancellationRate;

    /**
     * 支付成功率
     */
    private BigDecimal paymentSuccessRate;

    /**
     * 退款率
     */
    private BigDecimal refundRate;

    /**
     * 每日订单数量统计DTO
     */
    @Data
    @Builder
    public static class DailyOrderCount {

        /**
         * 日期
         */
        private LocalDate date;

        /**
         * 订单数量
         */
        private Long orderCount;

        /**
         * 订单状态
         */
        private String status;
    }

    /**
     * 每日订单金额统计DTO
     */
    @Data
    @Builder
    public static class DailyOrderAmount {

        /**
         * 日期
         */
        private LocalDate date;

        /**
         * 订单金额
         */
        private BigDecimal orderAmount;

        /**
         * 币种
         */
        private String currency;

        /**
         * 订单状态
         */
        private String status;
    }

    /**
     * 支付渠道统计DTO
     */
    @Data
    @Builder
    public static class PaymentChannelStatistics {

        /**
         * 支付渠道
         */
        private String paymentChannel;

        /**
         * 订单数量
         */
        private Long orderCount;

        /**
         * 订单金额
         */
        private BigDecimal orderAmount;

        /**
         * 成功率
         */
        private BigDecimal successRate;

        /**
         * 平均处理时间（秒）
         */
        private Double averageProcessingTimeSeconds;
    }
}