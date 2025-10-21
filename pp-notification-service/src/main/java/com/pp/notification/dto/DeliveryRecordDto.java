/**
 * 投递记录数据传输对象
 */

package com.pp.notification.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * 投递记录数据传输对象
 */
@Data
@Accessors(chain = true)
public class DeliveryRecordDto {

    /**
     * 投递记录ID
     */
    private String recordId;

    /**
     * 通知ID
     */
    @NotBlank(message = "通知ID不能为空")
    private String notificationId;

    /**
     * 投递渠道
     */
    @NotNull(message = "投递渠道不能为空")
    private DeliveryChannelDto deliveryChannel;

    /**
     * 接收者地址
     */
    @NotBlank(message = "接收者地址不能为空")
    private String recipientAddress;

    /**
     * 投递状态
     */
    private DeliveryStatusDto deliveryStatus;

    /**
     * 尝试次数
     */
    private Integer attemptCount;

    /**
     * 最大尝试次数
     */
    private Integer maxAttempts;

    /**
     * 下次重试时间
     */
    private LocalDateTime nextRetryAt;

    /**
     * 最后尝试时间
     */
    private LocalDateTime lastAttemptAt;

    /**
     * 投递成功时间
     */
    private LocalDateTime deliveredAt;

    /**
     * 响应代码
     */
    private String responseCode;

    /**
     * 响应消息
     */
    private String responseMessage;

    /**
     * 服务商响应
     */
    private String providerResponse;

    /**
     * 错误详情
     */
    private String errorDetails;

    /**
     * 投递耗时（毫秒）
     */
    private Long deliveryDurationMillis;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 投递渠道枚举
     */
    public enum DeliveryChannelDto {
        EMAIL("email", "邮件"),
        SMS("sms", "短信"),
        WEBHOOK("webhook", "Webhook"),
        DINGTALK("dingtalk", "钉钉"),
        WECHAT("wechat", "微信"),
        PUSH("push", "推送");

        private final String code;
        private final String description;

        DeliveryChannelDto(String code, String description) {
            this.code = code;
            this.description = description;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
    }

    /**
     * 投递状态枚举
     */
    public enum DeliveryStatusDto {
        PENDING("pending", "待投递"),
        ATTEMPTING("attempting", "投递中"),
        SUCCESS("success", "投递成功"),
        FAILED("failed", "投递失败"),
        TIMEOUT("timeout", "投递超时"),
        BOUNCED("bounced", "退回"),
        REJECTED("rejected", "被拒绝"),
        CANCELLED("cancelled", "已取消");

        private final String code;
        private final String description;

        DeliveryStatusDto(String code, String description) {
            this.code = code;
            this.description = description;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
    }

    /**
     * 投递记录查询请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class DeliveryRecordQueryRequest {
        @NotBlank(message = "通知ID不能为空")
        private String notificationId;

        private DeliveryChannelDto deliveryChannel;
        private DeliveryStatusDto deliveryStatus;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer page = 0;
        private Integer size = 20;
        private String sortBy = "createdAt";
        private String sortDirection = "DESC";
    }

    /**
     * 投递记录响应DTO
     */
    @Data
    @Accessors(chain = true)
    public static class DeliveryRecordResponse {
        private String recordId;
        private String notificationId;
        private DeliveryChannelDto deliveryChannel;
        private String recipientAddress;
        private DeliveryStatusDto deliveryStatus;
        private Integer attemptCount;
        private Integer maxAttempts;
        private LocalDateTime nextRetryAt;
        private LocalDateTime lastAttemptAt;
        private LocalDateTime deliveredAt;
        private String responseCode;
        private String responseMessage;
        private String providerResponse;
        private String errorDetails;
        private Long deliveryDurationMillis;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    /**
     * 投递统计响应DTO
     */
    @Data
    @Accessors(chain = true)
    public static class DeliveryStatisticsResponse {
        private String notificationId;
        private Integer totalAttempts;
        private Long successCount;
        private Long failedCount;
        private Long pendingCount;
        private Long timeoutCount;
        private Double successRate;
        private Double failureRate;
        private Long averageDeliveryDuration;
        private java.util.Map<String, Long> channelStatistics;
        private java.util.Map<String, Long> statusStatistics;
        private LocalDateTime statisticsGeneratedAt;
    }

    /**
     * 重试投递请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class RetryDeliveryRequest {
        @NotBlank(message = "记录ID不能为空")
        private String recordId;

        private String reason;

        private Boolean forceRetry = false;
    }

    /**
     * 批量重试请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class BatchRetryDeliveryRequest {
        @NotBlank(message = "通知ID不能为空")
        private String notificationId;

        private java.util.List<String> recordIds;

        private DeliveryChannelDto deliveryChannel;

        private String reason;
    }
}