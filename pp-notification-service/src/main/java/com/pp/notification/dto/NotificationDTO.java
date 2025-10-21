/**
 * 通知DTO
 *
 * 用于传输通知数据的对象
 */

package com.pp.notification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 通知DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationDTO {

    /**
     * 通知ID
     */
    private String notificationId;

    /**
     * 事件ID
     */
    private String eventId;

    /**
     * 通知类型
     */
    private String type;

    /**
     * 标题
     */
    private String title;

    /**
     * 内容
     */
    private String content;

    /**
     * 发送者ID
     */
    private String senderId;

    /**
     * 收件人类型
     */
    private String recipientType;

    /**
     * 收件人地址
     */
    private String recipientAddress;

    /**
     * 投递渠道列表
     */
    private List<String> deliveryChannels;

    /**
     * 优先级
     */
    private String priority;

    /**
     * 状态
     */
    private String status;

    /**
     * 模板ID
     */
    private String templateId;

    /**
     * 模板版本
     */
    private String templateVersion;

    /**
     * 模板变量
     */
    private Map<String, Object> templateVariables;

    /**
     * 扩展元数据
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
     * 计划发送时间
     */
    private LocalDateTime scheduledAt;

    /**
     * 发送时间
     */
    private LocalDateTime sentAt;

    /**
     * 完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 投递记录
     */
    private List<DeliveryRecordDTO> deliveryRecords;

    /**
     * 通知状态统计
     */
    private NotificationStatisticsDTO statistics;

    /**
     * 创建用于创建通知的DTO
     */
    public static NotificationDTO forCreation(String eventId, String type, String title, String content,
                                            String senderId, String recipientType, String recipientAddress,
                                            List<String> deliveryChannels, String priority,
                                            Map<String, Object> templateVariables,
                                            Map<String, Object> metadata) {
        return NotificationDTO.builder()
                .notificationId(java.util.UUID.randomUUID().toString())
                .eventId(eventId)
                .type(type)
                .title(title)
                .content(content)
                .senderId(senderId)
                .recipientType(recipientType)
                .recipientAddress(recipientAddress)
                .deliveryChannels(deliveryChannels)
                .priority(priority != null ? priority : "NORMAL")
                .status("PENDING")
                .templateVariables(templateVariables)
                .metadata(metadata)
                .retryCount(0)
                .maxRetries(3)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 创建用于模板通知的DTO
     */
    public static NotificationDTO forTemplate(String eventId, String type, String templateId, String templateVersion,
                                            String senderId, String recipientType, String recipientAddress,
                                            List<String> deliveryChannels, String priority,
                                            Map<String, Object> templateVariables,
                                            Map<String, Object> metadata) {
        return NotificationDTO.builder()
                .notificationId(java.util.UUID.randomUUID().toString())
                .eventId(eventId)
                .type(type)
                .templateId(templateId)
                .templateVersion(templateVersion)
                .senderId(senderId)
                .recipientType(recipientType)
                .recipientAddress(recipientAddress)
                .deliveryChannels(deliveryChannels)
                .priority(priority != null ? priority : "NORMAL")
                .status("PENDING")
                .templateVariables(templateVariables)
                .metadata(metadata)
                .retryCount(0)
                .maxRetries(3)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 验证DTO
     */
    public boolean isValid() {
        return eventId != null && !eventId.trim().isEmpty() &&
               type != null && !type.trim().isEmpty() &&
               recipientType != null && !recipientType.trim().isEmpty() &&
               recipientAddress != null && !recipientAddress.trim().isEmpty() &&
               deliveryChannels != null && !deliveryChannels.isEmpty() &&
               priority != null && isValidPriority(priority);
    }

    /**
     * 验证优先级
     */
    private boolean isValidPriority(String priority) {
        return "LOW".equals(priority) || "NORMAL".equals(priority) || 
               "HIGH".equals(priority) || "URGENT".equals(priority);
    }

    /**
     * 是否可以重试
     */
    public boolean canRetry() {
        return retryCount < maxRetries && 
               ("FAILED".equals(status) || "PARTIALLY_DELIVERED".equals(status));
    }

    /**
     * 是否已完成
     */
    public boolean isCompleted() {
        return "SENT".equals(status) || "DELIVERED".equals(status) || 
               "FAILED_PERMANENTLY".equals(status);
    }

    /**
     * 是否正在处理中
     */
    public boolean isInProgress() {
        return "SENDING".equals(status) || "RETRYING".equals(status) || 
               "PARTIALLY_DELIVERED".equals(status);
    }

    /**
     * 获取紧急程度排序值
     */
    public int getPriorityOrder() {
        switch (priority) {
            case "URGENT": return 1;
            case "HIGH": return 2;
            case "NORMAL": return 3;
            case "LOW": return 4;
            default: return 5;
        }
    }
}