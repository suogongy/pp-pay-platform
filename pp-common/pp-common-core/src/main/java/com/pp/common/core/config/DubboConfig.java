package com.pp.common.core.config;

import org.apache.dubbo.config.ApplicationConfig;
import org.apache.dubbo.config.RegistryConfig;
import org.apache.dubbo.config.ProtocolConfig;
import org.apache.dubbo.config.ProviderConfig;
import org.apache.dubbo.config.ConsumerConfig;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Dubbo配置
 *
 * @author PP Team
 * @version 1.0.0
 */
@Configuration
public class DubboConfig {

    /**
     * 应用配置
     */
    @Bean
    public ApplicationConfig applicationConfig() {
        ApplicationConfig application = new ApplicationConfig();
        application.setName("pp-pay-platform");
        application.setVersion("1.0.0");
        application.setOwner("PP Team");
        application.setOrganization("PP Payment Platform");
        return application;
    }

    /**
     * 注册中心配置
     */
    @Bean
    public RegistryConfig registryConfig() {
        RegistryConfig registry = new RegistryConfig();
        registry.setProtocol("nacos");
        registry.setAddress("nacos-server:8848");
        registry.setGroup("DEFAULT_GROUP");
        registry.setNamespace("dev");
        registry.setClient("curator");
        registry.setRegister(true);
        registry.setSubscribe(true);
        return registry;
    }

    /**
     * 协议配置
     */
    @Bean
    public ProtocolConfig protocolConfig() {
        ProtocolConfig protocol = new ProtocolConfig();
        protocol.setName("dubbo");
        protocol.setPort(-1); // 自动分配端口
        protocol.setSerialization("hessian2");
        protocol.setCharset("UTF-8");
        protocol.setThreadPool("fixed");
        protocol.setThreads(200);
        protocol.setHeartbeat(60000);
        return protocol;
    }

    /**
     * 提供者配置
     */
    @Bean
    public ProviderConfig providerConfig() {
        ProviderConfig provider = new ProviderConfig();
        provider.setTimeout(60000); // 60秒超时
        provider.setRetries(0); // 不重试
        provider.setLoadbalance("roundrobin"); // 轮询负载均衡
        provider.setAsync(false); // 同步调用
        provider.setGeneric(false);
        provider.setFilter("authenticationFilter,traceFilter");
        return provider;
    }

    /**
     * 消费者配置
     */
    @Bean
    public ConsumerConfig consumerConfig() {
        ConsumerConfig consumer = new ConsumerConfig();
        consumer.setTimeout(60000); // 60秒超时
        consumer.setRetries(2); // 重试2次
        consumer.setLoadbalance("roundrobin"); // 轮询负载均衡
        consumer.setAsync(false); // 同步调用
        consumer.setGeneric(false);
        consumer.setCheck(false); // 启动时不检查提供者是否存在
        consumer.setFilter("authenticationFilter,traceFilter");
        return consumer;
    }
}