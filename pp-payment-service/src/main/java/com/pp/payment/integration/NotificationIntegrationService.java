/**
 * 通知集成服务
 *
 * 负责支付服务与通知服务的集成，处理支付状态变更时的通知发送
 */

package com.pp.payment.integration;

import com.pp.common.events.notification.NotificationSentEvent;
import com.pp.payment.domain.PaymentTransaction;
import com.pp.payment.service.PaymentQueryService;
import com.pp.notification.service.WebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * 通知集成服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationIntegrationService {

    private final PaymentQueryService paymentQueryService;
    private final WebhookService webhookService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 支付完成时发送通知
     */
    @Async
    public CompletableFuture<Void> onPaymentCompleted(String transactionId, String channelTransactionId,
                                                     String channelResponseCode, String channelResponseMessage) {
        try {
            log.info("Processing payment completed notification for transaction: {}", transactionId);

            // 查询支付交易信息
            PaymentTransaction transaction = paymentQueryService.findByTransactionId(transactionId);
            if (transaction == null) {
                log.warn("Payment transaction not found: {}", transactionId);
                return CompletableFuture.completedFuture(null);
            }

            // 构建通知数据
            Map<String, Object> notificationData = buildPaymentNotificationData(transaction, "COMPLETED",
                    channelTransactionId, channelResponseCode, channelResponseMessage);

            // 发送商户Webhook通知
            sendMerchantWebhook(transaction, "PAYMENT_SUCCESS", notificationData);

            // 发送客户通知（如果需要）
            sendCustomerNotification(transaction, "PAYMENT_SUCCESS", notificationData);

            // 发布通知事件
            publishNotificationEvent(transaction, "PAYMENT_SUCCESS", notificationData);

            log.info("Payment completed notification sent for transaction: {}", transactionId);

        } catch (Exception e) {
            log.error("Failed to send payment completed notification: {}", transactionId, e);
        }

        return CompletableFuture.completedFuture(null);
    }

    /**
     * 支付失败时发送通知
     */
    @Async
    public CompletableFuture<Void> onPaymentFailed(String transactionId, String channelTransactionId,
                                                   String channelResponseCode, String channelResponseMessage, String failureReason) {
        try {
            log.info("Processing payment failed notification for transaction: {}", transactionId);

            // 查询支付交易信息
            PaymentTransaction transaction = paymentQueryService.findByTransactionId(transactionId);
            if (transaction == null) {
                log.warn("Payment transaction not found: {}", transactionId);
                return CompletableFuture.completedFuture(null);
            }

            // 构建通知数据
            Map<String, Object> notificationData = buildPaymentNotificationData(transaction, "FAILED",
                    channelTransactionId, channelResponseCode, channelResponseMessage);
            notificationData.put("failure_reason", failureReason);

            // 发送商户Webhook通知
            sendMerchantWebhook(transaction, "PAYMENT_FAILED", notificationData);

            // 发送客户通知（如果需要）
            sendCustomerNotification(transaction, "PAYMENT_FAILED", notificationData);

            // 发布通知事件
            publishNotificationEvent(transaction, "PAYMENT_FAILED", notificationData);

            log.info("Payment failed notification sent for transaction: {}", transactionId);

        } catch (Exception e) {
            log.error("Failed to send payment failed notification: {}", transactionId, e);
        }

        return CompletableFuture.completedFuture(null);
    }

    /**
     * 退款完成时发送通知
     */
    @Async
    public CompletableFuture<Void> onRefundCompleted(String refundId, String originalTransactionId,
                                                     String channelRefundId, String channelResponseCode, String channelResponseMessage) {
        try {
            log.info("Processing refund completed notification for refund: {}", refundId);

            // 查询原支付交易信息
            PaymentTransaction originalTransaction = paymentQueryService.findByTransactionId(originalTransactionId);
            if (originalTransaction == null) {
                log.warn("Original payment transaction not found: {}", originalTransactionId);
                return CompletableFuture.completedFuture(null);
            }

            // 构建退款通知数据
            Map<String, Object> notificationData = buildRefundNotificationData(refundId, originalTransaction,
                    channelRefundId, channelResponseCode, channelResponseMessage);

            // 发送商户Webhook通知
            sendMerchantWebhook(originalTransaction, "REFUND_COMPLETED", notificationData);

            // 发送客户通知（如果需要）
            sendCustomerNotification(originalTransaction, "REFUND_COMPLETED", notificationData);

            log.info("Refund completed notification sent for refund: {}", refundId);

        } catch (Exception e) {
            log.error("Failed to send refund completed notification: {}", refundId, e);
        }

        return CompletableFuture.completedFuture(null);
    }

    /**
     * 风险事件发生时发送通知
     */
    @Async
    public CompletableFuture<Void> onRiskAlert(String transactionId, String riskLevel, String alertType,
                                              String description, String suggestion) {
        try {
            log.info("Processing risk alert notification for transaction: {}, level: {}", transactionId, riskLevel);

            // 查询支付交易信息
            PaymentTransaction transaction = paymentQueryService.findByTransactionId(transactionId);
            if (transaction == null) {
                log.warn("Payment transaction not found: {}", transactionId);
                return CompletableFuture.completedFuture(null);
            }

            // 构建风险告警通知数据
            Map<String, Object> notificationData = buildRiskAlertNotificationData(transaction, riskLevel, alertType, description, suggestion);

            // 发送商户Webhook通知
            sendMerchantWebhook(transaction, "RISK_ALERT", notificationData);

            // 发送管理员通知
            sendAdminNotification(transaction, "RISK_ALERT", notificationData);

            log.info("Risk alert notification sent for transaction: {}", transactionId);

        } catch (Exception e) {
            log.error("Failed to send risk alert notification: {}", transactionId, e);
        }

        return CompletableFuture.completedFuture(null);
    }

    /**
     * 账户变动时发送通知
     */
    @Async
    public CompletableFuture<Void> onAccountChanged(Long merchantId, String changeType, java.math.BigDecimal amount,
                                                         java.math.BigDecimal balance, String referenceId, String referenceType) {
        try {
            log.info("Processing account change notification for merchant: {}, type: {}", merchantId, changeType);

            // 构建账户变动通知数据
            Map<String, Object> notificationData = buildAccountChangeNotificationData(merchantId, changeType, amount, balance, referenceId, referenceType);

            // 发送商户Webhook通知
            webhookService.sendAccountChangeWebhook(merchantId, changeType, notificationData);

            log.info("Account change notification sent for merchant: {}", merchantId);

        } catch (Exception e) {
            log.error("Failed to send account change notification: {}", merchantId, e);
        }

        return CompletableFuture.completedFuture(null);
    }

    /**
     * 发送商户Webhook通知
     */
    private void sendMerchantWebhook(PaymentTransaction transaction, String eventType, Map<String, Object> notificationData) {
        try {
            webhookService.sendMerchantWebhook(
                    transaction.getMerchantId(),
                    eventType,
                    notificationData,
                    getMerchantWebhookUrl(transaction.getMerchantId(), eventType)
            ).whenComplete((result, throwable) -> {
                if (throwable != null) {
                    log.error("Failed to send merchant webhook: merchantId={}, eventType={}",
                            transaction.getMerchantId(), eventType, throwable);
                } else if (result != null && !result.isSuccess()) {
                    log.warn("Merchant webhook failed: merchantId={}, eventType={}, error={}",
                            transaction.getMerchantId(), eventType, result.getError());
                }
            });

        } catch (Exception e) {
            log.error("Error sending merchant webhook", e);
        }
    }

    /**
     * 发送客户通知
     */
    private void sendCustomerNotification(PaymentTransaction transaction, String eventType, Map<String, Object> notificationData) {
        try {
            // 检查是否有客户信息
            if (transaction.getCustomerId() != null && !transaction.getCustomerId().isEmpty()) {
                // 构建客户通知内容
                String subject = buildCustomerNotificationSubject(transaction, eventType);
                String content = buildCustomerNotificationContent(transaction, notificationData);

                // 发布客户通知事件
                NotificationSentEvent notificationEvent = new NotificationSentEvent(
                        java.util.UUID.randomUUID().toString(),
                        transaction.getMerchantId(),
                        transaction.getEventId(),
                        "CUSTOMER_NOTIFICATION",
                        "CUSTOMER",
                        transaction.getCustomerId(),
                        subject,
                        content,
                        java.util.List.of("SMS", "EMAIL"), // 可以根据商户配置调整
                        "NORMAL",
                        LocalDateTime.now(),
                        notificationData
                );

                eventPublisher.publishEvent(notificationEvent);
                log.info("Customer notification event published: transactionId={}, eventType={}",
                        transaction.getTransactionId(), eventType);
            }

        } catch (Exception e) {
            log.error("Error sending customer notification", e);
        }
    }

    /**
     * 发送管理员通知
     */
    private void sendAdminNotification(PaymentTransaction transaction, String eventType, Map<String, Object> notificationData) {
        try {
            // 构建管理员通知内容
            String subject = buildAdminNotificationSubject(transaction, eventType);
            String content = buildAdminNotificationContent(transaction, notificationData);

            // 发布管理员通知事件
            NotificationSentEvent notificationEvent = new NotificationSentEvent(
                    java.util.UUID.randomUUID().toString(),
                    null, // 管理员通知不关联特定商户
                    transaction.getEventId(),
                    "ADMIN_NOTIFICATION",
                    "ADMIN",
                    "admin@payment-platform.com", // 可以从配置中获取
                    subject,
                    content,
                    java.util.List.of("EMAIL", "DINGTALK"),
                    "HIGH",
                    LocalDateTime.now(),
                    notificationData
            );

            eventPublisher.publishEvent(notificationEvent);
            log.info("Admin notification event published: transactionId={}, eventType={}",
                    transaction.getTransactionId(), eventType);

        } catch (Exception e) {
            log.error("Error sending admin notification", e);
        }
    }

    /**
     * 发布通知事件
     */
    private void publishNotificationEvent(PaymentTransaction transaction, String eventType, Map<String, Object> notificationData) {
        try {
            NotificationSentEvent notificationEvent = new NotificationSentEvent(
                    java.util.UUID.randomUUID().toString(),
                    transaction.getMerchantId(),
                    transaction.getEventId(),
                    eventType,
                    "SYSTEM",
                    "SYSTEM",
                    "system@payment-platform.com",
                    "系统通知: " + eventType,
                    buildSystemNotificationContent(transaction, notificationData),
                    java.util.List.of("EMAIL", "DINGTALK"),
                    "NORMAL",
                    LocalDateTime.now(),
                    notificationData
            );

            eventPublisher.publishEvent(notificationEvent);

        } catch (Exception e) {
            log.error("Error publishing notification event", e);
        }
    }

    /**
     * 构建支付通知数据
     */
    private Map<String, Object> buildPaymentNotificationData(PaymentTransaction transaction, String status,
                                                             String channelTransactionId, String responseCode, String responseMessage) {
        Map<String, Object> data = new HashMap<>();
        data.put("transaction_id", transaction.getTransactionId());
        data.put("order_id", transaction.getOrderId());
        data.put("merchant_id", transaction.getMerchantId());
        data.put("customer_id", transaction.getCustomerId());
        data.put("amount", transaction.getAmount());
        data.put("currency", transaction.getCurrency());
        data.put("payment_method", transaction.getPaymentMethod());
        data.put("channel_id", transaction.getChannelId());
        data.put("channel_transaction_id", channelTransactionId);
        data.put("status", status);
        data.put("response_code", responseCode);
        data.put("response_message", responseMessage);
        data.put("created_at", transaction.getCreatedAt());
        data.put("completed_at", LocalDateTime.now());
        return data;
    }

    /**
     * 构建退款通知数据
     */
    private Map<String, Object> buildRefundNotificationData(String refundId, PaymentTransaction originalTransaction,
                                                           String channelRefundId, String responseCode, String responseMessage) {
        Map<String, Object> data = new HashMap<>();
        data.put("refund_id", refundId);
        data.put("original_transaction_id", originalTransaction.getTransactionId());
        data.put("order_id", originalTransaction.getOrderId());
        data.put("merchant_id", originalTransaction.getMerchantId());
        data.put("amount", originalTransaction.getAmount());
        data.put("currency", originalTransaction.getCurrency());
        data.put("channel_refund_id", channelRefundId);
        data.put("response_code", responseCode);
        data.put("response_message", responseMessage);
        data.put("refunded_at", LocalDateTime.now());
        return data;
    }

    /**
     * 构建风险告警通知数据
     */
    private Map<String, Object> buildRiskAlertNotificationData(PaymentTransaction transaction, String riskLevel,
                                                              String alertType, String description, String suggestion) {
        Map<String, Object> data = new HashMap<>();
        data.put("transaction_id", transaction.getTransactionId());
        data.put("order_id", transaction.getOrderId());
        data.put("merchant_id", transaction.getMerchantId());
        data.put("customer_id", transaction.getCustomerId());
        data.put("amount", transaction.getAmount());
        data.put("currency", transaction.getCurrency());
        data.put("risk_level", riskLevel);
        data.put("alert_type", alertType);
        data.put("description", description);
        data.put("suggestion", suggestion);
        data.put("client_ip", transaction.getClientIp());
        data.put("created_at", LocalDateTime.now());
        return data;
    }

    /**
     * 构建账户变动通知数据
     */
    private Map<String, Object> buildAccountChangeNotificationData(Long merchantId, String changeType,
                                                               java.math.BigDecimal amount, java.math.BigDecimal balance,
                                                               String referenceId, String referenceType) {
        Map<String, Object> data = new HashMap<>();
        data.put("merchant_id", merchantId);
        data.put("change_type", changeType);
        data.put("amount", amount);
        data.put("balance", balance);
        data.put("reference_id", referenceId);
        data.put("reference_type", referenceType);
        data.put("changed_at", LocalDateTime.now());
        return data;
    }

    /**
     * 获取商户Webhook URL
     */
    private String getMerchantWebhookUrl(Long merchantId, String eventType) {
        // TODO: 从商户配置中获取webhook URL
        // 这里返回模拟的URL
        return String.format("https://merchant-%d.example.com/webhook/%s", merchantId, eventType.toLowerCase());
    }

    /**
     * 构建客户通知主题
     */
    private String buildCustomerNotificationSubject(PaymentTransaction transaction, String eventType) {
        switch (eventType) {
            case "PAYMENT_SUCCESS":
                return "支付成功通知";
            case "PAYMENT_FAILED":
                return "支付失败通知";
            case "REFUND_COMPLETED":
                return "退款成功通知";
            default:
                return "交易状态通知";
        }
    }

    /**
     * 构建客户通知内容
     */
    private String buildCustomerNotificationContent(PaymentTransaction transaction, Map<String, Object> notificationData) {
        StringBuilder content = new StringBuilder();
        content.append("尊敬的客户，您的支付状态已更新。\n\n");
        content.append("交易ID：").append(transaction.getTransactionId()).append("\n");
        content.append("商户订单ID：").append(transaction.getOrderId()).append("\n");
        content.append("交易金额：¥").append(transaction.getAmount()).append("\n");
        content.append("状态：").append(notificationData.get("status")).append("\n");

        if (notificationData.containsKey("failure_reason")) {
            content.append("失败原因：").append(notificationData.get("failure_reason")).append("\n");
        }

        content.append("\n如有疑问，请联系客服。");
        return content.toString();
    }

    /**
     * 构建管理员通知主题
     */
    private String buildAdminNotificationSubject(PaymentTransaction transaction, String eventType) {
        switch (eventType) {
            case "PAYMENT_SUCCESS":
                return "支付成功通知";
            case "PAYMENT_FAILED":
                return "支付失败通知";
            case "REFUND_COMPLETED":
                return "退款成功通知";
            case "RISK_ALERT":
                return "风险告警通知";
            default:
                return "交易状态通知";
        }
    }

    /**
     * 构建管理员通知内容
     */
    private String buildAdminNotificationContent(PaymentTransaction transaction, Map<String, Object> notificationData) {
        StringBuilder content = new StringBuilder();
        content.append("系统管理员，有重要交易状态更新。\n\n");
        content.append("交易ID：").append(transaction.getTransactionId()).append("\n");
        content.append("商户ID：").append(transaction.getMerchantId()).append("\n");
        content.append("交易金额：¥").append(transaction.getAmount()).append("\n");
        content.append("状态：").append(notificationData.get("status")).append("\n");

        if (notificationData.containsKey("risk_level")) {
            content.append("风险等级：").append(notificationData.get("risk_level")).append("\n");
        }

        content.append("\n请及时关注并处理。");
        return content.toString();
    }

    /**
     * 构建系统通知内容
     */
    private String buildSystemNotificationContent(PaymentTransaction transaction, Map<String, Object> notificationData) {
        StringBuilder content = new StringBuilder();
        content.append("系统通知：\n\n");
        content.append("交易ID：").append(transaction.getTransactionId()).append("\n");
        content.append("商户ID：").append(transaction.getMerchantId()).append("\n");
        content.append("金额：¥").append(transaction.getAmount()).append("\n");
        content.append("状态：").append(notificationData.get("status")).append("\n");
        content.append("时间：").append(notificationData.getOrDefault("completed_at", LocalDateTime.now())).append("\n");
        return content.toString();
    }
}