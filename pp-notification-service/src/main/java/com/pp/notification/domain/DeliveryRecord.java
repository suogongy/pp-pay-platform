/**
 * 投递记录实体
 *
 * 记录通知的投递详情，包括投递渠道、地址、状态和响应信息
 */

package com.pp.notification.domain;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

/**
 * 投递记录实体
 */
@Slf4j
@Data
public class DeliveryRecord {

    // 基本信息
    private String recordId;
    private String notificationId;

    // 投递信息
    private DeliveryChannel deliveryChannel;
    private String deliveryAddress;
    private String recipientAddress;

    // 结果信息
    private DeliveryStatus deliveryStatus;
    private String responseCode;
    private String responseMessage;
    private String errorMessage;

    // 时间信息
    private LocalDateTime createdAt;
    private LocalDateTime deliveredAt;
    private LocalDateTime lastAttemptAt;

    // 重试信息
    private Integer attemptCount;
    private Integer maxAttempts;
    private LocalDateTime nextRetryAt;

    // 元数据
    private String deliveryMetadata;
    private String providerResponse;

    /**
     * 投递渠道枚举
     */
    public enum DeliveryChannel {
        EMAIL,       // 邮件
        SMS,         // 短信
        WEBHOOK,     // Webhook
        DINGTALK,    // 钉钉
        WECHAT,      // 微信
        PUSH         // 推送通知
    }

    /**
     * 投递状态枚举
     */
    public enum DeliveryStatus {
        PENDING,     // 待投递
        ATTEMPTING,  // 投递中
        SUCCESS,     // 投递成功
        FAILED,      // 投递失败
        RETRYING,    // 重试中
        TIMEOUT,     // 超时
        BOUNCED,     // 退回
        REJECTED     // 拒绝
    }

    /**
     * 默认构造函数
     */
    public DeliveryRecord() {
        this.createdAt = LocalDateTime.now();
        this.lastAttemptAt = LocalDateTime.now();
        this.attemptCount = 0;
        this.maxAttempts = 3;
        this.deliveryStatus = DeliveryStatus.PENDING;
    }

    /**
     * 创建投递记录
     */
    public static DeliveryRecord create(
            String notificationId,
            DeliveryChannel deliveryChannel,
            String deliveryAddress
    ) {
        DeliveryRecord record = new DeliveryRecord();
        record.recordId = generateRecordId();
        record.notificationId = notificationId;
        record.deliveryChannel = deliveryChannel;
        record.deliveryAddress = deliveryAddress;
        record.recipientAddress = deliveryAddress;

        log.info("Created delivery record: {} for notification: {}", record.recordId, notificationId);
        return record;
    }

    /**
     * 开始投递尝试
     */
    public void startAttempt() {
        this.attemptCount++;
        this.lastAttemptAt = LocalDateTime.now();
        this.deliveryStatus = DeliveryStatus.ATTEMPTING;

        log.info("Started delivery attempt: {} for record: {}, attempt: {}",
                this.deliveryChannel, this.recordId, this.attemptCount);
    }

    /**
     * 标记投递成功
     */
    public void markAsSuccess(String responseCode, String responseMessage, String providerResponse) {
        this.deliveryStatus = DeliveryStatus.SUCCESS;
        this.responseCode = responseCode;
        this.responseMessage = responseMessage;
        this.providerResponse = providerResponse;
        this.deliveredAt = LocalDateTime.now();

        log.info("Marked delivery as success: {} for record: {}, response: {}",
                this.deliveryChannel, this.recordId, responseCode);
    }

    /**
     * 标记投递失败
     */
    public void markAsFailed(String errorMessage, String responseCode, String providerResponse) {
        this.deliveryStatus = DeliveryStatus.FAILED;
        this.errorMessage = errorMessage;
        this.responseCode = responseCode;
        this.providerResponse = providerResponse;
        this.lastAttemptAt = LocalDateTime.now();

        // 检查是否需要重试
        if (this.attemptCount < this.maxAttempts) {
            scheduleRetry();
        }

        log.warn("Marked delivery as failed: {} for record: {}, error: {}, attempt: {}",
                this.deliveryChannel, this.recordId, errorMessage, this.attemptCount);
    }

    /**
     * 标记投递超时
     */
    public void markAsTimeout() {
        this.deliveryStatus = DeliveryStatus.TIMEOUT;
        this.errorMessage = "Delivery timeout";
        this.lastAttemptAt = LocalDateTime.now();

        // 检查是否需要重试
        if (this.attemptCount < this.maxAttempts) {
            scheduleRetry();
        }

        log.warn("Marked delivery as timeout: {} for record: {}, attempt: {}",
                this.deliveryChannel, this.recordId, this.attemptCount);
    }

    /**
     * 标记投递退回
     */
    public void markAsBounced(String bounceReason, String bounceCode) {
        this.deliveryStatus = DeliveryStatus.BOUNCED;
        this.errorMessage = bounceReason;
        this.responseCode = bounceCode;
        this.lastAttemptAt = LocalDateTime.now();

        log.warn("Marked delivery as bounced: {} for record: {}, reason: {}, code: {}",
                this.deliveryChannel, this.recordId, bounceReason, bounceCode);
    }

    /**
     * 标记投递拒绝
     */
    public void markAsRejected(String rejectReason, String rejectCode) {
        this.deliveryStatus = DeliveryStatus.REJECTED;
        this.errorMessage = rejectReason;
        this.responseCode = rejectCode;
        this.lastAttemptAt = LocalDateTime.now();

        log.warn("Marked delivery as rejected: {} for record: {}, reason: {}, code: {}",
                this.deliveryChannel, this.recordId, rejectReason, rejectCode);
    }

    /**
     * 安排重试
     */
    private void scheduleRetry() {
        // 指数退避策略计算下次重试时间
        long delayMinutes = (long) Math.pow(2, this.attemptCount);
        this.nextRetryAt = LocalDateTime.now().plusMinutes(delayMinutes);
        this.deliveryStatus = DeliveryStatus.RETRYING;

        log.info("Scheduled retry for delivery: {} record: {}, next retry at: {}",
                this.deliveryChannel, this.recordId, this.nextRetryAt);
    }

    /**
     * 检查是否可以重试
     */
    public boolean canRetry() {
        return (this.deliveryStatus == DeliveryStatus.FAILED ||
                this.deliveryStatus == DeliveryStatus.TIMEOUT) &&
               this.attemptCount < this.maxAttempts &&
               this.nextRetryAt != null &&
               this.nextRetryAt.isBefore(LocalDateTime.now());
    }

    /**
     * 检查是否最终失败
     */
    public boolean isFinallyFailed() {
        return (this.deliveryStatus == DeliveryStatus.FAILED ||
                this.deliveryStatus == DeliveryStatus.TIMEOUT ||
                this.deliveryStatus == DeliveryStatus.BOUNCED ||
                this.deliveryStatus == DeliveryStatus.REJECTED) &&
               this.attemptCount >= this.maxAttempts;
    }

    /**
     * 检查是否成功
     */
    public boolean isSuccessful() {
        return this.deliveryStatus == DeliveryStatus.SUCCESS;
    }

    /**
     * 获取投递耗时（毫秒）
     */
    public long getDeliveryDurationMillis() {
        if (this.deliveredAt == null) {
            return -1;
        }
        return java.time.Duration.between(this.createdAt, this.deliveredAt).toMillis();
    }

    /**
     * 获取投递耗时（秒）
     */
    public long getDeliveryDurationSeconds() {
        long millis = getDeliveryDurationMillis();
        return millis > 0 ? millis / 1000 : -1;
    }

    /**
     * 更新投递地址
     */
    public void updateDeliveryAddress(String newAddress) {
        this.deliveryAddress = newAddress;
        this.lastAttemptAt = LocalDateTime.now();

        log.info("Updated delivery address for record: {} to: {}", this.recordId, newAddress);
    }

    /**
     * 更新投递元数据
     */
    public void updateDeliveryMetadata(String metadata) {
        this.deliveryMetadata = metadata;
        this.lastAttemptAt = LocalDateTime.now();

        log.debug("Updated delivery metadata for record: {}", this.recordId);
    }

    /**
     * 增加最大尝试次数
     */
    public void increaseMaxAttempts(int additionalAttempts) {
        this.maxAttempts += additionalAttempts;
        log.info("Increased max attempts for record: {} to {}", this.recordId, this.maxAttempts);
    }

    /**
     * 重置投递状态
     */
    public void resetForRetry() {
        this.deliveryStatus = DeliveryStatus.PENDING;
        this.errorMessage = null;
        this.responseCode = null;
        this.responseMessage = null;
        this.nextRetryAt = LocalDateTime.now();

        log.info("Reset delivery record: {} for retry", this.recordId);
    }

    /**
     * 检查是否过期（超过24小时）
     */
    public boolean isExpired() {
        return this.createdAt.plusHours(24).isBefore(LocalDateTime.now());
    }

    /**
     * 获取投递渠道描述
     */
    public String getDeliveryChannelDescription() {
        switch (this.deliveryChannel) {
            case EMAIL:
                return "邮件";
            case SMS:
                return "短信";
            case WEBHOOK:
                return "Webhook";
            case DINGTALK:
                return "钉钉";
            case WECHAT:
                return "微信";
            case PUSH:
                return "推送";
            default:
                return "未知";
        }
    }

    /**
     * 获取投递状态描述
     */
    public String getDeliveryStatusDescription() {
        switch (this.deliveryStatus) {
            case PENDING:
                return "待投递";
            case ATTEMPTING:
                return "投递中";
            case SUCCESS:
                return "投递成功";
            case FAILED:
                return "投递失败";
            case RETRYING:
                return "重试中";
            case TIMEOUT:
                return "投递超时";
            case BOUNCED:
                return "投递退回";
            case REJECTED:
                return "投递拒绝";
            default:
                return "未知状态";
        }
    }

    /**
     * 生成记录ID
     */
    private static String generateRecordId() {
        return "DELIV_" + System.currentTimeMillis() + "_" +
               java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    @Override
    public String toString() {
        return "DeliveryRecord{" +
                "recordId='" + recordId + '\'' +
                ", notificationId='" + notificationId + '\'' +
                ", deliveryChannel=" + deliveryChannel +
                ", deliveryAddress='" + deliveryAddress + '\'' +
                ", deliveryStatus=" + deliveryStatus +
                ", attemptCount=" + attemptCount +
                ", maxAttempts=" + maxAttempts +
                ", createdAt=" + createdAt +
                (deliveredAt != null ? ", deliveredAt=" + deliveredAt : "") +
                '}';
    }
}