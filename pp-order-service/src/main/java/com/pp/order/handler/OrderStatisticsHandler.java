package com.pp.order.handler;

import com.pp.common.events.order.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 订单统计事件处理器
 * 处理订单相关的统计事件，更新各种统计数据
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderStatisticsHandler {

    // 内存中的统计数据缓存（生产环境应该使用Redis等分布式缓存）
    private final ConcurrentHashMap<String, BigDecimal> dailyAmountCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> dailyOrderCountCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, BigDecimal> merchantAmountCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Long> merchantOrderCountCache = new ConcurrentHashMap<>();

    /**
     * 处理订单创建统计
     */
    @EventListener
    @Async
    public void handleOrderCreatedStatistics(OrderCreatedEvent event) {
        log.info("处理订单创建统计: orderId={}, merchantId={}, amount={}",
                event.getOrderId(), event.getMerchantId(), event.getOrderAmount());

        try {
            LocalDate today = LocalDate.now();
            String todayKey = today.toString();

            // 更新日统计
            dailyOrderCountCache.merge(todayKey, 1L, Long::sum);

            // 更新商户统计
            merchantOrderCountCache.merge(event.getMerchantId(), 1L, Long::sum);

            log.info("订单创建统计更新完成: orderId={}", event.getOrderId());

        } catch (Exception e) {
            log.error("处理订单创建统计失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理订单完成统计
     */
    @EventListener
    @Async
    public void handleOrderCompletedStatistics(OrderCompletedEvent event) {
        log.info("处理订单完成统计: orderId={}, merchantId={}, amount={}",
                event.getOrderId(), event.getMerchantId(), event.getOrderAmount());

        try {
            LocalDate today = LocalDate.now();
            String todayKey = today.toString();

            // 更新日金额统计
            dailyAmountCache.merge(todayKey, event.getOrderAmount(), BigDecimal::add);

            // 更新商户金额统计
            merchantAmountCache.merge(event.getMerchantId(), event.getOrderAmount(), BigDecimal::add);

            // 更新支付渠道统计
            updatePaymentChannelStatistics(event.getPaymentChannel(), event.getOrderAmount());

            log.info("订单完成统计更新完成: orderId={}", event.getOrderId());

        } catch (Exception e) {
            log.error("处理订单完成统计失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理订单取消统计
     */
    @EventListener
    @Async
    public void handleOrderCancelledStatistics(OrderCancelledEvent event) {
        log.info("处理订单取消统计: orderId={}, reason={}",
                event.getOrderId(), event.getCancellationReason());

        try {
            // 更新取消原因统计
            updateCancellationReasonStatistics(event.getCancellationReason());

            log.info("订单取消统计更新完成: orderId={}", event.getOrderId());

        } catch (Exception e) {
            log.error("处理订单取消统计失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理退款统计
     */
    @EventListener
    @Async
    public void handleOrderRefundStatistics(OrderRefundCompletedEvent event) {
        log.info("处理退款统计: orderId={}, refundId={}, amount={}",
                event.getOrderId(), event.getRefundId(), event.getRefundAmount());

        try {
            LocalDate today = LocalDate.now();
            String todayKey = today.toString() + "_refund";

            // 更新日退款金额统计
            dailyAmountCache.merge(todayKey, event.getRefundAmount(), BigDecimal::add);

            // 更新退款渠道统计
            updateRefundChannelStatistics(event.getRefundChannel(), event.getRefundAmount());

            log.info("退款统计更新完成: orderId={}, refundId={}", event.getOrderId(), event.getRefundId());

        } catch (Exception e) {
            log.error("处理退款统计失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 处理支付失败统计
     */
    @EventListener
    @Async
    public void handlePaymentFailedStatistics(OrderPaymentFailedEvent event) {
        log.info("处理支付失败统计: orderId={}, reason={}",
                event.getOrderId(), event.getFailureReason());

        try {
            // 更新支付失败原因统计
            updatePaymentFailureReasonStatistics(event.getFailureReason());

            log.info("支付失败统计更新完成: orderId={}", event.getOrderId());

        } catch (Exception e) {
            log.error("处理支付失败统计失败: orderId={}, error={}",
                    event.getOrderId(), e.getMessage(), e);
        }
    }

    /**
     * 更新支付渠道统计
     */
    private void updatePaymentChannelStatistics(String channel, BigDecimal amount) {
        // TODO: 实现支付渠道统计逻辑
        log.info("更新支付渠道统计: channel={}, amount={}", channel, amount);
    }

    /**
     * 更新取消原因统计
     */
    private void updateCancellationReasonStatistics(String reason) {
        // TODO: 实现取消原因统计逻辑
        log.info("更新取消原因统计: reason={}", reason);
    }

    /**
     * 更新退款渠道统计
     */
    private void updateRefundChannelStatistics(String channel, BigDecimal amount) {
        // TODO: 实现退款渠道统计逻辑
        log.info("更新退款渠道统计: channel={}, amount={}", channel, amount);
    }

    /**
     * 更新支付失败原因统计
     */
    private void updatePaymentFailureReasonStatistics(String reason) {
        // TODO: 实现支付失败原因统计逻辑
        log.info("更新支付失败原因统计: reason={}", reason);
    }

    // ============ 统计查询方法 ============

    /**
     * 获取日订单金额统计
     */
    public BigDecimal getDailyAmountStatistics(LocalDate date) {
        String dateKey = date.toString();
        return dailyAmountCache.getOrDefault(dateKey, BigDecimal.ZERO);
    }

    /**
     * 获取日订单数量统计
     */
    public Long getDailyOrderCountStatistics(LocalDate date) {
        String dateKey = date.toString();
        return dailyOrderCountCache.getOrDefault(dateKey, 0L);
    }

    /**
     * 获取商户订单金额统计
     */
    public BigDecimal getMerchantAmountStatistics(Long merchantId) {
        return merchantAmountCache.getOrDefault(merchantId, BigDecimal.ZERO);
    }

    /**
     * 获取商户订单数量统计
     */
    public Long getMerchantOrderCountStatistics(Long merchantId) {
        return merchantOrderCountCache.getOrDefault(merchantId, 0L);
    }

    /**
     * 清理过期统计数据
     */
    public void cleanupExpiredStatistics() {
        // 清理7天前的统计数据
        LocalDate cutoffDate = LocalDate.now().minusDays(7);
        String cutoffKey = cutoffDate.toString();

        dailyAmountCache.entrySet().removeIf(entry -> entry.getKey().compareTo(cutoffKey) < 0);
        dailyOrderCountCache.entrySet().removeIf(entry -> entry.getKey().compareTo(cutoffKey) < 0);

        log.info("清理过期统计数据完成，保留7天内的数据");
    }
}