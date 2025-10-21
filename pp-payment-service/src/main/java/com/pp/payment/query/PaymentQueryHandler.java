package com.pp.payment.query;

import com.pp.common.events.payment.PaymentCreatedEvent;
import com.pp.common.events.payment.PaymentCompletedEvent;
import com.pp.common.events.payment.PaymentFailedEvent;
import com.pp.payment.readmodel.PaymentTransactionReadModel;
import com.pp.payment.readmodel.PaymentStatisticsReadModel;
import com.pp.payment.readmodel.MerchantPaymentSummaryReadModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

/**
 * 支付查询处理器
 *
 * 负责处理支付相关的查询和读模型更新
 * 实现CQRS模式中的查询端处理逻辑
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class PaymentQueryHandler {

    @Autowired
    private PaymentReadModelService paymentReadModelService;

    /**
     * 处理支付交易查询
     */
    public PaymentTransactionReadModel handlePaymentTransactionQuery(String transactionId) {
        log.debug("处理支付交易查询: transactionId={}", transactionId);
        return paymentReadModelService.getPaymentTransactionReadModel(transactionId);
    }

    /**
     * 处理商户支付统计查询
     */
    public PaymentStatisticsReadModel handleMerchantPaymentStatisticsQuery(Long merchantId,
                                                                         LocalDateTime startTime,
                                                                         LocalDateTime endTime) {
        log.debug("处理商户支付统计查询: merchantId={}, startTime={}, endTime={}",
                merchantId, startTime, endTime);
        return paymentReadModelService.getMerchantPaymentStatistics(merchantId, startTime, endTime);
    }

    /**
     * 处理商户支付概览查询
     */
    public MerchantPaymentSummaryReadModel handleMerchantPaymentSummaryQuery(Long merchantId, int days) {
        log.debug("处理商户支付概览查询: merchantId={}, days={}", merchantId, days);
        return paymentReadModelService.getMerchantPaymentSummary(merchantId, days);
    }

    /**
     * 处理支付交易列表查询
     */
    public CompletableFuture<PaymentTransactionReadModel[]> handlePaymentTransactionListQuery(
            PaymentTransactionListQuery query) {
        log.debug("处理支付交易列表查询: merchantId={}, status={}, page={}, size={}",
                query.getMerchantId(), query.getStatus(), query.getPage(), query.getSize());

        return CompletableFuture.supplyAsync(() ->
                paymentReadModelService.getPaymentTransactionList(query));
    }

    /**
     * 处理支付趋势数据查询
     */
    public PaymentTrendReadModel[] handlePaymentTrendQuery(PaymentTrendQuery query) {
        log.debug("处理支付趋势数据查询: merchantId={}, startTime={}, endTime={}, interval={}",
                query.getMerchantId(), query.getStartTime(), query.getEndTime(), query.getInterval());

        return paymentReadModelService.getPaymentTrendData(query);
    }

    /**
     * 处理支付渠道统计查询
     */
    public ChannelStatisticsReadModel[] handleChannelStatisticsQuery(ChannelStatisticsQuery query) {
        log.debug("处理支付渠道统计查询: merchantId={}, startTime={}, endTime={}",
                query.getMerchantId(), query.getStartTime(), query.getEndTime());

        return paymentReadModelService.getChannelStatistics(query);
    }

    /**
     * 监听支付创建事件，更新读模型
     */
    @EventListener
    @Async
    public void onPaymentCreated(PaymentCreatedEvent event) {
        log.info("更新支付创建读模型: transactionId={}, orderId={}",
                event.getAggregateId(), event.getOrderId());

        try {
            paymentReadModelService.updatePaymentTransactionReadModel(event);
        } catch (Exception e) {
            log.error("更新支付创建读模型失败: transactionId={}", event.getAggregateId(), e);
        }
    }

    /**
     * 监听支付完成事件，更新读模型
     */
    @EventListener
    @Async
    public void onPaymentCompleted(PaymentCompletedEvent event) {
        log.info("更新支付完成读模型: transactionId={}, orderId={}",
                event.getAggregateId(), event.getOrderId());

        try {
            paymentReadModelService.updatePaymentTransactionReadModel(event);
            paymentReadModelService.updateMerchantPaymentStatistics(event);
            paymentReadModelService.updateChannelStatistics(event);
        } catch (Exception e) {
            log.error("更新支付完成读模型失败: transactionId={}", event.getAggregateId(), e);
        }
    }

    /**
     * 监听支付失败事件，更新读模型
     */
    @EventListener
    @Async
    public void onPaymentFailed(PaymentFailedEvent event) {
        log.info("更新支付失败读模型: transactionId={}, reason={}",
                event.getAggregateId(), event.getFailureReason());

        try {
            paymentReadModelService.updatePaymentTransactionReadModel(event);
            paymentReadModelService.updateMerchantPaymentStatistics(event);
            paymentReadModelService.updateChannelStatistics(event);
        } catch (Exception e) {
            log.error("更新支付失败读模型失败: transactionId={}", event.getAggregateId(), e);
        }
    }
}