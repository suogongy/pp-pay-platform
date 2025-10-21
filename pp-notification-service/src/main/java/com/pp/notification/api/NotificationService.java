/**
 * 通知服务接口
 *
 * 提供通知的创建、发送、查询等功能，用于Dubbo RPC调用
 */

package com.pp.notification.api;

import com.pp.common.dto.PageResult;
import com.pp.common.dto.Result;
import com.pp.notification.dto.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 通知服务接口
 */
public interface NotificationService {

    /**
     * 创建通知
     *
     * @param request 创建通知请求
     * @return 创建结果
     */
    Result<NotificationDTO> createNotification(CreateNotificationRequest request);

    /**
     * 从模板创建通知
     *
     * @param request 从模板创建通知请求
     * @return 创建结果
     */
    Result<NotificationDTO> createNotificationFromTemplate(CreateNotificationFromTemplateRequest request);

    /**
     * 发送通知
     *
     * @param notificationId 通知ID
     * @return 发送结果
     */
    Result<Boolean> sendNotification(String notificationId);

    /**
     * 批量发送通知
     *
     * @param notificationIds 通知ID列表
     * @return 发送结果
     */
    Result<Map<String, Boolean>> batchSendNotifications(List<String> notificationIds);

    /**
     * 立即发送通知
     *
     * @param notificationId 通知ID
     * @return 发送结果
     */
    Result<Boolean> sendNotificationImmediately(String notificationId);

    /**
     * 按条件发送通知
     *
     * @param request 条件发送请求
     * @return 发送结果
     */
    Result<List<String>> sendNotificationsByCondition(SendNotificationByConditionRequest request);

    /**
     * 查询通知详情
     *
     * @param notificationId 通知ID
     * @return 通知详情
     */
    Result<NotificationDTO> getNotification(String notificationId);

    /**
     * 分页查询通知列表
     *
     * @param request 查询请求
     * @return 分页结果
     */
    Result<PageResult<NotificationDTO>> listNotifications(ListNotificationRequest request);

    /**
     * 按事件ID查询通知
     *
     * @param eventId 事件ID
     * @return 通知列表
     */
    Result<List<NotificationDTO>> getNotificationsByEventId(String eventId);

    /**
     * 按收件人查询通知
     *
     * @param recipientType 收件人类型
     * @param recipientAddress 收件人地址
     * @param request 分页请求
     * @return 分页结果
     */
    Result<PageResult<NotificationDTO>> getNotificationsByRecipient(String recipientType,
                                                                    String recipientAddress,
                                                                    PageRequest request);

    /**
     * 重试失败的通知
     *
     * @param notificationId 通知ID
     * @return 重试结果
     */
    Result<Boolean> retryNotification(String notificationId);

    /**
     * 批量重试失败的通知
     *
     * @param notificationIds 通知ID列表
     * @return 重试结果
     */
    Result<Map<String, Boolean>> batchRetryNotifications(List<String> notificationIds);

    /**
     * 按条件重试通知
     *
     * @param request 重试请求
     * @return 重试结果
     */
    Result<Integer> retryNotificationsByCondition(RetryNotificationRequest request);

    /**
     * 取消通知
     *
     * @param notificationId 通知ID
     * @param cancelReason 取消原因
     * @return 取消结果
     */
    Result<Boolean> cancelNotification(String notificationId, String cancelReason);

    /**
     * 删除通知
     *
     * @param notificationId 通知ID
     * @return 删除结果
     */
    Result<Boolean> deleteNotification(String notificationId);

    /**
     * 获取通知统计
     *
     * @param request 统计请求
     * @return 统计结果
     */
    Result<NotificationStatisticsDTO> getNotificationStatistics(NotificationStatisticsRequest request);

    /**
     * 获取投递记录
     *
     * @param recordId 记录ID
     * @return 投递记录
     */
    Result<DeliveryRecordDTO> getDeliveryRecord(String recordId);

    /**
     * 获取通知的投递记录
     *
     * @param notificationId 通知ID
     * @param request 分页请求
     * @return 投递记录列表
     */
    Result<PageResult<DeliveryRecordDTO>> getDeliveryRecordsByNotification(String notificationId,
                                                                           PageRequest request);

    /**
     * 验证通知模板
     *
     * @param request 验证请求
     * @return 验证结果
     */
    Result<TemplateValidationResult> validateNotificationTemplate(ValidateTemplateRequest request);

    /**
     * 预览通知内容
     *
     * @param request 预览请求
     * @return 预览结果
     */
    Result<NotificationPreviewDTO> previewNotification(PreviewNotificationRequest request);

    /**
     * 创建通知模板
     *
     * @param request 创建模板请求
     * @return 创建结果
     */
    Result<NotificationTemplateDTO> createNotificationTemplate(CreateTemplateRequest request);

    /**
     * 更新通知模板
     *
     * @param templateId 模板ID
     * @param request 更新请求
     * @return 更新结果
     */
    Result<NotificationTemplateDTO> updateNotificationTemplate(String templateId,
                                                               UpdateTemplateRequest request);

    /**
     * 查询通知模板
     *
     * @param templateId 模板ID
     * @return 模板详情
     */
    Result<NotificationTemplateDTO> getNotificationTemplate(String templateId);

    /**
     * 分页查询通知模板列表
     *
     * @param request 查询请求
     * @return 分页结果
     */
    Result<PageResult<NotificationTemplateDTO>> listNotificationTemplates(ListTemplateRequest request);

    /**
     * 删除通知模板
     *
     * @param templateId 模板ID
     * @return 删除结果
     */
    Result<Boolean> deleteNotificationTemplate(String templateId);

    /**
     * 发布通知模板
     *
     * @param templateId 模板ID
     * @return 发布结果
     */
    Result<Boolean> publishNotificationTemplate(String templateId);

    /**
     * 获取系统配置
     *
     * @param configKey 配置键
     * @return 配置值
     */
    Result<String> getSystemConfig(String configKey);

    /**
     * 更新系统配置
     *
     * @param configKey 配置键
     * @param configValue 配置值
     * @return 更新结果
     */
    Result<Boolean> updateSystemConfig(String configKey, String configValue);

    // 内部类定义

    /**
     * 创建通知请求
     */
    class CreateNotificationRequest {
        private String eventId;
        private String type;
        private String title;
        private String content;
        private String senderId;
        private String recipientType;
        private String recipientAddress;
        private List<String> deliveryChannels;
        private String priority;
        private LocalDateTime scheduledAt;
        private Map<String, Object> metadata;

        // Getters and Setters
        public String getEventId() { return eventId; }
        public void setEventId(String eventId) { this.eventId = eventId; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public String getSenderId() { return senderId; }
        public void setSenderId(String senderId) { this.senderId = senderId; }

        public String getRecipientType() { return recipientType; }
        public void setRecipientType(String recipientType) { this.recipientType = recipientType; }

        public String getRecipientAddress() { return recipientAddress; }
        public void setRecipientAddress(String recipientAddress) { this.recipientAddress = recipientAddress; }

        public List<String> getDeliveryChannels() { return deliveryChannels; }
        public void setDeliveryChannels(List<String> deliveryChannels) { this.deliveryChannels = deliveryChannels; }

        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }

        public LocalDateTime getScheduledAt() { return scheduledAt; }
        public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }

        public Map<String, Object> getMetadata() { return metadata; }
        public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
    }

    /**
     * 从模板创建通知请求
     */
    class CreateNotificationFromTemplateRequest {
        private String eventId;
        private String type;
        private String templateId;
        private String templateVersion;
        private String senderId;
        private String recipientType;
        private String recipientAddress;
        private List<String> deliveryChannels;
        private String priority;
        private Map<String, Object> templateVariables;
        private LocalDateTime scheduledAt;
        private Map<String, Object> metadata;

        // Getters and Setters (省略实现)
        public String getEventId() { return eventId; }
        public void setEventId(String eventId) { this.eventId = eventId; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getTemplateId() { return templateId; }
        public void setTemplateId(String templateId) { this.templateId = templateId; }

        public String getTemplateVersion() { return templateVersion; }
        public void setTemplateVersion(String templateVersion) { this.templateVersion = templateVersion; }

        public String getSenderId() { return senderId; }
        public void setSenderId(String senderId) { this.senderId = senderId; }

        public String getRecipientType() { return recipientType; }
        public void setRecipientType(String recipientType) { this.recipientType = recipientType; }

        public String getRecipientAddress() { return recipientAddress; }
        public void setRecipientAddress(String recipientAddress) { this.recipientAddress = recipientAddress; }

        public List<String> getDeliveryChannels() { return deliveryChannels; }
        public void setDeliveryChannels(List<String> deliveryChannels) { this.deliveryChannels = deliveryChannels; }

        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }

        public Map<String, Object> getTemplateVariables() { return templateVariables; }
        public void setTemplateVariables(Map<String, Object> templateVariables) { this.templateVariables = templateVariables; }

        public LocalDateTime getScheduledAt() { return scheduledAt; }
        public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }

        public Map<String, Object> getMetadata() { return metadata; }
        public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
    }

    /**
     * 分页请求
     */
    class PageRequest {
        private Integer pageNum = 1;
        private Integer pageSize = 20;
        private String sortBy;
        private String sortOrder = "ASC";

        // Getters and Setters
        public Integer getPageNum() { return pageNum; }
        public void setPageNum(Integer pageNum) { this.pageNum = pageNum; }

        public Integer getPageSize() { return pageSize; }
        public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }

        public String getSortBy() { return sortBy; }
        public void setSortBy(String sortBy) { this.sortBy = sortBy; }

        public String getSortOrder() { return sortOrder; }
        public void setSortOrder(String sortOrder) { this.sortOrder = sortOrder; }
    }

    /**
     * 列表查询请求
     */
    class ListNotificationRequest extends PageRequest {
        private String eventId;
        private String type;
        private String status;
        private String recipientType;
        private String recipientAddress;
        private String priority;
        private LocalDateTime startTime;
        private LocalDateTime endTime;

        // Getters and Setters (省略实现)
        public String getEventId() { return eventId; }
        public void setEventId(String eventId) { this.eventId = eventId; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getRecipientType() { return recipientType; }
        public void setRecipientType(String recipientType) { this.recipientType = recipientType; }

        public String getRecipientAddress() { return recipientAddress; }
        public void setRecipientAddress(String recipientAddress) { this.recipientAddress = recipientAddress; }

        public String getPriority() { return priority; }
        public void setPriority(String priority) { this.priority = priority; }

        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    }

    /**
     * 按条件发送请求
     */
    class SendNotificationByConditionRequest {
        private String type;
        private String status;
        private String recipientType;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer limit;

        // Getters and Setters (省略实现)
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getRecipientType() { return recipientType; }
        public void setRecipientType(String recipientType) { this.recipientType = recipientType; }

        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

        public Integer getLimit() { return limit; }
        public void setLimit(Integer limit) { this.limit = limit; }
    }

    /**
     * 重试请求
     */
    class RetryNotificationRequest {
        private String type;
        private String status;
        private String recipientType;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer maxRetryCount;

        // Getters and Setters (省略实现)
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getRecipientType() { return recipientType; }
        public void setRecipientType(String recipientType) { this.recipientType = recipientType; }

        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

        public Integer getMaxRetryCount() { return maxRetryCount; }
        public void setMaxRetryCount(Integer maxRetryCount) { this.maxRetryCount = maxRetryCount; }
    }

    /**
     * 统计请求
     */
    class NotificationStatisticsRequest {
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String type;
        private String recipientType;
        private String deliveryChannel;
        private Boolean groupByStatus;
        private Boolean groupByType;
        private Boolean groupByChannel;

        // Getters and Setters (省略实现)
        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }

        public String getRecipientType() { return recipientType; }
        public void setRecipientType(String recipientType) { this.recipientType = recipientType; }

        public String getDeliveryChannel() { return deliveryChannel; }
        public void setDeliveryChannel(String deliveryChannel) { this.deliveryChannel = deliveryChannel; }

        public Boolean getGroupByStatus() { return groupByStatus; }
        public void setGroupByStatus(Boolean groupByStatus) { this.groupByStatus = groupByStatus; }

        public Boolean getGroupByType() { return groupByType; }
        public void setGroupByType(Boolean groupByType) { this.groupByType = groupByType; }

        public Boolean getGroupByChannel() { return groupByChannel; }
        public void setGroupByChannel(Boolean groupByChannel) { this.groupByChannel = groupByChannel; }
    }

    /**
     * 模板验证请求
     */
    class ValidateTemplateRequest {
        private String titleTemplate;
        private String contentTemplate;
        private List<Map<String, Object>> variables;

        // Getters and Setters (省略实现)
        public String getTitleTemplate() { return titleTemplate; }
        public void setTitleTemplate(String titleTemplate) { this.titleTemplate = titleTemplate; }

        public String getContentTemplate() { return contentTemplate; }
        public void setContentTemplate(String contentTemplate) { this.contentTemplate = contentTemplate; }

        public List<Map<String, Object>> getVariables() { return variables; }
        public void setVariables(List<Map<String, Object>> variables) { this.variables = variables; }
    }

    /**
     * 模板验证结果
     */
    class TemplateValidationResult {
        private Boolean valid;
        private List<String> missingVariables;
        private List<String> extraVariables;
        private String renderedTitle;
        private String renderedContent;
        private List<String> errors;

        // Getters and Setters (省略实现)
        public Boolean getValid() { return valid; }
        public void setValid(Boolean valid) { this.valid = valid; }

        public List<String> getMissingVariables() { return missingVariables; }
        public void setMissingVariables(List<String> missingVariables) { this.missingVariables = missingVariables; }

        public List<String> getExtraVariables() { return extraVariables; }
        public void setExtraVariables(List<String> extraVariables) { this.extraVariables = extraVariables; }

        public String getRenderedTitle() { return renderedTitle; }
        public void setRenderedTitle(String renderedTitle) { this.renderedTitle = renderedTitle; }

        public String getRenderedContent() { return renderedContent; }
        public void setRenderedContent(String renderedContent) { this.renderedContent = renderedContent; }

        public List<String> getErrors() { return errors; }
        public void setErrors(List<String> errors) { this.errors = errors; }
    }

    /**
     * 预览请求
     */
    class PreviewNotificationRequest {
        private String title;
        private String content;
        private Map<String, Object> templateVariables;
        private String templateId;

        // Getters and Setters (省略实现)
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }

        public Map<String, Object> getTemplateVariables() { return templateVariables; }
        public void setTemplateVariables(Map<String, Object> templateVariables) { this.templateVariables = templateVariables; }

        public String getTemplateId() { return templateId; }
        public void setTemplateId(String templateId) { this.templateId = templateId; }
    }

    /**
     * 通知预览DTO
     */
    class NotificationPreviewDTO {
        private String renderedTitle;
        private String renderedContent;
        private List<String> requiredVariables;
        private List<String> optionalVariables;
        private Boolean isValid;

        // Getters and Setters (省略实现)
        public String getRenderedTitle() { return renderedTitle; }
        public void setRenderedTitle(String renderedTitle) { this.renderedTitle = renderedTitle; }

        public String getRenderedContent() { return renderedContent; }
        public void setRenderedContent(String renderedContent) { this.renderedContent = renderedContent; }

        public List<String> getRequiredVariables() { return requiredVariables; }
        public void setRequiredVariables(List<String> requiredVariables) { this.requiredVariables = requiredVariables; }

        public List<String> getOptionalVariables() { return optionalVariables; }
        public void setOptionalVariables(List<String> optionalVariables) { this.optionalVariables = optionalVariables; }

        public Boolean getIsValid() { return isValid; }
        public void setIsValid(Boolean isValid) { this.isValid = isValid; }
    }

    /**
     * 创建模板请求
     */
    class CreateTemplateRequest {
        private String name;
        private String description;
        private String notificationType;
        private String recipientType;
        private String titleTemplate;
        private String contentTemplate;
        private List<NotificationTemplateDTO.TemplateVariableDTO> variables;
        private List<String> defaultDeliveryChannels;
        private String defaultPriority;
        private String category;
        private List<String> tags;
        private Map<String, Object> configuration;

        // Getters and Setters (省略实现)
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getNotificationType() { return notificationType; }
        public void setNotificationType(String notificationType) { this.notificationType = notificationType; }

        public String getRecipientType() { return recipientType; }
        public void setRecipientType(String recipientType) { this.recipientType = recipientType; }

        public String getTitleTemplate() { return titleTemplate; }
        public void setTitleTemplate(String titleTemplate) { this.titleTemplate = titleTemplate; }

        public String getContentTemplate() { return contentTemplate; }
        public void setContentTemplate(String contentTemplate) { this.contentTemplate = contentTemplate; }

        public List<NotificationTemplateDTO.TemplateVariableDTO> getVariables() { return variables; }
        public void setVariables(List<NotificationTemplateDTO.TemplateVariableDTO> variables) { this.variables = variables; }

        public List<String> getDefaultDeliveryChannels() { return defaultDeliveryChannels; }
        public void setDefaultDeliveryChannels(List<String> defaultDeliveryChannels) { this.defaultDeliveryChannels = defaultDeliveryChannels; }

        public String getDefaultPriority() { return defaultPriority; }
        public void setDefaultPriority(String defaultPriority) { this.defaultPriority = defaultPriority; }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

        public List<String> getTags() { return tags; }
        public void setTags(List<String> tags) { this.tags = tags; }

        public Map<String, Object> getConfiguration() { return configuration; }
        public void setConfiguration(Map<String, Object> configuration) { this.configuration = configuration; }
    }

    /**
     * 更新模板请求
     */
    class UpdateTemplateRequest {
        private String name;
        private String description;
        private String titleTemplate;
        private String contentTemplate;
        private List<NotificationTemplateDTO.TemplateVariableDTO> variables;
        private List<String> defaultDeliveryChannels;
        private String defaultPriority;
        private String category;
        private List<String> tags;
        private Map<String, Object> configuration;

        // Getters and Setters (省略实现)
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getTitleTemplate() { return titleTemplate; }
        public void setTitleTemplate(String titleTemplate) { this.titleTemplate = titleTemplate; }

        public String getContentTemplate() { return contentTemplate; }
        public void setContentTemplate(String contentTemplate) { this.contentTemplate = contentTemplate; }

        public List<NotificationTemplateDTO.TemplateVariableDTO> getVariables() { return variables; }
        public void setVariables(List<NotificationTemplateDTO.TemplateVariableDTO> variables) { this.variables = variables; }

        public List<String> getDefaultDeliveryChannels() { return defaultDeliveryChannels; }
        public void setDefaultDeliveryChannels(List<String> defaultDeliveryChannels) { this.defaultDeliveryChannels = defaultDeliveryChannels; }

        public String getDefaultPriority() { return defaultPriority; }
        public void setDefaultPriority(String defaultPriority) { this.defaultPriority = defaultPriority; }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

        public List<String> getTags() { return tags; }
        public void setTags(List<String> tags) { this.tags = tags; }

        public Map<String, Object> getConfiguration() { return configuration; }
        public void setConfiguration(Map<String, Object> configuration) { this.configuration = configuration; }
    }

    /**
     * 列表模板请求
     */
    class ListTemplateRequest extends PageRequest {
        private String name;
        private String notificationType;
        private String recipientType;
        private String status;
        private String category;
        private List<String> tags;

        // Getters and Setters (省略实现)
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getNotificationType() { return notificationType; }
        public void setNotificationType(String notificationType) { this.notificationType = notificationType; }

        public String getRecipientType() { return recipientType; }
        public void setRecipientType(String recipientType) { this.recipientType = recipientType; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

        public List<String> getTags() { return tags; }
        public void setTags(List<String> tags) { this.tags = tags; }
    }
}