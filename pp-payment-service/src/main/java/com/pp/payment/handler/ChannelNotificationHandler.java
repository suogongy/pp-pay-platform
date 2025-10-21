/**
 * 渠道通知处理器
 *
 * 处理来自支付渠道的异步通知，更新支付交易状态
 */

package com.pp.payment.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pp.common.events.notification.NotificationSentEvent;
import com.pp.common.events.notification.NotificationDeliveredEvent;
import com.pp.common.events.notification.NotificationFailedEvent;
import com.pp.payment.domain.PaymentTransaction;
import com.pp.payment.service.PaymentCommandService;
import com.pp.payment.service.PaymentQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 渠道通知处理器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChannelNotificationHandler {

    private final PaymentQueryService paymentQueryService;
    private final PaymentCommandService paymentCommandService;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    /**
     * 处理支付渠道异步通知
     */
    public void handleChannelNotification(String channelType, Map<String, Object> notificationData) {
        try {
            log.info("Handling channel notification from channel: {}, data: {}", channelType, notificationData);

            // 解析渠道通知数据
            ChannelNotificationData channelData = parseChannelNotification(channelType, notificationData);
            if (channelData == null) {
                log.warn("Failed to parse channel notification data");
                return;
            }

            // 查询支付交易
            PaymentTransaction transaction = paymentQueryService.findByChannelTransactionId(
                    channelData.getChannelTransactionId());
            if (transaction == null) {
                log.warn("Payment transaction not found for channel transaction ID: {}",
                        channelData.getChannelTransactionId());
                return;
            }

            // 验证商户匹配
            if (!transaction.getMerchantId().equals(channelData.getMerchantId())) {
                log.warn("Merchant ID mismatch for transaction: {}, expected: {}, actual: {}",
                        transaction.getTransactionId(), transaction.getMerchantId(), channelData.getMerchantId());
                return;
            }

            // 验证金额匹配
            if (!transaction.getAmount().equals(channelData.getAmount())) {
                log.warn("Amount mismatch for transaction: {}, expected: {}, actual: {}",
                        transaction.getTransactionId(), transaction.getAmount(), channelData.getAmount());
                return;
            }

            // 处理不同的支付状态
            switch (channelData.getStatus().toUpperCase()) {
                case "SUCCESS":
                case "COMPLETED":
                    handlePaymentSuccess(transaction, channelData);
                    break;
                case "FAILED":
                case "REJECTED":
                case "ERROR":
                    handlePaymentFailure(transaction, channelData);
                    break;
                case "PROCESSING":
                case "PENDING":
                    handlePaymentProcessing(transaction, channelData);
                    break;
                case "REFUNDED":
                case "PARTIAL_REFUNDED":
                    handlePaymentRefund(transaction, channelData);
                    break;
                default:
                    log.warn("Unknown payment status: {} for transaction: {}",
                            channelData.getStatus(), transaction.getTransactionId());
            }

        } catch (Exception e) {
            log.error("Failed to handle channel notification", e);
        }
    }

    /**
     * 处理支付成功
     */
    private void handlePaymentSuccess(PaymentTransaction transaction, ChannelNotificationData channelData) {
        try {
            log.info("Processing payment success for transaction: {}", transaction.getTransactionId());

            // 更新交易状态为成功
            paymentCommandService.completePayment(
                    transaction.getTransactionId(),
                    channelData.getChannelTransactionId(),
                    channelData.getChannelResponseCode(),
                    channelData.getChannelResponseMessage(),
                    channelData.getActualAmount()
            );

            // 发送成功通知给商户
            sendMerchantNotification(transaction, "PAYMENT_SUCCESS", Map.of(
                    "status", "COMPLETED",
                    "channel_transaction_id", channelData.getChannelTransactionId(),
                    "amount", channelData.getAmount(),
                    "actual_amount", channelData.getActualAmount(),
                    "completed_at", LocalDateTime.now()
            ));

            log.info("Payment success processed for transaction: {}", transaction.getTransactionId());

        } catch (Exception e) {
            log.error("Failed to process payment success for transaction: {}", transaction.getTransactionId(), e);
        }
    }

    /**
     * 处理支付失败
     */
    private void handlePaymentFailure(PaymentTransaction transaction, ChannelNotificationData channelData) {
        try {
            log.info("Processing payment failure for transaction: {}", transaction.getTransactionId());

            // 更新交易状态为失败
            paymentCommandService.failPayment(
                    transaction.getTransactionId(),
                    channelData.getChannelTransactionId(),
                    channelData.getChannelResponseCode(),
                    channelData.getChannelResponseMessage(),
                    channelData.getFailureReason()
            );

            // 发送失败通知给商户
            sendMerchantNotification(transaction, "PAYMENT_FAILED", Map.of(
                    "status", "FAILED",
                    "channel_transaction_id", channelData.getChannelTransactionId(),
                    "amount", channelData.getAmount(),
                    "failure_reason", channelData.getFailureReason(),
                    "error_code", channelData.getChannelResponseCode(),
                    "failed_at", LocalDateTime.now()
            ));

            log.info("Payment failure processed for transaction: {}", transaction.getTransactionId());

        } catch (Exception e) {
            log.error("Failed to process payment failure for transaction: {}", transaction.getTransactionId(), e);
        }
    }

    /**
     * 处理支付处理中
     */
    private void handlePaymentProcessing(PaymentTransaction transaction, ChannelNotificationData channelData) {
        try {
            log.info("Processing payment processing for transaction: {}", transaction.getTransactionId());

            // 更新交易状态为处理中
            paymentCommandService.updatePaymentProcessing(
                    transaction.getTransactionId(),
                    channelData.getChannelTransactionId(),
                    channelData.getChannelResponseMessage()
            );

            log.info("Payment processing updated for transaction: {}", transaction.getTransactionId());

        } catch (Exception e) {
            log.error("Failed to process payment processing for transaction: {}", transaction.getTransactionId(), e);
        }
    }

    /**
     * 处理退款
     */
    private void handlePaymentRefund(PaymentTransaction transaction, ChannelNotificationData channelData) {
        try {
            log.info("Processing payment refund for transaction: {}", transaction.getTransactionId());

            // 处理退款逻辑
            paymentCommandService.processRefund(
                    transaction.getTransactionId(),
                    channelData.getRefundId(),
                    channelData.getRefundAmount(),
                    channelData.getRefundReason()
            );

            // 发送退款通知给商户
            sendMerchantNotification(transaction, "PAYMENT_REFUND", Map.of(
                    "status", "REFUNDED",
                    "channel_transaction_id", channelData.getChannelTransactionId(),
                    "refund_id", channelData.getRefundId(),
                    "refund_amount", channelData.getRefundAmount(),
                    "refund_reason", channelData.getRefundReason(),
                    "refunded_at", LocalDateTime.now()
            ));

            log.info("Payment refund processed for transaction: {}", transaction.getTransactionId());

        } catch (Exception e) {
            log.error("Failed to process payment refund for transaction: {}", transaction.getTransactionId(), e);
        }
    }

    /**
     * 发送商户通知
     */
    private void sendMerchantNotification(PaymentTransaction transaction, String eventType, Map<String, Object> data) {
        try {
            // 发布通知事件
            NotificationSentEvent notificationEvent = new NotificationSentEvent(
                    java.util.UUID.randomUUID().toString(),
                    transaction.getMerchantId(),
                    transaction.getEventId(),
                    "PAYMENT_NOTIFICATION",
                    "MERCHANT",
                    getMerchantNotificationAddress(transaction),
                    String.format("支付%s通知", getEventTypeDescription(eventType)),
                    buildNotificationContent(transaction, eventType, data),
                    java.util.List.of("EMAIL", "WEBHOOK"),
                    "HIGH",
                    LocalDateTime.now(),
                    data
            );

            eventPublisher.publishEvent(notificationEvent);
            log.info("Merchant notification sent for transaction: {}, event: {}", transaction.getTransactionId(), eventType);

        } catch (Exception e) {
            log.error("Failed to send merchant notification for transaction: {}", transaction.getTransactionId(), e);
        }
    }

    /**
     * 解析渠道通知数据
     */
    private ChannelNotificationData parseChannelNotification(String channelType, Map<String, Object> notificationData) {
        try {
            // 根据不同渠道解析通知数据
            switch (channelType.toUpperCase()) {
                case "ALIPAY":
                    return parseAlipayNotification(notificationData);
                case "WECHAT":
                case "WECHAT_PAY":
                    return parseWechatNotification(notificationData);
                case "UNIONPAY":
                    return parseUnionpayNotification(notificationData);
                case "PAYPAL":
                    return parsePaypalNotification(notificationData);
                default:
                    log.warn("Unsupported channel type: {}", channelType);
                    return null;
            }

        } catch (Exception e) {
            log.error("Failed to parse channel notification for channel: {}", channelType, e);
            return null;
        }
    }

    /**
     * 解析支付宝通知
     */
    private ChannelNotificationData parseAlipayNotification(Map<String, Object> notificationData) {
        ChannelNotificationData data = new ChannelNotificationData();
        data.setChannelType("ALIPAY");
        data.setChannelTransactionId((String) notificationData.get("trade_no"));
        data.setMerchantId(Long.valueOf(notificationData.get("out_trade_no").toString().split("_")[0]));
        data.setAmount(new java.math.BigDecimal(notificationData.get("total_amount").toString()));
        data.setActualAmount(new java.math.BigDecimal(notificationData.get("receipt_amount").toString()));
        data.setStatus((String) notificationData.get("trade_status"));
        data.setChannelResponseCode((String) notificationData.get("code"));
        data.setChannelResponseMessage((String) notificationData.get("msg"));
        data.setProcessedAt(LocalDateTime.now());

        // 处理退款信息
        if (notificationData.containsKey("refund_fee")) {
            data.setRefundId((String) notificationData.get("out_request_no"));
            data.setRefundAmount(new java.math.BigDecimal(notificationData.get("refund_fee").toString()));
            data.setRefundReason((String) notificationData.get("refund_reason"));
        }

        return data;
    }

    /**
     * 解析微信支付通知
     */
    private ChannelNotificationData parseWechatNotification(Map<String, Object> notificationData) {
        ChannelNotificationData data = new ChannelNotificationData();
        data.setChannelType("WECHAT_PAY");
        data.setChannelTransactionId((String) notificationData.get("transaction_id"));
        data.setMerchantId(Long.valueOf(notificationData.get("out_trade_no").toString().split("_")[0]));
        data.setAmount(new java.math.BigDecimal(notificationData.get("total_fee").toString()).divide(new java.math.BigDecimal("100")));
        data.setActualAmount(new java.math.BigDecimal(notificationData.get("cash_fee").toString()).divide(new java.math.BigDecimal("100")));
        data.setStatus((String) notificationData.get("result_code"));
        data.setChannelResponseCode((String) notificationData.get("return_code"));
        data.setChannelResponseMessage((String) notificationData.get("return_msg"));
        data.setProcessedAt(LocalDateTime.now());

        return data;
    }

    /**
     * 解析银联通知
     */
    private ChannelNotificationData parseUnionpayNotification(Map<String, Object> notificationData) {
        ChannelNotificationData data = new ChannelNotificationData();
        data.setChannelType("UNIONPAY");
        data.setChannelTransactionId((String) notificationData.get("origRespMsg"));
        data.setMerchantId(Long.valueOf(notificationData.get("orderId").toString().split("_")[0]));
        data.setAmount(new java.math.BigDecimal(notificationData.get("orderAmount").toString()).divide(new java.math.BigDecimal("100")));
        data.setActualAmount(data.getAmount()); // 银联通常没有实际金额字段
        data.setStatus((String) notificationData.get("respCode"));
        data.setChannelResponseCode((String) notificationData.get("respCode"));
        data.setChannelResponseMessage((String) notificationData.get("respMsg"));
        data.setProcessedAt(LocalDateTime.now());

        return data;
    }

    /**
     * 解析PayPal通知
     */
    private ChannelNotificationData parsePaypalNotification(Map<String, Object> notificationData) {
        ChannelNotificationData data = new ChannelNotificationData();
        data.setChannelType("PAYPAL");
        data.setChannelTransactionId((String) notificationData.get("txn_id"));
        data.setMerchantId(Long.valueOf(notificationData.get("custom").toString()));
        data.setAmount(new java.math.BigDecimal(notificationData.get("mc_gross").toString()));
        data.setActualAmount(data.getAmount());
        data.setStatus((String) notificationData.get("payment_status"));
        data.setChannelResponseCode((String) notificationData.get("reason_code"));
        data.setChannelResponseMessage((String) notificationData.get("pending_reason"));
        data.setProcessedAt(LocalDateTime.now());

        return data;
    }

    /**
     * 获取商户通知地址
     */
    private String getMerchantNotificationAddress(PaymentTransaction transaction) {
        // TODO: 从商户配置获取通知地址
        return "merchant@" + transaction.getMerchantId() + ".example.com";
    }

    /**
     * 获取事件类型描述
     */
    private String getEventTypeDescription(String eventType) {
        switch (eventType) {
            case "PAYMENT_SUCCESS": return "成功";
            case "PAYMENT_FAILED": return "失败";
            case "PAYMENT_REFUND": return "退款";
            default: return "状态更新";
        }
    }

    /**
     * 构建通知内容
     */
    private String buildNotificationContent(PaymentTransaction transaction, String eventType, Map<String, Object> data) {
        StringBuilder content = new StringBuilder();
        content.append("您好，您的支付交易状态已更新。\n\n");
        content.append("交易ID：").append(transaction.getTransactionId()).append("\n");
        content.append("商户订单ID：").append(transaction.getOrderId()).append("\n");
        content.append("交易金额：¥").append(transaction.getAmount()).append("\n");
        content.append("状态：").append(getEventTypeDescription(eventType)).append("\n");

        if (data.containsKey("channel_transaction_id")) {
            content.append("渠道交易ID：").append(data.get("channel_transaction_id")).append("\n");
        }

        if (data.containsKey("failure_reason")) {
            content.append("失败原因：").append(data.get("failure_reason")).append("\n");
        }

        if (data.containsKey("refund_amount")) {
            content.append("退款金额：¥").append(data.get("refund_amount")).append("\n");
        }

        content.append("\n请及时处理相关业务。");

        return content.toString();
    }

    /**
     * 渠道通知数据
     */
    public static class ChannelNotificationData {
        private String channelType;
        private String channelTransactionId;
        private Long merchantId;
        private java.math.BigDecimal amount;
        private java.math.BigDecimal actualAmount;
        private String status;
        private String channelResponseCode;
        private String channelResponseMessage;
        private String failureReason;
        private String refundId;
        private java.math.BigDecimal refundAmount;
        private String refundReason;
        private LocalDateTime processedAt;

        // Getters and Setters
        public String getChannelType() { return channelType; }
        public void setChannelType(String channelType) { this.channelType = channelType; }

        public String getChannelTransactionId() { return channelTransactionId; }
        public void setChannelTransactionId(String channelTransactionId) { this.channelTransactionId = channelTransactionId; }

        public Long getMerchantId() { return merchantId; }
        public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }

        public java.math.BigDecimal getAmount() { return amount; }
        public void setAmount(java.math.BigDecimal amount) { this.amount = amount; }

        public java.math.BigDecimal getActualAmount() { return actualAmount; }
        public void setActualAmount(java.math.BigDecimal actualAmount) { this.actualAmount = actualAmount; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getChannelResponseCode() { return channelResponseCode; }
        public void setChannelResponseCode(String channelResponseCode) { this.channelResponseCode = channelResponseCode; }

        public String getChannelResponseMessage() { return channelResponseMessage; }
        public void setChannelResponseMessage(String channelResponseMessage) { this.channelResponseMessage = channelResponseMessage; }

        public String getFailureReason() { return failureReason; }
        public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

        public String getRefundId() { return refundId; }
        public void setRefundId(String refundId) { this.refundId = refundId; }

        public java.math.BigDecimal getRefundAmount() { return refundAmount; }
        public void setRefundAmount(java.math.BigDecimal refundAmount) { this.refundAmount = refundAmount; }

        public String getRefundReason() { return refundReason; }
        public void setRefundReason(String refundReason) { this.refundReason = refundReason; }

        public LocalDateTime getProcessedAt() { return processedAt; }
        public void setProcessedAt(LocalDateTime processedAt) { this.processedAt = processedAt; }
    }
}