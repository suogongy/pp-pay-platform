package com.pp.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pp.payment.domain.PaymentTransaction;
import com.pp.payment.domain.PaymentOrder;
import com.pp.payment.domain.PaymentRefund;
import com.pp.payment.repository.PaymentTransactionRepository;
import com.pp.payment.repository.PaymentOrderRepository;
import com.pp.payment.repository.PaymentRefundRepository;
import com.pp.payment.service.PaymentQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 支付查询服务实现类
 *
 * 负责处理所有支付相关的读操作（CQRS查询端）
 * 针对查询场景进行优化，支持复杂的查询和报表功能
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class PaymentQueryServiceImpl implements PaymentQueryService {

    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;

    @Autowired
    private PaymentOrderRepository paymentOrderRepository;

    @Autowired
    private PaymentRefundRepository paymentRefundRepository;

    @Override
    @Cacheable(value = "payment_transaction", key = "#transactionId", unless = "#result == null")
    public PaymentTransaction getPaymentTransaction(String transactionId) {
        log.debug("查询支付交易: transactionId={}", transactionId);
        return paymentTransactionRepository.selectById(transactionId);
    }

    @Override
    @Cacheable(value = "payment_transaction_by_order", key = "#orderId", unless = "#result == null")
    public PaymentTransaction getPaymentTransactionByOrderId(String orderId) {
        log.debug("根据订单ID查询支付交易: orderId={}", orderId);
        return paymentTransactionRepository.findByOrderId(orderId);
    }

    @Override
    @Cacheable(value = "payment_transaction_by_channel", key = "#channelTransactionId", unless = "#result == null")
    public PaymentTransaction getPaymentTransactionByChannelTransactionId(String channelTransactionId) {
        log.debug("根据渠道交易ID查询支付交易: channelTransactionId={}", channelTransactionId);
        return paymentTransactionRepository.findByChannelTransactionId(channelTransactionId);
    }

    @Override
    public List<PaymentTransaction> getPaymentTransactionsByMerchantAndStatus(Long merchantId,
                                                                              PaymentTransaction.PaymentStatus status,
                                                                              int limit) {
        log.debug("查询商户支付交易: merchantId={}, status={}, limit={}", merchantId, status, limit);
        return paymentTransactionRepository.findByMerchantIdAndStatus(merchantId, status, limit);
    }

    @Override
    @Cacheable(value = "payment_order", key = "#orderId", unless = "#result == null")
    public PaymentOrder getPaymentOrder(String orderId) {
        log.debug("查询支付订单: orderId={}", orderId);
        return paymentOrderRepository.selectById(orderId);
    }

    @Override
    @Cacheable(value = "payment_order_merchant", key = "#merchantId + '_' + #merchantOrderId", unless = "#result == null")
    public PaymentOrder getPaymentOrderMerchantIdAndMerchantOrderId(Long merchantId, String merchantOrderId) {
        log.debug("根据商户订单ID查询支付订单: merchantId={}, merchantOrderId={}", merchantId, merchantOrderId);
        return paymentOrderRepository.findByMerchantIdAndMerchantOrderId(merchantId, merchantOrderId);
    }

    @Override
    public List<PaymentOrder> getPaymentOrdersByMerchantId(Long merchantId, int limit) {
        log.debug("查询商户支付订单: merchantId={}, limit={}", merchantId, limit);
        return paymentOrderRepository.findByMerchantId(merchantId, limit);
    }

    @Override
    public List<PaymentOrder> getPaymentOrdersByStatus(PaymentOrder.OrderStatus status, int limit) {
        log.debug("根据状态查询支付订单: status={}, limit={}", status, limit);
        return paymentOrderRepository.findByStatus(status, limit);
    }

    @Override
    @Cacheable(value = "payment_refund", key = "#refundId", unless = "#result == null")
    public PaymentRefund getPaymentRefund(String refundId) {
        log.debug("查询支付退款: refundId={}", refundId);
        return paymentRefundRepository.selectById(refundId);
    }

    @Override
    public List<PaymentRefund> getPaymentRefundsByOriginalTransactionId(String originalTransactionId) {
        log.debug("根据原交易ID查询退款记录: originalTransactionId={}", originalTransactionId);
        return paymentRefundRepository.findByOriginalTransactionId(originalTransactionId);
    }

    @Override
    public List<PaymentRefund> getPaymentRefundsByMerchantId(Long merchantId, int limit) {
        log.debug("查询商户退款记录: merchantId={}, limit={}", merchantId, limit);
        return paymentRefundRepository.findByMerchantId(merchantId, limit);
    }

    @Override
    public List<PaymentRefund> getPaymentRefundsByStatus(PaymentRefund.RefundStatus status, int limit) {
        log.debug("根据状态查询退款记录: status={}, limit={}", status, limit);
        return paymentRefundRepository.findByStatus(status, limit);
    }

    @Override
    @Cacheable(value = "merchant_transaction_stats", key = "#merchantId + '_' + #status + '_' + #startTime + '_' + #endTime")
    public Map<String, Object> getMerchantTransactionStatistics(Long merchantId,
                                                               PaymentTransaction.PaymentStatus status,
                                                               LocalDateTime startTime,
                                                               LocalDateTime endTime) {
        log.debug("统计商户交易数据: merchantId={}, status={}, startTime={}, endTime={}",
                merchantId, status, startTime, endTime);

        Map<String, Object> statistics = paymentTransactionRepository
                .countAndSumByMerchantAndTime(merchantId, status, startTime, endTime);

        // 确保返回的数据包含必要的字段
        Map<String, Object> result = new HashMap<>();
        result.put("count", statistics.getOrDefault("COUNT(*)", 0L));
        result.put("totalAmount", statistics.getOrDefault("COALESCE(SUM(amount), 0)", BigDecimal.ZERO));
        result.put("merchantId", merchantId);
        result.put("status", status);
        result.put("startTime", startTime);
        result.put("endTime", endTime);

        return result;
    }

    @Override
    @Cacheable(value = "merchant_refund_amount", key = "#merchantId")
    public BigDecimal getMerchantSuccessfulRefundAmount(Long merchantId) {
        log.debug("统计商户成功退款金额: merchantId={}", merchantId);
        return paymentRefundRepository.sumSuccessfulRefundAmount(merchantId);
    }

    @Override
    @Cacheable(value = "merchant_payment_overview", key = "#merchantId + '_' + #days")
    public Map<String, Object> getMerchantPaymentOverview(Long merchantId, int days) {
        log.debug("查询商户支付概览: merchantId={}, days={}", merchantId, days);

        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.minusDays(days);

        Map<String, Object> overview = new HashMap<>();
        overview.put("merchantId", merchantId);
        overview.put("days", days);
        overview.put("startTime", startTime);
        overview.put("endTime", endTime);

        // 统计各状态交易数量
        Map<PaymentTransaction.PaymentStatus, Long> statusStats = getTransactionStatusStatistics(merchantId, startTime, endTime);
        overview.put("transactionStatusStats", statusStats);

        // 计算总交易金额
        Map<String, Object> successStats = getMerchantTransactionStatistics(
                merchantId, PaymentTransaction.PaymentStatus.SUCCESS, startTime, endTime);
        overview.put("totalAmount", successStats.get("totalAmount"));
        overview.put("successCount", successStats.get("count"));

        // 统计退款金额
        BigDecimal refundAmount = getMerchantSuccessfulRefundAmount(merchantId);
        overview.put("refundAmount", refundAmount);

        // 计算实际收入
        BigDecimal totalAmount = (BigDecimal) successStats.get("totalAmount");
        BigDecimal actualIncome = totalAmount.subtract(refundAmount);
        overview.put("actualIncome", actualIncome);

        return overview;
    }

    @Override
    @Cacheable(value = "transaction_status_stats", key = "#merchantId + '_' + #startTime + '_' + #endTime")
    public Map<PaymentTransaction.PaymentStatus, Long> getTransactionStatusStatistics(Long merchantId,
                                                                                      LocalDateTime startTime,
                                                                                      LocalDateTime endTime) {
        log.debug("查询交易状态统计: merchantId={}, startTime={}, endTime={}", merchantId, startTime, endTime);

        Map<PaymentTransaction.PaymentStatus, Long> statistics = new HashMap<>();

        // 查询各状态交易数量
        for (PaymentTransaction.PaymentStatus status : PaymentTransaction.PaymentStatus.values()) {
            Map<String, Object> result = getMerchantTransactionStatistics(merchantId, status, startTime, endTime);
            Long count = ((Number) result.get("count")).longValue();
            if (count > 0) {
                statistics.put(status, count);
            }
        }

        return statistics;
    }

    @Override
    @Cacheable(value = "payment_method_stats", key = "#merchantId + '_' + #startTime + '_' + #endTime")
    public Map<String, Long> getPaymentMethodStatistics(Long merchantId,
                                                       LocalDateTime startTime,
                                                       LocalDateTime endTime) {
        log.debug("查询支付方式统计: merchantId={}, startTime={}, endTime={}", merchantId, startTime, endTime);

        Map<String, Long> statistics = new HashMap<>();

        // 构建查询条件
        QueryWrapper<PaymentTransaction> queryWrapper = new QueryWrapper<>();
        if (merchantId != null) {
            queryWrapper.eq("merchant_id", merchantId);
        }
        queryWrapper.between("created_at", startTime, endTime);

        List<PaymentTransaction> transactions = paymentTransactionRepository.selectList(queryWrapper);

        // 统计各支付方式数量
        transactions.stream()
                .filter(t -> StringUtils.hasText(t.getPaymentMethod()))
                .collect(Collectors.groupingBy(PaymentTransaction::getPaymentMethod, Collectors.counting()))
                .forEach(statistics::put);

        return statistics;
    }

    @Override
    @Cacheable(value = "channel_stats", key = "#merchantId + '_' + #startTime + '_' + #endTime")
    public Map<String, Object> getChannelStatistics(Long merchantId,
                                                   LocalDateTime startTime,
                                                   LocalDateTime endTime) {
        log.debug("查询渠道统计: merchantId={}, startTime={}, endTime={}", merchantId, startTime, endTime);

        Map<String, Object> statistics = new HashMap<>();

        // 构建查询条件
        QueryWrapper<PaymentTransaction> queryWrapper = new QueryWrapper<>();
        if (merchantId != null) {
            queryWrapper.eq("merchant_id", merchantId);
        }
        queryWrapper.between("created_at", startTime, endTime);

        List<PaymentTransaction> transactions = paymentTransactionRepository.selectList(queryWrapper);

        // 按渠道分组统计
        Map<String, List<PaymentTransaction>> channelGroups = transactions.stream()
                .filter(t -> StringUtils.hasText(t.getChannelId()))
                .collect(Collectors.groupingBy(PaymentTransaction::getChannelId));

        List<Map<String, Object>> channelStats = new ArrayList<>();
        for (Map.Entry<String, List<PaymentTransaction>> entry : channelGroups.entrySet()) {
            String channelId = entry.getKey();
            List<PaymentTransaction> channelTransactions = entry.getValue();

            Map<String, Object> channelStat = new HashMap<>();
            channelStat.put("channelId", channelId);
            channelStat.put("totalCount", channelTransactions.size());

            // 成功交易数量和金额
            long successCount = channelTransactions.stream()
                    .filter(t -> t.getStatus() == PaymentTransaction.PaymentStatus.SUCCESS)
                    .count();
            channelStat.put("successCount", successCount);

            BigDecimal totalAmount = channelTransactions.stream()
                    .filter(t -> t.getStatus() == PaymentTransaction.PaymentStatus.SUCCESS)
                    .map(PaymentTransaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            channelStat.put("totalAmount", totalAmount);

            // 计算成功率
            double successRate = channelTransactions.isEmpty() ? 0.0 : (double) successCount / channelTransactions.size() * 100;
            channelStat.put("successRate", successRate);

            channelStats.add(channelStat);
        }

        statistics.put("channels", channelStats);
        statistics.put("totalChannels", channelGroups.size());

        return statistics;
    }

    @Override
    @Cacheable(value = "payment_trend_data", key = "#merchantId + '_' + #startTime + '_' + #endTime + '_' + #interval")
    public List<Map<String, Object>> getPaymentTrendData(Long merchantId,
                                                         LocalDateTime startTime,
                                                         LocalDateTime endTime,
                                                         String interval) {
        log.debug("查询支付趋势数据: merchantId={}, startTime={}, endTime={}, interval={}",
                merchantId, startTime, endTime, interval);

        List<Map<String, Object>> trendData = new ArrayList<>();

        // 构建查询条件
        QueryWrapper<PaymentTransaction> queryWrapper = new QueryWrapper<>();
        if (merchantId != null) {
            queryWrapper.eq("merchant_id", merchantId);
        }
        queryWrapper.between("created_at", startTime, endTime);
        queryWrapper.orderByAsc("created_at");

        List<PaymentTransaction> transactions = paymentTransactionRepository.selectList(queryWrapper);

        // 根据时间间隔分组统计
        DateTimeFormatter formatter;
        LocalDateTime currentTime = startTime;

        switch (interval.toUpperCase()) {
            case "HOUR":
                formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH");
                break;
            case "DAY":
                formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
                break;
            case "WEEK":
                formatter = DateTimeFormatter.ofPattern("yyyy-'W'ww");
                break;
            case "MONTH":
                formatter = DateTimeFormatter.ofPattern("yyyy-MM");
                break;
            default:
                formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        }

        while (!currentTime.isAfter(endTime)) {
            String timeKey = currentTime.format(formatter);
            LocalDateTime nextTime = calculateNextTime(currentTime, interval);

            // 筛选当前时间段的交易
            List<PaymentTransaction> periodTransactions = transactions.stream()
                    .filter(t -> !t.getCreatedAt().isBefore(currentTime) && t.getCreatedAt().isBefore(nextTime))
                    .collect(Collectors.toList());

            Map<String, Object> periodData = new HashMap<>();
            periodData.put("timeKey", timeKey);
            periodData.put("startTime", currentTime);
            periodData.put("endTime", nextTime);
            periodData.put("totalCount", periodTransactions.size());

            long successCount = periodTransactions.stream()
                    .filter(t -> t.getStatus() == PaymentTransaction.PaymentStatus.SUCCESS)
                    .count();
            periodData.put("successCount", successCount);

            BigDecimal totalAmount = periodTransactions.stream()
                    .filter(t -> t.getStatus() == PaymentTransaction.PaymentStatus.SUCCESS)
                    .map(PaymentTransaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            periodData.put("totalAmount", totalAmount);

            trendData.add(periodData);
            currentTime = nextTime;
        }

        return trendData;
    }

    @Override
    public Map<String, Object> searchPaymentTransactions(Long merchantId,
                                                        PaymentTransaction.PaymentStatus status,
                                                        String paymentMethod,
                                                        String channelId,
                                                        BigDecimal minAmount,
                                                        BigDecimal maxAmount,
                                                        LocalDateTime startTime,
                                                        LocalDateTime endTime,
                                                        int page,
                                                        int size) {
        log.debug("搜索支付交易: merchantId={}, status={}, paymentMethod={}, channelId={}, " +
                "minAmount={}, maxAmount={}, startTime={}, endTime={}, page={}, size={}",
                merchantId, status, paymentMethod, channelId, minAmount, maxAmount, startTime, endTime, page, size);

        // 构建查询条件
        QueryWrapper<PaymentTransaction> queryWrapper = new QueryWrapper<>();

        if (merchantId != null) {
            queryWrapper.eq("merchant_id", merchantId);
        }
        if (status != null) {
            queryWrapper.eq("status", status);
        }
        if (StringUtils.hasText(paymentMethod)) {
            queryWrapper.eq("payment_method", paymentMethod);
        }
        if (StringUtils.hasText(channelId)) {
            queryWrapper.eq("channel_id", channelId);
        }
        if (minAmount != null) {
            queryWrapper.ge("amount", minAmount);
        }
        if (maxAmount != null) {
            queryWrapper.le("amount", maxAmount);
        }
        if (startTime != null) {
            queryWrapper.ge("created_at", startTime);
        }
        if (endTime != null) {
            queryWrapper.le("created_at", endTime);
        }

        queryWrapper.orderByDesc("created_at");

        // 分页查询
        Page<PaymentTransaction> pageParam = new Page<>(page, size);
        Page<PaymentTransaction> resultPage = paymentTransactionRepository.selectPage(pageParam, queryWrapper);

        Map<String, Object> result = new HashMap<>();
        result.put("records", resultPage.getRecords());
        result.put("total", resultPage.getTotal());
        result.put("current", resultPage.getCurrent());
        result.put("size", resultPage.getSize());
        result.put("pages", resultPage.getPages());

        return result;
    }

    @Override
    public boolean existsPaymentTransaction(String transactionId) {
        log.debug("检查交易是否存在: transactionId={}", transactionId);
        return paymentTransactionRepository.selectById(transactionId) != null;
    }

    @Override
    public boolean existsMerchantOrder(Long merchantId, String merchantOrderId) {
        log.debug("检查商户订单是否存在: merchantId={}, merchantOrderId={}", merchantId, merchantOrderId);
        return paymentOrderRepository.findByMerchantIdAndMerchantOrderId(merchantId, merchantOrderId) != null;
    }

    /**
     * 计算下一个时间点
     */
    private LocalDateTime calculateNextTime(LocalDateTime currentTime, String interval) {
        switch (interval.toUpperCase()) {
            case "HOUR":
                return currentTime.plusHours(1);
            case "DAY":
                return currentTime.plusDays(1);
            case "WEEK":
                return currentTime.plusWeeks(1);
            case "MONTH":
                return currentTime.plusMonths(1);
            default:
                return currentTime.plusDays(1);
        }
    }
}