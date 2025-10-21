package com.pp.user.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户认证实体
 *
 * 实体职责：管理用户的认证信息，包括密码、登录记录和安全设置
 * 生命周期：随用户创建而创建，随用户删除而删除
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class UserAuthentication {

    /**
     * 认证ID
     */
    private String authenticationId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 密码（加密存储）
     */
    private String password;

    /**
     * 密码盐值
     */
    private String passwordSalt;

    /**
     * 密码最后更新时间
     */
    private LocalDateTime passwordUpdatedAt;

    /**
     * 登录失败次数
     */
    private Integer loginFailureCount;

    /**
     * 最后登录失败时间
     */
    private LocalDateTime lastLoginFailureAt;

    /**
     * 账户锁定结束时间
     */
    private LocalDateTime accountLockedUntil;

    /**
     * 是否需要强制修改密码
     */
    private Boolean forcePasswordChange;

    /**
     * 两步验证是否启用
     */
    private Boolean twoFactorEnabled;

    /**
     * 两步验证密钥
     */
    private String twoFactorSecret;

    /**
     * 备用恢复码
     */
    private String recoveryCodes;

    /**
     * 最后登录时间
     */
    private LocalDateTime lastLoginAt;

    /**
     * 最后登录IP
     */
    private String lastLoginIp;

    /**
     * 最后登录设备信息
     */
    private String lastDeviceInfo;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 创建用户认证记录
     *
     * @param userId 用户ID
     * @param password 明文密码
     * @param clientIp 客户端IP
     * @return UserAuthentication 用户认证实体
     */
    public static UserAuthentication create(String userId, String password, String clientIp) {
        // 生成密码盐值
        String salt = generateSalt();

        // 加密密码
        String encryptedPassword = encryptPassword(password, salt);

        return UserAuthentication.builder()
                .authenticationId(java.util.UUID.randomUUID().toString())
                .userId(userId)
                .password(encryptedPassword)
                .passwordSalt(salt)
                .passwordUpdatedAt(LocalDateTime.now())
                .loginFailureCount(0)
                .forcePasswordChange(false)
                .twoFactorEnabled(false)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 验证密码
     *
     * @param plainPassword 明文密码
     * @return 是否验证成功
     */
    public boolean validatePassword(String plainPassword) {
        String encryptedInput = encryptPassword(plainPassword, this.passwordSalt);
        return encryptedInput.equals(this.password);
    }

    /**
     * 更新密码
     *
     * @param newPassword 新密码
     * @param clientIp 客户端IP
     */
    public void updatePassword(String newPassword, String clientIp) {
        // 生成新的密码盐值
        String newSalt = generateSalt();

        // 加密新密码
        String encryptedPassword = encryptPassword(newPassword, newSalt);

        this.password = encryptedPassword;
        this.passwordSalt = newSalt;
        this.passwordUpdatedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 重置登录失败计数
        this.loginFailureCount = 0;
        this.accountLockedUntil = null;
        this.forcePasswordChange = false;
    }

    /**
     * 记录登录失败
     *
     * @param clientIp 客户端IP
     * @return 是否需要锁定账户
     */
    public boolean recordLoginFailure(String clientIp) {
        this.loginFailureCount++;
        this.lastLoginFailureAt = LocalDateTime.now();
        this.lastLoginIp = clientIp;
        this.updatedAt = LocalDateTime.now();

        // 连续失败5次锁定账户30分钟
        if (this.loginFailureCount >= 5) {
            this.accountLockedUntil = LocalDateTime.now().plusMinutes(30);
            return true;
        }

        return false;
    }

    /**
     * 记录登录成功
     *
     * @param clientIp 客户端IP
     * @param deviceInfo 设备信息
     */
    public void recordLoginSuccess(String clientIp, String deviceInfo) {
        // 重置失败计数
        this.loginFailureCount = 0;
        this.lastLoginFailureAt = null;
        this.accountLockedUntil = null;

        // 更新登录信息
        this.lastLoginAt = LocalDateTime.now();
        this.lastLoginIp = clientIp;
        this.lastDeviceInfo = deviceInfo;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 检查账户是否被锁定
     *
     * @return 是否被锁定
     */
    public boolean isAccountLocked() {
        if (this.accountLockedUntil == null) {
            return false;
        }

        return LocalDateTime.now().isBefore(this.accountLockedUntil);
    }

    /**
     * 启用两步验证
     *
     * @param secret 两步验证密钥
     * @param recoveryCodes 恢复码
     */
    public void enableTwoFactor(String secret, String recoveryCodes) {
        this.twoFactorEnabled = true;
        this.twoFactorSecret = secret;
        this.recoveryCodes = recoveryCodes;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 禁用两步验证
     */
    public void disableTwoFactor() {
        this.twoFactorEnabled = false;
        this.twoFactorSecret = null;
        this.recoveryCodes = null;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 强制用户修改密码
     */
    public void forcePasswordChange() {
        this.forcePasswordChange = true;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 取消强制修改密码
     */
    public void cancelForcePasswordChange() {
        this.forcePasswordChange = false;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 解锁账户
     */
    public void unlockAccount() {
        this.loginFailureCount = 0;
        this.lastLoginFailureAt = null;
        this.accountLockedUntil = null;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 生成密码盐值
     *
     * @return 盐值
     */
    private String generateSalt() {
        // 使用UUID作为盐值
        return java.util.UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 加密密码
     *
     * @param password 明文密码
     * @param salt 盐值
     * @return 加密后的密码
     */
    private String encryptPassword(String password, String salt) {
        // 简化实现，实际应该使用BCrypt、PBKDF2等安全算法
        return java.util.Base64.getEncoder()
                .encodeToString((password + salt).getBytes());
    }

    /**
     * 检查密码是否需要更新（超过90天）
     *
     * @return 是否需要更新
     */
    public boolean isPasswordUpdateRequired() {
        if (this.passwordUpdatedAt == null) {
            return true;
        }

        return this.passwordUpdatedAt.isBefore(LocalDateTime.now().minusDays(90));
    }
}