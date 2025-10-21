package com.pp.order.service;

import com.pp.order.domain.Order;
import com.pp.order.domain.OrderItem;
import com.pp.order.domain.OrderPayment;
import com.pp.order.domain.events.OrderCreatedEvent;
import com.pp.order.domain.events.OrderPaidEvent;
import com.pp.order.domain.events.OrderCancelledEvent;
import com.pp.order.domain.events.OrderPaymentStartedEvent;
import com.pp.order.domain.events.OrderPaymentFailedEvent;
import com.pp.order.domain.events.OrderRefundRequestedEvent;
import com.pp.order.domain.events.OrderRefundCompletedEvent;
import com.pp.order.domain.events.OrderItemAddedEvent;
import com.pp.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 订单服务实现
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 创建订单
     */
    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        log.info("Creating order for merchant: {}, user: {}", request.getMerchantId(), request.getUserId());
        
        // 验证商户和用户
        validateCreateOrderRequest(request);
        
        // 生成订单ID
        String orderId = generateOrderId();
        
        // 创建订单
        Order order = new Order(
            orderId,
            request.getMerchantId(),
            request.getMerchantOrderId(),
            request.getUserId(),
            request.getSubject(),
            request.getDescription(),
            request.getOrderAmount(),
            request.getCurrency(),
            request.getExpiredAt(),
            request.getMetadata()
        );
        
        // 添加订单项
        if (request.getOrderItems() != null && !request.getOrderItems().isEmpty()) {
            for (CreateOrderItemRequest itemRequest : request.getOrderItems()) {
                order.addOrderItem(
                    itemRequest.getProductId(),
                    itemRequest.getProductName(),
                    itemRequest.getUnitPrice(),
                    itemRequest.getQuantity(),
                    itemRequest.getTotalPrice()
                );
            }
        }
        
        // 保存订单
        Order savedOrder = orderRepository.save(order);
        
        log.info("Order created successfully: {}", savedOrder.getOrderId());
        
        return savedOrder;
    }

    /**
     * 开始支付
     */
    @Transactional
    public Order startPayment(String orderId, String paymentTransactionId) {
        log.info("Starting payment for order: {}, transaction: {}", orderId, paymentTransactionId);
        
        Order order = getOrderById(orderId);
        
        // 检查订单状态
        if (!order.canStartPayment()) {
            throw new IllegalStateException("订单状态不允许支付: " + order.getStatus());
        }
        
        // 检查订单是否过期
        if (order.isExpired()) {
            throw new IllegalStateException("订单已过期: " + orderId);
        }
        
        // 开始支付
        order.startPayment(paymentTransactionId);
        
        // 保存订单
        Order savedOrder = orderRepository.save(order);
        
        log.info("Payment started for order: {}", savedOrder.getOrderId());
        
        return savedOrder;
    }

    /**
     * 支付成功
     */
    @Transactional
    public Order paymentSuccess(String orderId, String paymentTransactionId, BigDecimal paidAmount) {
        log.info("Payment success for order: {}, transaction: {}, amount: {}", orderId, paymentTransactionId, paidAmount);
        
        Order order = getOrderById(orderId);
        
        // 支付成功
        order.paymentSuccess(paymentTransactionId, paidAmount);
        
        // 保存订单
        Order savedOrder = orderRepository.save(order);
        
        log.info("Payment completed for order: {}", savedOrder.getOrderId());
        
        return savedOrder;
    }

    /**
     * 支付失败
     */
    @Transactional
    public Order paymentFailed(String orderId, String paymentTransactionId, String failureReason) {
        log.info("Payment failed for order: {}, transaction: {}, reason: {}", orderId, paymentTransactionId, failureReason);
        
        Order order = getOrderById(orderId);
        
        // 支付失败
        order.paymentFailed(paymentTransactionId, failureReason);
        
        // 保存订单
        Order savedOrder = orderRepository.save(order);
        
        log.info("Payment failure recorded for order: {}", savedOrder.getOrderId());
        
        return savedOrder;
    }

    /**
     * 取消订单
     */
    @Transactional
    public Order cancelOrder(String orderId, String cancelReason) {
        log.info("Cancelling order: {}, reason: {}", orderId, cancelReason);
        
        Order order = getOrderById(orderId);
        
        // 检查是否可以取消
        if (!order.canCancel()) {
            throw new IllegalStateException("订单状态不允许取消: " + order.getStatus());
        }
        
        // 取消订单
        order.cancel(cancelReason);
        
        // 保存订单
        Order savedOrder = orderRepository.save(order);
        
        log.info("Order cancelled: {}", savedOrder.getOrderId());
        
        return savedOrder;
    }

    /**
     * 申请退款
     */
    @Transactional
    public Order requestRefund(String orderId, String refundId, BigDecimal refundAmount, String refundReason) {
        log.info("Requesting refund for order: {}, refundId: {}, amount: {}", orderId, refundId, refundAmount);
        
        Order order = getOrderById(orderId);
        
        // 申请退款
        order.requestRefund(refundId, refundAmount, refundReason);
        
        // 保存订单
        Order savedOrder = orderRepository.save(order);
        
        log.info("Refund requested for order: {}", savedOrder.getOrderId());
        
        return savedOrder;
    }

    /**
     * 退款成功
     */
    @Transactional
    public Order refundSuccess(String orderId, String refundId, BigDecimal refundAmount) {
        log.info("Refund success for order: {}, refundId: {}, amount: {}", orderId, refundId, refundAmount);
        
        Order order = getOrderById(orderId);
        
        // 退款成功
        order.refundSuccess(refundId, refundAmount);
        
        // 保存订单
        Order savedOrder = orderRepository.save(order);
        
        log.info("Refund completed for order: {}", savedOrder.getOrderId());
        
        return savedOrder;
    }

    /**
     * 获取订单详情
     */
    public Order getOrder(String orderId) {
        return getOrderById(orderId);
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
     * 获取订单统计信息
     */
    public OrderStatistics getOrderStatistics(Long merchantId, String userId, LocalDateTime startTime, LocalDateTime endTime) {
        OrderStatistics statistics = new OrderStatistics();
        
        if (merchantId != null) {
            // 商户订单统计
            statistics.setTotalOrders(orderRepository.countByMerchantId(merchantId));
            statistics.setPaidAmount(orderRepository.sumOrderAmountByMerchantIdAndStatus(merchantId, Order.OrderStatus.PAID));
            statistics.setPendingAmount(orderRepository.sumOrderAmountByMerchantIdAndStatus(merchantId, Order.OrderStatus.PENDING));
            
            if (startTime != null && endTime != null) {
                statistics.setRecentPaidAmount(orderRepository.sumOrderAmountByMerchantIdAndTimeRange(merchantId, startTime, endTime));
            }
        }
        
        if (userId != null) {
            // 用户订单统计
            statistics.setUserTotalOrders(orderRepository.countByUserId(userId));
            statistics.setUserPaidAmount(orderRepository.sumOrderAmountByUserIdAndStatus(userId, Order.OrderStatus.PAID));
            
            if (startTime != null && endTime != null) {
                statistics.setUserRecentPaidAmount(orderRepository.sumOrderAmountByUserIdAndTimeRange(userId, startTime, endTime));
            }
        }
        
        return statistics;
    }

    /**
     * 处理过期订单
     */
    @Transactional
    public void processExpiredOrders() {
        List<Order> expiredOrders = orderRepository.findExpiredOrders(
            LocalDateTime.now(),
            List.of(Order.OrderStatus.PENDING, Order.OrderStatus.PAYING)
        );
        
        for (Order order : expiredOrders) {
            try {
                if (order.canCancel()) {
                    order.cancel("订单已过期");
                    orderRepository.save(order);
                    log.info("Expired order cancelled: {}", order.getOrderId());
                }
            } catch (Exception e) {
                log.error("Failed to process expired order: {}", order.getOrderId(), e);
            }
        }
    }

    /**
     * 同步订单状态
     */
    @Transactional
    public void syncOrderStatus(String orderId, Order.OrderStatus newStatus) {
        Order order = getOrderById(orderId);
        
        // 状态同步逻辑
        if (order.getStatus() != newStatus) {
            log.info("Syncing order status: {} -> {} for order: {}", order.getStatus(), newStatus, orderId);
            // 这里可以根据需要进行具体的状态同步逻辑
            orderRepository.save(order);
        }
    }

    /**
     * 获取订单ID
     */
    private String generateOrderId() {
        return "ORD-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 根据ID获取订单
     */
    private Order getOrderById(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("订单不存在: " + orderId));
    }

    /**
     * 验证创建订单请求
     */
    private void validateCreateOrderRequest(CreateOrderRequest request) {
        if (request.getMerchantId() == null) {
            throw new IllegalArgumentException("商户ID不能为空");
        }
        if (request.getUserId() == null || request.getUserId().trim().isEmpty()) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        if (request.getSubject() == null || request.getSubject().trim().isEmpty()) {
            throw new IllegalArgumentException("订单标题不能为空");
        }
        if (request.getOrderAmount() == null || request.getOrderAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("订单金额必须大于0");
        }
        if (request.getCurrency() == null || request.getCurrency().trim().isEmpty()) {
            throw new IllegalArgumentException("币种不能为空");
        }
        if (request.getMerchantOrderId() == null || request.getMerchantOrderId().trim().isEmpty()) {
            throw new IllegalArgumentException("商户订单号不能为空");
        }
    }

    /**
     * 商户订单统计查询
     */
    public BigDecimal sumOrderAmountByMerchantIdAndTimeRange(Long merchantId, LocalDateTime startTime, LocalDateTime endTime) {
        return orderRepository.sumOrderAmountByMerchantIdAndTimeRange(merchantId, startTime, endTime);
    }

    /**
     * 用户订单统计查询
     */
    public BigDecimal sumOrderAmountByUserIdAndTimeRange(String userId, LocalDateTime startTime, LocalDateTime endTime) {
        return orderRepository.sumOrderAmountByUserIdAndTimeRange(userId, startTime, endTime);
    }

    // ============ 事件处理相关方法 ============

    /**
     * 更新订单支付交易ID
     */
    @Transactional
    public void updatePaymentTransactionId(String orderId, String paymentTransactionId) {
        Order order = getOrderById(orderId);
        order.setPaymentTransactionId(paymentTransactionId);
        orderRepository.save(order);

        log.info("更新订单支付交易ID: orderId={}, paymentTransactionId={}",
                orderId, paymentTransactionId);
    }

    /**
     * 处理支付失败
     */
    @Transactional
    public void handlePaymentFailure(String orderId, String paymentTransactionId, String failureReason) {
        Order order = getOrderById(orderId);

        // 验证支付交易ID匹配
        if (!paymentTransactionId.equals(order.getPaymentTransactionId())) {
            throw new IllegalStateException("支付交易ID不匹配");
        }

        // 更新订单状态为支付失败
        order.setStatus(Order.OrderStatus.PAYMENT_FAILED);
        orderRepository.save(order);

        log.info("处理支付失败: orderId={}, reason={}", orderId, failureReason);
    }

    /**
     * 处理订单完成
     */
    @Transactional
    public void handleOrderCompletion(String orderId, String paymentTransactionId, String paymentChannel) {
        Order order = getOrderById(orderId);

        // 验证支付交易ID匹配
        if (!paymentTransactionId.equals(order.getPaymentTransactionId())) {
            throw new IllegalStateException("支付交易ID不匹配");
        }

        // 更新订单状态为已完成
        order.setStatus(Order.OrderStatus.COMPLETED);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        log.info("处理订单完成: orderId={}, channel={}", orderId, paymentChannel);
    }

    /**
     * 处理订单取消
     */
    @Transactional
    public void handleOrderCancellation(String orderId, String cancellationReason) {
        Order order = getOrderById(orderId);

        // 只有待支付或支付失败的订单才能取消
        if (order.getStatus() != Order.OrderStatus.PENDING_PAYMENT &&
            order.getStatus() != Order.OrderStatus.PAYMENT_FAILED) {
            throw new IllegalStateException("当前订单状态不允许取消");
        }

        // 更新订单状态为已取消
        order.setStatus(Order.OrderStatus.CANCELLED);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        log.info("处理订单取消: orderId={}, reason={}", orderId, cancellationReason);
    }

    /**
     * 处理订单过期
     */
    @Transactional
    public void handleOrderExpiration(String orderId, String expirationReason) {
        Order order = getOrderById(orderId);

        // 只有待支付的订单才能过期
        if (order.getStatus() != Order.OrderStatus.PENDING_PAYMENT) {
            log.warn("订单状态不是待支付，无法处理过期: orderId={}, status={}",
                    orderId, order.getStatus());
            return;
        }

        // 更新订单状态为已过期
        order.setStatus(Order.OrderStatus.EXPIRED);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        log.info("处理订单过期: orderId={}, reason={}", orderId, expirationReason);
    }

    /**
     * 处理订单项添加
     */
    @Transactional
    public void handleOrderItemAdded(String orderId, String orderItemId, String productId,
                                   Integer quantity, BigDecimal totalPrice) {
        Order order = getOrderById(orderId);

        // 只有待支付或草稿状态的订单才能添加项
        if (order.getStatus() != Order.OrderStatus.PENDING_PAYMENT &&
            order.getStatus() != Order.OrderStatus.DRAFT) {
            throw new IllegalStateException("当前订单状态不允许添加订单项");
        }

        // 创建新的订单项
        OrderItem orderItem = new OrderItem();
        orderItem.setId(orderItemId);
        orderItem.setOrderId(orderId);
        orderItem.setProductId(productId);
        orderItem.setQuantity(quantity);
        orderItem.setUnitPrice(totalPrice.divide(BigDecimal.valueOf(quantity)));
        orderItem.setTotalPrice(totalPrice);
        orderItem.setCreatedAt(LocalDateTime.now());

        // 添加到订单
        order.getOrderItems().add(orderItem);

        // 重新计算订单总金额
        BigDecimal newTotalAmount = order.getOrderItems().stream()
                .map(OrderItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setOrderAmount(newTotalAmount);

        orderRepository.save(order);

        log.info("处理订单项添加: orderId={}, orderItemId={}, amount={}",
                orderId, orderItemId, totalPrice);
    }

    /**
     * 处理退款请求
     */
    @Transactional
    public void handleRefundRequest(String orderId, String refundId, BigDecimal refundAmount, String refundReason) {
        Order order = getOrderById(orderId);

        // 只有已完成的订单才能申请退款
        if (order.getStatus() != Order.OrderStatus.COMPLETED) {
            throw new IllegalStateException("只有已完成的订单才能申请退款");
        }

        // 验证退款金额不能超过订单金额
        if (refundAmount.compareTo(order.getOrderAmount()) > 0) {
            throw new IllegalArgumentException("退款金额不能超过订单金额");
        }

        // 更新订单状态为退款中
        order.setStatus(Order.OrderStatus.REFUNDING);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        log.info("处理退款请求: orderId={}, refundId={}, amount={}",
                orderId, refundId, refundAmount);
    }

    /**
     * 处理退款完成
     */
    @Transactional
    public void handleRefundCompletion(String orderId, String refundId, BigDecimal refundAmount, String refundChannel) {
        Order order = getOrderById(orderId);

        // 只有退款中的订单才能完成退款
        if (order.getStatus() != Order.OrderStatus.REFUNDING) {
            throw new IllegalStateException("订单状态不是退款中");
        }

        // 更新订单状态为已退款
        order.setStatus(Order.OrderStatus.REFUNDED);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        log.info("处理退款完成: orderId={}, refundId={}, channel={}",
                orderId, refundId, refundChannel);
    }
}