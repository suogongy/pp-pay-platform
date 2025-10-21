/**
 * 投递记录DTO
 *
 * 用于传输投递记录数据的对象
 */

package com.pp.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 投递记录DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryRecordDTO {

    /**
     * 记录ID
     */
    private String recordId;

    /**
     * 通知ID
     */
    private String notificationId;

    /**
     * 投递渠道
     */
    private String deliveryChannel;

    /**
     * 状态
     */
    private String status;

    /**
     * 尝试次数
     */
    private Integer attemptCount;

    /**
     * 最大尝试次数
     */
    private Integer maxAttempts;

    /**
     * 渠道消息ID
     */
    private String channelMessageId;

    /**
     * 成功时间
     */
    private LocalDateTime sentAt;

    /**
     * 失败时间
     */
    private LocalDateTime failedAt;

    /**
     * 超时时间
     */
    private LocalDateTime timeoutAt;

    /**
     * 错误代码
     */
    private String errorCode;

    /**
     * 错误消息
     */
    private String errorMessage;

    /**
     * 渠道响应数据
     */
    private Map<String, Object> channelResponse;

    /**
     * 扩展元数据
     */
    private Map<String, Object> metadata;

    /**
     * 下次重试时间
     */
    private LocalDateTime nextRetryAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 创建用于新投递记录的DTO
     */
    public static DeliveryRecordDTO forNewDelivery(String notificationId, String deliveryChannel,
                                                   Integer maxAttempts, Map<String, Object> metadata) {
        return DeliveryRecordDTO.builder()
                .recordId(java.util.UUID.randomUUID().toString())
                .notificationId(notificationId)
                .deliveryChannel(deliveryChannel)
                .status("PENDING")
                .attemptCount(0)
                .maxAttempts(maxAttempts != null ? maxAttempts : 3)
                .metadata(metadata)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 验证DTO
     */
    public boolean isValid() {
        return notificationId != null && !notificationId.trim().isEmpty() &&
               deliveryChannel != null && !deliveryChannel.trim().isEmpty() &&
               isValidStatus(status) &&
               attemptCount != null && attemptCount >= 0;
    }

    /**
     * 验证状态
     */
    private boolean isValidStatus(String status) {
        return "PENDING".equals(status) || "SENDING".equals(status) || 
               "SENT".equals(status) || "DELIVERED".equals(status) ||
               "FAILED".equals(status) || "TIMEOUT".equals(status) ||
               "RETRYING".equals(status);
    }

    /**
     * 是否成功
     */
    public boolean isSuccess() {
        return "SENT".equals(status) || "DELIVERED".equals(status);
    }

    /**
     * 是否失败
     */
    public boolean isFailed() {
        return "FAILED".equals(status) || "TIMEOUT".equals(status);
    }

    /**
     * 是否可以重试
     */
    public boolean canRetry() {
        return isFailed() && attemptCount < maxAttempts;
    }

    /**
     * 是否正在处理中
     */
    public boolean isInProgress() {
        return "SENDING".equals(status) || "RETRYING".equals(status);
    }

    /**
     * 获取投递持续时间（毫秒）
     */
    public Long getDeliveryDuration() {
        if (sentAt != null && createdAt != null) {
            return java.time.Duration.between(createdAt, sentAt).toMillis();
        }
        return null;
    }

    /**
     * 标记为发送中
     */
    public void markAsSending() {
        this.status = "SENDING";
        this.attemptCount++;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 标记为成功
     */
    public void markAsSuccess(String channelMessageId, Map<String, Object> channelResponse) {
        this.status = "DELIVERED";
        this.channelMessageId = channelMessageId;
        this.channelResponse = channelResponse;
        this.sentAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 标记为失败
     */
    public void markAsFailure(String errorCode, String errorMessage) {
        this.status = "FAILED";
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.failedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 标记为超时
     */
    public void markAsTimeout(String timeoutReason) {
        this.status = "TIMEOUT";
        this.errorCode = "DELIVERY_TIMEOUT";
        this.errorMessage = timeoutReason;
        this.timeoutAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 计划重试
     */
    public void scheduleRetry(LocalDateTime nextRetryAt) {
        this.status = "RETRYING";
        this.nextRetryAt = nextRetryAt;
        this.updatedAt = LocalDateTime.now();
    }
}