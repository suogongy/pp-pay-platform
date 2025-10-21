/**
 * 通知领域服务
 *
 * 处理通知相关的核心业务逻辑，包括通知创建、状态管理、模板渲染等
 */

package com.pp.notification.service;

import com.pp.notification.domain.Notification;
import com.pp.notification.domain.NotificationTemplate;
import com.pp.notification.dto.NotificationDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 通知领域服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationDomainService {

    private final NotificationService notificationService;
    private final NotificationDeliveryService deliveryService;

    /**
     * 验证通知数据
     */
    public NotificationValidationResult validateNotification(NotificationDTO notificationDTO) {
        try {
            log.debug("Validating notification: {}", notificationDTO.getNotificationId());

            NotificationValidationResult result = new NotificationValidationResult();

            // 基础字段验证
            if (notificationDTO.getEventId() == null || notificationDTO.getEventId().trim().isEmpty()) {
                result.addError("eventId", "事件ID不能为空");
            }

            if (notificationDTO.getType() == null || notificationDTO.getType().trim().isEmpty()) {
                result.addError("type", "通知类型不能为空");
            }

            if (notificationDTO.getRecipientType() == null || notificationDTO.getRecipientType().trim().isEmpty()) {
                result.addError("recipientType", "收件人类型不能为空");
            }

            if (notificationDTO.getRecipientAddress() == null || notificationDTO.getRecipientAddress().trim().isEmpty()) {
                result.addError("recipientAddress", "收件人地址不能为空");
            }

            // 验证投递渠道
            if (notificationDTO.getDeliveryChannels() == null || notificationDTO.getDeliveryChannels().isEmpty()) {
                result.addError("deliveryChannels", "投递渠道不能为空");
            } else {
                for (String channel : notificationDTO.getDeliveryChannels()) {
                    if (!isValidDeliveryChannel(channel)) {
                        result.addError("deliveryChannels", "无效的投递渠道: " + channel);
                    }
                }
            }

            // 验证优先级
            if (notificationDTO.getPriority() != null && !isValidPriority(notificationDTO.getPriority())) {
                result.addError("priority", "无效的优先级: " + notificationDTO.getPriority());
            }

            // 验证收件人地址格式
            if (!isValidRecipientAddress(notificationDTO.getRecipientType(), notificationDTO.getRecipientAddress())) {
                result.addError("recipientAddress", "收件人地址格式不正确");
            }

            // 验证模板变量（如果有模板）
            if (notificationDTO.getTemplateId() != null) {
                validateTemplateVariables(notificationDTO, result);
            }

            // 验证计划发送时间
            if (notificationDTO.getScheduledAt() != null && notificationDTO.getScheduledAt().isBefore(LocalDateTime.now())) {
                result.addError("scheduledAt", "计划发送时间不能早于当前时间");
            }

            result.setValid(result.getErrors().isEmpty());
            return result;

        } catch (Exception e) {
            log.error("Failed to validate notification", e);
            NotificationValidationResult result = new NotificationValidationResult();
            result.setValid(false);
            result.addError("validation", "验证过程中发生错误: " + e.getMessage());
            return result;
        }
    }

    /**
     * 渲染通知模板
     */
    public TemplateRenderResult renderTemplate(NotificationTemplate template, Map<String, Object> variables) {
        try {
            log.debug("Rendering template: {}", template.getTemplateId());

            TemplateRenderResult result = new TemplateRenderResult();

            // 验证模板状态
            if (!template.isActive()) {
                result.addError("template", "模板未激活");
                result.setSuccess(false);
                return result;
            }

            // 验证必需变量
            List<String> missingVariables = template.getRequiredVariables().stream()
                    .filter(var -> variables == null || !variables.containsKey(var) || 
                                   variables.get(var) == null || variables.get(var).toString().trim().isEmpty())
                    .toList();

            if (!missingVariables.isEmpty()) {
                result.addError("variables", "缺少必需的模板变量: " + String.join(", ", missingVariables));
                result.setSuccess(false);
                return result;
            }

            // 渲染标题
            String renderedTitle = renderTemplateContent(template.getTitleTemplate(), variables);
            if (renderedTitle == null) {
                result.addError("titleTemplate", "标题模板渲染失败");
                result.setSuccess(false);
                return result;
            }

            // 渲染内容
            String renderedContent = renderTemplateContent(template.getContentTemplate(), variables);
            if (renderedContent == null) {
                result.addError("contentTemplate", "内容模板渲染失败");
                result.setSuccess(false);
                return result;
            }

            result.setRenderedTitle(renderedTitle);
            result.setRenderedContent(renderedContent);
            result.setSuccess(true);
            result.setUsedVariables(variables.keySet().toList());

            log.debug("Template rendered successfully: {}", template.getTemplateId());
            return result;

        } catch (Exception e) {
            log.error("Failed to render template: {}", template.getTemplateId(), e);
            TemplateRenderResult result = new TemplateRenderResult();
            result.setSuccess(false);
            result.addError("rendering", "模板渲染失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 计算通知优先级排序
     */
    public int calculateNotificationPriority(NotificationDTO notification) {
        try {
            String priority = notification.getPriority();
            if (priority == null) {
                priority = "NORMAL";
            }

            return switch (priority.toUpperCase()) {
                case "URGENT" -> 1;
                case "HIGH" -> 2;
                case "NORMAL" -> 3;
                case "LOW" -> 4;
                default -> 5;
            };

        } catch (Exception e) {
            log.error("Failed to calculate notification priority", e);
            return 5; // 默认最低优先级
        }
    }

    /**
     * 确定投递渠道策略
     */
    public DeliveryChannelStrategy determineDeliveryStrategy(NotificationDTO notification) {
        try {
            log.debug("Determining delivery strategy for notification: {}", notification.getNotificationId());

            DeliveryChannelStrategy strategy = new DeliveryChannelStrategy();

            // 根据收件人类型确定主要渠道
            String recipientType = notification.getRecipientType();
            List<String> primaryChannels = getPrimaryChannelsForRecipientType(recipientType);

            // 根据优先级调整渠道
            String priority = notification.getPriority();
            if ("URGENT".equals(priority) || "HIGH".equals(priority)) {
                // 高优先级通知使用更多渠道
                primaryChannels.addAll(getBackupChannelsForRecipientType(recipientType));
            }

            // 根据通知类型调整渠道
            String notificationType = notification.getType();
            primaryChannels = adjustChannelsByNotificationType(primaryChannels, notificationType);

            // 过滤无效渠道
            List<String> validChannels = primaryChannels.stream()
                    .filter(this::isValidDeliveryChannel)
                    .distinct()
                    .toList();

            strategy.setPrimaryChannels(validChannels);
            strategy.setRetryStrategy(determineRetryStrategy(priority));
            strategy.setTimeout(calculateTimeout(priority));

            log.debug("Delivery strategy determined: {}", strategy);
            return strategy;

        } catch (Exception e) {
            log.error("Failed to determine delivery strategy", e);
            return getDefaultDeliveryStrategy();
        }
    }

    /**
     * 检查通知是否可以发送
     */
    public boolean canSendNotification(NotificationDTO notification) {
        try {
            // 检查基本状态
            if (!"PENDING".equals(notification.getStatus())) {
                log.warn("Notification not in PENDING status: {}", notification.getStatus());
                return false;
            }

            // 检查计划发送时间
            if (notification.getScheduledAt() != null && notification.getScheduledAt().isAfter(LocalDateTime.now())) {
                log.debug("Notification scheduled for future: {}", notification.getScheduledAt());
                return false;
            }

            // 检查是否超过最大重试次数
            if (notification.getRetryCount() != null && notification.getMaxRetries() != null &&
                notification.getRetryCount() >= notification.getMaxRetries()) {
                log.warn("Notification exceeded max retry count: {}/{}", 
                        notification.getRetryCount(), notification.getMaxRetries());
                return false;
            }

            // 验证通知数据
            NotificationValidationResult validationResult = validateNotification(notification);
            if (!validationResult.isValid()) {
                log.warn("Notification validation failed: {}", validationResult.getErrors());
                return false;
            }

            return true;

        } catch (Exception e) {
            log.error("Failed to check if notification can be sent", e);
            return false;
        }
    }

    /**
     * 准备通知发送
     */
    @Transactional
    public SendNotificationResult prepareNotificationForSending(NotificationDTO notification) {
        try {
            log.info("Preparing notification for sending: {}", notification.getNotificationId());

            SendNotificationResult result = new SendNotificationResult();

            // 验证通知
            NotificationValidationResult validationResult = validateNotification(notification);
            if (!validationResult.isValid()) {
                result.setSuccess(false);
                result.setErrorMessage("通知验证失败: " + String.join(", ", validationResult.getErrors().values()));
                return result;
            }

            // 确定投递策略
            DeliveryChannelStrategy strategy = determineDeliveryStrategy(notification);
            result.setDeliveryStrategy(strategy);

            // 如果有模板，渲染模板
            if (notification.getTemplateId() != null) {
                // 这里应该从repository获取模板
                // NotificationTemplate template = templateRepository.findById(notification.getTemplateId());
                // TemplateRenderResult renderResult = renderTemplate(template, notification.getTemplateVariables());
                // if (!renderResult.isSuccess()) {
                //     result.setSuccess(false);
                //     result.setErrorMessage("模板渲染失败: " + String.join(", ", renderResult.getErrors()));
                //     return result;
                // }
                // notification.setTitle(renderResult.getRenderedTitle());
                // notification.setContent(renderResult.getRenderedContent());
            }

            // 更新通知状态为发送中
            notification.setStatus("SENDING");
            notification.setSentAt(LocalDateTime.now());

            result.setSuccess(true);
            result.setPreparedAt(LocalDateTime.now());

            log.info("Notification prepared for sending successfully: {}", notification.getNotificationId());
            return result;

        } catch (Exception e) {
            log.error("Failed to prepare notification for sending", e);
            SendNotificationResult result = new SendNotificationResult();
            result.setSuccess(false);
            result.setErrorMessage("准备发送失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 处理通知发送结果
     */
    @Transactional
    public void processNotificationSendResult(String notificationId, NotificationSendResult sendResult) {
        try {
            log.info("Processing notification send result: {}, success: {}", 
                    notificationId, sendResult.isSuccess());

            if (sendResult.isSuccess()) {
                // 发送成功，更新状态为已发送
                // notificationService.markAsSent(notificationId, LocalDateTime.now());
                
                // 触发投递流程
                deliveryService.deliverNotification(notificationId);
            } else {
                // 发送失败，更新状态为失败
                // notificationService.markAsFailed(notificationId, "SEND_FAILED", sendResult.getErrorMessage(), LocalDateTime.now());
                
                // 检查是否需要重试
                if (sendResult.isRetryable()) {
                    scheduleRetry(notificationId);
                }
            }

        } catch (Exception e) {
            log.error("Failed to process notification send result: {}", notificationId, e);
        }
    }

    /**
     * 计算下次重试时间
     */
    public LocalDateTime calculateNextRetryTime(String notificationId, int currentRetryCount) {
        try {
            // 指数退避算法：2^n * 基础延迟时间
            long baseDelayMinutes = 5; // 基础延迟5分钟
            long maxDelayMinutes = 60; // 最大延迟60分钟
            
            long delayMinutes = Math.min(baseDelayMinutes * (1L << currentRetryCount), maxDelayMinutes);
            
            // 添加随机抖动，避免雷群效应
            long jitter = (long) (Math.random() * delayMinutes * 0.1); // 10%的抖动
            
            LocalDateTime nextRetryTime = LocalDateTime.now().plusMinutes(delayMinutes + jitter);
            
            log.debug("Calculated next retry time for notification {}: {} (attempt: {})", 
                    notificationId, nextRetryTime, currentRetryCount + 1);
            
            return nextRetryTime;
            
        } catch (Exception e) {
            log.error("Failed to calculate next retry time for notification: {}", notificationId, e);
            return LocalDateTime.now().plusMinutes(10); // 默认10分钟后重试
        }
    }

    // 私有辅助方法

    /**
     * 渲染模板内容
     */
    private String renderTemplateContent(String template, Map<String, Object> variables) {
        if (template == null) {
            return null;
        }

        if (variables == null || variables.isEmpty()) {
            return template;
        }

        try {
            String result = template;
            Pattern pattern = Pattern.compile("\\{\\{(\\w+)\\}\\}");
            Matcher matcher = pattern.matcher(result);

            while (matcher.find()) {
                String variableName = matcher.group(1);
                Object variableValue = variables.get(variableName);
                String replacement = variableValue != null ? variableValue.toString() : "";
                result = result.replace(matcher.group(), replacement);
            }

            return result;

        } catch (Exception e) {
            log.error("Failed to render template content", e);
            return null;
        }
    }

    /**
     * 验证投递渠道
     */
    private boolean isValidDeliveryChannel(String channel) {
        return List.of("EMAIL", "SMS", "WEBHOOK", "DINGTALK", "WECHAT", "PUSH").contains(channel.toUpperCase());
    }

    /**
     * 验证优先级
     */
    private boolean isValidPriority(String priority) {
        return List.of("LOW", "NORMAL", "HIGH", "URGENT").contains(priority.toUpperCase());
    }

    /**
     * 验证收件人地址格式
     */
    private boolean isValidRecipientAddress(String recipientType, String recipientAddress) {
        return switch (recipientType.toUpperCase()) {
            case "EMAIL" -> isValidEmail(recipientAddress);
            case "PHONE", "SMS" -> isValidPhoneNumber(recipientAddress);
            case "WEBHOOK" -> isValidUrl(recipientAddress);
            case "USER" -> isValidUserId(recipientAddress);
            case "ADMIN" -> isValidAdminAddress(recipientAddress);
            default -> true; // 其他类型暂时不验证
        };
    }

    /**
     * 验证邮箱格式
     */
    private boolean isValidEmail(String email) {
        return email != null && email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }

    /**
     * 验证手机号格式
     */
    private boolean isValidPhoneNumber(String phone) {
        return phone != null && phone.matches("^1[3-9]\\d{9}$");
    }

    /**
     * 验证URL格式
     */
    private boolean isValidUrl(String url) {
        return url != null && url.matches("^https?://.*");
    }

    /**
     * 验证用户ID格式
     */
    private boolean isValidUserId(String userId) {
        return userId != null && !userId.trim().isEmpty();
    }

    /**
     * 验证管理员地址格式
     */
    private boolean isValidAdminAddress(String address) {
        return address != null && !address.trim().isEmpty();
    }

    /**
     * 验证模板变量
     */
    private void validateTemplateVariables(NotificationDTO notificationDTO, NotificationValidationResult result) {
        // TODO: 从repository获取模板并验证变量
        // NotificationTemplate template = templateRepository.findById(notificationDTO.getTemplateId());
        // if (template != null) {
        //     boolean isValid = template.validateVariables(notificationDTO.getTemplateVariables());
        //     if (!isValid) {
        //         result.addError("templateVariables", "模板变量验证失败");
        //     }
        // }
    }

    /**
     * 获取收件人类型的主要渠道
     */
    private List<String> getPrimaryChannelsForRecipientType(String recipientType) {
        return switch (recipientType.toUpperCase()) {
            case "EMAIL" -> List.of("EMAIL");
            case "PHONE", "SMS" -> List.of("SMS");
            case "WEBHOOK" -> List.of("WEBHOOK");
            case "USER" -> List.of("EMAIL", "PUSH");
            case "ADMIN" -> List.of("EMAIL", "DINGTALK");
            default -> List.of("EMAIL");
        };
    }

    /**
     * 获取收件人类型的备用渠道
     */
    private List<String> getBackupChannelsForRecipientType(String recipientType) {
        return switch (recipientType.toUpperCase()) {
            case "EMAIL" -> List.of("SMS");
            case "PHONE", "SMS" -> List.of("EMAIL");
            case "USER" -> List.of("SMS", "WECHAT");
            case "ADMIN" -> List.of("WECHAT", "EMAIL");
            default -> List.of("SMS");
        };
    }

    /**
     * 根据通知类型调整渠道
     */
    private List<String> adjustChannelsByNotificationType(List<String> channels, String notificationType) {
        // 根据不同的通知类型调整渠道策略
        return switch (notificationType.toUpperCase()) {
            case "SYSTEM_ALERT" -> channels.stream().filter(c -> !"PUSH".equals(c)).toList();
            case "MARKETING" -> channels.stream().filter(c -> List.of("EMAIL", "SMS").contains(c)).toList();
            case "SECURITY" -> List.of("EMAIL", "SMS", "DINGTALK"); // 安全通知使用多渠道
            default -> channels;
        };
    }

    /**
     * 确定重试策略
     */
    private RetryStrategy determineRetryStrategy(String priority) {
        int maxRetries = switch (priority.toUpperCase()) {
            case "URGENT" -> 5;
            case "HIGH" -> 3;
            case "NORMAL" -> 2;
            case "LOW" -> 1;
            default -> 2;
        };

        return new RetryStrategy(maxRetries, true); // 使用指数退避
    }

    /**
     * 计算超时时间
     */
    private long calculateTimeout(String priority) {
        return switch (priority.toUpperCase()) {
            case "URGENT" -> 30000; // 30秒
            case "HIGH" -> 60000;   // 1分钟
            case "NORMAL" -> 120000; // 2分钟
            case "LOW" -> 300000;   // 5分钟
            default -> 120000;
        };
    }

    /**
     * 获取默认投递策略
     */
    private DeliveryChannelStrategy getDefaultDeliveryStrategy() {
        DeliveryChannelStrategy strategy = new DeliveryChannelStrategy();
        strategy.setPrimaryChannels(List.of("EMAIL"));
        strategy.setRetryStrategy(new RetryStrategy(2, true));
        strategy.setTimeout(120000L);
        return strategy;
    }

    /**
     * 安排重试
     */
    private void scheduleRetry(String notificationId) {
        try {
            // TODO: 实现重试调度逻辑
            log.info("Retry scheduled for notification: {}", notificationId);
        } catch (Exception e) {
            log.error("Failed to schedule retry for notification: {}", notificationId, e);
        }
    }

    // 内部类定义

    /**
     * 通知验证结果
     */
    public static class NotificationValidationResult {
        private boolean valid = true;
        private Map<String, String> errors = new HashMap<>();

        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }
        public Map<String, String> getErrors() { return errors; }
        public void addError(String field, String message) { 
            this.valid = false;
            errors.put(field, message); 
        }
    }

    /**
     * 模板渲染结果
     */
    public static class TemplateRenderResult {
        private boolean success = true;
        private String renderedTitle;
        private String renderedContent;
        private List<String> usedVariables;
        private Map<String, String> errors = new HashMap<>();

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getRenderedTitle() { return renderedTitle; }
        public void setRenderedTitle(String renderedTitle) { this.renderedTitle = renderedTitle; }
        public String getRenderedContent() { return renderedContent; }
        public void setRenderedContent(String renderedContent) { this.renderedContent = renderedContent; }
        public List<String> getUsedVariables() { return usedVariables; }
        public void setUsedVariables(List<String> usedVariables) { this.usedVariables = usedVariables; }
        public Map<String, String> getErrors() { return errors; }
        public void addError(String field, String message) { 
            this.success = false;
            errors.put(field, message); 
        }
    }

    /**
     * 投递渠道策略
     */
    public static class DeliveryChannelStrategy {
        private List<String> primaryChannels;
        private RetryStrategy retryStrategy;
        private long timeout;

        public List<String> getPrimaryChannels() { return primaryChannels; }
        public void setPrimaryChannels(List<String> primaryChannels) { this.primaryChannels = primaryChannels; }
        public RetryStrategy getRetryStrategy() { return retryStrategy; }
        public void setRetryStrategy(RetryStrategy retryStrategy) { this.retryStrategy = retryStrategy; }
        public long getTimeout() { return timeout; }
        public void setTimeout(long timeout) { this.timeout = timeout; }

        @Override
        public String toString() {
            return "DeliveryChannelStrategy{" +
                    "primaryChannels=" + primaryChannels +
                    ", retryStrategy=" + retryStrategy +
                    ", timeout=" + timeout +
                    '}';
        }
    }

    /**
     * 重试策略
     */
    public static class RetryStrategy {
        private int maxRetries;
        private boolean exponentialBackoff;

        public RetryStrategy(int maxRetries, boolean exponentialBackoff) {
            this.maxRetries = maxRetries;
            this.exponentialBackoff = exponentialBackoff;
        }

        public int getMaxRetries() { return maxRetries; }
        public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
        public boolean isExponentialBackoff() { return exponentialBackoff; }
        public void setExponentialBackoff(boolean exponentialBackoff) { this.exponentialBackoff = exponentialBackoff; }

        @Override
        public String toString() {
            return "RetryStrategy{" +
                    "maxRetries=" + maxRetries +
                    ", exponentialBackoff=" + exponentialBackoff +
                    '}';
        }
    }

    /**
     * 发送通知结果
     */
    public static class SendNotificationResult {
        private boolean success;
        private String errorMessage;
        private DeliveryChannelStrategy deliveryStrategy;
        private LocalDateTime preparedAt;

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public DeliveryChannelStrategy getDeliveryStrategy() { return deliveryStrategy; }
        public void setDeliveryStrategy(DeliveryChannelStrategy deliveryStrategy) { this.deliveryStrategy = deliveryStrategy; }
        public LocalDateTime getPreparedAt() { return preparedAt; }
        public void setPreparedAt(LocalDateTime preparedAt) { this.preparedAt = preparedAt; }
    }

    /**
     * 通知发送结果
     */
    public static class NotificationSendResult {
        private boolean success;
        private String errorMessage;
        private boolean retryable;

        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public boolean isRetryable() { return retryable; }
        public void setRetryable(boolean retryable) { this.retryable = retryable; }
    }
}