package com.pp.user.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 用户安全实体
 *
 * 实体职责：管理用户的安全设置，包括安全日志、风险检测、权限控制
 * 生命周期：随用户创建而创建，记录用户的所有安全相关操作
 *
 * @author PP Payment Platform
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class UserSecurity {

    /**
     * 安全ID
     */
    private String securityId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 风险等级
     */
    private RiskLevel riskLevel;

    /**
     * 安全评分（0-100）
     */
    private Integer securityScore;

    /**
     * 是否启用了生物识别
     */
    private Boolean biometricEnabled;

    /**
     * 生物识别类型
     */
    private String biometricType;

    /**
     * 受信任的设备列表
     */
    private List<TrustedDevice> trustedDevices;

    /**
     * 安全日志列表
     */
    private List<SecurityLog> securityLogs;

    /**
     * 登录白名单IP列表
     */
    private List<String> whitelistIps;

    /**
     * 异地登录检测是否启用
     */
    private Boolean abnormalLocationDetectionEnabled;

    /**
     * 异常设备检测是否启用
     */
    private Boolean abnormalDeviceDetectionEnabled;

    /**
     * 最后安全检查时间
     */
    private LocalDateTime lastSecurityCheckAt;

    /**
     * 最后风险评估时间
     */
    private LocalDateTime lastRiskAssessmentAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 创建用户安全记录
     *
     * @param userId 用户ID
     * @return UserSecurity 用户安全实体
     */
    public static UserSecurity create(String userId) {
        return UserSecurity.builder()
                .securityId(java.util.UUID.randomUUID().toString())
                .userId(userId)
                .riskLevel(RiskLevel.LOW)
                .securityScore(100)
                .biometricEnabled(false)
                .trustedDevices(new java.util.ArrayList<>())
                .securityLogs(new java.util.ArrayList<>())
                .whitelistIps(new java.util.ArrayList<>())
                .abnormalLocationDetectionEnabled(true)
                .abnormalDeviceDetectionEnabled(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 添加安全日志
     *
     * @param eventType 事件类型
     * @param description 描述
     * @param clientIp 客户端IP
     * @param userAgent 用户代理
     * @param deviceId 设备ID
     */
    public void addSecurityLog(SecurityEventType eventType, String description,
                              String clientIp, String userAgent, String deviceId) {
        SecurityLog log = SecurityLog.builder()
                .logId(java.util.UUID.randomUUID().toString())
                .eventType(eventType)
                .description(description)
                .clientIp(clientIp)
                .userAgent(userAgent)
                .deviceId(deviceId)
                .createdAt(LocalDateTime.now())
                .build();

        this.securityLogs.add(log);
        this.updatedAt = LocalDateTime.now();

        // 根据事件类型调整风险等级
        adjustRiskLevel(eventType);
    }

    /**
     * 添加受信任设备
     *
     * @param deviceId 设备ID
     * @param deviceName 设备名称
     * @param deviceType 设备类型
     * @param clientIp 客户端IP
     */
    public void addTrustedDevice(String deviceId, String deviceName,
                                 String deviceType, String clientIp) {
        // 检查设备是否已存在
        boolean exists = this.trustedDevices.stream()
                .anyMatch(device -> device.getDeviceId().equals(deviceId));

        if (!exists) {
            TrustedDevice device = TrustedDevice.builder()
                    .deviceId(deviceId)
                    .deviceName(deviceName)
                    .deviceType(deviceType)
                    .clientIp(clientIp)
                    .trustedAt(LocalDateTime.now())
                    .lastUsedAt(LocalDateTime.now())
                    .build();

            this.trustedDevices.add(device);
            this.updatedAt = LocalDateTime.now();
        }
    }

    /**
     * 移除受信任设备
     *
     * @param deviceId 设备ID
     */
    public void removeTrustedDevice(String deviceId) {
        this.trustedDevices.removeIf(device -> device.getDeviceId().equals(deviceId));
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 检查设备是否受信任
     *
     * @param deviceId 设备ID
     * @param clientIp 客户端IP
     * @return 是否受信任
     */
    public boolean isTrustedDevice(String deviceId, String clientIp) {
        return this.trustedDevices.stream()
                .anyMatch(device ->
                    device.getDeviceId().equals(deviceId) &&
                    device.getClientIp().equals(clientIp));
    }

    /**
     * 添加白名单IP
     *
     * @param ip IP地址
     */
    public void addWhitelistIp(String ip) {
        if (!this.whitelistIps.contains(ip)) {
            this.whitelistIps.add(ip);
            this.updatedAt = LocalDateTime.now();
        }
    }

    /**
     * 移除白名单IP
     *
     * @param ip IP地址
     */
    public void removeWhitelistIp(String ip) {
        this.whitelistIps.remove(ip);
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 检查IP是否在白名单中
     *
     * @param ip IP地址
     * @return 是否在白名单中
     */
    public boolean isWhitelistIp(String ip) {
        return this.whitelistIps.contains(ip);
    }

    /**
     * 启用生物识别
     *
     * @param biometricType 生物识别类型
     */
    public void enableBiometric(String biometricType) {
        this.biometricEnabled = true;
        this.biometricType = biometricType;
        this.updatedAt = LocalDateTime.now();

        addSecurityLog(SecurityEventType.BIOMETRIC_ENABLED,
                      "生物识别已启用: " + biometricType, null, null, null);
    }

    /**
     * 禁用生物识别
     */
    public void disableBiometric() {
        this.biometricEnabled = false;
        this.biometricType = null;
        this.updatedAt = LocalDateTime.now();

        addSecurityLog(SecurityEventType.BIOMETRIC_DISABLED,
                      "生物识别已禁用", null, null, null);
    }

    /**
     * 更新安全评分
     *
     * @param newScore 新的安全评分
     */
    public void updateSecurityScore(Integer newScore) {
        this.securityScore = Math.max(0, Math.min(100, newScore));
        this.lastSecurityCheckAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 根据评分调整风险等级
        if (this.securityScore >= 80) {
            this.riskLevel = RiskLevel.LOW;
        } else if (this.securityScore >= 60) {
            this.riskLevel = RiskLevel.MEDIUM;
        } else {
            this.riskLevel = RiskLevel.HIGH;
        }
    }

    /**
     * 进行风险评估
     *
     * @param assessmentData 评估数据
     */
    public void performRiskAssessment(Map<String, Object> assessmentData) {
        this.lastRiskAssessmentAt = LocalDateTime.now();

        // 简化的风险评估逻辑
        int score = 100;

        // 检查安全日志中的异常事件
        long recentFailures = this.securityLogs.stream()
                .filter(log -> log.getCreatedAt().isAfter(LocalDateTime.now().minusHours(24)))
                .filter(log -> log.getEventType() == SecurityEventType.LOGIN_FAILED)
                .count();

        if (recentFailures > 5) {
            score -= 20;
        } else if (recentFailures > 2) {
            score -= 10;
        }

        // 检查受信任设备数量
        if (this.trustedDevices.size() > 5) {
            score -= 5;
        }

        // 检查白名单IP数量
        if (this.whitelistIps.size() == 0) {
            score -= 10;
        }

        updateSecurityScore(score);
    }

    /**
     * 获取最近的安全日志
     *
     * @param limit 限制数量
     * @return 最近的安全日志列表
     */
    public List<SecurityLog> getRecentSecurityLogs(Integer limit) {
        return this.securityLogs.stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .limit(limit)
                .collect(java.util.stream.Collectors.toList());
    }

    /**
     * 根据事件类型调整风险等级
     *
     * @param eventType 事件类型
     */
    private void adjustRiskLevel(SecurityEventType eventType) {
        switch (eventType) {
            case LOGIN_FAILED:
                // 登录失败，检查是否需要提升风险等级
                long recentFailures = this.securityLogs.stream()
                        .filter(log -> log.getEventType() == SecurityEventType.LOGIN_FAILED)
                        .filter(log -> log.getCreatedAt().isAfter(LocalDateTime.now().minusHours(1)))
                        .count();

                if (recentFailures >= 3) {
                    this.riskLevel = RiskLevel.HIGH;
                    this.securityScore = Math.max(20, this.securityScore - 20);
                } else if (recentFailures >= 1) {
                    this.riskLevel = RiskLevel.MEDIUM;
                    this.securityScore = Math.max(50, this.securityScore - 10);
                }
                break;

            case ACCOUNT_LOCKED:
                this.riskLevel = RiskLevel.HIGH;
                this.securityScore = Math.max(10, this.securityScore - 30);
                break;

            case PASSWORD_CHANGED:
            case BIOMETRIC_ENABLED:
                // 安全操作，提升安全评分
                this.securityScore = Math.min(100, this.securityScore + 5);
                if (this.securityScore >= 80) {
                    this.riskLevel = RiskLevel.LOW;
                }
                break;

            default:
                // 其他事件类型，保持当前风险等级
                break;
        }
    }

    /**
     * 受信任设备内部类
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrustedDevice {
        private String deviceId;
        private String deviceName;
        private String deviceType;
        private String clientIp;
        private LocalDateTime trustedAt;
        private LocalDateTime lastUsedAt;
    }

    /**
     * 安全日志内部类
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SecurityLog {
        private String logId;
        private SecurityEventType eventType;
        private String description;
        private String clientIp;
        private String userAgent;
        private String deviceId;
        private LocalDateTime createdAt;
    }
}