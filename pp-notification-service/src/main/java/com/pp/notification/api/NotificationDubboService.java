/**
 * 通知服务Dubbo接口
 *
 * 提供通知相关的远程服务调用接口
 */

package com.pp.notification.api;

import com.pp.common.dto.PageResult;
import com.pp.common.dto.Result;
import com.pp.notification.dto.DeliveryRecordDto;
import com.pp.notification.dto.NotificationDto;
import com.pp.notification.dto.NotificationTemplateDto;
import org.apache.dubbo.config.annotation.DubboService;

import java.util.List;

/**
 * 通知服务Dubbo接口
 */
@DubboService(version = "1.0.0", group = "notification-service")
public interface NotificationDubboService {

    // ==================== 通知管理 ====================

    /**
     * 创建通知
     */
    Result<String> createNotification(NotificationDto.CreateNotificationRequest request);

    /**
     * 根据模板创建通知
     */
    Result<String> createNotificationFromTemplate(String templateCode, java.util.Map<String, Object> variables,
                                                  NotificationDto.CreateNotificationRequest request);

    /**
     * 发送通知
     */
    Result<Boolean> sendNotification(String notificationId);

    /**
     * 批量发送通知
     */
    Result<Integer> sendBatchNotifications(List<String> notificationIds);

    /**
     * 重试失败的通知
     */
    Result<Integer> retryFailedNotifications();

    /**
     * 取消通知
     */
    Result<Boolean> cancelNotification(String notificationId, String reason);

    /**
     * 获取通知详情
     */
    Result<NotificationDto.NotificationResponse> getNotification(String notificationId);

    /**
     * 查询通知列表
     */
    Result<PageResult<NotificationDto.NotificationResponse>> queryNotifications(NotificationDto.NotificationQueryRequest request);

    /**
     * 获取通知统计信息
     */
    Result<NotificationDto.NotificationStatisticsResponse> getNotificationStatistics(Long merchantId,
                                                                                   java.time.LocalDateTime startTime,
                                                                                   java.time.LocalDateTime endTime);

    // ==================== 投递记录管理 ====================

    /**
     * 获取通知的投递记录
     */
    Result<List<DeliveryRecordDto.DeliveryRecordResponse>> getDeliveryRecords(String notificationId);

    /**
     * 获取投递记录详情
     */
    Result<DeliveryRecordDto.DeliveryRecordResponse> getDeliveryRecord(String recordId);

    /**
     * 查询投递记录
     */
    Result<PageResult<DeliveryRecordDto.DeliveryRecordResponse>> queryDeliveryRecords(DeliveryRecordDto.DeliveryRecordQueryRequest request);

    /**
     * 重试投递
     */
    Result<Boolean> retryDelivery(DeliveryRecordDto.RetryDeliveryRequest request);

    /**
     * 批量重试投递
     */
    Result<Integer> batchRetryDeliveries(DeliveryRecordDto.BatchRetryDeliveryRequest request);

    /**
     * 获取投递统计信息
     */
    Result<DeliveryRecordDto.DeliveryStatisticsResponse> getDeliveryStatistics(String notificationId);

    // ==================== 通知模板管理 ====================

    /**
     * 创建通知模板
     */
    Result<String> createTemplate(NotificationTemplateDto.CreateTemplateRequest request);

    /**
     * 更新通知模板
     */
    Result<Boolean> updateTemplate(String templateId, NotificationTemplateDto.UpdateTemplateRequest request);

    /**
     * 删除通知模板
     */
    Result<Boolean> deleteTemplate(String templateId);

    /**
     * 获取模板详情
     */
    Result<NotificationTemplateDto.TemplateResponse> getTemplate(String templateId);

    /**
     * 根据模板代码获取模板
     */
    Result<NotificationTemplateDto.TemplateResponse> getTemplateByCode(String templateCode);

    /**
     * 查询模板列表
     */
    Result<PageResult<NotificationTemplateDto.TemplateResponse>> queryTemplates(NotificationTemplateDto.TemplateQueryRequest request);

    /**
     * 激活模板
     */
    Result<Boolean> activateTemplate(String templateId);

    /**
     * 停用模板
     */
    Result<Boolean> deactivateTemplate(String templateId);

    /**
     * 渲染模板
     */
    Result<NotificationTemplateDto.RenderTemplateResponse> renderTemplate(NotificationTemplateDto.RenderTemplateRequest request);

    /**
     * 预览模板
     */
    Result<NotificationTemplateDto.RenderTemplateResponse> previewTemplate(NotificationTemplateDto.PreviewTemplateRequest request);

    /**
     * 获取模板统计信息
     */
    Result<NotificationTemplateDto.TemplateStatisticsResponse> getTemplateStatistics();

    // ==================== 通知发送相关 ====================

    /**
     * 发送支付结果通知
     */
    Result<String> sendPaymentNotification(Long merchantId, String recipientAddress,
                                           NotificationDto.RecipientTypeDto recipientType,
                                           String paymentId, String amount, String status,
                                           java.time.LocalDateTime timestamp);

    /**
     * 发送退款通知
     */
    Result<String> sendRefundNotification(Long merchantId, String recipientAddress,
                                         NotificationDto.RecipientTypeDto recipientType,
                                         String refundId, String amount, String reason,
                                         java.time.LocalDateTime timestamp);

    /**
     * 发送账户变动通知
     */
    Result<String> sendAccountChangeNotification(Long merchantId, String recipientAddress,
                                                NotificationDto.RecipientTypeDto recipientType,
                                                String changeType, String amount, String balance,
                                                java.time.LocalDateTime timestamp);

    /**
     * 发送安全提醒通知
     */
    Result<String> sendSecurityAlertNotification(Long merchantId, String recipientAddress,
                                                NotificationDto.RecipientTypeDto recipientType,
                                                String alertType, String description, String level,
                                                java.time.LocalDateTime timestamp);

    /**
     * 发送营销活动通知
     */
    Result<String> sendPromotionNotification(Long merchantId, String recipientAddress,
                                            NotificationDto.RecipientTypeDto recipientType,
                                            String title, String description, String promotionUrl);

    /**
     * 发送系统通知
     */
    Result<String> sendSystemNotification(String recipientAddress,
                                         NotificationDto.RecipientTypeDto recipientType,
                                         String message, String level);

    /**
     * 发送Webhook通知
     */
    Result<Boolean> sendWebhookNotification(String url, Object payload);

    /**
     * 发送短信验证码
     */
    Result<Boolean> sendVerificationCode(String recipient, String code, String template);

    // ==================== 批量操作 ====================

    /**
     * 批量创建通知
     */
    Result<List<String>> batchCreateNotifications(List<NotificationDto.CreateNotificationRequest> requests);

    /**
     * 批量发送相同内容通知
     */
    Result<Integer> sendBulkNotification(Long merchantId, List<String> recipientAddresses,
                                         NotificationDto.RecipientTypeDto recipientType,
                                         String subject, String content,
                                         NotificationDto.NotificationTypeDto notificationType);

    /**
     * 批量发送模板通知
     */
    Result<Integer> sendBulkTemplateNotification(Long merchantId, String templateCode,
                                                List<java.util.Map<String, Object>> variablesList,
                                                List<String> recipientAddresses,
                                                NotificationDto.RecipientTypeDto recipientType);

    // ==================== 健康检查和状态 ====================

    /**
     * 检查服务健康状态
     */
    Result<Boolean> healthCheck();

    /**
     * 获取服务状态信息
     */
    Result<java.util.Map<String, Object>> getServiceStatus();

    /**
     * 获取队列状态信息
     */
    Result<java.util.Map<String, Object>> getQueueStatus();
}