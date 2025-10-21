package com.pp.order.api;

import com.pp.common.dto.order.*;
import com.pp.common.response.*;

import java.util.List;

/**
 * 订单服务Dubbo接口
 * 提供订单相关的远程调用服务
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface OrderDubboService {

    // ============ 订单创建和管理 ============

    /**
     * 创建订单
     *
     * @param request 创建订单请求
     * @return 订单响应
     */
    ApiResponse<OrderResponse> createOrder(CreateOrderRequest request);

    /**
     * 获取订单详情
     *
     * @param orderId 订单ID
     * @return 订单响应
     */
    ApiResponse<OrderResponse> getOrderById(String orderId);

    /**
     * 根据商户订单号获取订单
     *
     * @param merchantId 商户ID
     * @param merchantOrderId 商户订单号
     * @return 订单响应
     */
    ApiResponse<OrderResponse> getOrderByMerchantOrderId(Long merchantId, String merchantOrderId);

    /**
     * 更新订单信息
     *
     * @param orderId 订单ID
     * @param request 更新请求
     * @return 操作结果
     */
    ApiResponse<Void> updateOrder(String orderId, OrderUpdateRequest request);

    /**
     * 取消订单
     *
     * @param orderId 订单ID
     * @param reason 取消原因
     * @return 操作结果
     */
    ApiResponse<Void> cancelOrder(String orderId, String reason);

    // ============ 订单查询 ============

    /**
     * 分页查询订单
     *
     * @param request 查询请求
     * @return 分页响应
     */
    PageResponse<OrderResponse> queryOrders(OrderQueryRequest request);

    /**
     * 查询用户订单
     *
     * @param userId 用户ID
     * @param request 查询请求
     * @return 分页响应
     */
    PageResponse<OrderResponse> queryUserOrders(String userId, OrderQueryRequest request);

    /**
     * 查询商户订单
     *
     * @param merchantId 商户ID
     * @param request 查询请求
     * @return 分页响应
     */
    PageResponse<OrderResponse> queryMerchantOrders(Long merchantId, OrderQueryRequest request);

    /**
     * 根据支付交易ID查询订单
     *
     * @param paymentTransactionId 支付交易ID
     * @return 订单响应
     */
    ApiResponse<OrderResponse> getOrderByPaymentTransactionId(String paymentTransactionId);

    // ============ 支付相关 ============

    /**
     * 发起支付
     *
     * @param orderId 订单ID
     * @param request 支付请求
     * @return 支付响应
     */
    ApiResponse<PaymentResponse> startPayment(String orderId, PaymentRequest request);

    /**
     * 查询支付状态
     *
     * @param orderId 订单ID
     * @return 支付响应
     */
    ApiResponse<PaymentResponse> getPaymentStatus(String orderId);

    /**
     * 支付成功回调
     *
     * @param orderId 订单ID
     * @param paymentTransactionId 支付交易ID
     * @param paymentChannel 支付渠道
     * @return 操作结果
     */
    ApiResponse<Void> paymentSuccess(String orderId, String paymentTransactionId, String paymentChannel);

    /**
     * 支付失败回调
     *
     * @param orderId 订单ID
     * @param paymentTransactionId 支付交易ID
     * @param failureReason 失败原因
     * @return 操作结果
     */
    ApiResponse<Void> paymentFailed(String orderId, String paymentTransactionId, String failureReason);

    // ============ 退款相关 ============

    /**
     * 申请退款
     *
     * @param request 退款请求
     * @return 退款响应
     */
    ApiResponse<RefundResponse> requestRefund(RefundRequest request);

    /**
     * 查询退款状态
     *
     * @param refundId 退款ID
     * @return 退款响应
     */
    ApiResponse<RefundResponse> getRefundStatus(String refundId);

    /**
     * 查询订单的退款列表
     *
     * @param orderId 订单ID
     * @return 退款列表响应
     */
    ApiResponse<List<RefundResponse>> getOrderRefunds(String orderId);

    /**
     * 退款成功回调
     *
     * @param orderId 订单ID
     * @param refundId 退款ID
     * @param refundChannel 退款渠道
     * @return 操作结果
     */
    ApiResponse<Void> refundSuccess(String orderId, String refundId, String refundChannel);

    // ============ 订单状态管理 ============

    /**
     * 更新订单状态
     *
     * @param request 状态更新请求
     * @return 操作结果
     */
    ApiResponse<Void> updateOrderStatus(OrderStatusUpdateRequest request);

    /**
     * 批量更新订单状态
     *
     * @param orderIds 订单ID列表
     * @param newStatus 新状态
     * @param reason 变更原因
     * @return 操作结果
     */
    ApiResponse<Void> batchUpdateOrderStatus(List<String> orderIds, String newStatus, String reason);

    // ============ 统计分析 ============

    /**
     * 获取商户订单统计
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 统计响应
     */
    ApiResponse<OrderStatisticsResponse> getMerchantOrderStatistics(Long merchantId,
                                                                   java.time.LocalDate startDate,
                                                                   java.time.LocalDate endDate);

    /**
     * 获取用户订单统计
     *
     * @param userId 用户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 统计响应
     */
    ApiResponse<OrderStatisticsResponse> getUserOrderStatistics(String userId,
                                                               java.time.LocalDate startDate,
                                                               java.time.LocalDate endDate);

    /**
     * 获取平台订单统计
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 统计响应
     */
    ApiResponse<OrderStatisticsResponse> getPlatformOrderStatistics(java.time.LocalDate startDate,
                                                                   java.time.LocalDate endDate);

    // ============ 订单项管理 ============

    /**
     * 添加订单项
     *
     * @param orderId 订单ID
     * @param request 订单项请求
     * @return 操作结果
     */
    ApiResponse<Void> addOrderItem(String orderId, CreateOrderRequest.OrderItemRequest request);

    /**
     * 移除订单项
     *
     * @param orderId 订单ID
     * @param orderItemId 订单项ID
     * @return 操作结果
     */
    ApiResponse<Void> removeOrderItem(String orderId, String orderItemId);

    /**
     * 更新订单项
     *
     * @param orderId 订单ID
     * @param orderItemId 订单项ID
     * @param request 订单项请求
     * @return 操作结果
     */
    ApiResponse<Void> updateOrderItem(String orderId, String orderItemId, CreateOrderRequest.OrderItemRequest request);

    // ============ 健康检查和监控 ============

    /**
     * 健康检查
     *
     * @return 健康状态
     */
    ApiResponse<String> healthCheck();

    /**
     * 获取服务状态
     *
     * @return 服务状态
     */
    ApiResponse<ServiceStatus> getServiceStatus();

    /**
     * 服务状态DTO
     */
    class ServiceStatus {
        private String serviceName = "order-service";
        private String status;
        private java.time.LocalDateTime lastCheckTime;
        private long totalOrders;
        private long activeOrders;

        // getters and setters
        public String getServiceName() { return serviceName; }
        public void setServiceName(String serviceName) { this.serviceName = serviceName; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public java.time.LocalDateTime getLastCheckTime() { return lastCheckTime; }
        public void setLastCheckTime(java.time.LocalDateTime lastCheckTime) { this.lastCheckTime = lastCheckTime; }
        public long getTotalOrders() { return totalOrders; }
        public void setTotalOrders(long totalOrders) { this.totalOrders = totalOrders; }
        public long getActiveOrders() { return activeOrders; }
        public void setActiveOrders(long activeOrders) { this.activeOrders = activeOrders; }
    }
}