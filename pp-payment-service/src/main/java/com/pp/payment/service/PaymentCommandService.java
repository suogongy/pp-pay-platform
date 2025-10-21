package com.pp.payment.service;

import com.pp.payment.domain.PaymentTransaction;
import com.pp.payment.domain.PaymentOrder;
import com.pp.payment.domain.PaymentRefund;

import java.math.BigDecimal;
import java.util.List;

/**
 * 支付命令服务接口
 *
 * 负责处理所有支付相关的写操作（CQRS命令端）
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface PaymentCommandService {

    /**
     * 创建支付交易
     *
     * @param orderId 订单ID
     * @param merchantId 商户ID
     * @param amount 支付金额
     * @param paymentMethod 支付方式
     * @param channelId 支付渠道ID
     * @param customerId 客户ID
     * @return 创建的支付交易
     */
    PaymentTransaction createPayment(String orderId, Long merchantId, BigDecimal amount,
                                    String paymentMethod, String channelId, String customerId);

    /**
     * 开始处理支付
     *
     * @param transactionId 交易ID
     */
    void beginPaymentProcessing(String transactionId);

    /**
     * 完成支付
     *
     * @param transactionId 交易ID
     * @param channelTransactionId 渠道交易ID
     * @param actualAmount 实际金额
     * @param feeAmount 手续费
     */
    void completePayment(String transactionId, String channelTransactionId,
                         BigDecimal actualAmount, BigDecimal feeAmount);

    /**
     * 支付失败
     *
     * @param transactionId 交易ID
     * @param failureReason 失败原因
     */
    void failPayment(String transactionId, String failureReason);

    /**
     * 取消支付
     *
     * @param transactionId 交易ID
     * @param reason 取消原因
     */
    void cancelPayment(String transactionId, String reason);

    /**
     * 创建支付订单
     *
     * @param merchantId 商户ID
     * @param merchantOrderId 商户订单ID
     * @param subject 订单标题
     * @param description 订单描述
     * @param orderAmount 订单金额
     * @param notifyUrl 异步通知URL
     * @param returnUrl 同步返回URL
     * @return 创建的支付订单
     */
    PaymentOrder createPaymentOrder(Long merchantId, String merchantOrderId,
                                   String subject, String description,
                                   BigDecimal orderAmount, String notifyUrl,
                                   String returnUrl);

    /**
     * 开始订单支付
     *
     * @param orderId 订单ID
     * @param transactionId 交易ID
     */
    void beginOrderPayment(String orderId, String transactionId);

    /**
     * 完成订单支付
     *
     * @param orderId 订单ID
     */
    void completeOrderPayment(String orderId);

    /**
     * 申请退款
     *
     * @param originalTransactionId 原交易ID
     * @param refundAmount 退款金额
     * @param refundReason 退款原因
     * @param operatorId 操作员ID
     * @param operatorType 操作员类型
     * @return 创建的退款记录
     */
    PaymentRefund requestRefund(String originalTransactionId, BigDecimal refundAmount,
                               String refundReason, String operatorId,
                               PaymentRefund.OperatorType operatorType);

    /**
     * 开始处理退款
     *
     * @param refundId 退款ID
     */
    void beginRefundProcessing(String refundId);

    /**
     * 完成退款
     *
     * @param refundId 退款ID
     * @param channelRefundId 渠道退款ID
     * @param channelStatus 渠道状态
     */
    void completeRefund(String refundId, String channelRefundId, String channelStatus);

    /**
     * 退款失败
     *
     * @param refundId 退款ID
     * @param failureReason 失败原因
     */
    void failRefund(String refundId, String failureReason);

    /**
     * 批量处理过期的待处理交易
     *
     * @return 处理的交易数量
     */
    int processExpiredTransactions();

    /**
     * 批量更新交易状态
     *
     * @param transactionIds 交易ID列表
     * @param status 新状态
     * @return 更新的交易数量
     */
    int batchUpdateTransactionStatus(List<String> transactionIds,
                                    PaymentTransaction.PaymentStatus status);
}