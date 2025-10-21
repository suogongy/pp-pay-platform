package com.pp.payment.service.impl;

import com.pp.payment.domain.PaymentTransaction;
import com.pp.payment.domain.PaymentOrder;
import com.pp.payment.domain.PaymentRefund;
import com.pp.payment.repository.PaymentTransactionRepository;
import com.pp.payment.repository.PaymentOrderRepository;
import com.pp.payment.repository.PaymentRefundRepository;
import com.pp.payment.service.PaymentCommandService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 支付命令服务实现类
 *
 * 负责处理所有支付相关的写操作（CQRS命令端）
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class PaymentCommandServiceImpl implements PaymentCommandService {

    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;

    @Autowired
    private PaymentOrderRepository paymentOrderRepository;

    @Autowired
    private PaymentRefundRepository paymentRefundRepository;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentTransaction createPayment(String orderId, Long merchantId, BigDecimal amount,
                                           String paymentMethod, String channelId, String customerId) {
        log.info("创建支付交易: orderId={}, merchantId={}, amount={}", orderId, merchantId, amount);

        // 验证订单是否存在
        PaymentOrder order = paymentOrderRepository.selectById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在: " + orderId);
        }

        // 验证商户匹配
        if (!order.getMerchantId().equals(merchantId)) {
            throw new IllegalArgumentException("订单商户ID不匹配");
        }

        // 验证金额匹配
        if (order.getOrderAmount().compareTo(amount) != 0) {
            throw new IllegalArgumentException("支付金额与订单金额不匹配");
        }

        // 检查是否已有支付记录
        PaymentTransaction existingTransaction = paymentTransactionRepository.findByOrderId(orderId);
        if (existingTransaction != null && !existingTransaction.getStatus().equals(PaymentTransaction.PaymentStatus.FAILED)) {
            throw new IllegalStateException("订单已有未完成的支付记录");
        }

        // 创建支付交易
        PaymentTransaction transaction = PaymentTransaction.create(
                orderId, merchantId, amount, paymentMethod, channelId, customerId);

        // 保存到数据库
        paymentTransactionRepository.insert(transaction);

        // 更新订单状态
        order.beginPayment(transaction.getTransactionId());
        paymentOrderRepository.updateById(order);

        log.info("支付交易创建成功: transactionId={}", transaction.getTransactionId());
        return transaction;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void beginPaymentProcessing(String transactionId) {
        log.info("开始处理支付: transactionId={}", transactionId);

        PaymentTransaction transaction = paymentTransactionRepository.selectById(transactionId);
        if (transaction == null) {
            throw new IllegalArgumentException("支付交易不存在: " + transactionId);
        }

        transaction.beginProcessing();
        paymentTransactionRepository.updateById(transaction);

        log.info("支付处理开始: transactionId={}", transactionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completePayment(String transactionId, String channelTransactionId,
                               BigDecimal actualAmount, BigDecimal feeAmount) {
        log.info("完成支付: transactionId={}, channelTransactionId={}, actualAmount={}",
                transactionId, channelTransactionId, actualAmount);

        PaymentTransaction transaction = paymentTransactionRepository.selectById(transactionId);
        if (transaction == null) {
            throw new IllegalArgumentException("支付交易不存在: " + transactionId);
        }

        // 完成支付交易
        transaction.complete(channelTransactionId, actualAmount, feeAmount);
        paymentTransactionRepository.updateById(transaction);

        // 更新订单状态
        if (StringUtils.hasText(transaction.getOrderId())) {
            PaymentOrder order = paymentOrderRepository.selectById(transaction.getOrderId());
            if (order != null) {
                order.paymentSuccess();
                paymentOrderRepository.updateById(order);
            }
        }

        log.info("支付完成: transactionId={}", transactionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void failPayment(String transactionId, String failureReason) {
        log.info("支付失败: transactionId={}, reason={}", transactionId, failureReason);

        PaymentTransaction transaction = paymentTransactionRepository.selectById(transactionId);
        if (transaction == null) {
            throw new IllegalArgumentException("支付交易不存在: " + transactionId);
        }

        transaction.fail(failureReason);
        paymentTransactionRepository.updateById(transaction);

        // 更新订单状态
        if (StringUtils.hasText(transaction.getOrderId())) {
            PaymentOrder order = paymentOrderRepository.selectById(transaction.getOrderId());
            if (order != null) {
                order.cancel(failureReason);
                paymentOrderRepository.updateById(order);
            }
        }

        log.info("支付失败处理完成: transactionId={}", transactionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelPayment(String transactionId, String reason) {
        log.info("取消支付: transactionId={}, reason={}", transactionId, reason);

        PaymentTransaction transaction = paymentTransactionRepository.selectById(transactionId);
        if (transaction == null) {
            throw new IllegalArgumentException("支付交易不存在: " + transactionId);
        }

        transaction.cancel(reason);
        paymentTransactionRepository.updateById(transaction);

        // 更新订单状态
        if (StringUtils.hasText(transaction.getOrderId())) {
            PaymentOrder order = paymentOrderRepository.selectById(transaction.getOrderId());
            if (order != null) {
                order.cancel(reason);
                paymentOrderRepository.updateById(order);
            }
        }

        log.info("支付取消完成: transactionId={}", transactionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentOrder createPaymentOrder(Long merchantId, String merchantOrderId,
                                          String subject, String description,
                                          BigDecimal orderAmount, String notifyUrl,
                                          String returnUrl) {
        log.info("创建支付订单: merchantId={}, merchantOrderId={}, amount={}",
                merchantId, merchantOrderId, orderAmount);

        // 检查是否已存在相同商户订单ID的订单
        PaymentOrder existingOrder = paymentOrderRepository.findByMerchantIdAndMerchantOrderId(
                merchantId, merchantOrderId);
        if (existingOrder != null) {
            throw new IllegalStateException("商户订单ID已存在: " + merchantOrderId);
        }

        // 创建订单
        PaymentOrder order = PaymentOrder.create(
                merchantId, merchantOrderId, subject, description,
                orderAmount, notifyUrl, returnUrl);

        paymentOrderRepository.insert(order);

        log.info("支付订单创建成功: orderId={}", order.getOrderId());
        return order;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void beginOrderPayment(String orderId, String transactionId) {
        log.info("开始订单支付: orderId={}, transactionId={}", orderId, transactionId);

        PaymentOrder order = paymentOrderRepository.selectById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在: " + orderId);
        }

        order.beginPayment(transactionId);
        paymentOrderRepository.updateById(order);

        log.info("订单支付开始: orderId={}", orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeOrderPayment(String orderId) {
        log.info("完成订单支付: orderId={}", orderId);

        PaymentOrder order = paymentOrderRepository.selectById(orderId);
        if (order == null) {
            throw new IllegalArgumentException("订单不存在: " + orderId);
        }

        order.paymentSuccess();
        paymentOrderRepository.updateById(order);

        log.info("订单支付完成: orderId={}", orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PaymentRefund requestRefund(String originalTransactionId, BigDecimal refundAmount,
                                      String refundReason, String operatorId,
                                      PaymentRefund.OperatorType operatorType) {
        log.info("申请退款: originalTransactionId={}, refundAmount={}, operatorId={}",
                originalTransactionId, refundAmount, operatorId);

        // 查询原交易
        PaymentTransaction originalTransaction = paymentTransactionRepository.selectById(originalTransactionId);
        if (originalTransaction == null) {
            throw new IllegalArgumentException("原交易不存在: " + originalTransactionId);
        }

        // 验证原交易状态
        if (!originalTransaction.isRefundable()) {
            throw new IllegalStateException("原交易不可退款");
        }

        // 验证退款金额
        if (!refundAmount.compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalArgumentException("退款金额必须大于0");
        }

        // 检查是否超过可退款金额
        List<PaymentRefund> existingRefunds = paymentRefundRepository.findByOriginalTransactionId(originalTransactionId);
        BigDecimal totalRefunded = existingRefunds.stream()
                .filter(r -> r.getStatus() == PaymentRefund.RefundStatus.SUCCESS)
                .map(PaymentRefund::getRefundAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal maxRefundAmount = originalTransaction.getAmount().subtract(totalRefunded);
        if (refundAmount.compareTo(maxRefundAmount) > 0) {
            throw new IllegalArgumentException("退款金额超过可退款金额");
        }

        // 创建退款记录
        PaymentRefund refund = PaymentRefund.create(
                originalTransactionId, originalTransaction.getMerchantId(),
                refundAmount, refundReason, operatorId, operatorType);

        paymentRefundRepository.insert(refund);

        // 更新原交易状态
        originalTransaction.beginRefund();
        paymentTransactionRepository.updateById(originalTransaction);

        log.info("退款申请创建成功: refundId={}", refund.getRefundId());
        return refund;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void beginRefundProcessing(String refundId) {
        log.info("开始处理退款: refundId={}", refundId);

        PaymentRefund refund = paymentRefundRepository.selectById(refundId);
        if (refund == null) {
            throw new IllegalArgumentException("退款记录不存在: " + refundId);
        }

        refund.beginProcessing();
        paymentRefundRepository.updateById(refund);

        log.info("退款处理开始: refundId={}", refundId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeRefund(String refundId, String channelRefundId, String channelStatus) {
        log.info("完成退款: refundId={}, channelRefundId={}", refundId, channelRefundId);

        PaymentRefund refund = paymentRefundRepository.selectById(refundId);
        if (refund == null) {
            throw new IllegalArgumentException("退款记录不存在: " + refundId);
        }

        refund.complete(channelRefundId, channelStatus);
        paymentRefundRepository.updateById(refund);

        // 更新原交易状态
        if (StringUtils.hasText(refund.getOriginalTransactionId())) {
            PaymentTransaction originalTransaction = paymentTransactionRepository.selectById(refund.getOriginalTransactionId());
            if (originalTransaction != null) {
                originalTransaction.completeRefund();
                paymentTransactionRepository.updateById(originalTransaction);

                // 更新订单状态
                if (StringUtils.hasText(originalTransaction.getOrderId())) {
                    PaymentOrder order = paymentOrderRepository.selectById(originalTransaction.getOrderId());
                    if (order != null) {
                        order.completeRefund();
                        paymentOrderRepository.updateById(order);
                    }
                }
            }
        }

        log.info("退款完成: refundId={}", refundId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void failRefund(String refundId, String failureReason) {
        log.info("退款失败: refundId={}, reason={}", refundId, failureReason);

        PaymentRefund refund = paymentRefundRepository.selectById(refundId);
        if (refund == null) {
            throw new IllegalArgumentException("退款记录不存在: " + refundId);
        }

        refund.fail(failureReason);
        paymentRefundRepository.updateById(refund);

        log.info("退款失败处理完成: refundId={}", refundId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int processExpiredTransactions() {
        log.info("开始处理过期交易");

        List<PaymentTransaction> expiredTransactions = paymentTransactionRepository
                .findExpiredPendingTransactions(LocalDateTime.now());

        int processedCount = 0;
        for (PaymentTransaction transaction : expiredTransactions) {
            try {
                transaction.expire();
                paymentTransactionRepository.updateById(transaction);
                processedCount++;

                // 更新关联订单状态
                if (StringUtils.hasText(transaction.getOrderId())) {
                    PaymentOrder order = paymentOrderRepository.selectById(transaction.getOrderId());
                    if (order != null) {
                        order.expire();
                        paymentOrderRepository.updateById(order);
                    }
                }
            } catch (Exception e) {
                log.error("处理过期交易失败: transactionId={}", transaction.getTransactionId(), e);
            }
        }

        log.info("过期交易处理完成，处理数量: {}", processedCount);
        return processedCount;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchUpdateTransactionStatus(List<String> transactionIds,
                                           PaymentTransaction.PaymentStatus status) {
        log.info("批量更新交易状态: transactionIds={}, status={}", transactionIds.size(), status);

        int updatedCount = 0;
        for (String transactionId : transactionIds) {
            try {
                int result = paymentTransactionRepository.updateStatus(transactionId, status);
                if (result > 0) {
                    updatedCount++;
                }
            } catch (Exception e) {
                log.error("批量更新交易状态失败: transactionId={}", transactionId, e);
            }
        }

        log.info("批量更新交易状态完成，更新数量: {}", updatedCount);
        return updatedCount;
    }
}