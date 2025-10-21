package com.pp.payment.readmodel;

import com.pp.common.events.payment.PaymentCreatedEvent;
import com.pp.common.events.payment.PaymentCompletedEvent;
import com.pp.common.events.payment.PaymentFailedEvent;

/**
 * 支付读模型服务接口
 *
 * 负责管理和更新支付相关的读模型
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface PaymentReadModelService {

    /**
     * 获取支付交易读模型
     */
    PaymentTransactionReadModel getPaymentTransactionReadModel(String transactionId);

    /**
     * 获取支付交易列表
     */
    PaymentTransactionReadModel[] getPaymentTransactionList(PaymentTransactionListQuery query);

    /**
     * 获取商户支付统计
     */
    PaymentStatisticsReadModel getMerchantPaymentStatistics(Long merchantId,
                                                           java.time.LocalDateTime startTime,
                                                           java.time.LocalDateTime endTime);

    /**
     * 获取商户支付概览
     */
    MerchantPaymentSummaryReadModel getMerchantPaymentSummary(Long merchantId, int days);

    /**
     * 获取支付趋势数据
     */
    PaymentTrendReadModel[] getPaymentTrendData(PaymentTrendQuery query);

    /**
     * 获取渠道统计数据
     */
    ChannelStatisticsReadModel[] getChannelStatistics(ChannelStatisticsQuery query);

    /**
     * 更新支付交易读模型 - 支付创建事件
     */
    void updatePaymentTransactionReadModel(PaymentCreatedEvent event);

    /**
     * 更新支付交易读模型 - 支付完成事件
     */
    void updatePaymentTransactionReadModel(PaymentCompletedEvent event);

    /**
     * 更新支付交易读模型 - 支付失败事件
     */
    void updatePaymentTransactionReadModel(PaymentFailedEvent event);

    /**
     * 更新商户支付统计
     */
    void updateMerchantPaymentStatistics(PaymentCompletedEvent event);

    /**
     * 更新商户支付统计
     */
    void updateMerchantPaymentStatistics(PaymentFailedEvent event);

    /**
     * 更新渠道统计
     */
    void updateChannelStatistics(PaymentCompletedEvent event);

    /**
     * 更新渠道统计
     */
    void updateChannelStatistics(PaymentFailedEvent event);
}