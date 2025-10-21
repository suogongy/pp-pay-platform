package com.pp.order.service;

import com.pp.order.domain.Order;
import com.pp.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 订单查询服务实现
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderQueryService {

    private final OrderRepository orderRepository;

    /**
     * 获取订单详情
     */
    public Order getOrder(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));
    }

    /**
     * 根据商户订单号获取订单
     */
    public Optional<Order> getOrderByMerchantOrderId(Long merchantId, String merchantOrderId) {
        return orderRepository.findByMerchantIdAndMerchantOrderId(merchantId, merchantOrderId);
    }

    /**
     * 根据支付交易ID获取订单
     */
    public Optional<Order> getOrderByPaymentTransactionId(String paymentTransactionId) {
        return orderRepository.findByPaymentTransactionId(paymentTransactionId);
    }

    /**
     * 分页查询商户订单
     */
    public Page<Order> getOrdersByMerchantId(Long merchantId, Pageable pageable) {
        return orderRepository.findByMerchantId(merchantId, pageable);
    }

    /**
     * 分页查询用户订单
     */
    public Page<Order> getOrdersByUserId(String userId, Pageable pageable) {
        return orderRepository.findByUserId(userId, pageable);
    }

    /**
     * 根据状态查询订单
     */
    public Page<Order> getOrdersByStatus(Order.OrderStatus status, Pageable pageable) {
        return orderRepository.findByStatus(status, pageable);
    }

    /**
     * 分页查询商户指定状态订单
     */
    public Page<Order> getOrdersByMerchantIdAndStatus(Long merchantId, Order.OrderStatus status, Pageable pageable) {
        return orderRepository.findByMerchantIdAndStatus(merchantId, status, pageable);
    }

    /**
     * 分页查询用户指定状态订单
     */
    public Page<Order> getOrdersByUserIdAndStatus(String userId, Order.OrderStatus status, Pageable pageable) {
        return orderRepository.findByUserIdAndStatus(userId, status, pageable);
    }

    /**
     * 查询时间范围内的订单
     */
    public Page<Order> getOrdersByTimeRange(LocalDateTime startTime, LocalDateTime endTime, Pageable pageable) {
        return orderRepository.findByCreatedAtBetween(startTime, endTime, pageable);
    }

    /**
     * 查询商户时间范围内的订单
     */
    public Page<Order> getOrdersByMerchantIdAndTimeRange(Long merchantId, LocalDateTime startTime, LocalDateTime endTime, Pageable pageable) {
        return orderRepository.findByMerchantIdAndCreatedAtBetween(merchantId, startTime, endTime, pageable);
    }

    /**
     * 查询用户时间范围内的订单
     */
    public Page<Order> getOrdersByUserIdAndTimeRange(String userId, LocalDateTime startTime, LocalDateTime endTime, Pageable pageable) {
        return orderRepository.findByUserIdAndCreatedAtBetween(userId, startTime, endTime, pageable);
    }

    /**
     * 根据关键词搜索订单
     */
    public Page<Order> searchOrders(String keyword, Pageable pageable) {
        return orderRepository.findBySubjectOrDescriptionContaining(keyword, pageable);
    }

    /**
     * 根据关键词搜索商户订单
     */
    public Page<Order> searchOrdersByMerchantId(Long merchantId, String keyword, Pageable pageable) {
        return orderRepository.findByMerchantIdAndSubjectOrDescriptionContaining(merchantId, keyword, pageable);
    }

    /**
     * 查询大额订单
     */
    public Page<Order> getLargeOrders(BigDecimal minAmount, Pageable pageable) {
        return orderRepository.findLargeOrders(minAmount, pageable);
    }

    /**
     * 查询商户大额订单
     */
    public Page<Order> getLargeOrdersByMerchantId(Long merchantId, BigDecimal minAmount, Pageable pageable) {
        return orderRepository.findLargeOrdersByMerchantId(merchantId, minAmount, pageable);
    }

    /**
     * 查询最近创建的订单
     */
    public Page<Order> getRecentOrders(Pageable pageable) {
        return orderRepository.findRecentOrders(pageable);
    }

    /**
     * 查询商户最近创建的订单
     */
    public Page<Order> getRecentOrdersByMerchantId(Long merchantId, Pageable pageable) {
        return orderRepository.findRecentOrdersByMerchantId(merchantId, pageable);
    }

    /**
     * 查询用户最近创建的订单
     */
    public Page<Order> getRecentOrdersByUserId(String userId, Pageable pageable) {
        return orderRepository.findRecentOrdersByUserId(userId, pageable);
    }

    /**
     * 查询即将过期的订单
     */
    public List<Order> getOrdersExpiringSoon(int minutes) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime endTime = now.plusMinutes(minutes);
        return orderRepository.findOrdersExpiringSoon(now, endTime, Order.OrderStatus.PENDING);
    }

    /**
     * 查询过期的订单
     */
    public List<Order> getExpiredOrders() {
        return orderRepository.findExpiredOrders(
            LocalDateTime.now(),
            List.of(Order.OrderStatus.PENDING, Order.OrderStatus.PAYING)
        );
    }

    /**
     * 查询需要同步状态的订单
     */
    public List<Order> getOrdersToSyncStatus(List<Order.OrderStatus> statuses, LocalDateTime threshold) {
        return orderRepository.findOrdersToSyncStatus(statuses, threshold);
    }

    /**
     * 获取商户订单统计
     */
    public OrderStatistics getMerchantOrderStatistics(Long merchantId, LocalDateTime startTime, LocalDateTime endTime) {
        OrderStatistics statistics = OrderStatistics.builder()
                .totalOrders(orderRepository.countByMerchantId(merchantId))
                .paidAmount(orderRepository.sumOrderAmountByMerchantIdAndStatus(merchantId, Order.OrderStatus.PAID))
                .pendingAmount(orderRepository.sumOrderAmountByMerchantIdAndStatus(merchantId, Order.OrderStatus.PENDING))
                .recentPaidAmount(startTime != null && endTime != null ? 
                    orderRepository.sumOrderAmountByMerchantIdAndTimeRange(merchantId, startTime, endTime) : BigDecimal.ZERO)
                .timeRangeStart(startTime != null ? startTime.toString() : null)
                .timeRangeEnd(endTime != null ? endTime.toString() : null)
                .build();
        return statistics;
    }

    /**
     * 获取用户订单统计
     */
    public OrderStatistics getUserOrderStatistics(String userId, LocalDateTime startTime, LocalDateTime endTime) {
        OrderStatistics statistics = OrderStatistics.builder()
                .userTotalOrders(orderRepository.countByUserId(userId))
                .userPaidAmount(orderRepository.sumOrderAmountByUserIdAndStatus(userId, Order.OrderStatus.PAID))
                .userRecentPaidAmount(startTime != null && endTime != null ? 
                    orderRepository.sumOrderAmountByUserIdAndTimeRange(userId, startTime, endTime) : BigDecimal.ZERO)
                .timeRangeStart(startTime != null ? startTime.toString() : null)
                .timeRangeEnd(endTime != null ? endTime.toString() : null)
                .build();
        return statistics;
    }

    /**
     * 检查商户订单号是否已存在
     */
    public boolean existsByMerchantOrderId(Long merchantId, String merchantOrderId) {
        return orderRepository.existsByMerchantIdAndMerchantOrderId(merchantId, merchantOrderId);
    }

    /**
     * 检查支付交易ID是否已关联订单
     */
    public boolean existsByPaymentTransactionId(String paymentTransactionId) {
        return orderRepository.existsByPaymentTransactionId(paymentTransactionId);
    }

    /**
     * 获取订单状态分布统计
     */
    public List<Object[]> getOrderStatusDistribution(Long merchantId, String userId) {
        if (merchantId != null) {
            return orderRepository.countByMerchantIdGroupByStatus(merchantId);
        } else if (userId != null) {
            return orderRepository.countByUserIdGroupByStatus(userId);
        }
        return List.of();
    }

    /**
     * 计算指定时间范围内的总交易金额
     */
    public BigDecimal getTotalAmountByTimeRange(LocalDateTime startTime, LocalDateTime endTime, Order.OrderStatus status) {
        return orderRepository.sumOrderAmountByCreatedAtBetweenAndStatus(startTime, endTime, status);
    }

    /**
     * 获取订单支付信息
     */
    public OrderPaymentInfo getOrderPaymentInfo(String orderId) {
        Order order = getOrder(orderId);
        return OrderPaymentInfo.builder()
                .orderId(order.getOrderId())
                .orderAmount(order.getOrderAmount())
                .currency(order.getCurrency())
                .status(order.getStatus())
                .paidAmount(order.getPaidAmount())
                .paymentTransactionId(order.getPaymentTransactionId())
                .createdAt(order.getCreatedAt())
                .expiredAt(order.getExpiredAt())
                .completedAt(order.getCompletedAt())
                .isExpired(order.isExpired())
                .isPaid(order.isPaid())
                .canCancel(order.canCancel())
                .build();
    }
}