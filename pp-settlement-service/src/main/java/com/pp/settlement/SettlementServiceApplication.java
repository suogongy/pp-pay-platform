/**
 * 结算服务启动类
 *
 * PP支付平台结算服务微服务启动入口
 * 负责商户结算和对账业务处理
 *
 * @author PP Team
 * @version 1.0.0
 */

package com.pp.settlement;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * 结算服务启动类
 */
@SpringBootApplication(scanBasePackages = {"com.pp.settlement", "com.pp.common"})
@EnableDiscoveryClient
@EnableDubbo
@EnableAsync
@EnableScheduling
@EnableTransactionManagement
@ComponentScan(basePackages = {"com.pp.settlement", "com.pp.common"})
public class SettlementServiceApplication {

    /**
     * 主方法
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        // 设置系统属性
        System.setProperty("spring.application.name", "pp-settlement-service");
        System.setProperty("dubbo.application.name", "pp-settlement-service");

        SpringApplication.run(SettlementServiceApplication.class, args);
    }
}