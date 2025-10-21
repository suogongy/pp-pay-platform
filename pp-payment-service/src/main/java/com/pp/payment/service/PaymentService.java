package com.pp.payment.service;

import com.pp.payment.domain.PaymentTransaction;
import com.pp.payment.domain.PaymentOrder;
import com.pp.payment.domain.PaymentRefund;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 支付应用服务接口
 *
 * 提供高级的支付业务操作，协调命令服务和查询服务
 * 实现复杂的业务流程和用例
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface PaymentService {

    /**
     * 创建并处理支付订单
     *
     * @param merchantId 商户ID
     * @param merchantOrderId 商户订单ID
     * @param subject 订单标题
     * @param description 订单描述
     * @param orderAmount 订单金额
     * @param paymentMethod 支付方式
     * @param channelId 支付渠道ID
     * @param customerId 客户ID
     * @param notifyUrl 异步通知URL
     * @param returnUrl 同步返回URL
     * @return 支付交易
     */
    PaymentTransaction createAndProcessPaymentOrder(Long merchantId, String merchantOrderId,
                                                    String subject, String description,
                                                    BigDecimal orderAmount, String paymentMethod,
                                                    String channelId, String customerId,
                                                    String notifyUrl, String returnUrl);

    /**
     * 处理支付请求
     *
     * @param orderId 订单ID
     * @param merchantId 商户ID
     * @param amount 支付金额
     * @param paymentMethod 支付方式
     * @param channelId 支付渠道ID
     * @param customerId 客户ID
     * @param clientIp 客户端IP
     * @param userAgent 用户代理
     * @return 支付交易
     */
    PaymentTransaction processPaymentRequest(String orderId, Long merchantId, BigDecimal amount,
                                           String paymentMethod, String channelId, String customerId,
                                           String clientIp, String userAgent);

    /**
     * 处理支付回调
     *
     * @param transactionId 交易ID
     * @param channelTransactionId 渠道交易ID
     * @param status 支付状态
     * @param actualAmount 实际金额
     * @param feeAmount 手续费
     * @param failureReason 失败原因
     * @return 处理结果
     */
    Map<String, Object> processPaymentCallback(String transactionId, String channelTransactionId,
                                              String status, BigDecimal actualAmount,
                                              BigDecimal feeAmount, String failureReason);

    /**
     * 查询支付状态
     *
     * @param transactionId 交易ID
     * @return 支付状态和相关信息
     */
    Map<String, Object> queryPaymentStatus(String transactionId);

    /**
     * 查询订单支付状态
     *
     * @param orderId 订单ID
     * @return 订单支付状态和相关信息
     */
    Map<String, Object> queryOrderPaymentStatus(String orderId);

    /**
     * 申请退款
     *
     * @param originalTransactionId 原交易ID
     * @param refundAmount 退款金额
     * @param refundReason 退款原因
     * @param operatorId 操作员ID
     * @param operatorType 操作员类型
     * @return 退款记录
     */
    PaymentRefund applyRefund(String originalTransactionId, BigDecimal refundAmount,
                             String refundReason, String operatorId,
                             PaymentRefund.OperatorType operatorType);

    /**
     * 处理退款回调
     *
     * @param refundId 退款ID
     * @param channelRefundId 渠道退款ID
     * @param status 退款状态
     * @param failureReason 失败原因
     * @return 处理结果
     */
    Map<String, Object> processRefundCallback(String refundId, String channelRefundId,
                                             String status, String failureReason);

    /**
     * 取消支付
     *
     * @param transactionId 交易ID
     * @param reason 取消原因
     * @return 取消结果
     */
    boolean cancelPayment(String transactionId, String reason);

    /**
     * 获取商户支付概览
     *
     * @param merchantId 商户ID
     * @param days 统计天数
     * @return 支付概览信息
     */
    Map<String, Object> getMerchantPaymentSummary(Long merchantId, int days);

    /**
     * 获取商户交易列表
     *
     * @param merchantId 商户ID
     * @param status 交易状态（可选）
     * @param startTime 开始时间（可选）
     * @param endTime 结束时间（可选）
     * @param page 页码
     * @param size 页大小
     * @return 交易列表和分页信息
     */
    Map<String, Object> getMerchantTransactions(Long merchantId,
                                               PaymentTransaction.PaymentStatus status,
                                               java.time.LocalDateTime startTime,
                                               java.time.LocalDateTime endTime,
                                               int page, int size);

    /**
     * 获取商户退款列表
     *
     * @param merchantId 商户ID
     * @param status 退款状态（可选）
     * @param startTime 开始时间（可选）
     * @param endTime 结束时间（可选）
     * @param page 页码
     * @param size 页大小
     * @return 退款列表和分页信息
     */
    Map<String, Object> getMerchantRefunds(Long merchantId,
                                           PaymentRefund.RefundStatus status,
                                           java.time.LocalDateTime startTime,
                                           java.time.LocalDateTime endTime,
                                           int page, int size);

    /**
     * 验证支付请求
     *
     * @param merchantId 商户ID
     * @param merchantOrderId 商户订单ID
     * @param amount 支付金额
     * @return 验证结果
     */
    Map<String, Object> validatePaymentRequest(Long merchantId, String merchantOrderId, BigDecimal amount);

    /**
     * 获取支付统计报表
     *
     * @param merchantId 商户ID（可选）
     * @param reportType 报表类型（daily, weekly, monthly）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 统计报表数据
     */
    Map<String, Object> getPaymentReport(Long merchantId, String reportType,
                                        java.time.LocalDate startDate,
                                        java.time.LocalDate endDate);

    /**
     * 批量处理过期交易
     *
     * @return 处理结果统计
     */
    Map<String, Object> batchProcessExpiredTransactions();

    /**
     * 获取支付渠道配置信息
     *
     * @param channelId 渠道ID
     * @return 渠道配置信息
     */
    Map<String, Object> getChannelConfig(String channelId);

    /**
     * 检查支付系统健康状态
     *
     * @return 系统健康状态
     */
    Map<String, Object> checkSystemHealth();
}