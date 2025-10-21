/**
 * 商户Webhook服务
 *
 * 负责向商户发送webhook通知
 */

package com.pp.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pp.common.dto.Result;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 商户Webhook服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final WebhookDeliveryService webhookDeliveryService;

    @Value("${notification.webhook.timeout:30000}")
    private int webhookTimeout;

    @Value("${notification.webhook.retry.max:3}")
    private int maxRetryAttempts;

    // Webhook发送记录缓存
    private final Map<String, WebhookRecord> webhookRecords = new ConcurrentHashMap<>();

    /**
     * 发送商户Webhook通知
     */
    public CompletableFuture<WebhookResult> sendMerchantWebhook(Long merchantId, String eventType,
                                                              Map<String, Object> payload, String webhookUrl) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Sending merchant webhook: merchantId={}, eventType={}, webhookUrl={}",
                        merchantId, eventType, webhookUrl);

                // 创建webhook记录
                String webhookId = generateWebhookId();
                WebhookRecord record = new WebhookRecord(webhookId, merchantId, eventType, webhookUrl);
                webhookRecords.put(webhookId, record);

                // 构建webhook payload
                WebhookPayload webhookPayload = buildWebhookPayload(eventType, payload, record);

                // 发送webhook
                return sendWebhookRequest(webhookUrl, webhookPayload, record);

            } catch (Exception e) {
                log.error("Failed to send merchant webhook: merchantId={}, eventType={}", merchantId, eventType, e);
                return WebhookResult.failure(e.getMessage());
            }
        });
    }

    /**
     * 发送支付结果Webhook
     */
    public CompletableFuture<WebhookResult> sendPaymentResultWebhook(Long merchantId, String paymentId,
                                                                   String status, Map<String, Object> paymentData) {
        try {
            log.info("Sending payment result webhook: merchantId={}, paymentId={}, status={}",
                    merchantId, paymentId, status);

            // 构建支付结果payload
            Map<String, Object> payload = Map.of(
                    "payment_id", paymentId,
                    "merchant_id", merchantId,
                    "status", status,
                    "payment_data", paymentData,
                    "timestamp", LocalDateTime.now()
            );

            // 获取商户webhook URL
            String webhookUrl = getMerchantWebhookUrl(merchantId, "payment_result");
            if (webhookUrl == null) {
                log.warn("No webhook URL configured for merchant: {}, event: payment_result", merchantId);
                return CompletableFuture.completedFuture(WebhookResult.failure("No webhook URL configured"));
            }

            return sendMerchantWebhook(merchantId, "PAYMENT_RESULT", payload, webhookUrl);

        } catch (Exception e) {
            log.error("Failed to send payment result webhook", e);
            return CompletableFuture.completedFuture(WebhookResult.failure(e.getMessage()));
        }
    }

    /**
     * 发送退款结果Webhook
     */
    public CompletableFuture<WebhookResult> sendRefundResultWebhook(Long merchantId, String refundId,
                                                                  String status, Map<String, Object> refundData) {
        try {
            log.info("Sending refund result webhook: merchantId={}, refundId={}, status={}",
                    merchantId, refundId, status);

            // 构建退款结果payload
            Map<String, Object> payload = Map.of(
                    "refund_id", refundId,
                    "merchant_id", merchantId,
                    "status", status,
                    "refund_data", refundData,
                    "timestamp", LocalDateTime.now()
            );

            // 获取商户webhook URL
            String webhookUrl = getMerchantWebhookUrl(merchantId, "refund_result");
            if (webhookUrl == null) {
                log.warn("No webhook URL configured for merchant: {}, event: refund_result", merchantId);
                return CompletableFuture.completedFuture(WebhookResult.failure("No webhook URL configured"));
            }

            return sendMerchantWebhook(merchantId, "REFUND_RESULT", payload, webhookUrl);

        } catch (Exception e) {
            log.error("Failed to send refund result webhook", e);
            return CompletableFuture.completedFuture(WebhookResult.failure(e.getMessage()));
        }
    }

    /**
     * 发送账户变动Webhook
     */
    public CompletableFuture<WebhookResult> sendAccountChangeWebhook(Long merchantId, String changeType,
                                                                   Map<String, Object> accountData) {
        try {
            log.info("Sending account change webhook: merchantId={}, changeType={}", merchantId, changeType);

            // 构建账户变动payload
            Map<String, Object> payload = Map.of(
                    "merchant_id", merchantId,
                    "change_type", changeType,
                    "account_data", accountData,
                    "timestamp", LocalDateTime.now()
            );

            // 获取商户webhook URL
            String webhookUrl = getMerchantWebhookUrl(merchantId, "account_change");
            if (webhookUrl == null) {
                log.warn("No webhook URL configured for merchant: {}, event: account_change", merchantId);
                return CompletableFuture.completedFuture(WebhookResult.failure("No webhook URL configured"));
            }

            return sendMerchantWebhook(merchantId, "ACCOUNT_CHANGE", payload, webhookUrl);

        } catch (Exception e) {
            log.error("Failed to send account change webhook", e);
            return CompletableFuture.completedFuture(WebhookResult.failure(e.getMessage()));
        }
    }

    /**
     * 重试失败的Webhook
     */
    public CompletableFuture<WebhookResult> retryWebhook(String webhookId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                WebhookRecord record = webhookRecords.get(webhookId);
                if (record == null) {
                    return WebhookResult.failure("Webhook record not found");
                }

                if (record.getRetryCount() >= maxRetryAttempts) {
                    return WebhookResult.failure("Max retry attempts exceeded");
                }

                log.info("Retrying webhook: webhookId={}, attempt={}", webhookId, record.getRetryCount() + 1);

                record.incrementRetryCount();
                record.setLastRetryAt(LocalDateTime.now());
                record.setNextRetryAt(calculateNextRetryTime(record.getRetryCount()));

                // 重新发送webhook
                WebhookPayload payload = buildWebhookPayload(record.getEventType(), record.getPayload(), record);
                return sendWebhookRequest(record.getWebhookUrl(), payload, record);

            } catch (Exception e) {
                log.error("Failed to retry webhook: {}", webhookId, e);
                return WebhookResult.failure(e.getMessage());
            }
        });
    }

    /**
     * 验证Webhook签名
     */
    public boolean verifyWebhookSignature(String payload, String signature, String secret, String timestamp) {
        try {
            // TODO: 实现实际的签名验证逻辑
            String expectedSignature = generateSignature(payload + secret + timestamp);
            return expectedSignature.equals(signature);

        } catch (Exception e) {
            log.error("Failed to verify webhook signature", e);
            return false;
        }
    }

    /**
     * 发送Webhook请求
     */
    private WebhookResult sendWebhookRequest(String webhookUrl, WebhookPayload payload, WebhookRecord record) {
        try {
            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("User-Agent", "PP-Payment-Platform-Webhook/1.0");
            headers.set("X-Webhook-ID", record.getWebhookId());
            headers.set("X-Event-Type", record.getEventType());
            headers.set("X-Timestamp", String.valueOf(System.currentTimeMillis()));
            headers.set("X-Signature", generateSignature(objectMapper.writeValueAsString(payload)));

            HttpEntity<WebhookPayload> requestEntity = new HttpEntity<>(payload, headers);

            // 模拟网络延迟
            Thread.sleep(ThreadLocalRandom.current().nextInt(100, 500));

            // 发送HTTP请求
            ResponseEntity<String> response = restTemplate.postForEntity(webhookUrl, requestEntity, String.class);

            // 更新记录
            record.setResponseStatusCode(response.getStatusCodeValue());
            record.setResponseHeaders(response.getHeaders().toSingleValueMap());
            record.setCompletedAt(LocalDateTime.now());
            record.setStatus("COMPLETED");

            WebhookResult result = WebhookResult.success(response.getStatusCode().toString(), response.getBody());
            log.info("Webhook sent successfully: webhookId={}, status={}", record.getWebhookId(), response.getStatusCode());

            return result;

        } catch (Exception e) {
            // 更新记录
            record.setStatus("FAILED");
            record.setFailureReason(e.getMessage());
            record.setCompletedAt(LocalDateTime.now());

            // 设置下次重试时间
            if (record.getRetryCount() < maxRetryAttempts) {
                record.setNextRetryAt(calculateNextRetryTime(record.getRetryCount()));
            }

            log.error("Failed to send webhook: webhookId={}, error={}", record.getWebhookId(), e.getMessage());
            return WebhookResult.failure(e.getMessage());
        }
    }

    /**
     * 构建Webhook Payload
     */
    private WebhookPayload buildWebhookPayload(String eventType, Map<String, Object> data, WebhookRecord record) {
        WebhookPayload payload = new WebhookPayload();
        payload.setWebhookId(record.getWebhookId());
        payload.setEventType(eventType);
        payload.setMerchantId(record.getMerchantId());
        payload.setData(data);
        payload.setTimestamp(LocalDateTime.now());
        payload.setSignature(generateSignature(objectMapper.writeValueAsString(data)));
        return payload;
    }

    /**
     * 获取商户Webhook URL
     */
    private String getMerchantWebhookUrl(Long merchantId, String eventType) {
        // TODO: 从商户配置或数据库获取webhook URL
        // 这里返回模拟的URL
        return "https://merchant-" + merchantId + ".example.com/webhook/" + eventType;
    }

    /**
     * 生成Webhook ID
     */
    private String generateWebhookId() {
        return "WHK_" + System.currentTimeMillis() + "_" + ThreadLocalRandom.current().nextInt(1000, 9999);
    }

    /**
     * 生成签名
     */
    private String generateSignature(String data) {
        try {
            // TODO: 实现实际的签名算法
            return "SIG_" + Math.abs(data.hashCode()) + "_" + System.currentTimeMillis();
        } catch (Exception e) {
            return "SIG_ERROR";
        }
    }

    /**
     * 计算下次重试时间
     */
    private LocalDateTime calculateNextRetryTime(int retryCount) {
        // 指数退避策略：1分钟、5分钟、15分钟、30分钟、1小时
        int[] retryIntervals = {1, 5, 15, 30, 60}; // 分钟
        int interval = retryCount < retryIntervals.length ? retryIntervals[retryCount] : 60;
        return LocalDateTime.now().plusMinutes(interval);
    }

    /**
     * 获取Webhook统计信息
     */
    public WebhookStatistics getWebhookStatistics(Long merchantId, LocalDateTime startTime, LocalDateTime endTime) {
        long totalCount = webhookRecords.values().stream()
                .filter(record -> record.getMerchantId().equals(merchantId))
                .filter(record -> record.getCreatedAt().isAfter(startTime) && record.getCreatedAt().isBefore(endTime))
                .count();

        long successCount = webhookRecords.values().stream()
                .filter(record -> record.getMerchantId().equals(merchantId))
                .filter(record -> record.getCreatedAt().isAfter(startTime) && record.getCreatedAt().isBefore(endTime))
                .filter(record -> "COMPLETED".equals(record.getStatus()))
                .count();

        long failedCount = totalCount - successCount;

        return new WebhookStatistics(totalCount, successCount, failedCount);
    }

    /**
     * Webhook Payload
     */
    public static class WebhookPayload {
        private String webhookId;
        private String eventType;
        private Long merchantId;
        private Map<String, Object> data;
        private LocalDateTime timestamp;
        private String signature;

        // Getters and Setters
        public String getWebhookId() { return webhookId; }
        public void setWebhookId(String webhookId) { this.webhookId = webhookId; }

        public String getEventType() { return eventType; }
        public void setEventType(String eventType) { this.eventType = eventType; }

        public Long getMerchantId() { return merchantId; }
        public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }

        public Map<String, Object> getData() { return data; }
        public void setData(Map<String, Object> data) { this.data = data; }

        public LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

        public String getSignature() { return signature; }
        public void setSignature(String signature) { this.signature = signature; }
    }

    /**
     * Webhook记录
     */
    public static class WebhookRecord {
        private String webhookId;
        private Long merchantId;
        private String eventType;
        private String webhookUrl;
        private Map<String, Object> payload;
        private Integer retryCount = 0;
        private String status = "PENDING";
        private String failureReason;
        private LocalDateTime createdAt;
        private LocalDateTime lastRetryAt;
        private LocalDateTime nextRetryAt;
        private LocalDateTime completedAt;
        private Integer responseStatusCode;
        private Map<String, String> responseHeaders;

        public WebhookRecord(String webhookId, Long merchantId, String eventType, String webhookUrl) {
            this.webhookId = webhookId;
            this.merchantId = merchantId;
            this.eventType = eventType;
            this.webhookUrl = webhookUrl;
            this.createdAt = LocalDateTime.now();
        }

        // Getters and Setters
        public String getWebhookId() { return webhookId; }
        public Long getMerchantId() { return merchantId; }
        public String getEventType() { return eventType; }
        public String getWebhookUrl() { return webhookUrl; }
        public Map<String, Object> getPayload() { return payload; }
        public void setPayload(Map<String, Object> payload) { this.payload = payload; }
        public Integer getRetryCount() { return retryCount; }
        public void incrementRetryCount() { this.retryCount++; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getFailureReason() { return failureReason; }
        public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public LocalDateTime getLastRetryAt() { return lastRetryAt; }
        public void setLastRetryAt(LocalDateTime lastRetryAt) { this.lastRetryAt = lastRetryAt; }
        public LocalDateTime getNextRetryAt() { return nextRetryAt; }
        public void setNextRetryAt(LocalDateTime nextRetryAt) { this.nextRetryAt = nextRetryAt; }
        public LocalDateTime getCompletedAt() { return completedAt; }
        public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
        public Integer getResponseStatusCode() { return responseStatusCode; }
        public void setResponseStatusCode(Integer responseStatusCode) { this.responseStatusCode = responseStatusCode; }
        public Map<String, String> getResponseHeaders() { return responseHeaders; }
        public void setResponseHeaders(Map<String, String> responseHeaders) { this.responseHeaders = responseHeaders; }
    }

    /**
     * Webhook结果
     */
    public static class WebhookResult {
        private boolean success;
        private String statusCode;
        private String response;
        private String error;

        private WebhookResult(boolean success) {
            this.success = success;
        }

        public static WebhookResult success(String statusCode, String response) {
            WebhookResult result = new WebhookResult(true);
            result.statusCode = statusCode;
            result.response = response;
            return result;
        }

        public static WebhookResult failure(String error) {
            WebhookResult result = new WebhookResult(false);
            result.error = error;
            return result;
        }

        // Getters
        public boolean isSuccess() { return success; }
        public String getStatusCode() { return statusCode; }
        public String getResponse() { return response; }
        public String getError() { return error; }
    }

    /**
     * Webhook统计信息
     */
    public static class WebhookStatistics {
        private final long totalCount;
        private final long successCount;
        private final long failedCount;

        public WebhookStatistics(long totalCount, long successCount, long failedCount) {
            this.totalCount = totalCount;
            this.successCount = successCount;
            this.failedCount = failedCount;
        }

        // Getters
        public long getTotalCount() { return totalCount; }
        public long getSuccessCount() { return successCount; }
        public long getFailedCount() { return failedCount; }
        public double getSuccessRate() { return totalCount > 0 ? (double) successCount / totalCount * 100 : 0; }
    }
}