/**
 * Webhook控制器
 *
 * 处理外部系统的Webhook回调，如支付渠道通知、商户回调等
 */

package com.pp.notification.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pp.common.dto.Result;
import com.pp.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Webhook控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/webhook")
@RequiredArgsConstructor
public class WebhookController {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Value("${notification.webhook.secret-key:pp-webhook-secret}")
    private String webhookSecretKey;

    @Value("${notification.webhook.timeout:30000}")
    private long webhookTimeout;

    /**
     * 处理支付渠道通知
     */
    @PostMapping("/payment-channel/{channelType}")
    public ResponseEntity<Result<Map<String, Object>>> handlePaymentChannelNotification(
            @PathVariable String channelType,
            @RequestBody Map<String, Object> notificationData,
            @RequestHeader(value = "X-Signature", required = false) String signature,
            @RequestHeader(value = "X-Timestamp", required = false) String timestamp) {
        
        try {
            log.info("Received payment channel notification from: {}, data: {}", channelType, notificationData);

            // 验证签名（可选）
            if (signature != null && timestamp != null) {
                if (!verifySignature(notificationData, signature, timestamp)) {
                    log.warn("Invalid signature for payment channel notification");
                    return ResponseEntity.badRequest()
                            .body(Result.<Map<String, Object>>error("INVALID_SIGNATURE", "签名验证失败"));
                }
            }

            // 处理渠道通知
            Map<String, Object> response = processPaymentChannelNotification(channelType, notificationData);

            return ResponseEntity.ok(Result.success(response));

        } catch (Exception e) {
            log.error("Failed to process payment channel notification from: {}", channelType, e);
            return ResponseEntity.internalServerError()
                    .body(Result.<Map<String, Object>>error("PROCESSING_ERROR", "处理失败: " + e.getMessage()));
        }
    }

    /**
     * 处理商户Webhook回调
     */
    @PostMapping("/merchant/{merchantId}/callback")
    public ResponseEntity<Result<Map<String, Object>>> handleMerchantCallback(
            @PathVariable String merchantId,
            @RequestBody Map<String, Object> callbackData,
            @RequestHeader(value = "X-Merchant-Signature", required = false) String signature) {
        
        try {
            log.info("Received merchant callback from: {}, data: {}", merchantId, callbackData);

            // 验证商户签名
            if (signature != null && !verifyMerchantSignature(merchantId, callbackData, signature)) {
                log.warn("Invalid merchant signature for merchant: {}", merchantId);
                return ResponseEntity.badRequest()
                        .body(Result.<Map<String, Object>>error("INVALID_MERCHANT_SIGNATURE", "商户签名验证失败"));
            }

            // 处理商户回调
            Map<String, Object> response = processMerchantCallback(merchantId, callbackData);

            return ResponseEntity.ok(Result.success(response));

        } catch (Exception e) {
            log.error("Failed to process merchant callback from: {}", merchantId, e);
            return ResponseEntity.internalServerError()
                    .body(Result.<Map<String, Object>>error("PROCESSING_ERROR", "处理失败: " + e.getMessage()));
        }
    }

    /**
     * 处理通知状态更新
     */
    @PostMapping("/notification/{notificationId}/status")
    public ResponseEntity<Result<Map<String, Object>>> updateNotificationStatus(
            @PathVariable String notificationId,
            @RequestBody Map<String, Object> statusUpdateData,
            @RequestHeader(value = "X-Service-Signature", required = false) String signature) {
        
        try {
            log.info("Received notification status update for: {}, data: {}", notificationId, statusUpdateData);

            // 验证服务签名
            if (signature != null && !verifyServiceSignature(statusUpdateData, signature)) {
                log.warn("Invalid service signature for notification status update");
                return ResponseEntity.badRequest()
                        .body(Result.<Map<String, Object>>error("INVALID_SERVICE_SIGNATURE", "服务签名验证失败"));
            }

            // 更新通知状态
            Map<String, Object> response = processNotificationStatusUpdate(notificationId, statusUpdateData);

            return ResponseEntity.ok(Result.success(response));

        } catch (Exception e) {
            log.error("Failed to update notification status for: {}", notificationId, e);
            return ResponseEntity.internalServerError()
                    .body(Result.<Map<String, Object>>error("PROCESSING_ERROR", "处理失败: " + e.getMessage()));
        }
    }

    /**
     * 处理系统健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<Result<Map<String, Object>>> healthCheck() {
        try {
            Map<String, Object> healthData = new HashMap<>();
            healthData.put("status", "UP");
            healthData.put("timestamp", LocalDateTime.now());
            healthData.put("service", "notification-webhook");
            healthData.put("version", "1.0.0");

            return ResponseEntity.ok(Result.success(healthData));

        } catch (Exception e) {
            log.error("Health check failed", e);
            return ResponseEntity.internalServerError()
                    .body(Result.<Map<String, Object>>error("HEALTH_CHECK_ERROR", "健康检查失败"));
        }
    }

    /**
     * 处理Ping测试
     */
    @GetMapping("/ping")
    public ResponseEntity<Map<String, String>> ping() {
        Map<String, String> response = new HashMap<>();
        response.put("message", "pong");
        response.put("timestamp", LocalDateTime.now().toString());
        return ResponseEntity.ok(response);
    }

    /**
     * 验证签名
     */
    private boolean verifySignature(Map<String, Object> data, String signature, String timestamp) {
        try {
            // 将数据转换为JSON字符串
            String jsonData = objectMapper.writeValueAsString(data);
            
            // 构建待签名字符串
            String stringToSign = timestamp + "." + jsonData;
            
            // 使用HMAC-SHA256验证签名
            Mac sha256Hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(
                webhookSecretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            sha256Hmac.init(secretKeySpec);
            
            byte[] signedBytes = sha256Hmac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            String expectedSignature = Base64.getEncoder().encodeToString(signedBytes);
            
            return signature.equals(expectedSignature);
            
        } catch (Exception e) {
            log.error("Failed to verify webhook signature", e);
            return false;
        }
    }

    /**
     * 验证商户签名
     */
    private boolean verifyMerchantSignature(String merchantId, Map<String, Object> data, String signature) {
        try {
            // TODO: 获取商户的Webhook密钥
            String merchantSecretKey = getMerchantWebhookSecret(merchantId);
            if (merchantSecretKey == null) {
                log.warn("No webhook secret found for merchant: {}", merchantId);
                return false;
            }

            // 构建待签名字符串
            String jsonData = objectMapper.writeValueAsString(data);
            String stringToSign = jsonData;

            // 计算期望的签名
            Mac sha256Hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(
                merchantSecretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            sha256Hmac.init(secretKeySpec);
            
            byte[] signedBytes = sha256Hmac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            String expectedSignature = Base64.getEncoder().encodeToString(signedBytes);
            
            return signature.equals(expectedSignature);
            
        } catch (Exception e) {
            log.error("Failed to verify merchant signature", e);
            return false;
        }
    }

    /**
     * 验证服务签名
     */
    private boolean verifyServiceSignature(Map<String, Object> data, String signature) {
        try {
            // TODO: 实现服务间签名验证
            // 这里可以使用内部服务的共享密钥或其他认证方式
            return true; // 暂时返回true
            
        } catch (Exception e) {
            log.error("Failed to verify service signature", e);
            return false;
        }
    }

    /**
     * 处理支付渠道通知
     */
    private Map<String, Object> processPaymentChannelNotification(String channelType, Map<String, Object> notificationData) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // 根据渠道类型解析通知数据
            switch (channelType.toUpperCase()) {
                case "ALIPAY":
                    response = processAlipayNotification(notificationData);
                    break;
                case "WECHAT":
                case "WECHAT_PAY":
                    response = processWechatNotification(notificationData);
                    break;
                case "UNIONPAY":
                    response = processUnionpayNotification(notificationData);
                    break;
                case "PAYPAL":
                    response = processPaypalNotification(notificationData);
                    break;
                default:
                    throw new IllegalArgumentException("Unsupported payment channel: " + channelType);
            }

            response.put("channel_type", channelType);
            response.put("processed_at", LocalDateTime.now());
            
            log.info("Successfully processed payment channel notification from: {}", channelType);
            
        } catch (Exception e) {
            log.error("Failed to process payment channel notification from: {}", channelType, e);
            response.put("error", e.getMessage());
            response.put("processed_at", LocalDateTime.now());
        }
        
        return response;
    }

    /**
     * 处理支付宝通知
     */
    private Map<String, Object> processAlipayNotification(Map<String, Object> notificationData) {
        Map<String, Object> response = new HashMap<>();
        
        // 解析支付宝通知数据
        String tradeStatus = (String) notificationData.get("trade_status");
        String outTradeNo = (String) notificationData.get("out_trade_no");
        String tradeNo = (String) notificationData.get("trade_no");
        
        log.info("Processing Alipay notification - trade_status: {}, out_trade_no: {}, trade_no: {}",
                tradeStatus, outTradeNo, tradeNo);
        
        // TODO: 调用支付服务处理支付宝通知
        // Result<Boolean> result = paymentService.processAlipayNotification(notificationData);
        
        response.put("out_trade_no", outTradeNo);
        response.put("trade_no", tradeNo);
        response.put("trade_status", tradeStatus);
        response.put("status", "success");
        
        return response;
    }

    /**
     * 处理微信支付通知
     */
    private Map<String, Object> processWechatNotification(Map<String, Object> notificationData) {
        Map<String, Object> response = new HashMap<>();
        
        // 解析微信支付通知数据
        String resultCode = (String) notificationData.get("result_code");
        String outTradeNo = (String) notificationData.get("out_trade_no");
        String transactionId = (String) notificationData.get("transaction_id");
        
        log.info("Processing WeChat notification - result_code: {}, out_trade_no: {}, transaction_id: {}",
                resultCode, outTradeNo, transactionId);
        
        // TODO: 调用支付服务处理微信支付通知
        // Result<Boolean> result = paymentService.processWechatNotification(notificationData);
        
        response.put("out_trade_no", outTradeNo);
        response.put("transaction_id", transactionId);
        response.put("result_code", resultCode);
        response.put("status", "success");
        
        return response;
    }

    /**
     * 处理银联通知
     */
    private Map<String, Object> processUnionpayNotification(Map<String, Object> notificationData) {
        Map<String, Object> response = new HashMap<>();
        
        // 解析银联通知数据
        String respCode = (String) notificationData.get("respCode");
        String orderId = (String) notificationData.get("orderId");
        String queryId = (String) notificationData.get("queryId");
        
        log.info("Processing UnionPay notification - respCode: {}, orderId: {}, queryId: {}",
                respCode, orderId, queryId);
        
        // TODO: 调用支付服务处理银联通知
        // Result<Boolean> result = paymentService.processUnionpayNotification(notificationData);
        
        response.put("order_id", orderId);
        response.put("query_id", queryId);
        response.put("resp_code", respCode);
        response.put("status", "success");
        
        return response;
    }

    /**
     * 处理PayPal通知
     */
    private Map<String, Object> processPaypalNotification(Map<String, Object> notificationData) {
        Map<String, Object> response = new HashMap<>();
        
        // 解析PayPal通知数据
        String paymentStatus = (String) notificationData.get("payment_status");
        String custom = (String) notificationData.get("custom");
        String txnId = (String) notificationData.get("txn_id");
        
        log.info("Processing PayPal notification - payment_status: {}, custom: {}, txn_id: {}",
                paymentStatus, custom, txnId);
        
        // TODO: 调用支付服务处理PayPal通知
        // Result<Boolean> result = paymentService.processPaypalNotification(notificationData);
        
        response.put("custom", custom);
        response.put("txn_id", txnId);
        response.put("payment_status", paymentStatus);
        response.put("status", "success");
        
        return response;
    }

    /**
     * 处理商户回调
     */
    private Map<String, Object> processMerchantCallback(String merchantId, Map<String, Object> callbackData) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            log.info("Processing merchant callback for merchant: {}", merchantId);
            
            // 解析回调数据
            String callbackType = (String) callbackData.get("callback_type");
            String referenceId = (String) callbackData.get("reference_id");
            
            log.info("Merchant callback - type: {}, reference_id: {}", callbackType, referenceId);
            
            // TODO: 根据回调类型处理商户回调
            switch (callbackType) {
                case "payment_result":
                    // 处理支付结果回调
                    break;
                case "refund_result":
                    // 处理退款结果回调
                    break;
                case "notification_status":
                    // 处理通知状态回调
                    break;
                default:
                    log.warn("Unknown merchant callback type: {}", callbackType);
            }
            
            response.put("merchant_id", merchantId);
            response.put("callback_type", callbackType);
            response.put("reference_id", referenceId);
            response.put("status", "success");
            response.put("processed_at", LocalDateTime.now());
            
        } catch (Exception e) {
            log.error("Failed to process merchant callback for merchant: {}", merchantId, e);
            response.put("merchant_id", merchantId);
            response.put("status", "error");
            response.put("error", e.getMessage());
            response.put("processed_at", LocalDateTime.now());
        }
        
        return response;
    }

    /**
     * 处理通知状态更新
     */
    private Map<String, Object> processNotificationStatusUpdate(String notificationId, Map<String, Object> statusUpdateData) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            log.info("Processing notification status update for: {}", notificationId);
            
            // 解析状态更新数据
            String status = (String) statusUpdateData.get("status");
            String channelMessageId = (String) statusUpdateData.get("channel_message_id");
            String errorCode = (String) statusUpdateData.get("error_code");
            String errorMessage = (String) statusUpdateData.get("error_message");
            
            log.info("Notification status update - status: {}, channel_message_id: {}, error_code: {}",
                    status, channelMessageId, errorCode);
            
            // TODO: 更新通知状态
            // notificationService.updateNotificationStatus(notificationId, status, channelMessageId, errorCode, errorMessage);
            
            response.put("notification_id", notificationId);
            response.put("status", status);
            response.put("channel_message_id", channelMessageId);
            response.put("updated_at", LocalDateTime.now());
            response.put("success", true);
            
        } catch (Exception e) {
            log.error("Failed to update notification status for: {}", notificationId, e);
            response.put("notification_id", notificationId);
            response.put("success", false);
            response.put("error", e.getMessage());
            response.put("updated_at", LocalDateTime.now());
        }
        
        return response;
    }

    /**
     * 获取商户Webhook密钥
     */
    private String getMerchantWebhookSecret(String merchantId) {
        try {
            // TODO: 从配置服务或数据库获取商户的Webhook密钥
            // merchantService.getMerchantWebhookSecret(merchantId);
            return "merchant-webhook-secret-" + merchantId; // 模拟返回
            
        } catch (Exception e) {
            log.error("Failed to get webhook secret for merchant: {}", merchantId, e);
            return null;
        }
    }
}