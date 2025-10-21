package com.pp.merchant;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 商户服务启动类
 *
 * @author PP Team
 * @version 1.0.0
 */
@SpringBootApplication(scanBasePackages = {"com.pp.merchant", "com.pp.common"})
@EnableDiscoveryClient
@EnableDubbo
public class MerchantServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MerchantServiceApplication.class, args);
    }
}