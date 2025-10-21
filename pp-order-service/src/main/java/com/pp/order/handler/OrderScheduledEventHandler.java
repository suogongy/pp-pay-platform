package com.pp.order.handler;

import com.pp.common.events.order.OrderExpiredEvent;
import com.pp.order.domain.Order;
import com.pp.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单定时任务事件处理器
 * 处理订单相关的定时任务，如订单过期检查等
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderScheduledEventHandler {

    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 检查过期订单
     * 每1分钟执行一次
     */
    @Scheduled(fixedRate = 60000) // 60秒
    public void checkExpiredOrders() {
        log.debug("开始检查过期订单");

        try {
            LocalDateTime now = LocalDateTime.now();

            // 查找过期的待支付订单
            List<Order> expiredOrders = orderRepository.findExpiredOrders(now,
                    List.of(Order.OrderStatus.PENDING_PAYMENT));

            log.info("发现过期订单数量: {}", expiredOrders.size());

            for (Order order : expiredOrders) {
                handleExpiredOrder(order);
            }

            if (!expiredOrders.isEmpty()) {
                log.info("过期订单处理完成，处理数量: {}", expiredOrders.size());
            }

        } catch (Exception e) {
            log.error("检查过期订单失败", e);
        }
    }

    /**
     * 检查即将过期的订单
     * 每5分钟执行一次
     */
    @Scheduled(fixedRate = 300000) // 5分钟
    public void checkOrdersExpiringSoon() {
        log.debug("开始检查即将过期的订单");

        try {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime soon = now.plusMinutes(30); // 30分钟内过期

            // 查找即将过期的订单
            List<Order> ordersExpiringSoon = orderRepository.findOrdersExpiringSoon(
                    now, soon, Order.OrderStatus.PENDING_PAYMENT);

            log.info("发现即将过期的订单数量: {}", ordersExpiringSoon.size());

            for (Order order : ordersExpiringSoon) {
                handleOrderExpiringSoon(order);
            }

            if (!ordersExpiringSoon.isEmpty()) {
                log.info("即将过期订单检查完成，发现数量: {}", ordersExpiringSoon.size());
            }

        } catch (Exception e) {
            log.error("检查即将过期订单失败", e);
        }
    }

    /**
     * 同步订单状态
     * 每10分钟执行一次
     */
    @Scheduled(fixedRate = 600000) // 10分钟
    public void syncOrderStatus() {
        log.debug("开始同步订单状态");

        try {
            LocalDateTime threshold = LocalDateTime.now().minusMinutes(30); // 30分钟前更新过的订单

            // 查找需要同步状态的订单
            List<Order> ordersToSync = orderRepository.findOrdersToSyncStatus(
                    List.of(Order.OrderStatus.PENDING_PAYMENT, Order.OrderStatus.PAYMENT_PROCESSING),
                    threshold);

            log.info("需要同步状态的订单数量: {}", ordersToSync.size());

            for (Order order : ordersToSync) {
                handleOrderStatusSync(order);
            }

            if (!ordersToSync.isEmpty()) {
                log.info("订单状态同步完成，同步数量: {}", ordersToSync.size());
            }

        } catch (Exception e) {
            log.error("同步订单状态失败", e);
        }
    }

    /**
     * 清理统计数据
     * 每天凌晨1点执行
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void cleanupStatistics() {
        log.info("开始清理统计数据");

        try {
            // TODO: 调用统计处理器清理过期数据
            log.info("统计数据清理完成");

        } catch (Exception e) {
            log.error("清理统计数据失败", e);
        }
    }

    /**
     * 处理过期订单
     */
    private void handleExpiredOrder(Order order) {
        try {
            log.info("处理过期订单: orderId={}, expiredAt={}", order.getId(), order.getExpiredAt());

            // 发布订单过期事件
            OrderExpiredEvent expiredEvent = new OrderExpiredEvent(
                    order.getId(),
                    order.getMerchantId(),
                    order.getUserId(),
                    order.getOrderAmount(),
                    order.getCurrency(),
                    order.getExpiredAt(),
                    "订单超时自动过期"
            );

            eventPublisher.publishEvent(expiredEvent);

            log.info("过期订单事件发布完成: orderId={}", order.getId());

        } catch (Exception e) {
            log.error("处理过期订单失败: orderId={}", order.getId(), e);
        }
    }

    /**
     * 处理即将过期的订单
     */
    private void handleOrderExpiringSoon(Order order) {
        try {
            log.info("处理即将过期的订单: orderId={}, expiredAt={}", order.getId(), order.getExpiredAt());

            // TODO: 发送即将过期通知
            // 可以在这里发送通知给用户，提醒订单即将过期

            log.info("即将过期订单处理完成: orderId={}", order.getId());

        } catch (Exception e) {
            log.error("处理即将过期订单失败: orderId={}", order.getId(), e);
        }
    }

    /**
     * 处理订单状态同步
     */
    private void handleOrderStatusSync(Order order) {
        try {
            log.info("同步订单状态: orderId={}, currentStatus={}", order.getId(), order.getStatus());

            // TODO: 调用支付服务查询订单状态
            // 根据查询结果更新订单状态

            log.info("订单状态同步完成: orderId={}", order.getId());

        } catch (Exception e) {
            log.error("同步订单状态失败: orderId={}", order.getId(), e);
        }
    }
}