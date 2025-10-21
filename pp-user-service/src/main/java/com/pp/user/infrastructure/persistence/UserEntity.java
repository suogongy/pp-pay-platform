package com.pp.user.infrastructure.persistence;

import com.pp.user.domain.UserStatus;
import com.pp.user.domain.VerificationStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 用户数据实体
 *
 * 对应数据库表：users
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_username", columnList = "username"),
        @Index(name = "idx_email", columnList = "email"),
        @Index(name = "idx_phone", columnList = "phone"),
        @Index(name = "idx_status", columnList = "status"),
        @Index(name = "idx_created_at", columnList = "created_at")
})
public class UserEntity {

    /**
     * 用户ID
     */
    @Id
    @Column(name = "user_id", length = 64)
    private String userId;

    /**
     * 用户名
     */
    @Column(name = "username", length = 50, nullable = false, unique = true)
    private String username;

    /**
     * 邮箱
     */
    @Column(name = "email", length = 100, nullable = false, unique = true)
    private String email;

    /**
     * 手机号
     */
    @Column(name = "phone", length = 20, nullable = false, unique = true)
    private String phone;

    /**
     * 真实姓名
     */
    @Column(name = "real_name", length = 50, nullable = false)
    private String realName;

    /**
     * 身份证号
     */
    @Column(name = "id_card", length = 18, nullable = false)
    private String idCard;

    /**
     * 用户状态
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private UserStatus status;

    /**
     * 认证状态
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", length = 20, nullable = false)
    private VerificationStatus verificationStatus;

    /**
     * 是否锁定
     */
    @Column(name = "locked", nullable = false)
    private Boolean locked;

    /**
     * 锁定原因
     */
    @Column(name = "lock_reason", length = 200)
    private String lockReason;

    /**
     * 锁定时间
     */
    @Column(name = "locked_at")
    private LocalDateTime lockedAt;

    /**
     * 锁定到期时间
     */
    @Column(name = "lock_expire_at")
    private LocalDateTime lockExpireAt;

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
     * 创建时间
     */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * 版本号（乐观锁）
     */
    @Version
    @Column(name = "version", nullable = false)
    private Integer version;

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