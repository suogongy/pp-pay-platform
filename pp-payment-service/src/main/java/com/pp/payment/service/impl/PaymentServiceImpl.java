package com.pp.payment.service.impl;

import com.pp.payment.domain.PaymentTransaction;
import com.pp.payment.domain.PaymentOrder;
import com.pp.payment.domain.PaymentRefund;
import com.pp.payment.service.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.*;

/**
 * 支付应用服务实现类
 *
 * 提供高级的支付业务操作，协调命令服务和查询服务
 * 实现复杂的业务流程和用例
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class PaymentServiceImpl implements PaymentService {

    @Autowired
    private PaymentCommandService paymentCommandService;

    @Autowired
    private PaymentQueryService paymentQueryService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentTransaction createAndProcessPaymentOrder(Long merchantId, String merchantOrderId,
                                                          String subject, String description,
                                                          BigDecimal orderAmount, String paymentMethod,
                                                          String channelId, String customerId,
                                                          String notifyUrl, String returnUrl) {
        log.info("创建并处理支付订单: merchantId={}, merchantOrderId={}, amount={}",
                merchantId, merchantOrderId, orderAmount);

        // 创建支付订单
        PaymentOrder order = paymentCommandService.createPaymentOrder(
                merchantId, merchantOrderId, subject, description,
                orderAmount, notifyUrl, returnUrl);

        // 创建支付交易
        PaymentTransaction transaction = paymentCommandService.createPayment(
                order.getOrderId(), merchantId, orderAmount, paymentMethod,
                channelId, customerId);

        log.info("支付订单和交易创建完成: orderId={}, transactionId={}",
                order.getOrderId(), transaction.getTransactionId());

        return transaction;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentTransaction processPaymentRequest(String orderId, Long merchantId, BigDecimal amount,
                                                   String paymentMethod, String channelId, String customerId,
                                                   String clientIp, String userAgent) {
        log.info("处理支付请求: orderId={}, merchantId={}, amount={}", orderId, merchantId, amount);

        // 验证支付请求
        Map<String, Object> validationResult = validatePaymentRequest(merchantId, null, amount);
        if (!(Boolean) validationResult.get("valid")) {
            throw new IllegalArgumentException("支付请求验证失败: " + validationResult.get("message"));
        }

        // 查询订单信息
        PaymentOrder order = paymentQueryService.getPaymentOrder(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在: " + orderId);
        }

        // 创建支付交易
        PaymentTransaction transaction = paymentCommandService.createPayment(
                orderId, merchantId, amount, paymentMethod, channelId, customerId);

        // 设置客户端信息
        transaction.setClientIp(clientIp);
        transaction.setUserAgent(userAgent);

        // 开始处理支付
        paymentCommandService.beginPaymentProcessing(transaction.getTransactionId());

        log.info("支付请求处理完成: transactionId={}", transaction.getTransactionId());
        return transaction;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> processPaymentCallback(String transactionId, String channelTransactionId,
                                                      String status, BigDecimal actualAmount,
                                                      BigDecimal feeAmount, String failureReason) {
        log.info("处理支付回调: transactionId={}, channelTransactionId={}, status={}",
                transactionId, channelTransactionId, status);

        Map<String, Object> result = new HashMap<>();
        PaymentTransaction transaction = paymentQueryService.getPaymentTransaction(transactionId);

        if (transaction == null) {
            result.put("success", false);
            result.put("message", "交易不存在");
            return result;
        }

        try {
            switch (status.toUpperCase()) {
                case "SUCCESS":
                case "COMPLETED":
                    paymentCommandService.completePayment(transactionId, channelTransactionId,
                            actualAmount, feeAmount);
                    result.put("success", true);
                    result.put("message", "支付成功");
                    break;
                case "FAILED":
                case "ERROR":
                    paymentCommandService.failPayment(transactionId, failureReason);
                    result.put("success", false);
                    result.put("message", "支付失败");
                    break;
                default:
                    result.put("success", false);
                    result.put("message", "未知的状态: " + status);
            }
        } catch (Exception e) {
            log.error("处理支付回调失败: transactionId={}", transactionId, e);
            result.put("success", false);
            result.put("message", "处理失败: " + e.getMessage());
        }

        result.put("transactionId", transactionId);
        result.put("status", status);
        return result;
    }

    @Override
    public Map<String, Object> queryPaymentStatus(String transactionId) {
        log.debug("查询支付状态: transactionId={}", transactionId);

        PaymentTransaction transaction = paymentQueryService.getPaymentTransaction(transactionId);
        if (transaction == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("exists", false);
            result.put("message", "交易不存在");
            return result;
        }

        Map<String, Object> result = new HashMap<>();
        result.put("exists", true);
        result.put("transactionId", transaction.getTransactionId());
        result.put("orderId", transaction.getOrderId());
        result.put("merchantId", transaction.getMerchantId());
        result.put("amount", transaction.getAmount());
        result.put("currency", transaction.getCurrency());
        result.put("status", transaction.getStatus());
        result.put("paymentMethod", transaction.getPaymentMethod());
        result.put("channelId", transaction.getChannelId());
        result.put("createdAt", transaction.getCreatedAt());
        result.put("updatedAt", transaction.getUpdatedAt());

        if (transaction.getStatus() == PaymentTransaction.PaymentStatus.SUCCESS) {
            result.put("completedAt", transaction.getCompletedAt());
            result.put("actualAmount", transaction.getActualAmount());
            result.put("feeAmount", transaction.getFeeAmount());
            result.put("channelTransactionId", transaction.getChannelTransactionId());
        }

        if (transaction.getStatus() == PaymentTransaction.PaymentStatus.FAILED) {
            result.put("failureReason", transaction.getFailureReason());
        }

        return result;
    }

    @Override
    public Map<String, Object> queryOrderPaymentStatus(String orderId) {
        log.debug("查询订单支付状态: orderId={}", orderId);

        PaymentOrder order = paymentQueryService.getPaymentOrder(orderId);
        if (order == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("exists", false);
            result.put("message", "订单不存在");
            return result;
        }

        PaymentTransaction transaction = paymentQueryService.getPaymentTransactionByOrderId(orderId);

        Map<String, Object> result = new HashMap<>();
        result.put("exists", true);
        result.put("orderId", order.getOrderId());
        result.put("merchantOrderId", order.getMerchantOrderId());
        result.put("merchantId", order.getMerchantId());
        result.put("orderAmount", order.getOrderAmount());
        result.put("currency", order.getCurrency());
        result.put("subject", order.getSubject());
        result.put("orderStatus", order.getStatus());
        result.put("createdAt", order.getCreatedAt());
        result.put("expiredAt", order.getExpiredAt());

        if (transaction != null) {
            result.put("hasPayment", true);
            result.put("transactionId", transaction.getTransactionId());
            result.put("paymentStatus", transaction.getStatus());
            result.put("paymentMethod", transaction.getPaymentMethod());
            result.put("channelId", transaction.getChannelId());
            result.put("paymentCreatedAt", transaction.getCreatedAt());

            if (transaction.getStatus() == PaymentTransaction.PaymentStatus.SUCCESS) {
                result.put("paymentCompletedAt", transaction.getCompletedAt());
                result.put("actualAmount", transaction.getActualAmount());
            }
        } else {
            result.put("hasPayment", false);
        }

        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentRefund applyRefund(String originalTransactionId, BigDecimal refundAmount,
                                    String refundReason, String operatorId,
                                    PaymentRefund.OperatorType operatorType) {
        log.info("申请退款: originalTransactionId={}, refundAmount={}, operatorId={}",
                originalTransactionId, refundAmount, operatorId);

        return paymentCommandService.requestRefund(
                originalTransactionId, refundAmount, refundReason, operatorId, operatorType);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> processRefundCallback(String refundId, String channelRefundId,
                                                     String status, String failureReason) {
        log.info("处理退款回调: refundId={}, channelRefundId={}, status={}",
                refundId, channelRefundId, status);

        Map<String, Object> result = new HashMap<>();
        PaymentRefund refund = paymentQueryService.getPaymentRefund(refundId);

        if (refund == null) {
            result.put("success", false);
            result.put("message", "退款记录不存在");
            return result;
        }

        try {
            switch (status.toUpperCase()) {
                case "SUCCESS":
                case "COMPLETED":
                    paymentCommandService.completeRefund(refundId, channelRefundId, status);
                    result.put("success", true);
                    result.put("message", "退款成功");
                    break;
                case "FAILED":
                case "ERROR":
                    paymentCommandService.failRefund(refundId, failureReason);
                    result.put("success", false);
                    result.put("message", "退款失败");
                    break;
                default:
                    result.put("success", false);
                    result.put("message", "未知的状态: " + status);
            }
        } catch (Exception e) {
            log.error("处理退款回调失败: refundId={}", refundId, e);
            result.put("success", false);
            result.put("message", "处理失败: " + e.getMessage());
        }

        result.put("refundId", refundId);
        result.put("status", status);
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelPayment(String transactionId, String reason) {
        log.info("取消支付: transactionId={}, reason={}", transactionId, reason);

        try {
            paymentCommandService.cancelPayment(transactionId, reason);
            return true;
        } catch (Exception e) {
            log.error("取消支付失败: transactionId={}", transactionId, e);
            return false;
        }
    }

    @Override
    public Map<String, Object> getMerchantPaymentSummary(Long merchantId, int days) {
        log.debug("获取商户支付概览: merchantId={}, days={}", merchantId, days);
        return paymentQueryService.getMerchantPaymentOverview(merchantId, days);
    }

    @Override
    public Map<String, Object> getMerchantTransactions(Long merchantId,
                                                       PaymentTransaction.PaymentStatus status,
                                                       LocalDateTime startTime,
                                                       LocalDateTime endTime,
                                                       int page, int size) {
        log.debug("获取商户交易列表: merchantId={}, status={}, page={}, size={}",
                merchantId, status, page, size);

        return paymentQueryService.searchPaymentTransactions(
                merchantId, status, null, null, null, null, startTime, endTime, page, size);
    }

    @Override
    public Map<String, Object> getMerchantRefunds(Long merchantId,
                                                  PaymentRefund.RefundStatus status,
                                                  LocalDateTime startTime,
                                                  LocalDateTime endTime,
                                                  int page, int size) {
        log.debug("获取商户退款列表: merchantId={}, status={}, page={}, size={}",
                merchantId, status, page, size);

        // 构建查询条件
        if (status != null) {
            List<PaymentRefund> refunds = paymentQueryService.getPaymentRefundsByStatus(status, size * page);

            int total = refunds.size();
            int startIndex = (page - 1) * size;
            int endIndex = Math.min(startIndex + size, total);

            List<PaymentRefund> pageData = refunds.subList(startIndex, endIndex);

            Map<String, Object> result = new HashMap<>();
            result.put("records", pageData);
            result.put("total", (long) total);
            result.put("current", (long) page);
            result.put("size", (long) size);
            result.put("pages", (long) Math.ceil((double) total / size));

            return result;
        } else {
            List<PaymentRefund> refunds = paymentQueryService.getPaymentRefundsByMerchantId(merchantId, size * page);

            int total = refunds.size();
            int startIndex = (page - 1) * size;
            int endIndex = Math.min(startIndex + size, total);

            List<PaymentRefund> pageData = refunds.subList(startIndex, endIndex);

            Map<String, Object> result = new HashMap<>();
            result.put("records", pageData);
            result.put("total", (long) total);
            result.put("current", (long) page);
            result.put("size", (long) size);
            result.put("pages", (long) Math.ceil((double) total / size));

            return result;
        }
    }

    @Override
    public Map<String, Object> validatePaymentRequest(Long merchantId, String merchantOrderId, BigDecimal amount) {
        log.debug("验证支付请求: merchantId={}, merchantOrderId={}, amount={}",
                merchantId, merchantOrderId, amount);

        Map<String, Object> result = new HashMap<>();

        // 验证商户ID
        if (merchantId == null || merchantId <= 0) {
            result.put("valid", false);
            result.put("message", "商户ID无效");
            return result;
        }

        // 验证金额
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            result.put("valid", false);
            result.put("message", "支付金额必须大于0");
            return result;
        }

        // 如果提供了商户订单ID，验证是否重复
        if (StringUtils.hasText(merchantOrderId)) {
            boolean exists = paymentQueryService.existsMerchantOrder(merchantId, merchantOrderId);
            if (exists) {
                result.put("valid", false);
                result.put("message", "商户订单ID已存在");
                return result;
            }
        }

        result.put("valid", true);
        result.put("message", "验证通过");
        return result;
    }

    @Override
    public Map<String, Object> getPaymentReport(Long merchantId, String reportType,
                                               LocalDate startDate, LocalDate endDate) {
        log.debug("获取支付统计报表: merchantId={}, reportType={}, startDate={}, endDate={}",
                merchantId, reportType, startDate, endDate);

        Map<String, Object> report = new HashMap<>();
        report.put("merchantId", merchantId);
        report.put("reportType", reportType);
        report.put("startDate", startDate);
        report.put("endDate", endDate);

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(23, 59, 59);

        // 获取状态统计
        Map<PaymentTransaction.PaymentStatus, Long> statusStats =
                paymentQueryService.getTransactionStatusStatistics(merchantId, startDateTime, endDateTime);
        report.put("statusStatistics", statusStats);

        // 获取支付方式统计
        Map<String, Long> methodStats =
                paymentQueryService.getPaymentMethodStatistics(merchantId, startDateTime, endDateTime);
        report.put("methodStatistics", methodStats);

        // 获取渠道统计
        Map<String, Object> channelStats =
                paymentQueryService.getChannelStatistics(merchantId, startDateTime, endDateTime);
        report.put("channelStatistics", channelStats);

        // 获取趋势数据
        String interval = determineInterval(reportType);
        List<Map<String, Object>> trendData =
                paymentQueryService.getPaymentTrendData(merchantId, startDateTime, endDateTime, interval);
        report.put("trendData", trendData);

        return report;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> batchProcessExpiredTransactions() {
        log.info("批量处理过期交易");

        int processedCount = paymentCommandService.processExpiredTransactions();

        Map<String, Object> result = new HashMap<>();
        result.put("processedCount", processedCount);
        result.put("processTime", LocalDateTime.now());

        log.info("批量处理过期交易完成，处理数量: {}", processedCount);
        return result;
    }

    @Override
    public Map<String, Object> getChannelConfig(String channelId) {
        log.debug("获取支付渠道配置: channelId={}", channelId);

        // TODO: 实现渠道配置查询逻辑
        Map<String, Object> config = new HashMap<>();
        config.put("channelId", channelId);
        config.put("channelName", "示例渠道");
        config.put("enabled", true);
        config.put("supportedMethods", Arrays.asList("ALIPAY", "WECHAT", "BANK_CARD"));

        return config;
    }

    @Override
    public Map<String, Object> checkSystemHealth() {
        log.debug("检查支付系统健康状态");

        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("timestamp", LocalDateTime.now());
        health.put("service", "payment-service");

        // TODO: 添加更多的健康检查项
        health.put("database", "UP");
        health.put("redis", "UP");
        health.put("rocketmq", "UP");

        return health;
    }

    /**
     * 根据报表类型确定时间间隔
     */
    private String determineInterval(String reportType) {
        switch (reportType.toLowerCase()) {
            case "daily":
                return "HOUR";
            case "weekly":
                return "DAY";
            case "monthly":
                return "WEEK";
            default:
                return "DAY";
        }
    }
}