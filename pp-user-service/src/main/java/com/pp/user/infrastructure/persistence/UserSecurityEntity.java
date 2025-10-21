package com.pp.user.infrastructure.persistence;

import com.pp.user.domain.RiskLevel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 用户安全数据实体
 *
 * 对应数据库表：user_security
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_security", indexes = {
        @Index(name = "idx_user_id", columnList = "user_id"),
        @Index(name = "idx_risk_level", columnList = "risk_level"),
        @Index(name = "idx_security_score", columnList = "security_score")
})
public class UserSecurityEntity {

    /**
     * 安全ID
     */
    @Id
    @Column(name = "security_id", length = 64)
    private String securityId;

    /**
     * 用户ID
     */
    @Column(name = "user_id", length = 64, nullable = false, unique = true)
    private String userId;

    /**
     * 风险等级
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "risk_level", length = 20, nullable = false)
    private RiskLevel riskLevel;

    /**
     * 安全评分（0-100）
     */
    @Column(name = "security_score", nullable = false)
    private Integer securityScore;

    /**
     * 是否启用了生物识别
     */
    @Column(name = "biometric_enabled", nullable = false)
    private Boolean biometricEnabled;

    /**
     * 生物识别类型
     */
    @Column(name = "biometric_type", length = 50)
    private String biometricType;

    /**
     * 受信任的设备列表（JSON格式）
     */
    @Column(name = "trusted_devices", columnDefinition = "TEXT")
    private String trustedDevices;

    /**
     * 安全日志列表（JSON格式）
     */
    @Column(name = "security_logs", columnDefinition = "TEXT")
    private String securityLogs;

    /**
     * 登录白名单IP列表（JSON格式）
     */
    @Column(name = "whitelist_ips", columnDefinition = "TEXT")
    private String whitelistIps;

    /**
     * 异地登录检测是否启用
     */
    @Column(name = "abnormal_location_detection_enabled", nullable = false)
    private Boolean abnormalLocationDetectionEnabled;

    /**
     * 异常设备检测是否启用
     */
    @Column(name = "abnormal_device_detection_enabled", nullable = false)
    private Boolean abnormalDeviceDetectionEnabled;

    /**
     * 最后安全检查时间
     */
    @Column(name = "last_security_check_at")
    private LocalDateTime lastSecurityCheckAt;

    /**
     * 最后风险评估时间
     */
    @Column(name = "last_risk_assessment_at")
    private LocalDateTime lastRiskAssessmentAt;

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