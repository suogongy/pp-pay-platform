package com.pp.user.domain;

/**
 * 安全事件类型枚举
 *
 * @author PP Payment Platform
 */
public enum SecurityEventType {

    /**
     * 登录成功
     */
    LOGIN_SUCCESS("LOGIN_SUCCESS", "登录成功"),

    /**
     * 登录失败
     */
    LOGIN_FAILED("LOGIN_FAILED", "登录失败"),

    /**
     * 密码修改
     */
    PASSWORD_CHANGED("PASSWORD_CHANGED", "密码修改"),

    /**
     * 账户锁定
     */
    ACCOUNT_LOCKED("ACCOUNT_LOCKED", "账户锁定"),

    /**
     * 账户解锁
     */
    ACCOUNT_UNLOCKED("ACCOUNT_UNLOCKED", "账户解锁"),

    /**
     * 生物识别启用
     */
    BIOMETRIC_ENABLED("BIOMETRIC_ENABLED", "生物识别启用"),

    /**
     * 生物识别禁用
     */
    BIOMETRIC_DISABLED("BIOMETRIC_DISABLED", "生物识别禁用"),

    /**
     * 两步验证启用
     */
    TWO_FACTOR_ENABLED("TWO_FACTOR_ENABLED", "两步验证启用"),

    /**
     * 两步验证禁用
     */
    TWO_FACTOR_DISABLED("TWO_FACTOR_DISABLED", "两步验证禁用"),

    /**
     * 受信任设备添加
     */
    TRUSTED_DEVICE_ADDED("TRUSTED_DEVICE_ADDED", "受信任设备添加"),

    /**
     * 受信任设备移除
     */
    TRUSTED_DEVICE_REMOVED("TRUSTED_DEVICE_REMOVED", "受信任设备移除"),

    /**
     * 异常登录尝试
     */
    ABNORMAL_LOGIN_ATTEMPT("ABNORMAL_LOGIN_ATTEMPT", "异常登录尝试"),

    /**
     * 权限变更
     */
    PERMISSION_CHANGED("PERMISSION_CHANGED", "权限变更"),

    /**
     * 个人信息修改
     */
    PROFILE_UPDATED("PROFILE_UPDATED", "个人信息修改");

    private final String code;
    private final String description;

    SecurityEventType(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * 根据代码获取枚举
     */
    public static SecurityEventType fromCode(String code) {
        for (SecurityEventType type : SecurityEventType.values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown security event type code: " + code);
    }
}