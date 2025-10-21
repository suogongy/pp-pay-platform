package com.pp.user.infrastructure.event;

import com.pp.user.domain.UserAuthenticated;
import com.pp.user.domain.UserRegistered;
import com.pp.user.domain.repository.UserRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 用户事件处理器
 *
 * 职责：处理用户相关的领域事件，更新查询模型、发送通知
 *
 * @author PP Payment Platform
 */
@Slf4j
@Component
public class UserEventHandler {

    @Autowired
    private UserRepository userRepository;

    /**
     * 处理用户已注册事件
     *
     * @param event 用户已注册事件
     */
    @EventListener
    @Async("userEventExecutor")
    public void handleUserRegistered(UserRegistered event) {
        log.info("处理用户已注册事件: userId={}, username={}, email={}",
                event.getUserId(), event.getUsername(), event.getEmail());

        try {
            // 1. 更新查询模型（如果有的话）
            updateUserReadModel(event);

            // 2. 发送欢迎邮件
            sendWelcomeEmail(event);

            // 3. 记录统计信息
            recordRegistrationStatistics(event);

            // 4. 初始化用户配置
            initializeUserConfiguration(event);

            log.info("用户已注册事件处理完成: userId={}", event.getUserId());

        } catch (Exception e) {
            log.error("处理用户已注册事件失败: userId={}", event.getUserId(), e);
            // 这里可以添加重试逻辑或者发送到死信队列
        }
    }

    /**
     * 处理用户已认证事件
     *
     * @param event 用户已认证事件
     */
    @EventListener
    @Async("userEventExecutor")
    public void handleUserAuthenticated(UserAuthenticated event) {
        log.info("处理用户已认证事件: userId={}, loginAt={}, loginIp={}",
                event.getUserId(), event.getLoginAt(), event.getLoginIp());

        try {
            // 1. 更新用户活跃度
            updateUserActivity(event);

            // 2. 记录登录日志
            recordLoginLog(event);

            // 3. 检查异常登录行为
            checkAbnormalLogin(event);

            // 4. 更新用户统计数据
            updateUserStatistics(event);

            log.info("用户已认证事件处理完成: userId={}", event.getUserId());

        } catch (Exception e) {
            log.error("处理用户已认证事件失败: userId={}", event.getUserId(), e);
        }
    }

    /**
     * 更新用户读模型
     */
    private void updateUserReadModel(UserRegistered event) {
        // 这里可以更新CQRS中的读模型
        // 例如：ElasticSearch中的用户索引、Redis中的缓存等
        log.debug("更新用户读模型: userId={}", event.getUserId());
    }

    /**
     * 发送欢迎邮件
     */
    private void sendWelcomeEmail(UserRegistered event) {
        try {
            // 这里可以调用邮件服务发送欢迎邮件
            log.info("发送欢迎邮件: userId={}, email={}", event.getUserId(), event.getEmail());

            // 模拟邮件发送
            // emailService.sendWelcomeEmail(event.getEmail(), event.getUsername());

        } catch (Exception e) {
            log.error("发送欢迎邮件失败: userId={}", event.getUserId(), e);
        }
    }

    /**
     * 记录注册统计信息
     */
    private void recordRegistrationStatistics(UserRegistered event) {
        try {
            // 这里可以更新统计数据
            log.debug("记录注册统计: userId={}, registeredAt={}", event.getUserId(), event.getRegisteredAt());

            // 例如：更新Redis中的每日注册计数器
            // statisticsService.incrementDailyRegistrationCount(event.getRegisteredAt().toLocalDate());

        } catch (Exception e) {
            log.error("记录注册统计失败: userId={}", event.getUserId(), e);
        }
    }

    /**
     * 初始化用户配置
     */
    private void initializeUserConfiguration(UserRegistered event) {
        try {
            // 这里可以初始化用户的相关配置
            log.debug("初始化用户配置: userId={}", event.getUserId());

            // 例如：创建用户配置文件、初始化用户权限等
            // userConfigurationService.initializeDefaultConfig(event.getUserId());

        } catch (Exception e) {
            log.error("初始化用户配置失败: userId={}", event.getUserId(), e);
        }
    }

    /**
     * 更新用户活跃度
     */
    private void updateUserActivity(UserAuthenticated event) {
        try {
            // 更新用户最后活跃时间
            log.debug("更新用户活跃度: userId={}, loginAt={}", event.getUserId(), event.getLoginAt());

            // 例如：更新用户活跃度评分、更新最后活跃时间等
            // userActivityService.updateLastActiveTime(event.getUserId(), event.getLoginAt());

        } catch (Exception e) {
            log.error("更新用户活跃度失败: userId={}", event.getUserId(), e);
        }
    }

    /**
     * 记录登录日志
     */
    private void recordLoginLog(UserAuthenticated event) {
        try {
            // 记录详细的登录日志
            log.info("记录登录日志: userId={}, loginAt={}, loginIp={}, deviceType={}",
                    event.getUserId(), event.getLoginAt(), event.getLoginIp(), event.getDeviceType());

            // 例如：保存到数据库中的登录日志表
            // loginLogService.recordLogin(event.getUserId(), event.getLoginAt(), event.getLoginIp(), event.getDeviceType());

        } catch (Exception e) {
            log.error("记录登录日志失败: userId={}", event.getUserId(), e);
        }
    }

    /**
     * 检查异常登录行为
     */
    private void checkAbnormalLogin(UserAuthenticated event) {
        try {
            // 检查是否存在异常登录行为
            log.debug("检查异常登录行为: userId={}, loginIp={}", event.getUserId(), event.getLoginIp());

            // 例如：检查是否为异地登录、是否为新设备登录等
            // securityService.checkAbnormalLogin(event.getUserId(), event.getLoginIp(), event.getDeviceId());

        } catch (Exception e) {
            log.error("检查异常登录行为失败: userId={}", event.getUserId(), e);
        }
    }

    /**
     * 更新用户统计数据
     */
    private void updateUserStatistics(UserAuthenticated event) {
        try {
            // 更新用户相关的统计数据
            log.debug("更新用户统计数据: userId={}", event.getUserId());

            // 例如：更新登录次数、更新用户活跃度等
            // userStatisticsService.incrementLoginCount(event.getUserId());

        } catch (Exception e) {
            log.error("更新用户统计数据失败: userId={}", event.getUserId(), e);
        }
    }
}