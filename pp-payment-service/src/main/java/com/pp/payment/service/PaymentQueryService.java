package com.pp.payment.service;

import com.pp.payment.domain.PaymentTransaction;
import com.pp.payment.domain.PaymentOrder;
import com.pp.payment.domain.PaymentRefund;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 支付查询服务接口
 *
 * 负责处理所有支付相关的读操作（CQRS查询端）
 * 针对查询场景进行优化，支持复杂的查询和报表功能
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface PaymentQueryService {

    /**
     * 根据交易ID查询支付交易
     *
     * @param transactionId 交易ID
     * @return 支付交易
     */
    PaymentTransaction getPaymentTransaction(String transactionId);

    /**
     * 根据订单ID查询支付交易
     *
     * @param orderId 订单ID
     * @return 支付交易
     */
    PaymentTransaction getPaymentTransactionByOrderId(String orderId);

    /**
     * 根据渠道交易ID查询支付交易
     *
     * @param channelTransactionId 渠道交易ID
     * @return 支付交易
     */
    PaymentTransaction getPaymentTransactionByChannelTransactionId(String channelTransactionId);

    /**
     * 根据商户ID和状态查询支付交易列表
     *
     * @param merchantId 商户ID
     * @param status 交易状态
     * @param limit 限制数量
     * @return 支付交易列表
     */
    List<PaymentTransaction> getPaymentTransactionsByMerchantAndStatus(Long merchantId,
                                                                        PaymentTransaction.PaymentStatus status,
                                                                        int limit);

    /**
     * 根据订单ID查询支付订单
     *
     * @param orderId 订单ID
     * @return 支付订单
     */
    PaymentOrder getPaymentOrder(String orderId);

    /**
     * 根据商户订单ID查询支付订单
     *
     * @param merchantId 商户ID
     * @param merchantOrderId 商户订单ID
     * @return 支付订单
     */
    PaymentOrder getPaymentOrderMerchantIdAndMerchantOrderId(Long merchantId, String merchantOrderId);

    /**
     * 根据商户ID查询支付订单列表
     *
     * @param merchantId 商户ID
     * @param limit 限制数量
     * @return 支付订单列表
     */
    List<PaymentOrder> getPaymentOrdersByMerchantId(Long merchantId, int limit);

    /**
     * 根据状态查询支付订单列表
     *
     * @param status 订单状态
     * @param limit 限制数量
     * @return 支付订单列表
     */
    List<PaymentOrder> getPaymentOrdersByStatus(PaymentOrder.OrderStatus status, int limit);

    /**
     * 根据退款ID查询退款记录
     *
     * @param refundId 退款ID
     * @return 退款记录
     */
    PaymentRefund getPaymentRefund(String refundId);

    /**
     * 根据原交易ID查询退款记录列表
     *
     * @param originalTransactionId 原交易ID
     * @return 退款记录列表
     */
    List<PaymentRefund> getPaymentRefundsByOriginalTransactionId(String originalTransactionId);

    /**
     * 根据商户ID查询退款记录列表
     *
     * @param merchantId 商户ID
     * @param limit 限制数量
     * @return 退款记录列表
     */
    List<PaymentRefund> getPaymentRefundsByMerchantId(Long merchantId, int limit);

    /**
     * 根据状态查询退款记录列表
     *
     * @param status 退款状态
     * @param limit 限制数量
     * @return 退款记录列表
     */
    List<PaymentRefund> getPaymentRefundsByStatus(PaymentRefund.RefundStatus status, int limit);

    /**
     * 统计商户交易数据
     *
     * @param merchantId 商户ID
     * @param status 交易状态
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 统计结果（包含count和sum）
     */
    Map<String, Object> getMerchantTransactionStatistics(Long merchantId,
                                                        PaymentTransaction.PaymentStatus status,
                                                        LocalDateTime startTime,
                                                        LocalDateTime endTime);

    /**
     * 统计商户成功退款金额
     *
     * @param merchantId 商户ID
     * @return 退款总金额
     */
    BigDecimal getMerchantSuccessfulRefundAmount(Long merchantId);

    /**
     * 查询商户支付概览信息
     *
     * @param merchantId 商户ID
     * @param days 统计天数
     * @return 概览信息
     */
    Map<String, Object> getMerchantPaymentOverview(Long merchantId, int days);

    /**
     * 查询交易状态统计
     *
     * @param merchantId 商户ID（可选）
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 状态统计
     */
    Map<PaymentTransaction.PaymentStatus, Long> getTransactionStatusStatistics(Long merchantId,
                                                                               LocalDateTime startTime,
                                                                               LocalDateTime endTime);

    /**
     * 查询支付方式统计
     *
     * @param merchantId 商户ID（可选）
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 支付方式统计
     */
    Map<String, Long> getPaymentMethodStatistics(Long merchantId,
                                                 LocalDateTime startTime,
                                                 LocalDateTime endTime);

    /**
     * 查询渠道统计
     *
     * @param merchantId 商户ID（可选）
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 渠道统计
     */
    Map<String, Object> getChannelStatistics(Long merchantId,
                                            LocalDateTime startTime,
                                            LocalDateTime endTime);

    /**
     * 查询支付趋势数据
     *
     * @param merchantId 商户ID（可选）
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param interval 时间间隔（HOUR, DAY, WEEK, MONTH）
     * @return 趋势数据
     */
    List<Map<String, Object>> getPaymentTrendData(Long merchantId,
                                                  LocalDateTime startTime,
                                                  LocalDateTime endTime,
                                                  String interval);

    /**
     * 搜索支付交易
     *
     * @param merchantId 商户ID（可选）
     * @param status 状态（可选）
     * @param paymentMethod 支付方式（可选）
     * @param channelId 渠道ID（可选）
     * @param minAmount 最小金额（可选）
     * @param maxAmount 最大金额（可选）
     * @param startTime 开始时间（可选）
     * @param endTime 结束时间（可选）
     * @param page 页码
     * @param size 页大小
     * @return 搜索结果
     */
    Map<String, Object> searchPaymentTransactions(Long merchantId,
                                                  PaymentTransaction.PaymentStatus status,
                                                  String paymentMethod,
                                                  String channelId,
                                                  BigDecimal minAmount,
                                                  BigDecimal maxAmount,
                                                  LocalDateTime startTime,
                                                  LocalDateTime endTime,
                                                  int page,
                                                  int size);

    /**
     * 检查交易是否存在
     *
     * @param transactionId 交易ID
     * @return 是否存在
     */
    boolean existsPaymentTransaction(String transactionId);

    /**
     * 检查商户订单是否存在
     *
     * @param merchantId 商户ID
     * @param merchantOrderId 商户订单ID
     * @return 是否存在
     */
    boolean existsMerchantOrder(Long merchantId, String merchantOrderId);
}