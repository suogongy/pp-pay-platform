package com.pp.user.domain.service;

import com.pp.user.domain.AuthenticationResult;
import com.pp.user.domain.User;
import com.pp.user.domain.UserAuthentication;
import com.pp.user.domain.UserSecurity;
import com.pp.user.domain.repository.UserAuthenticationRepository;
import com.pp.user.domain.repository.UserRepository;
import com.pp.user.domain.repository.UserSecurityRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 用户领域服务
 *
 * 领域服务职责：处理跨聚合根的业务逻辑和复杂用例
 * 协调对象：用户聚合根、认证实体、安全实体
 *
 * @author PP Payment Platform
 */
@Slf4j
@Service
@Transactional
public class UserDomainService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserAuthenticationRepository authenticationRepository;

    @Autowired
    private UserSecurityRepository securityRepository;

    /**
     * 注册用户
     *
     * @param username 用户名
     * @param email 邮箱
     * @param phone 手机号
     * @param password 密码
     * @param realName 真实姓名
     * @param idCard 身份证号
     * @param clientIp 客户端IP
     * @return 注册的用户
     */
    public User registerUser(String username, String email, String phone,
                           String password, String realName, String idCard, String clientIp) {
        log.info("开始注册用户: username={}, email={}, phone={}", username, email, phone);

        // 检查用户名、邮箱、手机号唯一性
        validateUserUniqueness(username, email, phone);

        // 创建用户聚合根
        User user = User.register(username, email, phone, password, realName, idCard, clientIp);

        // 保存用户聚合根
        User savedUser = userRepository.save(user);

        // 创建用户认证信息
        UserAuthentication authentication = UserAuthentication.create(
                savedUser.getUserId(), password, clientIp);
        authenticationRepository.save(authentication);

        // 创建用户安全信息
        UserSecurity security = UserSecurity.create(savedUser.getUserId());
        security.addSecurityLog(com.pp.user.domain.SecurityEventType.ACCOUNT_CREATED,
                               "用户账户创建", clientIp, null, null);
        securityRepository.save(security);

        log.info("用户注册成功: userId={}, username={}", savedUser.getUserId(), savedUser.getUsername());

        return savedUser;
    }

    /**
     * 用户认证
     *
     * @param username 用户名
     * @param password 密码
     * @param deviceId 设备ID
     * @param deviceType 设备类型
     * @param userAgent 用户代理
     * @param clientIp 客户端IP
     * @return 认证结果
     */
    public AuthenticationResult authenticateUser(String username, String password,
                                              String deviceId, String deviceType,
                                              String userAgent, String clientIp) {
        log.info("开始用户认证: username={}, clientIp={}", username, clientIp);

        // 查找用户（支持用户名、邮箱、手机号登录）
        Optional<User> userOpt = findUserByUsernameOrEmailOrPhone(username);
        if (!userOpt.isPresent()) {
            log.warn("用户不存在: username={}", username);
            return AuthenticationResult.builder()
                    .success(false)
                    .errorMessage("用户名或密码错误")
                    .build();
        }

        User user = userOpt.get();

        // 查找用户认证信息
        Optional<UserAuthentication> authOpt = authenticationRepository.findByUserId(user.getUserId());
        if (!authOpt.isPresent()) {
            log.error("用户认证信息不存在: userId={}", user.getUserId());
            return AuthenticationResult.builder()
                    .success(false)
                    .errorMessage("用户认证信息异常")
                    .build();
        }

        UserAuthentication authentication = authOpt.get();

        // 检查账户锁定状态
        if (authentication.isAccountLocked()) {
            log.warn("账户被锁定: userId={}, lockedUntil={}",
                    user.getUserId(), authentication.getAccountLockedUntil());
            return AuthenticationResult.builder()
                    .success(false)
                    .errorMessage("账户已被锁定，请稍后重试")
                    .build();
        }

        // 查找用户安全信息
        Optional<UserSecurity> securityOpt = securityRepository.findByUserId(user.getUserId());
        UserSecurity security = securityOpt.orElseGet(() -> {
            // 如果安全信息不存在，创建一个默认的
            UserSecurity newSecurity = UserSecurity.create(user.getUserId());
            return securityRepository.save(newSecurity);
        });

        // 进行风险评估
        performAuthenticationRiskAssessment(security, clientIp, deviceId, userAgent);

        // 验证密码
        if (!authentication.validatePassword(password)) {
            log.warn("密码验证失败: userId={}, username={}", user.getUserId(), username);

            // 记录登录失败
            boolean shouldLock = authentication.recordLoginFailure(clientIp);
            authenticationRepository.save(authentication);

            // 添加安全日志
            security.addSecurityLog(com.pp.user.domain.SecurityEventType.LOGIN_FAILED,
                                  "登录失败：密码错误", clientIp, userAgent, deviceId);
            securityRepository.save(security);

            if (shouldLock) {
                // 账户被锁定，发送事件
                user.lockAccount("连续登录失败", 1);
                userRepository.save(user);

                security.addSecurityLog(com.pp.user.domain.SecurityEventType.ACCOUNT_LOCKED,
                                      "账户自动锁定：连续登录失败", clientIp, userAgent, deviceId);
            }

            return AuthenticationResult.builder()
                    .success(false)
                    .errorMessage("用户名或密码错误")
                    .build();
        }

        // 认证成功
        AuthenticationResult result = user.authenticate(password, deviceId, deviceType, userAgent, clientIp);
        if (result.getSuccess()) {
            // 更新认证信息
            authentication.recordLoginSuccess(clientIp, deviceType + ":" + deviceType);
            authenticationRepository.save(authentication);

            // 更新安全信息
            security.addSecurityLog(com.pp.user.domain.SecurityEventType.LOGIN_SUCCESS,
                                  "登录成功", clientIp, userAgent, deviceId);

            // 检查是否为受信任设备
            if (!security.isTrustedDevice(deviceId, clientIp)) {
                security.addTrustedDevice(deviceId, "设备-" + deviceId.substring(0, 8),
                                        deviceType, clientIp);
            }

            securityRepository.save(security);

            // 保存用户（更新登录信息）
            userRepository.save(user);

            log.info("用户认证成功: userId={}, username={}", user.getUserId(), user.getUsername());
        }

        return result;
    }

    /**
     * 修改密码
     *
     * @param userId 用户ID
     * @param oldPassword 旧密码
     * @param newPassword 新密码
     * @param clientIp 客户端IP
     * @return 是否修改成功
     */
    public boolean changePassword(String userId, String oldPassword, String newPassword, String clientIp) {
        log.info("开始修改密码: userId={}", userId);

        // 查找用户
        Optional<User> userOpt = userRepository.findById(userId);
        if (!userOpt.isPresent()) {
            log.warn("用户不存在: userId={}", userId);
            return false;
        }

        // 查找认证信息
        Optional<UserAuthentication> authOpt = authenticationRepository.findByUserId(userId);
        if (!authOpt.isPresent()) {
            log.error("用户认证信息不存在: userId={}", userId);
            return false;
        }

        UserAuthentication authentication = authOpt.get();

        // 验证旧密码
        if (!authentication.validatePassword(oldPassword)) {
            log.warn("旧密码验证失败: userId={}", userId);
            return false;
        }

        // 更新密码
        authentication.updatePassword(newPassword, clientIp);
        authenticationRepository.save(authentication);

        // 添加安全日志
        Optional<UserSecurity> securityOpt = securityRepository.findByUserId(userId);
        if (securityOpt.isPresent()) {
            UserSecurity security = securityOpt.get();
            security.addSecurityLog(com.pp.user.domain.SecurityEventType.PASSWORD_CHANGED,
                                  "密码修改成功", clientIp, null, null);
            securityRepository.save(security);
        }

        log.info("密码修改成功: userId={}", userId);
        return true;
    }

    /**
     * 锁定用户账户
     *
     * @param userId 用户ID
     * @param reason 锁定原因
     * @param lockDuration 锁定时长（小时）
     */
    public void lockUserAccount(String userId, String reason, Integer lockDuration) {
        log.info("开始锁定用户账户: userId={}, reason={}", userId, reason);

        Optional<User> userOpt = userRepository.findById(userId);
        if (!userOpt.isPresent()) {
            log.warn("用户不存在: userId={}", userId);
            return;
        }

        User user = userOpt.get();
        user.lockAccount(reason, lockDuration);
        userRepository.save(user);

        // 同时锁定认证信息
        authenticationRepository.lockAccount(userId,
                lockDuration != null ? LocalDateTime.now().plusHours(lockDuration) : null);

        // 添加安全日志
        Optional<UserSecurity> securityOpt = securityRepository.findByUserId(userId);
        if (securityOpt.isPresent()) {
            UserSecurity security = securityOpt.get();
            security.addSecurityLog(com.pp.user.domain.SecurityEventType.ACCOUNT_LOCKED,
                                  "账户锁定: " + reason, null, null, null);
            securityRepository.save(security);
        }

        log.info("用户账户锁定成功: userId={}", userId);
    }

    /**
     * 解锁用户账户
     *
     * @param userId 用户ID
     */
    public void unlockUserAccount(String userId) {
        log.info("开始解锁用户账户: userId={}", userId);

        Optional<User> userOpt = userRepository.findById(userId);
        if (!userOpt.isPresent()) {
            log.warn("用户不存在: userId={}", userId);
            return;
        }

        User user = userOpt.get();
        user.unlockAccount();
        userRepository.save(user);

        // 同时解锁认证信息
        authenticationRepository.unlockAccount(userId);

        // 添加安全日志
        Optional<UserSecurity> securityOpt = securityRepository.findByUserId(userId);
        if (securityOpt.isPresent()) {
            UserSecurity security = securityOpt.get();
            security.addSecurityLog(com.pp.user.domain.SecurityEventType.ACCOUNT_UNLOCKED,
                                  "账户解锁", null, null, null);
            securityRepository.save(security);
        }

        log.info("用户账户解锁成功: userId={}", userId);
    }

    /**
     * 验证用户唯一性
     */
    private void validateUserUniqueness(String username, String email, String phone) {
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("用户名已存在: " + username);
        }

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("邮箱已被注册: " + email);
        }

        if (userRepository.existsByPhone(phone)) {
            throw new IllegalArgumentException("手机号已被注册: " + phone);
        }
    }

    /**
     * 根据用户名、邮箱或手机号查找用户
     */
    private Optional<User> findUserByUsernameOrEmailOrPhone(String identifier) {
        // 尝试用户名
        Optional<User> userOpt = userRepository.findByUsername(identifier);
        if (userOpt.isPresent()) {
            return userOpt;
        }

        // 尝试邮箱
        userOpt = userRepository.findByEmail(identifier);
        if (userOpt.isPresent()) {
            return userOpt;
        }

        // 尝试手机号
        userOpt = userRepository.findByPhone(identifier);
        return userOpt;
    }

    /**
     * 进行认证风险评估
     */
    private void performAuthenticationRiskAssessment(UserSecurity security, String clientIp,
                                                   String deviceId, String userAgent) {
        // 简化的风险评估逻辑
        java.util.Map<String, Object> assessmentData = new java.util.HashMap<>();
        assessmentData.put("clientIp", clientIp);
        assessmentData.put("deviceId", deviceId);
        assessmentData.put("userAgent", userAgent);

        security.performRiskAssessment(assessmentData);
    }
}