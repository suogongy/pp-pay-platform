package com.pp.common.core.config;

import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.common.consumer.ConsumeFromWhere;
import org.apache.rocketmq.common.protocol.heartbeat.MessageModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RocketMQ配置
 *
 * @author PP Team
 * @version 1.0.0
 */
@Configuration
public class RocketMQConfig {

    @Value("${rocketmq.name-server:rocketmq-nameserver:9876}")
    private String nameServer;

    @Value("${rocketmq.producer.group:pp-payment-producer-group}")
    private String producerGroup;

    @Value("${rocketmq.consumer.group:pp-payment-consumer-group}")
    private String consumerGroup;

    /**
     * 消息生产者配置
     */
    @Bean
    public DefaultMQProducer defaultMQProducer() {
        DefaultMQProducer producer = new DefaultMQProducer(producerGroup);
        producer.setNamesrvAddr(nameServer);
        producer.setRetryTimesWhenSendFailed(3); // 发送失败重试次数
        producer.setRetryTimesWhenSendAsyncFailed(3); // 异步发送失败重试次数
        producer.setSendMsgTimeout(6000); // 发送消息超时时间
        producer.setCompressMsgBodyOverHowmuch(4 * 1024); // 消息体压缩阈值
        producer.setRetryAnotherBrokerWhenNotStoreOK(true); // 如果发送失败是否重试其他broker
        return producer;
    }

    /**
     * 消息消费者配置（基础配置）
     */
    @Bean
    public DefaultMQPushConsumer defaultMQPushConsumer() {
        DefaultMQPushConsumer consumer = new DefaultMQPushConsumer(consumerGroup);
        consumer.setNamesrvAddr(nameServer);
        consumer.setConsumeFromWhere(ConsumeFromWhere.CONSUME_FROM_LAST_OFFSET); // 从最后一条消息开始消费
        consumer.setMessageModel(MessageModel.CLUSTERING); // 集群消费模式
        consumer.setConsumeMessageBatchMaxSize(10); // 每次批量消费消息数量
        consumer.setConsumeThreadMin(4); // 最小消费线程数
        consumer.setConsumeThreadMax(8); // 最大消费线程数
        return consumer;
    }

    /**
     * 事务消息生产者配置
     */
    @Bean
    public DefaultMQProducer transactionMQProducer() {
        DefaultMQProducer producer = new DefaultMQProducer(producerGroup + "-transaction");
        producer.setNamesrvAddr(nameServer);
        producer.setRetryTimesWhenSendFailed(3);
        producer.setSendMsgTimeout(6000);
        producer.setRetryAnotherBrokerWhenNotStoreOK(true);
        return producer;
    }
}