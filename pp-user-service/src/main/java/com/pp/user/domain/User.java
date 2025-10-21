package com.pp.user.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 用户聚合根
 *
 * 聚合职责：管理用户身份认证、基本信息和安全设置
 * 业务规则：用户名唯一性、邮箱唯一性、密码强度要求
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class User extends AggregateRoot {

    /**
     * 用户ID - 聚合根标识
     */
    private String userId;

    /**
     * 用户名 - 唯一标识
     */
    private String username;

    /**
     * 邮箱地址 - 唯一标识
     */
    private String email;

    /**
     * 手机号码
     */
    private String phone;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 身份证号
     */
    private String idCard;

    /**
     * 用户状态
     */
    private UserStatus status;

    /**
     * 认证状态
     */
    private VerificationStatus verificationStatus;

    /**
     * 账户锁定状态
     */
    private Boolean locked;

    /**
     * 锁定原因
     */
    private String lockReason;

    /**
     * 锁定时间
     */
    private LocalDateTime lockedAt;

    /**
     * 锁定到期时间
     */
    private LocalDateTime lockExpireAt;

    /**
     * 最后登录时间
     */
    private LocalDateTime lastLoginAt;

    /**
     * 最后登录IP
     */
    private String lastLoginIp;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 版本号 - 乐观锁
     */
    private Integer version;

    /**
     * 获取聚合根ID
     *
     * @return 用户ID
     */
    @Override
    public String getId() {
        return this.userId;
    }

    /**
     * 用户注册
     *
     * @param username 用户名
     * @param email 邮箱
     * @param phone 手机号
     * @param password 密码
     * @param realName 真实姓名
     * @param idCard 身份证号
     * @param clientIp 客户端IP
     * @return User 用户聚合根
     */
    public static User register(String username, String email, String phone,
                              String password, String realName, String idCard, String clientIp) {
        // 参数验证
        validateRegistrationParameters(username, email, phone, password, realName, idCard);

        // 创建用户实例
        User user = User.builder()
                .userId(UUID.randomUUID().toString())
                .username(username.toLowerCase())
                .email(email.toLowerCase())
                .phone(phone)
                .realName(realName)
                .idCard(idCard)
                .status(UserStatus.ACTIVE)
                .verificationStatus(VerificationStatus.UNVERIFIED)
                .locked(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .version(1)
                .build();

        // 添加用户注册事件
        UserRegistered event = UserRegistered.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .email(user.getEmail())
                .phone(user.getPhone())
                .realName(user.getRealName())
                .registeredAt(user.getCreatedAt())
                .clientIp(clientIp)
                .build();

        user.addDomainEvent(event);

        return user;
    }

    /**
     * 用户认证
     *
     * @param password 密码
     * @param deviceId 设备ID
     * @param deviceType 设备类型
     * @param userAgent 用户代理
     * @param clientIp 客户端IP
     * @return AuthenticationResult 认证结果
     */
    public AuthenticationResult authenticate(String password, String deviceId,
                                         String deviceType, String userAgent, String clientIp) {
        // 检查账户状态
        validateAccountStatus();

        // 验证密码（这里应该调用密码服务进行验证）
        boolean passwordValid = validatePassword(password);

        if (!passwordValid) {
            // 密码错误，记录失败事件
            AuthenticationFailed event = AuthenticationFailed.builder()
                    .userId(this.userId)
                    .failureReason("INVALID_PASSWORD")
                    .clientIp(clientIp)
                    .deviceId(deviceId)
                    .failedAt(LocalDateTime.now())
                    .build();

            this.addDomainEvent(event);

            return AuthenticationResult.builder()
                    .success(false)
                    .errorMessage("密码错误")
                    .build();
        }

        // 更新登录信息
        this.lastLoginAt = LocalDateTime.now();
        this.lastLoginIp = clientIp;
        this.updatedAt = LocalDateTime.now();

        // 生成认证成功事件
        UserAuthenticated event = UserAuthenticated.builder()
                .userId(this.userId)
                .username(this.username)
                .loginAt(this.lastLoginAt)
                .loginIp(clientIp)
                .deviceId(deviceId)
                .deviceType(deviceType)
                .userAgent(userAgent)
                .build();

        this.addDomainEvent(event);

        return AuthenticationResult.builder()
                .success(true)
                .userId(this.userId)
                .username(this.username)
                .build();
    }

    /**
     * 更新用户信息
     *
     * @param email 新邮箱
     * @param phone 新手机号
     * @param realName 新真实姓名
     */
    public void updateProfile(String email, String phone, String realName) {
        validateAccountStatus();

        boolean updated = false;

        if (email != null && !email.equals(this.email)) {
            this.email = email.toLowerCase();
            updated = true;
        }

        if (phone != null && !phone.equals(this.phone)) {
            this.phone = phone;
            updated = true;
        }

        if (realName != null && !realName.equals(this.realName)) {
            this.realName = realName;
            updated = true;
        }

        if (updated) {
            this.updatedAt = LocalDateTime.now();

            UserProfileUpdated event = UserProfileUpdated.builder()
                    .userId(this.userId)
                    .email(this.email)
                    .phone(this.phone)
                    .realName(this.realName)
                    .updatedAt(this.updatedAt)
                    .build();

            this.addDomainEvent(event);
        }
    }

    /**
     * 锁定用户账户
     *
     * @param reason 锁定原因
     * @param lockDuration 锁定时长（小时）
     */
    public void lockAccount(String reason, Integer lockDuration) {
        if (this.locked) {
            return; // 账户已锁定
        }

        this.locked = true;
        this.lockReason = reason;
        this.lockedAt = LocalDateTime.now();

        if (lockDuration != null && lockDuration > 0) {
            this.lockExpireAt = LocalDateTime.now().plusHours(lockDuration);
        } else {
            this.lockExpireAt = null; // 永久锁定
        }

        this.updatedAt = LocalDateTime.now();

        UserAccountLocked event = UserAccountLocked.builder()
                .userId(this.userId)
                .reason(reason)
                .lockedAt(this.lockedAt)
                .lockExpireAt(this.lockExpireAt)
                .build();

        this.addDomainEvent(event);
    }

    /**
     * 解锁用户账户
     */
    public void unlockAccount() {
        if (!this.locked) {
            return; // 账户未锁定
        }

        this.locked = false;
        this.lockReason = null;
        this.lockedAt = null;
        this.lockExpireAt = null;
        this.updatedAt = LocalDateTime.now();

        UserAccountUnlocked event = UserAccountUnlocked.builder()
                .userId(this.userId)
                .unlockedAt(LocalDateTime.now())
                .build();

        this.addDomainEvent(event);
    }

    /**
     * 更新认证状态
     *
     * @param verificationStatus 认证状态
     */
    public void updateVerificationStatus(VerificationStatus verificationStatus) {
        if (verificationStatus != null && verificationStatus != this.verificationStatus) {
            this.verificationStatus = verificationStatus;
            this.updatedAt = LocalDateTime.now();

            UserVerificationUpdated event = UserVerificationUpdated.builder()
                    .userId(this.userId)
                    .verificationStatus(verificationStatus)
                    .updatedAt(this.updatedAt)
                    .build();

            this.addDomainEvent(event);
        }
    }

    /**
     * 验证注册参数
     */
    private static void validateRegistrationParameters(String username, String email,
                                                     String phone, String password,
                                                     String realName, String idCard) {
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("用户名不能为空");
        }

        if (email == null || !isValidEmail(email)) {
            throw new IllegalArgumentException("邮箱格式不正确");
        }

        if (phone == null || !isValidPhone(phone)) {
            throw new IllegalArgumentException("手机号格式不正确");
        }

        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("密码长度不能少于6位");
        }

        if (realName == null || realName.trim().isEmpty()) {
            throw new IllegalArgumentException("真实姓名不能为空");
        }

        if (idCard == null || !isValidIdCard(idCard)) {
            throw new IllegalArgumentException("身份证号格式不正确");
        }
    }

    /**
     * 验证账户状态
     */
    private void validateAccountStatus() {
        if (this.locked) {
            // 检查锁定是否过期
            if (this.lockExpireAt != null && LocalDateTime.now().isAfter(this.lockExpireAt)) {
                unlockAccount(); // 自动解锁
            } else {
                throw new IllegalStateException("账户已被锁定: " + this.lockReason);
            }
        }

        if (this.status != UserStatus.ACTIVE) {
            throw new IllegalStateException("账户状态异常: " + this.status.getDescription());
        }
    }

    /**
     * 验证密码（简化实现，实际应该调用密码服务）
     */
    private boolean validatePassword(String password) {
        // 这里应该调用PasswordService进行密码验证
        // 简化实现，实际使用BCrypt等加密算法
        return password != null && password.length() >= 6;
    }

    /**
     * 验证邮箱格式
     */
    private static boolean isValidEmail(String email) {
        return email != null && email.matches("^[A-Za-z0-9+_.-]+@(.+)$");
    }

    /**
     * 验证手机号格式
     */
    private static boolean isValidPhone(String phone) {
        return phone != null && phone.matches("^1[3-9]\\d{9}$");
    }

    /**
     * 验证身份证号格式
     */
    private static boolean isValidIdCard(String idCard) {
        return idCard != null && idCard.matches("^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[0-9Xx]$");
    }
}