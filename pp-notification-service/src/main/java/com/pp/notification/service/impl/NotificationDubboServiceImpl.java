/**
 * 通知服务Dubbo接口实现
 */

package com.pp.notification.service.impl;

import com.pp.common.dto.PageResult;
import com.pp.common.dto.Result;
import com.pp.common.dto.ResultCode;
import com.pp.notification.api.NotificationDubboService;
import com.pp.notification.dto.DeliveryRecordDto;
import com.pp.notification.dto.NotificationDto;
import com.pp.notification.dto.NotificationTemplateDto;
import com.pp.notification.service.NotificationDeliveryService;
import com.pp.notification.service.NotificationService;
import com.pp.notification.repository.NotificationRepository;
import com.pp.notification.repository.DeliveryRecordRepository;
import com.pp.notification.repository.NotificationTemplateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 通知服务Dubbo接口实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
@DubboService(version = "1.0.0", group = "notification-service")
public class NotificationDubboServiceImpl implements NotificationDubboService {

    private final NotificationService notificationService;
    private final NotificationDeliveryService deliveryService;
    private final NotificationRepository notificationRepository;
    private final DeliveryRecordRepository deliveryRecordRepository;
    private final NotificationTemplateRepository templateRepository;

    // ==================== 通知管理 ====================

    @Override
    @Transactional
    public Result<String> createNotification(NotificationDto.CreateNotificationRequest request) {
        try {
            String notificationId = notificationService.createNotification(request);
            return Result.success(notificationId);
        } catch (Exception e) {
            log.error("Failed to create notification", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "创建通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<String> createNotificationFromTemplate(String templateCode, Map<String, Object> variables,
                                                        NotificationDto.CreateNotificationRequest request) {
        try {
            String notificationId = notificationService.createNotificationFromTemplate(templateCode, variables, request);
            return Result.success(notificationId);
        } catch (Exception e) {
            log.error("Failed to create notification from template: {}", templateCode, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "从模板创建通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Boolean> sendNotification(String notificationId) {
        try {
            boolean result = notificationService.sendNotification(notificationId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to send notification: {}", notificationId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "发送通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Integer> sendBatchNotifications(List<String> notificationIds) {
        try {
            int result = notificationService.sendBatchNotifications(notificationIds);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to send batch notifications", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "批量发送通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Integer> retryFailedNotifications() {
        try {
            int result = notificationService.retryFailedNotifications();
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to retry failed notifications", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "重试失败通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> cancelNotification(String notificationId, String reason) {
        try {
            boolean result = notificationService.cancelNotification(notificationId, reason);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to cancel notification: {}", notificationId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "取消通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationDto.NotificationResponse> getNotification(String notificationId) {
        try {
            NotificationDto.NotificationResponse notification = notificationService.getNotification(notificationId);
            if (notification == null) {
                return Result.error(ResultCode.NOT_FOUND, "通知不存在");
            }
            return Result.success(notification);
        } catch (Exception e) {
            log.error("Failed to get notification: {}", notificationId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "获取通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<PageResult<NotificationDto.NotificationResponse>> queryNotifications(NotificationDto.NotificationQueryRequest request) {
        try {
            PageResult<NotificationDto.NotificationResponse> result = notificationService.queryNotifications(request);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to query notifications", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "查询通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationDto.NotificationStatisticsResponse> getNotificationStatistics(Long merchantId,
                                                                                         LocalDateTime startTime,
                                                                                         LocalDateTime endTime) {
        try {
            NotificationDto.NotificationStatisticsResponse result = notificationService.getNotificationStatistics(merchantId, startTime, endTime);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to get notification statistics", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "获取通知统计失败: " + e.getMessage());
        }
    }

    // ==================== 投递记录管理 ====================

    @Override
    public Result<List<DeliveryRecordDto.DeliveryRecordResponse>> getDeliveryRecords(String notificationId) {
        try {
            List<DeliveryRecordDto.DeliveryRecordResponse> records = notificationService.getDeliveryRecords(notificationId);
            return Result.success(records);
        } catch (Exception e) {
            log.error("Failed to get delivery records: {}", notificationId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "获取投递记录失败: " + e.getMessage());
        }
    }

    @Override
    public Result<DeliveryRecordDto.DeliveryRecordResponse> getDeliveryRecord(String recordId) {
        try {
            DeliveryRecordDto.DeliveryRecordResponse record = notificationService.getDeliveryRecord(recordId);
            if (record == null) {
                return Result.error(ResultCode.NOT_FOUND, "投递记录不存在");
            }
            return Result.success(record);
        } catch (Exception e) {
            log.error("Failed to get delivery record: {}", recordId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "获取投递记录失败: " + e.getMessage());
        }
    }

    @Override
    public Result<PageResult<DeliveryRecordDto.DeliveryRecordResponse>> queryDeliveryRecords(DeliveryRecordDto.DeliveryRecordQueryRequest request) {
        try {
            PageResult<DeliveryRecordDto.DeliveryRecordResponse> result = notificationService.queryDeliveryRecords(request);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to query delivery records", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "查询投递记录失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> retryDelivery(DeliveryRecordDto.RetryDeliveryRequest request) {
        try {
            boolean result = notificationService.retryDelivery(request);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to retry delivery: {}", request.getRecordId(), e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "重试投递失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Integer> batchRetryDeliveries(DeliveryRecordDto.BatchRetryDeliveryRequest request) {
        try {
            int result = notificationService.batchRetryDeliveries(request);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to batch retry deliveries", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "批量重试投递失败: " + e.getMessage());
        }
    }

    @Override
    public Result<DeliveryRecordDto.DeliveryStatisticsResponse> getDeliveryStatistics(String notificationId) {
        try {
            DeliveryRecordDto.DeliveryStatisticsResponse result = deliveryService.getDeliveryStatistics(notificationId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to get delivery statistics: {}", notificationId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "获取投递统计失败: " + e.getMessage());
        }
    }

    // ==================== 通知模板管理 ====================

    @Override
    @Transactional
    public Result<String> createTemplate(NotificationTemplateDto.CreateTemplateRequest request) {
        try {
            String templateId = notificationService.createTemplate(request);
            return Result.success(templateId);
        } catch (Exception e) {
            log.error("Failed to create template", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "创建模板失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> updateTemplate(String templateId, NotificationTemplateDto.UpdateTemplateRequest request) {
        try {
            boolean result = notificationService.updateTemplate(templateId, request);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to update template: {}", templateId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "更新模板失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> deleteTemplate(String templateId) {
        try {
            boolean result = notificationService.deleteTemplate(templateId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to delete template: {}", templateId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "删除模板失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationTemplateDto.TemplateResponse> getTemplate(String templateId) {
        try {
            NotificationTemplateDto.TemplateResponse template = notificationService.getTemplate(templateId);
            if (template == null) {
                return Result.error(ResultCode.NOT_FOUND, "模板不存在");
            }
            return Result.success(template);
        } catch (Exception e) {
            log.error("Failed to get template: {}", templateId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "获取模板失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationTemplateDto.TemplateResponse> getTemplateByCode(String templateCode) {
        try {
            NotificationTemplateDto.TemplateResponse template = notificationService.getTemplateByCode(templateCode);
            if (template == null) {
                return Result.error(ResultCode.NOT_FOUND, "模板不存在");
            }
            return Result.success(template);
        } catch (Exception e) {
            log.error("Failed to get template by code: {}", templateCode, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "获取模板失败: " + e.getMessage());
        }
    }

    @Override
    public Result<PageResult<NotificationTemplateDto.TemplateResponse>> queryTemplates(NotificationTemplateDto.TemplateQueryRequest request) {
        try {
            PageResult<NotificationTemplateDto.TemplateResponse> result = notificationService.queryTemplates(request);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to query templates", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "查询模板失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> activateTemplate(String templateId) {
        try {
            boolean result = notificationService.activateTemplate(templateId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to activate template: {}", templateId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "激活模板失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Boolean> deactivateTemplate(String templateId) {
        try {
            boolean result = notificationService.deactivateTemplate(templateId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to deactivate template: {}", templateId, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "停用模板失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationTemplateDto.RenderTemplateResponse> renderTemplate(NotificationTemplateDto.RenderTemplateRequest request) {
        try {
            NotificationTemplateDto.RenderTemplateResponse result = notificationService.renderTemplate(request);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to render template: {}", request.getTemplateId(), e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "渲染模板失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationTemplateDto.RenderTemplateResponse> previewTemplate(NotificationTemplateDto.PreviewTemplateRequest request) {
        try {
            NotificationTemplateDto.RenderTemplateResponse result = notificationService.previewTemplate(request);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to preview template", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "预览模板失败: " + e.getMessage());
        }
    }

    @Override
    public Result<NotificationTemplateDto.TemplateStatisticsResponse> getTemplateStatistics() {
        try {
            NotificationTemplateDto.TemplateStatisticsResponse result = notificationService.getTemplateStatistics();
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to get template statistics", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "获取模板统计失败: " + e.getMessage());
        }
    }

    // ==================== 通知发送相关 ====================

    @Override
    @Transactional
    public Result<String> sendPaymentNotification(Long merchantId, String recipientAddress,
                                                 NotificationDto.RecipientTypeDto recipientType,
                                                 String paymentId, String amount, String status,
                                                 LocalDateTime timestamp) {
        try {
            String notificationId = notificationService.sendPaymentNotification(
                    merchantId, recipientAddress, recipientType, paymentId, amount, status, timestamp);
            return Result.success(notificationId);
        } catch (Exception e) {
            log.error("Failed to send payment notification", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "发送支付通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<String> sendRefundNotification(Long merchantId, String recipientAddress,
                                               NotificationDto.RecipientTypeDto recipientType,
                                               String refundId, String amount, String reason,
                                               LocalDateTime timestamp) {
        try {
            String notificationId = notificationService.sendRefundNotification(
                    merchantId, recipientAddress, recipientType, refundId, amount, reason, timestamp);
            return Result.success(notificationId);
        } catch (Exception e) {
            log.error("Failed to send refund notification", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "发送退款通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<String> sendAccountChangeNotification(Long merchantId, String recipientAddress,
                                                      NotificationDto.RecipientTypeDto recipientType,
                                                      String changeType, String amount, String balance,
                                                      LocalDateTime timestamp) {
        try {
            String notificationId = notificationService.sendAccountChangeNotification(
                    merchantId, recipientAddress, recipientType, changeType, amount, balance, timestamp);
            return Result.success(notificationId);
        } catch (Exception e) {
            log.error("Failed to send account change notification", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "发送账户变动通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<String> sendSecurityAlertNotification(Long merchantId, String recipientAddress,
                                                      NotificationDto.RecipientTypeDto recipientType,
                                                      String alertType, String description, String level,
                                                      LocalDateTime timestamp) {
        try {
            String notificationId = notificationService.sendSecurityAlertNotification(
                    merchantId, recipientAddress, recipientType, alertType, description, level, timestamp);
            return Result.success(notificationId);
        } catch (Exception e) {
            log.error("Failed to send security alert notification", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "发送安全提醒通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<String> sendPromotionNotification(Long merchantId, String recipientAddress,
                                                  NotificationDto.RecipientTypeDto recipientType,
                                                  String title, String description, String promotionUrl) {
        try {
            String notificationId = notificationService.sendPromotionNotification(
                    merchantId, recipientAddress, recipientType, title, description, promotionUrl);
            return Result.success(notificationId);
        } catch (Exception e) {
            log.error("Failed to send promotion notification", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "发送营销活动通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<String> sendSystemNotification(String recipientAddress,
                                                NotificationDto.RecipientTypeDto recipientType,
                                                String message, String level) {
        try {
            String notificationId = notificationService.sendSystemNotification(
                    recipientAddress, recipientType, message, level);
            return Result.success(notificationId);
        } catch (Exception e) {
            log.error("Failed to send system notification", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "发送系统通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Boolean> sendWebhookNotification(String url, Object payload) {
        try {
            boolean result = notificationService.sendWebhookNotification(url, payload);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to send webhook notification to: {}", url, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "发送Webhook通知失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Boolean> sendVerificationCode(String recipient, String code, String template) {
        try {
            boolean result = notificationService.sendVerificationCode(recipient, code, template);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to send verification code to: {}", recipient, e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "发送验证码失败: " + e.getMessage());
        }
    }

    // ==================== 批量操作 ====================

    @Override
    @Transactional
    public Result<List<String>> batchCreateNotifications(List<NotificationDto.CreateNotificationRequest> requests) {
        try {
            List<String> notificationIds = notificationService.batchCreateNotifications(requests);
            return Result.success(notificationIds);
        } catch (Exception e) {
            log.error("Failed to batch create notifications", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "批量创建通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Integer> sendBulkNotification(Long merchantId, List<String> recipientAddresses,
                                               NotificationDto.RecipientTypeDto recipientType,
                                               String subject, String content,
                                               NotificationDto.NotificationTypeDto notificationType) {
        try {
            int result = notificationService.sendBulkNotification(
                    merchantId, recipientAddresses, recipientType, subject, content, notificationType);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to send bulk notification", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "批量发送通知失败: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public Result<Integer> sendBulkTemplateNotification(Long merchantId, String templateCode,
                                                       List<Map<String, Object>> variablesList,
                                                       List<String> recipientAddresses,
                                                       NotificationDto.RecipientTypeDto recipientType) {
        try {
            int result = notificationService.sendBulkTemplateNotification(
                    merchantId, templateCode, variablesList, recipientAddresses, recipientType);
            return Result.success(result);
        } catch (Exception e) {
            log.error("Failed to send bulk template notification", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "批量发送模板通知失败: " + e.getMessage());
        }
    }

    // ==================== 健康检查和状态 ====================

    @Override
    public Result<Boolean> healthCheck() {
        try {
            // 检查数据库连接
            long notificationCount = notificationRepository.count();
            long templateCount = templateRepository.count();

            boolean healthy = notificationCount >= 0 && templateCount >= 0;
            return Result.success(healthy);
        } catch (Exception e) {
            log.error("Health check failed", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "健康检查失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Map<String, Object>> getServiceStatus() {
        try {
            Map<String, Object> status = new HashMap<>();

            // 数据库状态
            long notificationCount = notificationRepository.count();
            long templateCount = templateRepository.count();
            long deliveryRecordCount = deliveryRecordRepository.count();

            status.put("database_connected", true);
            status.put("notification_count", notificationCount);
            status.put("template_count", templateCount);
            status.put("delivery_record_count", deliveryRecordCount);
            status.put("service_version", "1.0.0");
            status.put("timestamp", LocalDateTime.now());

            return Result.success(status);
        } catch (Exception e) {
            log.error("Failed to get service status", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "获取服务状态失败: " + e.getMessage());
        }
    }

    @Override
    public Result<Map<String, Object>> getQueueStatus() {
        try {
            Map<String, Object> queueStatus = new HashMap<>();

            // TODO: 实现队列状态检查
            // 这里应该检查RocketMQ队列状态
            queueStatus.put("queue_connected", true);
            queueStatus.put("pending_notifications", 0);
            queueStatus.put("processing_notifications", 0);
            queueStatus.put("failed_notifications", 0);
            queueStatus.put("timestamp", LocalDateTime.now());

            return Result.success(queueStatus);
        } catch (Exception e) {
            log.error("Failed to get queue status", e);
            return Result.error(ResultCode.INTERNAL_SERVER_ERROR, "获取队列状态失败: " + e.getMessage());
        }
    }
}