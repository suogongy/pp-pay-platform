package com.pp.payment.command;

import com.pp.common.events.payment.PaymentCreatedEvent;
import com.pp.common.events.payment.PaymentCompletedEvent;
import com.pp.common.events.payment.PaymentFailedEvent;
import com.pp.payment.domain.PaymentTransaction;
import com.pp.payment.repository.PaymentTransactionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 支付命令处理器
 *
 * 负责处理支付相关的领域命令和事件
 * 实现CQRS模式中的命令端处理逻辑
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class PaymentCommandHandler {

    @Autowired
    private PaymentTransactionRepository paymentTransactionRepository;

    /**
     * 处理支付创建命令
     */
    @Transactional
    public void handleCreatePaymentCommand(CreatePaymentCommand command) {
        log.info("处理支付创建命令: orderId={}, merchantId={}, amount={}",
                command.getOrderId(), command.getMerchantId(), command.getAmount());

        // 创建支付交易聚合根
        PaymentTransaction transaction = PaymentTransaction.create(
                command.getOrderId(),
                command.getMerchantId(),
                command.getAmount(),
                command.getPaymentMethod(),
                command.getChannelId(),
                command.getCustomerId());

        // 设置额外属性
        transaction.setClientIp(command.getClientIp());
        transaction.setUserAgent(command.getUserAgent());
        transaction.setDeviceInfo(command.getDeviceInfo());

        // 保存聚合根
        paymentTransactionRepository.insert(transaction);

        log.info("支付创建命令处理完成: transactionId={}", transaction.getTransactionId());
    }

    /**
     * 处理开始支付处理命令
     */
    @Transactional
    public void handleBeginPaymentProcessingCommand(BeginPaymentProcessingCommand command) {
        log.info("处理开始支付处理命令: transactionId={}", command.getTransactionId());

        PaymentTransaction transaction = loadTransaction(command.getTransactionId());
        transaction.beginProcessing();
        paymentTransactionRepository.updateById(transaction);

        log.info("支付处理开始命令处理完成: transactionId={}", command.getTransactionId());
    }

    /**
     * 处理完成支付命令
     */
    @Transactional
    public void handleCompletePaymentCommand(CompletePaymentCommand command) {
        log.info("处理完成支付命令: transactionId={}, channelTransactionId={}, actualAmount={}",
                command.getTransactionId(), command.getChannelTransactionId(), command.getActualAmount());

        PaymentTransaction transaction = loadTransaction(command.getTransactionId());
        transaction.complete(
                command.getChannelTransactionId(),
                command.getActualAmount(),
                command.getFeeAmount());

        paymentTransactionRepository.updateById(transaction);

        log.info("支付完成命令处理完成: transactionId={}", command.getTransactionId());
    }

    /**
     * 处理支付失败命令
     */
    @Transactional
    public void handleFailPaymentCommand(FailPaymentCommand command) {
        log.info("处理支付失败命令: transactionId={}, reason={}",
                command.getTransactionId(), command.getFailureReason());

        PaymentTransaction transaction = loadTransaction(command.getTransactionId());
        transaction.fail(command.getFailureReason());
        paymentTransactionRepository.updateById(transaction);

        log.info("支付失败命令处理完成: transactionId={}", command.getTransactionId());
    }

    /**
     * 处理取消支付命令
     */
    @Transactional
    public void handleCancelPaymentCommand(CancelPaymentCommand command) {
        log.info("处理取消支付命令: transactionId={}, reason={}",
                command.getTransactionId(), command.getReason());

        PaymentTransaction transaction = loadTransaction(command.getTransactionId());
        transaction.cancel(command.getReason());
        paymentTransactionRepository.updateById(transaction);

        log.info("支付取消命令处理完成: transactionId={}", command.getTransactionId());
    }

    /**
     * 处理支付创建事件
     */
    @EventListener
    @Async
    public void onPaymentCreated(PaymentCreatedEvent event) {
        log.info("处理支付创建事件: transactionId={}, orderId={}",
                event.getAggregateId(), event.getOrderId());

        // 这里可以添加事件处理逻辑，如：
        // - 发送通知
        // - 更新读模型
        // - 触发其他业务流程

        // 发布事件到消息队列
        publishEventToMessageQueue(event);
    }

    /**
     * 处理支付完成事件
     */
    @EventListener
    @Async
    public void onPaymentCompleted(PaymentCompletedEvent event) {
        log.info("处理支付完成事件: transactionId={}, orderId={}",
                event.getAggregateId(), event.getOrderId());

        // 更新读模型
        updatePaymentReadModel(event);

        // 发送通知
        sendPaymentNotification(event);

        // 发布事件到消息队列
        publishEventToMessageQueue(event);
    }

    /**
     * 处理支付失败事件
     */
    @EventListener
    @Async
    public void onPaymentFailed(PaymentFailedEvent event) {
        log.info("处理支付失败事件: transactionId={}, reason={}",
                event.getAggregateId(), event.getFailureReason());

        // 更新读模型
        updatePaymentReadModel(event);

        // 发送失败通知
        sendPaymentFailureNotification(event);

        // 发布事件到消息队列
        publishEventToMessageQueue(event);
    }

    /**
     * 加载支付交易聚合根
     */
    private PaymentTransaction loadTransaction(String transactionId) {
        PaymentTransaction transaction = paymentTransactionRepository.selectById(transactionId);
        if (transaction == null) {
            throw new IllegalArgumentException("支付交易不存在: " + transactionId);
        }
        return transaction;
    }

    /**
     * 更新支付读模型
     */
    private void updatePaymentReadModel(Object event) {
        // TODO: 实现读模型更新逻辑
        // 这里需要将事件数据转换为读模型并更新到查询数据库
        log.debug("更新支付读模型: event={}", event.getClass().getSimpleName());
    }

    /**
     * 发送支付通知
     */
    private void sendPaymentNotification(PaymentCompletedEvent event) {
        // TODO: 实现支付成功通知逻辑
        log.debug("发送支付成功通知: transactionId={}", event.getAggregateId());
    }

    /**
     * 发送支付失败通知
     */
    private void sendPaymentFailureNotification(PaymentFailedEvent event) {
        // TODO: 实现支付失败通知逻辑
        log.debug("发送支付失败通知: transactionId={}, reason={}",
                event.getAggregateId(), event.getFailureReason());
    }

    /**
     * 发布事件到消息队列
     */
    private void publishEventToMessageQueue(Object event) {
        // TODO: 实现事件发布到RocketMQ的逻辑
        log.debug("发布事件到消息队列: event={}", event.getClass().getSimpleName());
    }
}