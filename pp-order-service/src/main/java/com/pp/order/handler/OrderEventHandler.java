package com.pp.order.handler;

import com.pp.common.events.order.*;
import com.pp.order.service.OrderQueryService;
import com.pp.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 订单事件处理器
 * 处理所有订单相关的领域事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventHandler {

    private final OrderService orderService;
    private final OrderQueryService orderQueryService;

    /**
     * 处理订单创建事件
     */
    @EventListener
    @Async
    public void handleOrderCreated(OrderCreatedEvent event) {
        log.info("处理订单创建事件: orderId={}, merchantId={}, userId={}",
                event.getOrderId(), event.getMerchantId(), event.getUserId());

        try {
            // 记录订单创建日志
            log.info("订单创建成功: 订单ID={}, 订单金额={}, 币种={}",
                    event.getOrderId(), event.getOrderAmount(), event.getCurrency());

            // 可以在这里添加其他处理逻辑，比如：
            // - 发送通知给商户
            // - 更新统计信息
            // - 记录审计日志

        } catch (Exception e) {
            log.error("处理订单创建事件失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
            // 事件处理失败不应该影响主流程
        }
    }

    /**
     * 处理订单支付开始事件
     */
    @EventListener
    @Async
    public void handleOrderPaymentStarted(OrderPaymentStartedEvent event) {
        log.info("处理订单支付开始事件: orderId={}, paymentTransactionId={}, amount={}",
                event.getOrderId(), event.getPaymentTransactionId(), event.getPaymentAmount());

        try {
            // 更新订单支付状态
            orderService.updatePaymentTransactionId(event.getOrderId(), event.getPaymentTransactionId());

            log.info("订单支付开始处理完成: orderId={}, paymentTransactionId={}",
                    event.getOrderId(), event.getPaymentTransactionId());

        } catch (Exception e) {
            log.error("处理订单支付开始事件失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理订单支付失败事件
     */
    @EventListener
    @Async
    public void handleOrderPaymentFailed(OrderPaymentFailedEvent event) {
        log.info("处理订单支付失败事件: orderId={}, paymentTransactionId={}, reason={}",
                event.getOrderId(), event.getPaymentTransactionId(), event.getFailureReason());

        try {
            // 处理支付失败逻辑
            orderService.handlePaymentFailure(event.getOrderId(),
                    event.getPaymentTransactionId(), event.getFailureReason());

            log.info("订单支付失败处理完成: orderId={}", event.getOrderId());

        } catch (Exception e) {
            log.error("处理订单支付失败事件失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理订单完成事件
     */
    @EventListener
    @Async
    public void handleOrderCompleted(OrderCompletedEvent event) {
        log.info("处理订单完成事件: orderId={}, paymentTransactionId={}, channel={}",
                event.getOrderId(), event.getPaymentTransactionId(), event.getPaymentChannel());

        try {
            // 处理订单完成逻辑
            orderService.handleOrderCompletion(event.getOrderId(),
                    event.getPaymentTransactionId(), event.getPaymentChannel());

            log.info("订单完成处理完成: orderId={}", event.getOrderId());

        } catch (Exception e) {
            log.error("处理订单完成事件失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理订单取消事件
     */
    @EventListener
    @Async
    public void handleOrderCancelled(OrderCancelledEvent event) {
        log.info("处理订单取消事件: orderId={}, reason={}",
                event.getOrderId(), event.getCancellationReason());

        try {
            // 处理订单取消逻辑
            orderService.handleOrderCancellation(event.getOrderId(),
                    event.getCancellationReason());

            log.info("订单取消处理完成: orderId={}", event.getOrderId());

        } catch (Exception e) {
            log.error("处理订单取消事件失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理订单过期事件
     */
    @EventListener
    @Async
    public void handleOrderExpired(OrderExpiredEvent event) {
        log.info("处理订单过期事件: orderId={}, reason={}",
                event.getOrderId(), event.getExpirationReason());

        try {
            // 处理订单过期逻辑
            orderService.handleOrderExpiration(event.getOrderId(),
                    event.getExpirationReason());

            log.info("订单过期处理完成: orderId={}", event.getOrderId());

        } catch (Exception e) {
            log.error("处理订单过期事件失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理订单项添加事件
     */
    @EventListener
    @Async
    public void handleOrderItemAdded(OrderItemAddedEvent event) {
        log.info("处理订单项添加事件: orderId={}, orderItemId={}, productId={}",
                event.getOrderId(), event.getOrderItemId(), event.getProductId());

        try {
            // 处理订单项添加逻辑
            orderService.handleOrderItemAdded(event.getOrderId(),
                    event.getOrderItemId(), event.getProductId(),
                    event.getQuantity(), event.getTotalPrice());

            log.info("订单项添加处理完成: orderId={}, orderItemId={}",
                    event.getOrderId(), event.getOrderItemId());

        } catch (Exception e) {
            log.error("处理订单项添加事件失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理退款请求事件
     */
    @EventListener
    @Async
    public void handleOrderRefundRequested(OrderRefundRequestedEvent event) {
        log.info("处理退款请求事件: orderId={}, refundId={}, amount={}",
                event.getOrderId(), event.getRefundId(), event.getRefundAmount());

        try {
            // 处理退款请求逻辑
            orderService.handleRefundRequest(event.getOrderId(),
                    event.getRefundId(), event.getRefundAmount(), event.getRefundReason());

            log.info("退款请求处理完成: orderId={}, refundId={}",
                    event.getOrderId(), event.getRefundId());

        } catch (Exception e) {
            log.error("处理退款请求事件失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理退款完成事件
     */
    @EventListener
    @Async
    public void handleOrderRefundCompleted(OrderRefundCompletedEvent event) {
        log.info("处理退款完成事件: orderId={}, refundId={}, amount={}",
                event.getOrderId(), event.getRefundId(), event.getRefundAmount());

        try {
            // 处理退款完成逻辑
            orderService.handleRefundCompletion(event.getOrderId(),
                    event.getRefundId(), event.getRefundAmount(), event.getRefundChannel());

            log.info("退款完成处理完成: orderId={}, refundId={}",
                    event.getOrderId(), event.getRefundId());

        } catch (Exception e) {
            log.error("处理退款完成事件失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }
}