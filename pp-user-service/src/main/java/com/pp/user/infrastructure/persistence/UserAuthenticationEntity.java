package com.pp.user.infrastructure.persistence;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 用户认证数据实体
 *
 * 对应数据库表：user_authentications
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_authentications", indexes = {
        @Index(name = "idx_user_id", columnList = "user_id"),
        @Index(name = "idx_locked_until", columnList = "account_locked_until")
})
public class UserAuthenticationEntity {

    /**
     * 认证ID
     */
    @Id
    @Column(name = "authentication_id", length = 64)
    private String authenticationId;

    /**
     * 用户ID
     */
    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;

    /**
     * 密码（加密存储）
     */
    @Column(name = "password", length = 255, nullable = false)
    private String password;

    /**
     * 密码盐值
     */
    @Column(name = "password_salt", length = 64, nullable = false)
    private String passwordSalt;

    /**
     * 密码最后更新时间
     */
    @Column(name = "password_updated_at", nullable = false)
    private LocalDateTime passwordUpdatedAt;

    /**
     * 登录失败次数
     */
    @Column(name = "login_failure_count", nullable = false)
    private Integer loginFailureCount;

    /**
     * 最后登录失败时间
     */
    @Column(name = "last_login_failure_at")
    private LocalDateTime lastLoginFailureAt;

    /**
     * 账户锁定结束时间
     */
    @Column(name = "account_locked_until")
    private LocalDateTime accountLockedUntil;

    /**
     * 是否需要强制修改密码
     */
    @Column(name = "force_password_change", nullable = false)
    private Boolean forcePasswordChange;

    /**
     * 两步验证是否启用
     */
    @Column(name = "two_factor_enabled", nullable = false)
    private Boolean twoFactorEnabled;

    /**
     * 两步验证密钥
     */
    @Column(name = "two_factor_secret", length = 64)
    private String twoFactorSecret;

    /**
     * 备用恢复码
     */
    @Column(name = "recovery_codes", columnDefinition = "TEXT")
    private String recoveryCodes;

    /**
     * 最后登录时间
     */
    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    /**
     * 最后登录IP
     */
    @Column(name = "last_login_ip", length = 45)
    private String lastLoginIp;

    /**
     * 最后登录设备信息
     */
    @Column(name = "last_device_info", length = 200)
    private String lastDeviceInfo;

    /**
     * 创建时间
     */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}