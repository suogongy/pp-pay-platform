/**
 * 通知统计DTO
 *
 * 用于传输通知统计数据的对象
 */

package com.pp.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 通知统计DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationStatisticsDTO {

    /**
     * 统计时间范围开始
     */
    private LocalDateTime startTime;

    /**
     * 统计时间范围结束
     */
    private LocalDateTime endTime;

    /**
     * 总通知数量
     */
    private Long totalNotifications;

    /**
     * 已发送通知数量
     */
    private Long sentNotifications;

    /**
     * 投递成功通知数量
     */
    private Long deliveredNotifications;

    /**
     * 失败通知数量
     */
    private Long failedNotifications;

    /**
     * 进行中通知数量
     */
    private Long inProgressNotifications;

    /**
     * 待发送通知数量
     */
    private Long pendingNotifications;

    /**
     * 成功率
     */
    private Double successRate;

    /**
     * 投递成功率
     */
    private Double deliverySuccessRate;

    /**
     * 平均投递时间（毫秒）
     */
    private Double averageDeliveryTime;

    /**
     * 按状态统计
     */
    private Map<String, Long> statusStatistics;

    /**
     * 按类型统计
     */
    private Map<String, Long> typeStatistics;

    /**
     * 按优先级统计
     */
    private Map<String, Long> priorityStatistics;

    /**
     * 按投递渠道统计
     */
    private Map<String, ChannelStatisticsDTO> channelStatistics;

    /**
     * 按收件人类型统计
     */
    private Map<String, Long> recipientTypeStatistics;

    /**
     * 重试统计
     */
    private RetryStatisticsDTO retryStatistics;

    /**
     * 错误统计
     */
    private ErrorStatisticsDTO errorStatistics;

    /**
     * 时间序列统计
     */
    private Map<String, Long> hourlyStatistics;

    /**
     * 计算成功率
     */
    public void calculateSuccessRate() {
        if (totalNotifications != null && totalNotifications > 0) {
            this.successRate = (double) sentNotifications / totalNotifications * 100;
            this.deliverySuccessRate = (double) deliveredNotifications / totalNotifications * 100;
        }
    }

    /**
     * 获取成功率（百分比）
     */
    public Double getSuccessRate() {
        if (successRate == null) {
            calculateSuccessRate();
        }
        return successRate;
    }

    /**
     * 获取投递成功率（百分比）
     */
    public Double getDeliverySuccessRate() {
        if (deliverySuccessRate == null) {
            calculateSuccessRate();
        }
        return deliverySuccessRate;
    }

    /**
     * 按渠道统计DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChannelStatisticsDTO {

        /**
         * 渠道名称
         */
        private String channelName;

        /**
         * 总投递次数
         */
        private Long totalDeliveries;

        /**
         * 成功投递次数
         */
        private Long successfulDeliveries;

        /**
         * 失败投递次数
         */
        private Long failedDeliveries;

        /**
         * 超时次数
         */
        private Long timeoutDeliveries;

        /**
         * 平均投递时间（毫秒）
         */
        private Double averageDeliveryTime;

        /**
         * 成功率
         */
        private Double successRate;

        /**
         * 计算成功率
         */
        public void calculateSuccessRate() {
            if (totalDeliveries != null && totalDeliveries > 0) {
                this.successRate = (double) successfulDeliveries / totalDeliveries * 100;
            }
        }

        /**
         * 获取成功率
         */
        public Double getSuccessRate() {
            if (successRate == null) {
                calculateSuccessRate();
            }
            return successRate;
        }
    }

    /**
     * 重试统计DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RetryStatisticsDTO {

        /**
         * 总重试次数
         */
        private Long totalRetries;

        /**
         * 重试成功次数
         */
        private Long successfulRetries;

        /**
         * 重试失败次数
         */
        private Long failedRetries;

        /**
         * 平均重试次数
         */
        private Double averageRetryCount;

        /**
         * 最大重试次数
         */
        private Integer maxRetryCount;

        /**
         * 重试成功率
         */
        private Double retrySuccessRate;

        /**
         * 计算重试成功率
         */
        public void calculateRetrySuccessRate() {
            if (totalRetries != null && totalRetries > 0) {
                this.retrySuccessRate = (double) successfulRetries / totalRetries * 100;
            }
        }

        /**
         * 获取重试成功率
         */
        public Double getRetrySuccessRate() {
            if (retrySuccessRate == null) {
                calculateRetrySuccessRate();
            }
            return retrySuccessRate;
        }
    }

    /**
     * 错误统计DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorStatisticsDTO {

        /**
         * 总错误次数
         */
        private Long totalErrors;

        /**
         * 按错误类型统计
         */
        private Map<String, Long> errorTypeStatistics;

        /**
         * 按错误代码统计
         */
        private Map<String, Long> errorCodeStatistics;

        /**
         * 最常见错误类型
         */
        private String mostCommonErrorType;

        /**
         * 最常见错误代码
         */
        private String mostCommonErrorCode;

        /**
         * 错误率（百分比）
         */
        private Double errorRate;

        /**
         * 计算错误率
         */
        public void calculateErrorRate(Long totalNotifications) {
            if (totalNotifications != null && totalNotifications > 0) {
                this.errorRate = (double) totalErrors / totalNotifications * 100;
            }
        }

        /**
         * 获取错误率
         */
        public Double getErrorRate() {
            return errorRate;
        }
    }

    /**
     * 创建空统计
     */
    public static NotificationStatisticsDTO empty() {
        return NotificationStatisticsDTO.builder()
                .totalNotifications(0L)
                .sentNotifications(0L)
                .deliveredNotifications(0L)
                .failedNotifications(0L)
                .inProgressNotifications(0L)
                .pendingNotifications(0L)
                .averageDeliveryTime(0.0)
                .retryStatistics(new RetryStatisticsDTO())
                .errorStatistics(new ErrorStatisticsDTO())
                .build();
    }

    /**
     * 是否为空统计
     */
    public boolean isEmpty() {
        return totalNotifications == null || totalNotifications == 0;
    }

    /**
     * 获取通知处理完成率
     */
    public Double getCompletionRate() {
        if (totalNotifications != null && totalNotifications > 0) {
            long completed = sentNotifications + failedNotifications;
            return (double) completed / totalNotifications * 100;
        }
        return 0.0;
    }

    /**
     * 获取活跃通知数量
     */
    public Long getActiveNotifications() {
        return inProgressNotifications != null ? inProgressNotifications : 0L;
    }
}