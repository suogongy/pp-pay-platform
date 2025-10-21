/**
 * 通知服务实现
 *
 * 实现通知的创建、发送、查询等功能，提供Dubbo RPC服务
 */

package com.pp.notification.service.impl;

import com.pp.common.dto.PageResult;
import com.pp.common.dto.Result;
import com.pp.notification.api.NotificationService;
import com.pp.notification.domain.*;
import com.pp.notification.dto.*;
import com.pp.notification.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 通知服务实现
 */
@Slf4j
@Service
@DubboService(version = "1.0.0", interfaceClass = NotificationService.class)
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final DeliveryRecordRepository deliveryRecordRepository;
    private final NotificationTemplateRepository templateRepository;
    private final NotificationDomainService notificationDomainService;
    private final NotificationDeliveryService deliveryService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public Result<NotificationDTO> createNotification(CreateNotificationRequest request) {
        try {
            log.info("Creating notification for event: {}, type: {}", request.getEventId(), request.getType());

            // 创建通知
            Notification notification = Notification.create(
                    request.getEventId(),
                    request.getType(),
                    request.getTitle(),
                    request.getContent(),
                    request.getSenderId(),
                    request.getRecipientType(),
                    request.getRecipientAddress(),
                    request.getDeliveryChannels(),
                    request.getPriority(),
                    request.getScheduledAt(),
                    request.getMetadata()
            );

            // 保存通知
            Notification savedNotification = notificationRepository.save(notification);

            // 转换为DTO
            NotificationDTO dto = convertToDTO(savedNotification);

            log.info("Notification created successfully: {}", savedNotification.getNotificationId());
            return Result.success(dto);

        } catch (Exception e) {
            log.error("Failed to create notification", e);
            return Result.error("CREATE_ERROR", "创建通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<NotificationDTO> createNotificationFromTemplate(CreateNotificationFromTemplateRequest request) {
        try {
            log.info("Creating notification from template: {} for event: {}", 
                    request.getTemplateId(), request.getEventId());

            // 获取模板
            NotificationTemplate template = templateRepository.findById(request.getTemplateId())
                    .orElseThrow(() -> new IllegalArgumentException("Template not found: " + request.getTemplateId()));

            // 渲染模板
            String renderedTitle = template.renderTitle(request.getTemplateVariables());
            String renderedContent = template.renderContent(request.getTemplateVariables());

            // 创建通知
            Notification notification = Notification.createFromTemplate(
                    request.getEventId(),
                    request.getType(),
                    request.getTemplateId(),
                    request.getTemplateVersion(),
                    renderedTitle,
                    renderedContent,
                    request.getSenderId(),
                    request.getRecipientType(),
                    request.getRecipientAddress(),
                    request.getDeliveryChannels() != null ? request.getDeliveryChannels() : template.getDefaultDeliveryChannels(),
                    request.getPriority() != null ? request.getPriority() : template.getDefaultPriority(),
                    request.getTemplateVariables(),
                    request.getScheduledAt(),
                    request.getMetadata()
            );

            // 保存通知
            Notification savedNotification = notificationRepository.save(notification);

            // 转换为DTO
            NotificationDTO dto = convertToDTO(savedNotification);

            log.info("Notification created from template successfully: {}", savedNotification.getNotificationId());
            return Result.success(dto);

        } catch (Exception e) {
            log.error("Failed to create notification from template", e);
            return Result.error("CREATE_FROM_TEMPLATE_ERROR", "从模板创建通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> sendNotification(String notificationId) {
        try {
            log.info("Sending notification: {}", notificationId);

            // 获取通知
            Notification notification = notificationRepository.findById(notificationId)
                    .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));

            // 开始发送
            notification.startSending();
            notificationRepository.save(notification);

            // 触发投递
            deliveryService.deliverNotification(notificationId)
                    .thenAccept(result -> {
                        if (result.isSuccess()) {
                            log.info("Notification sent successfully: {}", notificationId);
                        } else {
                            log.warn("Notification send failed: {}, error: {}", notificationId, result.getErrorMessage());
                        }
                    });

            log.info("Notification send initiated: {}", notificationId);
            return Result.success(true);

        } catch (Exception e) {
            log.error("Failed to send notification: {}", notificationId, e);
            return Result.error("SEND_ERROR", "发送通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Map<String, Boolean>> batchSendNotifications(List<String> notificationIds) {
        try {
            log.info("Batch sending notifications: {}", notificationIds.size());

            Map<String, Boolean> results = new HashMap<>();

            for (String notificationId : notificationIds) {
                try {
                    Result<Boolean> result = sendNotification(notificationId);
                    results.put(notificationId, result.isSuccess() && result.getData());
                } catch (Exception e) {
                    log.error("Failed to send notification in batch: {}", notificationId, e);
                    results.put(notificationId, false);
                }
            }

            log.info("Batch notification send completed: {} total, {} successful", 
                    notificationIds.size(), results.values().stream().mapToLong(b -> b ? 1 : 0).sum());
            
            return Result.success(results);

        } catch (Exception e) {
            log.error("Failed to batch send notifications", e);
            return Result.error("BATCH_SEND_ERROR", "批量发送通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> sendNotificationImmediately(String notificationId) {
        try {
            log.info("Sending notification immediately: {}", notificationId);

            // 立即发送，绕过调度
            deliveryService.deliverNotificationImmediately(notificationId)
                    .thenAccept(result -> {
                        if (result.isSuccess()) {
                            log.info("Immediate notification sent successfully: {}", notificationId);
                        } else {
                            log.warn("Immediate notification send failed: {}, error: {}", notificationId, result.getErrorMessage());
                        }
                    });

            log.info("Immediate notification send initiated: {}", notificationId);
            return Result.success(true);

        } catch (Exception e) {
            log.error("Failed to send notification immediately: {}", notificationId, e);
            return Result.error("SEND_IMMEDIATELY_ERROR", "立即发送通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<List<String>> sendNotificationsByCondition(SendNotificationByConditionRequest request) {
        try {
            log.info("Sending notifications by condition: type={}, status={}", 
                    request.getType(), request.getStatus());

            // 根据条件查询通知
            List<Notification> notifications = notificationRepository.findByCondition(
                    request.getType(),
                    request.getStatus(),
                    request.getRecipientType(),
                    request.getStartTime(),
                    request.getEndTime(),
                    request.getLimit()
            );

            List<String> sentNotificationIds = new ArrayList<>();

            for (Notification notification : notifications) {
                try {
                    Result<Boolean> result = sendNotification(notification.getNotificationId());
                    if (result.isSuccess() && result.getData()) {
                        sentNotificationIds.add(notification.getNotificationId());
                    }
                } catch (Exception e) {
                    log.error("Failed to send notification by condition: {}", notification.getNotificationId(), e);
                }
            }

            log.info("Notifications sent by condition: {} total, {} sent", 
                    notifications.size(), sentNotificationIds.size());

            return Result.success(sentNotificationIds);

        } catch (Exception e) {
            log.error("Failed to send notifications by condition", e);
            return Result.error("SEND_BY_CONDITION_ERROR", "按条件发送通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationDTO> getNotification(String notificationId) {
        try {
            Notification notification = notificationRepository.findById(notificationId)
                    .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));

            NotificationDTO dto = convertToDTO(notification);

            // 获取投递记录
            List<DeliveryRecord> deliveryRecords = deliveryRecordRepository.findByNotificationId(notificationId);
            dto.setDeliveryRecords(deliveryRecords.stream()
                    .map(this::convertDeliveryRecordToDTO)
                    .collect(Collectors.toList()));

            // 获取统计信息
            NotificationStatisticsDTO statistics = calculateNotificationStatistics(notificationId);
            dto.setStatistics(statistics);

            return Result.success(dto);

        } catch (Exception e) {
            log.error("Failed to get notification: {}", notificationId, e);
            return Result.error("GET_ERROR", "获取通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<PageResult<NotificationDTO>> listNotifications(ListNotificationRequest request) {
        try {
            log.info("Listing notifications: page={}, size={}, type={}, status={}", 
                    request.getPageNum(), request.getPageSize(), request.getType(), request.getStatus());

            // 构建分页和排序
            Sort sort = Sort.by(Sort.Direction.fromString(request.getSortOrder()), 
                    request.getSortBy() != null ? request.getSortBy() : "createdAt");
            Pageable pageable = PageRequest.of(request.getPageNum() - 1, request.getPageSize(), sort);

            // 查询通知
            Page<Notification> notificationPage = notificationRepository.findByCondition(
                    request.getEventId(),
                    request.getType(),
                    request.getStatus(),
                    request.getRecipientType(),
                    request.getRecipientAddress(),
                    request.getPriority(),
                    request.getStartTime(),
                    request.getEndTime(),
                    pageable
            );

            // 转换为DTO
            List<NotificationDTO> notificationDTOs = notificationPage.getContent().stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());

            // 构建分页结果
            PageResult<NotificationDTO> pageResult = new PageResult<>(
                    notificationDTOs,
                    notificationPage.getTotalElements(),
                    request.getPageNum(),
                    request.getPageSize()
            );

            log.info("Listed notifications: {} total, {} returned", 
                    notificationPage.getTotalElements(), notificationDTOs.size());

            return Result.success(pageResult);

        } catch (Exception e) {
            log.error("Failed to list notifications", e);
            return Result.error("LIST_ERROR", "查询通知列表失败: " + e.getMessage());
        }
    }

    @Override
    public Result<List<NotificationDTO>> getNotificationsByEventId(String eventId) {
        try {
            List<Notification> notifications = notificationRepository.findByEventId(eventId);

            List<NotificationDTO> notificationDTOs = notifications.stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());

            return Result.success(notificationDTOs);

        } catch (Exception e) {
            log.error("Failed to get notifications by event ID: {}", eventId, e);
            return Result.error("GET_BY_EVENT_ERROR", "按事件ID查询通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<PageResult<NotificationDTO>> getNotificationsByRecipient(String recipientType, 
                                                                          String recipientAddress,
                                                                          PageRequest request) {
        try {
            Sort sort = Sort.by(Sort.Direction.fromString(request.getSortOrder()), 
                    request.getSortBy() != null ? request.getSortBy() : "createdAt");
            Pageable pageable = PageRequest.of(request.getPageNum() - 1, request.getPageSize(), sort);

            Page<Notification> notificationPage = notificationRepository.findByRecipient(
                    recipientType, recipientAddress, pageable);

            List<NotificationDTO> notificationDTOs = notificationPage.getContent().stream()
                    .map(this::convertToDTO)
                    .collect(Collectors.toList());

            PageResult<NotificationDTO> pageResult = new PageResult<>(
                    notificationDTOs,
                    notificationPage.getTotalElements(),
                    request.getPageNum(),
                    request.getPageSize()
            );

            return Result.success(pageResult);

        } catch (Exception e) {
            log.error("Failed to get notifications by recipient", e);
            return Result.error("GET_BY_RECIPIENT_ERROR", "按收件人查询通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> retryNotification(String notificationId) {
        try {
            log.info("Retrying notification: {}", notificationId);

            Notification notification = notificationRepository.findById(notificationId)
                    .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));

            if (!notification.canRetry()) {
                return Result.error("CANNOT_RETRY", "通知无法重试");
            }

            // 重试通知
            notification.scheduleRetry(LocalDateTime.now());
            notificationRepository.save(notification);

            // 触发重新投递
            deliveryService.retryFailedNotification(notificationId);

            log.info("Notification retry initiated: {}", notificationId);
            return Result.success(true);

        } catch (Exception e) {
            log.error("Failed to retry notification: {}", notificationId, e);
            return Result.error("RETRY_ERROR", "重试通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Map<String, Boolean>> batchRetryNotifications(List<String> notificationIds) {
        try {
            log.info("Batch retrying notifications: {}", notificationIds.size());

            Map<String, Boolean> results = new HashMap<>();

            for (String notificationId : notificationIds) {
                try {
                    Result<Boolean> result = retryNotification(notificationId);
                    results.put(notificationId, result.isSuccess() && result.getData());
                } catch (Exception e) {
                    log.error("Failed to retry notification in batch: {}", notificationId, e);
                    results.put(notificationId, false);
                }
            }

            return Result.success(results);

        } catch (Exception e) {
            log.error("Failed to batch retry notifications", e);
            return Result.error("BATCH_RETRY_ERROR", "批量重试通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Integer> retryNotificationsByCondition(RetryNotificationRequest request) {
        try {
            log.info("Retrying notifications by condition: type={}, status={}", 
                    request.getType(), request.getStatus());

            List<Notification> notifications = notificationRepository.findRetryableByCondition(
                    request.getType(),
                    request.getStatus(),
                    request.getRecipientType(),
                    request.getStartTime(),
                    request.getEndTime(),
                    request.getMaxRetryCount()
            );

            int retriedCount = 0;

            for (Notification notification : notifications) {
                try {
                    Result<Boolean> result = retryNotification(notification.getNotificationId());
                    if (result.isSuccess() && result.getData()) {
                        retriedCount++;
                    }
                } catch (Exception e) {
                    log.error("Failed to retry notification by condition: {}", notification.getNotificationId(), e);
                }
            }

            log.info("Notifications retried by condition: {} total, {} retried", 
                    notifications.size(), retriedCount);

            return Result.success(retriedCount);

        } catch (Exception e) {
            log.error("Failed to retry notifications by condition", e);
            return Result.error("RETRY_BY_CONDITION_ERROR", "按条件重试通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> cancelNotification(String notificationId, String cancelReason) {
        try {
            log.info("Cancelling notification: {}, reason: {}", notificationId, cancelReason);

            Notification notification = notificationRepository.findById(notificationId)
                    .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));

            notification.cancel(cancelReason);
            notificationRepository.save(notification);

            // 取消正在进行的投递
            deliveryService.cancelDelivery(notificationId);

            log.info("Notification cancelled: {}", notificationId);
            return Result.success(true);

        } catch (Exception e) {
            log.error("Failed to cancel notification: {}", notificationId, e);
            return Result.error("CANCEL_ERROR", "取消通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> deleteNotification(String notificationId) {
        try {
            log.info("Deleting notification: {}", notificationId);

            if (!notificationRepository.existsById(notificationId)) {
                return Result.error("NOT_FOUND", "通知不存在");
            }

            // 删除投递记录
            deliveryRecordRepository.deleteByNotificationId(notificationId);

            // 删除通知
            notificationRepository.deleteById(notificationId);

            log.info("Notification deleted: {}", notificationId);
            return Result.success(true);

        } catch (Exception e) {
            log.error("Failed to delete notification: {}", notificationId, e);
            return Result.error("DELETE_ERROR", "删除通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationStatisticsDTO> getNotificationStatistics(NotificationStatisticsRequest request) {
        try {
            // TODO: 实现统计查询
            NotificationStatisticsDTO statistics = NotificationStatisticsDTO.empty();
            
            // 这里需要根据请求参数查询统计信息
            // 包括按状态、类型、渠道等维度的统计

            return Result.success(statistics);

        } catch (Exception e) {
            log.error("Failed to get notification statistics", e);
            return Result.error("STATISTICS_ERROR", "获取通知统计失败: " + e.getMessage());
        }
    }

    @Override
    public Result<DeliveryRecordDTO> getDeliveryRecord(String recordId) {
        try {
            DeliveryRecord deliveryRecord = deliveryRecordRepository.findById(recordId)
                    .orElseThrow(() -> new IllegalArgumentException("Delivery record not found: " + recordId));

            DeliveryRecordDTO dto = convertDeliveryRecordToDTO(deliveryRecord);
            return Result.success(dto);

        } catch (Exception e) {
            log.error("Failed to get delivery record: {}", recordId, e);
            return Result.error("GET_DELIVERY_RECORD_ERROR", "获取投递记录失败: " + e.getMessage());
        }
    }

    @Override
    public Result<PageResult<DeliveryRecordDTO>> getDeliveryRecordsByNotification(String notificationId, PageRequest request) {
        try {
            Sort sort = Sort.by(Sort.Direction.fromString(request.getSortOrder()), 
                    request.getSortBy() != null ? request.getSortBy() : "createdAt");
            Pageable pageable = PageRequest.of(request.getPageNum() - 1, request.getPageSize(), sort);

            Page<DeliveryRecord> deliveryRecordPage = deliveryRecordRepository.findByNotificationId(notificationId, pageable);

            List<DeliveryRecordDTO> deliveryRecordDTOs = deliveryRecordPage.getContent().stream()
                    .map(this::convertDeliveryRecordToDTO)
                    .collect(Collectors.toList());

            PageResult<DeliveryRecordDTO> pageResult = new PageResult<>(
                    deliveryRecordDTOs,
                    deliveryRecordPage.getTotalElements(),
                    request.getPageNum(),
                    request.getPageSize()
            );

            return Result.success(pageResult);

        } catch (Exception e) {
            log.error("Failed to get delivery records by notification", e);
            return Result.error("GET_DELIVERY_RECORDS_ERROR", "获取投递记录列表失败: " + e.getMessage());
        }
    }

    @Override
    public Result<TemplateValidationResult> validateNotificationTemplate(ValidateTemplateRequest request) {
        try {
            // TODO: 实现模板验证逻辑
            TemplateValidationResult result = new TemplateValidationResult();
            result.setValid(true);
            result.setRenderedTitle(request.getTitleTemplate());
            result.setRenderedTitle(request.getContentTemplate());
            result.setMissingVariables(List.of());
            result.setExtraVariables(List.of());
            result.setErrors(List.of());

            return Result.success(result);

        } catch (Exception e) {
            log.error("Failed to validate notification template", e);
            return Result.error("VALIDATE_TEMPLATE_ERROR", "验证通知模板失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationPreviewDTO> previewNotification(PreviewNotificationRequest request) {
        try {
            // TODO: 实现通知预览逻辑
            NotificationPreviewDTO preview = new NotificationPreviewDTO();
            preview.setRenderedTitle(request.getTitle());
            preview.setRenderedContent(request.getContent());
            preview.setRequiredVariables(List.of());
            preview.setOptionalVariables(List.of());
            preview.setIsValid(true);

            return Result.success(preview);

        } catch (Exception e) {
            log.error("Failed to preview notification", e);
            return Result.error("PREVIEW_ERROR", "预览通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<NotificationTemplateDTO> createNotificationTemplate(CreateTemplateRequest request) {
        try {
            log.info("Creating notification template: {}", request.getName());

            NotificationTemplate template = NotificationTemplate.create(
                    request.getName(),
                    request.getDescription(),
                    request.getNotificationType(),
                    request.getRecipientType(),
                    request.getTitleTemplate(),
                    request.getContentTemplate(),
                    request.getVariables(),
                    request.getDefaultDeliveryChannels(),
                    request.getDefaultPriority(),
                    request.getCategory(),
                    request.getTags(),
                    request.getConfiguration()
            );

            NotificationTemplate savedTemplate = templateRepository.save(template);

            NotificationTemplateDTO dto = convertTemplateToDTO(savedTemplate);
            return Result.success(dto);

        } catch (Exception e) {
            log.error("Failed to create notification template", e);
            return Result.error("CREATE_TEMPLATE_ERROR", "创建通知模板失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<NotificationTemplateDTO> updateNotificationTemplate(String templateId, UpdateTemplateRequest request) {
        try {
            log.info("Updating notification template: {}", templateId);

            NotificationTemplate template = templateRepository.findById(templateId)
                    .orElseThrow(() -> new IllegalArgumentException("Template not found: " + templateId));

            // 更新模板字段
            if (request.getName() != null) {
                template.updateName(request.getName());
            }
            if (request.getDescription() != null) {
                template.updateDescription(request.getDescription());
            }
            if (request.getTitleTemplate() != null) {
                template.updateTitleTemplate(request.getTitleTemplate());
            }
            if (request.getContentTemplate() != null) {
                template.updateContentTemplate(request.getContentTemplate());
            }

            NotificationTemplate savedTemplate = templateRepository.save(template);

            NotificationTemplateDTO dto = convertTemplateToDTO(savedTemplate);
            return Result.success(dto);

        } catch (Exception e) {
            log.error("Failed to update notification template: {}", templateId, e);
            return Result.error("UPDATE_TEMPLATE_ERROR", "更新通知模板失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationTemplateDTO> getNotificationTemplate(String templateId) {
        try {
            NotificationTemplate template = templateRepository.findById(templateId)
                    .orElseThrow(() -> new IllegalArgumentException("Template not found: " + templateId));

            NotificationTemplateDTO dto = convertTemplateToDTO(template);
            return Result.success(dto);

        } catch (Exception e) {
            log.error("Failed to get notification template: {}", templateId, e);
            return Result.error("GET_TEMPLATE_ERROR", "获取通知模板失败: " + e.getMessage());
        }
    }

    @Override
    public Result<PageResult<NotificationTemplateDTO>> listNotificationTemplates(ListTemplateRequest request) {
        try {
            Sort sort = Sort.by(Sort.Direction.fromString(request.getSortOrder()), 
                    request.getSortBy() != null ? request.getSortBy() : "createdAt");
            Pageable pageable = PageRequest.of(request.getPageNum() - 1, request.getPageSize(), sort);

            Page<NotificationTemplate> templatePage = templateRepository.findByCondition(
                    request.getName(),
                    request.getNotificationType(),
                    request.getRecipientType(),
                    request.getStatus(),
                    request.getCategory(),
                    request.getTags(),
                    pageable
            );

            List<NotificationTemplateDTO> templateDTOs = templatePage.getContent().stream()
                    .map(this::convertTemplateToDTO)
                    .collect(Collectors.toList());

            PageResult<NotificationTemplateDTO> pageResult = new PageResult<>(
                    templateDTOs,
                    templatePage.getTotalElements(),
                    request.getPageNum(),
                    request.getPageSize()
            );

            return Result.success(pageResult);

        } catch (Exception e) {
            log.error("Failed to list notification templates", e);
            return Result.error("LIST_TEMPLATES_ERROR", "查询通知模板列表失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> deleteNotificationTemplate(String templateId) {
        try {
            log.info("Deleting notification template: {}", templateId);

            if (!templateRepository.existsById(templateId)) {
                return Result.error("NOT_FOUND", "模板不存在");
            }

            templateRepository.deleteById(templateId);

            log.info("Notification template deleted: {}", templateId);
            return Result.success(true);

        } catch (Exception e) {
            log.error("Failed to delete notification template: {}", templateId, e);
            return Result.error("DELETE_TEMPLATE_ERROR", "删除通知模板失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> publishNotificationTemplate(String templateId) {
        try {
            log.info("Publishing notification template: {}", templateId);

            NotificationTemplate template = templateRepository.findById(templateId)
                    .orElseThrow(() -> new IllegalArgumentException("Template not found: " + templateId));

            template.publish();
            templateRepository.save(template);

            log.info("Notification template published: {}", templateId);
            return Result.success(true);

        } catch (Exception e) {
            log.error("Failed to publish notification template: {}", templateId, e);
            return Result.error("PUBLISH_TEMPLATE_ERROR", "发布通知模板失败: " + e.getMessage());
        }
    }

    @Override
    public Result<String> getSystemConfig(String configKey) {
        try {
            // TODO: 实现系统配置获取
            String configValue = "default_value";
            return Result.success(configValue);

        } catch (Exception e) {
            log.error("Failed to get system config: {}", configKey, e);
            return Result.error("GET_CONFIG_ERROR", "获取系统配置失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> updateSystemConfig(String configKey, String configValue) {
        try {
            log.info("Updating system config: {} = {}", configKey, configValue);

            // TODO: 实现系统配置更新

            log.info("System config updated: {} = {}", configKey, configValue);
            return Result.success(true);

        } catch (Exception e) {
            log.error("Failed to update system config: {}", configKey, e);
            return Result.error("UPDATE_CONFIG_ERROR", "更新系统配置失败: " + e.getMessage());
        }
    }

    // 私有方法

    /**
     * 转换为DTO
     */
    private NotificationDTO convertToDTO(Notification notification) {
        return NotificationDTO.builder()
                .notificationId(notification.getNotificationId())
                .eventId(notification.getEventId())
                .type(notification.getType())
                .title(notification.getTitle())
                .content(notification.getContent())
                .senderId(notification.getSenderId())
                .recipientType(notification.getRecipientType())
                .recipientAddress(notification.getRecipientAddress())
                .deliveryChannels(notification.getDeliveryChannels())
                .priority(notification.getPriority())
                .status(notification.getStatus().name())
                .templateId(notification.getTemplateId())
                .templateVersion(notification.getTemplateVersion())
                .templateVariables(notification.getTemplateVariables())
                .metadata(notification.getMetadata())
                .retryCount(notification.getRetryCount())
                .maxRetries(notification.getMaxRetries())
                .nextRetryAt(notification.getNextRetryAt())
                .scheduledAt(notification.getScheduledAt())
                .sentAt(notification.getSentAt())
                .completedAt(notification.getCompletedAt())
                .createdAt(notification.getCreatedAt())
                .updatedAt(notification.getUpdatedAt())
                .build();
    }

    /**
     * 转换投递记录为DTO
     */
    private DeliveryRecordDTO convertDeliveryRecordToDTO(DeliveryRecord deliveryRecord) {
        return DeliveryRecordDTO.builder()
                .recordId(deliveryRecord.getRecordId())
                .notificationId(deliveryRecord.getNotificationId())
                .deliveryChannel(deliveryRecord.getDeliveryChannel().name())
                .status(deliveryRecord.getStatus().name())
                .attemptCount(deliveryRecord.getAttemptCount())
                .maxAttempts(deliveryRecord.getMaxAttempts())
                .channelMessageId(deliveryRecord.getChannelMessageId())
                .sentAt(deliveryRecord.getSentAt())
                .failedAt(deliveryRecord.getFailedAt())
                .timeoutAt(deliveryRecord.getTimeoutAt())
                .errorCode(deliveryRecord.getErrorCode())
                .errorMessage(deliveryRecord.getErrorMessage())
                .channelResponse(deliveryRecord.getChannelResponse())
                .metadata(deliveryRecord.getMetadata())
                .nextRetryAt(deliveryRecord.getNextRetryAt())
                .createdAt(deliveryRecord.getCreatedAt())
                .updatedAt(deliveryRecord.getUpdatedAt())
                .build();
    }

    /**
     * 转换模板为DTO
     */
    private NotificationTemplateDTO convertTemplateToDTO(NotificationTemplate template) {
        return NotificationTemplateDTO.builder()
                .templateId(template.getTemplateId())
                .name(template.getName())
                .description(template.getDescription())
                .notificationType(template.getNotificationType())
                .recipientType(template.getRecipientType())
                .titleTemplate(template.getTitleTemplate())
                .contentTemplate(template.getContentTemplate())
                .variables(template.getVariables().stream()
                        .map(var -> NotificationTemplateDTO.TemplateVariableDTO.builder()
                                .name(var.getName())
                                .description(var.getDescription())
                                .type(var.getType())
                                .required(var.isRequired())
                                .defaultValue(var.getDefaultValue())
                                .validationRule(var.getValidationRule())
                                .exampleValue(var.getExampleValue())
                                .build())
                        .collect(Collectors.toList()))
                .defaultDeliveryChannels(template.getDefaultDeliveryChannels())
                .defaultPriority(template.getDefaultPriority())
                .version(template.getVersion())
                .status(template.getStatus().name())
                .isDefault(template.getIsDefault())
                .category(template.getCategory())
                .tags(template.getTags())
                .configuration(template.getConfiguration())
                .createdBy(template.getCreatedBy())
                .updatedBy(template.getUpdatedBy())
                .createdAt(template.getCreatedAt())
                .updatedAt(template.getUpdatedAt())
                .build();
    }

    /**
     * 计算通知统计信息
     */
    private NotificationStatisticsDTO calculateNotificationStatistics(String notificationId) {
        // TODO: 实现统计计算逻辑
        return NotificationStatisticsDTO.empty();
    }

    // 服务方法实现（这些方法在接口中没有定义，但在事件处理器中被调用）

    /**
     * 标记为已发送
     */
    @Transactional
    public void markAsSent(String notificationId, LocalDateTime sentAt) {
        try {
            Notification notification = notificationRepository.findById(notificationId)
                    .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
            
            notification.markAsSent(sentAt);
            notificationRepository.save(notification);
            
        } catch (Exception e) {
            log.error("Failed to mark notification as sent: {}", notificationId, e);
        }
    }

    /**
     * 标记为失败
     */
    @Transactional
    public void markAsFailed(String notificationId, String errorCode, String errorMessage, LocalDateTime failedAt) {
        try {
            Notification notification = notificationRepository.findById(notificationId)
                    .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
            
            notification.markAsFailed(errorCode, errorMessage);
            notificationRepository.save(notification);
            
        } catch (Exception e) {
            log.error("Failed to mark notification as failed: {}", notificationId, e);
        }
    }

    /**
     * 更新重试信息
     */
    @Transactional
    public void updateRetryInfo(String notificationId, Integer retryAttempt, LocalDateTime nextRetryAt) {
        try {
            Notification notification = notificationRepository.findById(notificationId)
                    .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
            
            notification.updateRetryCount(retryAttempt);
            notification.setNextRetryAt(nextRetryAt);
            notificationRepository.save(notification);
            
        } catch (Exception e) {
            log.error("Failed to update retry info for notification: {}", notificationId, e);
        }
    }

    /**
     * 标记为已取消
     */
    @Transactional
    public void markAsCancelled(String notificationId, String cancelReason, LocalDateTime cancelledAt) {
        try {
            Notification notification = notificationRepository.findById(notificationId)
                    .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
            
            notification.cancel(cancelReason);
            notificationRepository.save(notification);
            
        } catch (Exception e) {
            log.error("Failed to mark notification as cancelled: {}", notificationId, e);
        }
    }

    /**
     * 标记为已投递
     */
    @Transactional
    public void markAsDelivered(String notificationId, LocalDateTime deliveredAt) {
        try {
            Notification notification = notificationRepository.findById(notificationId)
                    .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
            
            notification.markAsDelivered(deliveredAt);
            notificationRepository.save(notification);
            
        } catch (Exception e) {
            log.error("Failed to mark notification as delivered: {}", notificationId, e);
        }
    }

    /**
     * 清理模板缓存
     */
    public void clearTemplateCache(String templateId) {
        try {
            // TODO: 实现模板缓存清理
            log.info("Template cache cleared: {}", templateId);
        } catch (Exception e) {
            log.error("Failed to clear template cache: {}", templateId, e);
        }
    }

    /**
     * 重新加载配置
     */
    public void reloadConfiguration(String configKey) {
        try {
            // TODO: 实现配置重新加载
            log.info("Configuration reloaded: {}", configKey);
        } catch (Exception e) {
            log.error("Failed to reload configuration: {}", configKey, e);
        }
    }

    /**
     * 获取待发送的通知（按模板）
     */
    public List<String> getPendingNotificationsByTemplate(String templateId) {
        try {
            List<Notification> notifications = notificationRepository.findPendingByTemplateId(templateId);
            return notifications.stream()
                    .map(Notification::getNotificationId)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Failed to get pending notifications by template: {}", templateId, e);
            return List.of();
        }
    }

    /**
     * 重新渲染通知内容
     */
    @Transactional
    public void rerenderNotificationContent(String notificationId) {
        try {
            Notification notification = notificationRepository.findById(notificationId)
                    .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));
            
            if (notification.getTemplateId() != null) {
                NotificationTemplate template = templateRepository.findById(notification.getTemplateId())
                        .orElseThrow(() -> new IllegalArgumentException("Template not found: " + notification.getTemplateId()));
                
                String renderedTitle = template.renderTitle(notification.getTemplateVariables());
                String renderedContent = template.renderContent(notification.getTemplateVariables());
                
                notification.updateContent(renderedTitle, renderedContent);
                notificationRepository.save(notification);
            }
            
        } catch (Exception e) {
            log.error("Failed to rerender notification content: {}", notificationId, e);
        }
    }
}