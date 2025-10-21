package com.pp.payment;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 支付服务启动类
 *
 * @author PP Team
 * @version 1.0.0
 */
@SpringBootApplication(scanBasePackages = {"com.pp.payment", "com.pp.common"})
@EnableDiscoveryClient
@EnableTransactionManagement
@MapperScan("com.pp.payment.repository")
public class PaymentServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentServiceApplication.class, args);
    }
}