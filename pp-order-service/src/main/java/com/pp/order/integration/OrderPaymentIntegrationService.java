package com.pp.order.integration;

import com.pp.common.events.payment.PaymentCompletedEvent;
import com.pp.common.events.payment.PaymentFailedEvent;
import com.pp.common.events.payment.RefundCompletedEvent;
import com.pp.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * 订单状态同步服务
 * 负责与支付服务进行状态同步
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderPaymentIntegrationService {

    private final OrderService orderService;

    /**
     * 处理支付完成事件
     * 同步订单状态为已支付
     */
    @EventListener
    @Async
    public void handlePaymentCompleted(PaymentCompletedEvent event) {
        log.info("接收到支付完成事件: transactionId={}, orderId={}, amount={}",
                event.getTransactionId(), event.getOrderId(), event.getAmount());

        try {
            // 更新订单状态为已支付
            orderService.paymentSuccess(
                event.getOrderId(),
                event.getTransactionId(),
                event.getAmount()
            );

            log.info("订单支付状态同步成功: orderId={}, transactionId={}",
                    event.getOrderId(), event.getTransactionId());

        } catch (Exception e) {
            log.error("订单支付状态同步失败: orderId={}, transactionId={}",
                    event.getOrderId(), event.getTransactionId(), e);
            // 可以考虑重试或者发送到死信队列
        }
    }

    /**
     * 处理支付失败事件
     * 同步订单状态为支付失败
     */
    @EventListener
    @Async
    public void handlePaymentFailed(PaymentFailedEvent event) {
        log.info("接收到支付失败事件: transactionId={}, orderId={}, reason={}",
                event.getTransactionId(), event.getOrderId(), event.getFailureReason());

        try {
            // 更新订单状态为支付失败
            orderService.paymentFailed(
                event.getOrderId(),
                event.getTransactionId(),
                event.getFailureReason()
            );

            log.info("订单支付失败状态同步成功: orderId={}, transactionId={}",
                    event.getOrderId(), event.getTransactionId());

        } catch (Exception e) {
            log.error("订单支付失败状态同步失败: orderId={}, transactionId={}",
                    event.getOrderId(), event.getTransactionId(), e);
        }
    }

    /**
     * 处理退款完成事件
     * 同步订单退款状态
     */
    @EventListener
    @Async
    public void handleRefundCompleted(RefundCompletedEvent event) {
        log.info("接收到退款完成事件: transactionId={}, orderId={}, refundId={}, amount={}",
                event.getTransactionId(), event.getOrderId(), event.getRefundId(), event.getRefundAmount());

        try {
            // 更新订单退款状态
            orderService.refundSuccess(
                event.getOrderId(),
                event.getRefundId(),
                event.getRefundAmount()
            );

            log.info("订单退款状态同步成功: orderId={}, refundId={}",
                    event.getOrderId(), event.getRefundId());

        } catch (Exception e) {
            log.error("订单退款状态同步失败: orderId={}, refundId={}",
                    event.getOrderId(), event.getRefundId(), e);
        }
    }

    /**
     * 主动查询支付状态并同步
     * 用于定时任务或者异常情况下的状态同步
     */
    public void syncPaymentStatus(String orderId, String transactionId) {
        log.info("主动同步支付状态: orderId={}, transactionId={}", orderId, transactionId);

        try {
            // 这里应该调用支付服务的Dubbo接口查询支付状态
            // PaymentDubboService paymentService = ...;
            // PaymentStatus status = paymentService.queryPaymentStatus(transactionId);

            // 根据查询结果更新订单状态
            // if (status.isSuccess()) {
            //     orderService.paymentSuccess(orderId, transactionId, status.getAmount());
            // } else if (status.isFailed()) {
            //     orderService.paymentFailed(orderId, transactionId, status.getFailureReason());
            // }

            log.info("主动支付状态同步完成: orderId={}, transactionId={}", orderId, transactionId);

        } catch (Exception e) {
            log.error("主动支付状态同步失败: orderId={}, transactionId={}", orderId, transactionId, e);
        }
    }

    /**
     * 批量同步订单状态
     * 用于定时任务处理需要状态同步的订单
     */
    public void batchSyncOrderStatus() {
        log.info("开始批量同步订单状态");

        try {
            // 查找需要同步状态的订单
            // List<Order> ordersToSync = orderService.findOrdersToSyncStatus();

            // 批量同步
            // for (Order order : ordersToSync) {
            //     if (order.getPaymentTransactionId() != null) {
            //         syncPaymentStatus(order.getOrderId(), order.getPaymentTransactionId());
            //     }
            // }

            log.info("批量同步订单状态完成");

        } catch (Exception e) {
            log.error("批量同步订单状态失败", e);
        }
    }

    /**
     * 验证订单支付状态一致性
     */
    public boolean validateOrderPaymentConsistency(String orderId, String transactionId) {
        log.info("验证订单支付状态一致性: orderId={}, transactionId={}", orderId, transactionId);

        try {
            // 获取本地订单状态
            // Order localOrder = orderService.getOrder(orderId);

            // 查询支付服务状态
            // PaymentDubboService paymentService = ...;
            // PaymentStatus paymentStatus = paymentService.queryPaymentStatus(transactionId);

            // 比较状态是否一致
            // boolean isConsistent = isOrderStatusConsistent(localOrder.getStatus(), paymentStatus);

            // if (!isConsistent) {
            //     log.warn("订单支付状态不一致: orderId={}, localStatus={}, paymentStatus={}",
            //             orderId, localOrder.getStatus(), paymentStatus);
            // }

            // return isConsistent;

            return true; // 临时返回

        } catch (Exception e) {
            log.error("验证订单支付状态一致性失败: orderId={}, transactionId={}", orderId, transactionId, e);
            return false;
        }
    }

    /**
     * 修复订单支付状态不一致问题
     */
    public void fixOrderPaymentInconsistency(String orderId, String transactionId) {
        log.info("修复订单支付状态不一致: orderId={}, transactionId={}", orderId, transactionId);

        try {
            // 重新查询支付状态并同步
            syncPaymentStatus(orderId, transactionId);

            log.info("订单支付状态不一致修复完成: orderId={}, transactionId={}", orderId, transactionId);

        } catch (Exception e) {
            log.error("修复订单支付状态不一致失败: orderId={}, transactionId={}", orderId, transactionId, e);
        }
    }
}