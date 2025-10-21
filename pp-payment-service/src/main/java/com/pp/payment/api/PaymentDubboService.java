package com.pp.payment.api;

import com.pp.common.dto.payment.PaymentRequestDTO;
import com.pp.common.dto.payment.PaymentResponseDTO;
import com.pp.common.dto.payment.RefundRequestDTO;
import com.pp.common.dto.payment.RefundResponseDTO;
import com.pp.common.dto.payment.PaymentQueryDTO;
import com.pp.common.core.result.Result;
import org.apache.dubbo.config.annotation.DubboService;

import java.util.List;
import java.util.Map;

/**
 * 支付Dubbo服务接口
 *
 * 提供支付相关的远程服务调用接口
 * 实现微服务间的RPC通信
 *
 * @author PP Team
 * @version 1.0.0
 */
@DubboService(
    version = "1.0.0",
    group = "payment-service",
    timeout = 30000,
    retries = 0
)
public interface PaymentDubboService {

    /**
     * 创建支付订单
     *
     * @param request 支付请求
     * @return 支付响应
     */
    Result<PaymentResponseDTO> createPayment(PaymentRequestDTO request);

    /**
     * 查询支付状态
     *
     * @param transactionId 交易ID
     * @return 支付响应
     */
    Result<PaymentResponseDTO> queryPaymentStatus(String transactionId);

    /**
     * 查询订单支付状态
     *
     * @param orderId 订单ID
     * @return 支付响应
     */
    Result<PaymentResponseDTO> queryOrderPaymentStatus(String orderId);

    /**
     * 申请退款
     *
     * @param request 退款请求
     * @return 退款响应
     */
    Result<RefundResponseDTO> createRefund(RefundRequestDTO request);

    /**
     * 查询退款状态
     *
     * @param refundId 退款ID
     * @return 退款响应
     */
    Result<RefundResponseDTO> queryRefundStatus(String refundId);

    /**
     * 取消支付
     *
     * @param transactionId 交易ID
     * @param reason 取消原因
     * @return 操作结果
     */
    Result<Boolean> cancelPayment(String transactionId, String reason);

    /**
     * 搜索支付交易
     *
     * @param query 查询条件
     * @return 支付交易列表
     */
    Result<List<PaymentResponseDTO>> searchPayments(PaymentQueryDTO query);

    /**
     * 获取商户支付统计
     *
     * @param merchantId 商户ID
     * @param days 统计天数
     * @return 统计数据
     */
    Result<Map<String, Object>> getMerchantPaymentStatistics(Long merchantId, int days);

    /**
     * 获取支付渠道列表
     *
     * @param merchantId 商户ID
     * @param paymentMethod 支付方式
     * @return 渠道列表
     */
    Result<List<Map<String, Object>>> getAvailableChannels(Long merchantId, String paymentMethod);

    /**
     * 验证支付请求
     *
     * @param request 支付请求
     * @return 验证结果
     */
    Result<Map<String, Object>> validatePaymentRequest(PaymentRequestDTO request);

    /**
     * 获取支付路由信息
     *
     * @param merchantId 商户ID
     * @param paymentMethod 支付方式
     * @param amount 支付金额
     * @return 路由信息
     */
    Result<Map<String, Object>> getPaymentRouting(Long merchantId, String paymentMethod,
                                                  java.math.BigDecimal amount);

    /**
     * 批量查询支付状态
     *
     * @param transactionIds 交易ID列表
     * @return 支付状态列表
     */
    Result<List<PaymentResponseDTO>> batchQueryPaymentStatus(List<String> transactionIds);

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
    Result<Map<String, Object>> processPaymentCallback(String transactionId, String channelTransactionId,
                                                        String status, java.math.BigDecimal actualAmount,
                                                        java.math.BigDecimal feeAmount, String failureReason);

    /**
     * 处理退款回调
     *
     * @param refundId 退款ID
     * @param channelRefundId 渠道退款ID
     * @param status 退款状态
     * @param failureReason 失败原因
     * @return 处理结果
     */
    Result<Map<String, Object>> processRefundCallback(String refundId, String channelRefundId,
                                                      String status, String failureReason);

    /**
     * 获取支付健康状态
     *
     * @return 健康状态信息
     */
    Result<Map<String, Object>> getHealthStatus();

    /**
     * 获取支付服务配置
     *
     * @param merchantId 商户ID
     * @return 配置信息
     */
    Result<Map<String, Object>> getPaymentConfig(Long merchantId);
}