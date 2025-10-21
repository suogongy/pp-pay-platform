/**
 * 通知数据传输对象
 */

package com.pp.notification.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 通知数据传输对象
 */
@Data
@Accessors(chain = true)
public class NotificationDto {

    /**
     * 通知ID
     */
    private String notificationId;

    /**
     * 商户ID
     */
    @NotNull(message = "商户ID不能为空")
    private Long merchantId;

    /**
     * 事件ID
     */
    @NotBlank(message = "事件ID不能为空")
    private String eventId;

    /**
     * 通知类型
     */
    @NotNull(message = "通知类型不能为空")
    private NotificationTypeDto notificationType;

    /**
     * 接收者类型
     */
    @NotNull(message = "接收者类型不能为空")
    private RecipientTypeDto recipientType;

    /**
     * 接收者地址
     */
    @NotBlank(message = "接收者地址不能为空")
    @Size(max = 255, message = "接收者地址长度不能超过255")
    private String recipientAddress;

    /**
     * 主题
     */
    @Size(max = 200, message = "主题长度不能超过200")
    private String subject;

    /**
     * 内容
     */
    @NotBlank(message = "内容不能为空")
    @Size(max = 2000, message = "内容长度不能超过2000")
    private String content;

    /**
     * 通知优先级
     */
    private NotificationPriorityDto priority = NotificationPriorityDto.NORMAL;

    /**
     * 通知状态
     */
    private NotificationStatusDto status;

    /**
     * 计划发送时间
     */
    private LocalDateTime scheduledAt;

    /**
     * 发送时间
     */
    private LocalDateTime sentAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 扩展属性
     */
    private Map<String, Object> metadata;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * 最大重试次数
     */
    private Integer maxRetries;

    /**
     * 下次重试时间
     */
    private LocalDateTime nextRetryAt;

    /**
     * 发送渠道
     */
    private String deliveryChannel;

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
     * 通知类型枚举
     */
    public enum NotificationTypeDto {
        PAYMENT_RESULT("payment_result", "支付结果通知"),
        REFUND_RESULT("refund_result", "退款结果通知"),
        ACCOUNT_CHANGE("account_change", "账户变动通知"),
        SECURITY_ALERT("security_alert", "安全提醒通知"),
        MARKETING("marketing", "营销通知"),
        SYSTEM("system", "系统通知"),
        WEBHOOK("webhook", "Webhook通知");

        private final String code;
        private final String description;

        NotificationTypeDto(String code, String description) {
            this.code = code;
            this.description = description;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
    }

    /**
     * 接收者类型枚举
     */
    public enum RecipientTypeDto {
        MERCHANT("merchant", "商户"),
        CUSTOMER("customer", "客户"),
        ADMIN("admin", "管理员"),
        SYSTEM("system", "系统");

        private final String code;
        private final String description;

        RecipientTypeDto(String code, String description) {
            this.code = code;
            this.description = description;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
    }

    /**
     * 通知优先级枚举
     */
    public enum NotificationPriorityDto {
        LOW("low", "低优先级", 3),
        NORMAL("normal", "普通优先级", 2),
        HIGH("high", "高优先级", 1),
        URGENT("urgent", "紧急", 0);

        private final String code;
        private final String description;
        private final Integer level;

        NotificationPriorityDto(String code, String description, Integer level) {
            this.code = code;
            this.description = description;
            this.level = level;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
        public Integer getLevel() { return level; }
    }

    /**
     * 通知状态枚举
     */
    public enum NotificationStatusDto {
        PENDING("pending", "待发送"),
        SENDING("sending", "发送中"),
        SENT("sent", "已发送"),
        DELIVERED("delivered", "已送达"),
        FAILED("failed", "发送失败"),
        CANCELLED("cancelled", "已取消"),
        RETRYING("retrying", "重试中");

        private final String code;
        private final String description;

        NotificationStatusDto(String code, String description) {
            this.code = code;
            this.description = description;
        }

        public String getCode() { return code; }
        public String getDescription() { return description; }
    }

    /**
     * 创建通知请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class CreateNotificationRequest {
        @NotNull(message = "商户ID不能为空")
        private Long merchantId;

        @NotBlank(message = "事件ID不能为空")
        private String eventId;

        @NotNull(message = "通知类型不能为空")
        private NotificationTypeDto notificationType;

        @NotNull(message = "接收者类型不能为空")
        private RecipientTypeDto recipientType;

        @NotBlank(message = "接收者地址不能为空")
        private String recipientAddress;

        @Size(max = 200, message = "主题长度不能超过200")
        private String subject;

        @NotBlank(message = "内容不能为空")
        private String content;

        private NotificationPriorityDto priority = NotificationPriorityDto.NORMAL;

        private LocalDateTime scheduledAt;

        private Map<String, Object> metadata;

        private Integer maxRetries = 3;
    }

    /**
     * 发送通知请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class SendNotificationRequest {
        @NotBlank(message = "通知ID不能为空")
        private String notificationId;

        private Map<String, Object> additionalData;
    }

    /**
     * 通知查询请求DTO
     */
    @Data
    @Accessors(chain = true)
    public static class NotificationQueryRequest {
        private Long merchantId;
        private String eventId;
        private NotificationTypeDto notificationType;
        private RecipientTypeDto recipientType;
        private NotificationStatusDto status;
        private NotificationPriorityDto priority;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer page = 0;
        private Integer size = 20;
        private String sortBy = "createdAt";
        private String sortDirection = "DESC";
    }

    /**
     * 通知响应DTO
     */
    @Data
    @Accessors(chain = true)
    public static class NotificationResponse {
        private String notificationId;
        private Long merchantId;
        private String eventId;
        private NotificationTypeDto notificationType;
        private RecipientTypeDto recipientType;
        private String recipientAddress;
        private String subject;
        private String content;
        private NotificationPriorityDto priority;
        private NotificationStatusDto status;
        private LocalDateTime scheduledAt;
        private LocalDateTime sentAt;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private Map<String, Object> metadata;
        private Integer retryCount;
        private Integer maxRetries;
        private LocalDateTime nextRetryAt;
        private String deliveryChannel;
        private String responseCode;
        private String responseMessage;
        private String providerResponse;
    }

    /**
     * 通知统计响应DTO
     */
    @Data
    @Accessors(chain = true)
    public static class NotificationStatisticsResponse {
        private Long totalCount;
        private Long pendingCount;
        private Long sendingCount;
        private Long sentCount;
        private Long deliveredCount;
        private Long failedCount;
        private Long cancelledCount;
        private Long retryingCount;
        private Double successRate;
        private Double failureRate;
        private Map<String, Long> typeStatistics;
        private Map<String, Long> channelStatistics;
        private Map<String, Long> priorityStatistics;
    }
}