/**
 * Webhook投递服务
 *
 * 负责通过HTTP Webhook渠道发送通知，支持重试机制和签名验证
 */

package com.pp.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pp.notification.domain.DeliveryRecord;
import com.pp.notification.domain.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * Webhook投递服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookDeliveryService {

    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    @Value("${notification.webhook.timeout:30000}")
    private long webhookTimeout;

    @Value("${notification.webhook.max-retries:3}")
    private int maxRetries;

    @Value("${notification.webhook.retry-delay:5000}")
    private long retryDelay;

    @Value("${notification.webhook.secret-key:pp-webhook-secret}")
    private String webhookSecretKey;

    /**
     * 发送Webhook通知
     */
    public CompletableFuture<DeliveryResult> sendWebhook(Notification notification, DeliveryRecord deliveryRecord) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Sending webhook to URL: {}, type: {}",
                        notification.getRecipientAddress(), notification.getType());

                // 构建Webhook负载
                Map<String, Object> payload = buildWebhookPayload(notification);

                // 生成签名
                String signature = generateSignature(payload, webhookSecretKey);

                // 发送Webhook
                WebhookResponse response = sendHttpRequest(
                        notification.getRecipientAddress(),
                        payload,
                        signature,
                        deliveryRecord.getAttemptCount() + 1
                );

                // 处理响应
                return processWebhookResponse(response, notification, deliveryRecord);

            } catch (Exception e) {
                log.error("Failed to send webhook to: {}", notification.getRecipientAddress(), e);
                return DeliveryResult.failure("WEBHOOK_SEND_ERROR",
                        "Webhook发送失败: " + e.getMessage());
            }
        }).orTimeout(webhookTimeout, TimeUnit.MILLISECONDS);
    }

    /**
     * 构建Webhook负载
     */
    private Map<String, Object> buildWebhookPayload(Notification notification) {
        Map<String, Object> payload = new HashMap<>();
        
        // 基础信息
        payload.put("notificationId", notification.getNotificationId());
        payload.put("eventId", notification.getEventId());
        payload.put("type", notification.getType());
        payload.put("title", notification.getTitle());
        payload.put("content", notification.getContent());
        payload.put("priority", notification.getPriority());
        payload.put("recipientType", notification.getRecipientType());
        payload.put("recipientAddress", notification.getRecipientAddress());
        
        // 时间戳
        payload.put("timestamp", System.currentTimeMillis());
        payload.put("createdAt", notification.getCreatedAt());
        payload.put("sentAt", notification.getSentAt());
        
        // 扩展数据
        if (notification.getMetadata() != null && !notification.getMetadata().isEmpty()) {
            payload.put("metadata", notification.getMetadata());
        }
        
        // 模板信息
        if (notification.getTemplateId() != null) {
            payload.put("templateId", notification.getTemplateId());
            payload.put("templateVersion", notification.getTemplateVersion());
        }
        
        // 重试信息
        payload.put("retryCount", notification.getRetryCount());
        payload.put("maxRetries", notification.getMaxRetries());
        
        log.debug("Built webhook payload: {}", payload);
        return payload;
    }

    /**
     * 生成签名
     */
    private String generateSignature(Map<String, Object> payload, String secretKey) {
        try {
            // 将负载转换为JSON字符串
            String jsonPayload = objectMapper.writeValueAsString(payload);
            
            // 使用HMAC-SHA256生成签名
            Mac sha256Hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(
                secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            sha256Hmac.init(secretKeySpec);
            
            byte[] signedBytes = sha256Hmac.doFinal(jsonPayload.getBytes(StandardCharsets.UTF_8));
            String signature = Base64.getEncoder().encodeToString(signedBytes);
            
            log.debug("Generated webhook signature: {}", signature);
            return signature;
            
        } catch (NoSuchAlgorithmException | InvalidKeyException | com.fasterxml.jackson.core.JsonProcessingException e) {
            log.error("Failed to generate webhook signature", e);
            throw new RuntimeException("签名生成失败", e);
        }
    }

    /**
     * 发送HTTP请求
     */
    private WebhookResponse sendHttpRequest(String url, Map<String, Object> payload, String signature, int attempt) {
        try {
            log.info("Sending webhook request (attempt {}) to: {}", attempt, url);

            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("User-Agent", "PP-Payment-Platform/1.0");
            headers.set("X-PP-Signature", signature);
            headers.set("X-PP-Timestamp", String.valueOf(System.currentTimeMillis()));
            headers.set("X-PP-Attempt", String.valueOf(attempt));

            // 创建请求实体
            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(payload, headers);

            // 发送请求
            ResponseEntity<String> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    requestEntity,
                    String.class
            );

            // 构建响应对象
            WebhookResponse webhookResponse = new WebhookResponse();
            webhookResponse.setStatusCode(response.getStatusCodeValue());
            webhookResponse.setSuccess(response.getStatusCode().is2xxSuccessful());
            webhookResponse.setResponseHeaders(response.getHeaders().toSingleValueMap());
            webhookResponse.setResponseBody(response.getBody());

            log.info("Webhook request completed with status: {}", response.getStatusCode());
            return webhookResponse;

        } catch (Exception e) {
            log.error("Failed to send webhook request to: {}", url, e);
            
            WebhookResponse response = new WebhookResponse();
            response.setSuccess(false);
            response.setErrorMessage(e.getMessage());
            response.setStatusCode(-1);
            
            return response;
        }
    }

    /**
     * 处理Webhook响应
     */
    private DeliveryResult processWebhookResponse(WebhookResponse response, 
                                                  Notification notification, 
                                                  DeliveryRecord deliveryRecord) {
        if (response.isSuccess()) {
            // 更新投递记录
            deliveryRecord.markAsSuccess("WEBHOOK_" + System.currentTimeMillis(),
                    "Webhook投递成功，状态码: " + response.getStatusCode());

            // 记录发送统计
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("statusCode", response.getStatusCode());
            metadata.put("responseHeaders", response.getResponseHeaders());
            metadata.put("attempt", deliveryRecord.getAttemptCount());

            // 如果响应体包含确认信息，提取出来
            if (response.getResponseBody() != null) {
                try {
                    Map<String, Object> responseData = objectMapper.readValue(
                            response.getResponseBody(), Map.class);
                    metadata.put("responseData", responseData);
                    
                    // 检查是否有自定义状态
                    if (responseData.containsKey("status")) {
                        metadata.put("customStatus", responseData.get("status"));
                    }
                } catch (Exception e) {
                    log.debug("Failed to parse webhook response body", e);
                }
            }

            return DeliveryResult.success("WEBHOOK_" + System.currentTimeMillis(),
                    "Webhook投递成功", metadata);
        } else {
            // 更新投递记录
            String errorMessage = response.getErrorMessage() != null ? 
                    response.getErrorMessage() : 
                    "HTTP状态码: " + response.getStatusCode();
            
            deliveryRecord.markAsFailed("WEBHOOK_HTTP_ERROR", errorMessage);

            return DeliveryResult.failure("WEBHOOK_HTTP_ERROR", errorMessage);
        }
    }

    /**
     * 验证Webhook响应状态
     */
    private boolean isValidResponseCode(int statusCode) {
        // 2xx状态码认为是成功
        return statusCode >= 200 && statusCode < 300;
    }

    /**
     * Webhook响应
     */
    public static class WebhookResponse {
        private boolean success;
        private int statusCode;
        private Map<String, String> responseHeaders;
        private String responseBody;
        private String errorMessage;

        // Getters and Setters
        public boolean isSuccess() { return success; }
        public void setSuccess(boolean success) { this.success = success; }

        public int getStatusCode() { return statusCode; }
        public void setStatusCode(int statusCode) { this.statusCode = statusCode; }

        public Map<String, String> getResponseHeaders() { return responseHeaders; }
        public void setResponseHeaders(Map<String, String> responseHeaders) { 
            this.responseHeaders = responseHeaders; 
        }

        public String getResponseBody() { return responseBody; }
        public void setResponseBody(String responseBody) { this.responseBody = responseBody; }

        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    }

    /**
     * 投递结果
     */
    public static class DeliveryResult {
        private final boolean success;
        private final String messageId;
        private final String message;
        private final Map<String, Object> metadata;

        private DeliveryResult(boolean success, String messageId, String message, Map<String, Object> metadata) {
            this.success = success;
            this.messageId = messageId;
            this.message = message;
            this.metadata = metadata;
        }

        public static DeliveryResult success(String messageId, String message, Map<String, Object> metadata) {
            return new DeliveryResult(true, messageId, message, metadata);
        }

        public static DeliveryResult failure(String errorCode, String errorMessage) {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("errorCode", errorCode);
            metadata.put("errorTime", LocalDateTime.now());
            return new DeliveryResult(false, null, errorMessage, metadata);
        }

        public boolean isSuccess() { return success; }
        public String getMessageId() { return messageId; }
        public String getMessage() { return message; }
        public Map<String, Object> getMetadata() { return metadata; }
    }
}