package com.pp.user.domain;

/**
 * 用户状态枚举
 *
 * @author PP Payment Platform
 */
public enum UserStatus {

    /**
     * 活跃状态
     */
    ACTIVE("ACTIVE", "活跃"),

    /**
     * 未激活
     */
    INACTIVE("INACTIVE", "未激活"),

    /**
     * 已暂停
     */
    SUSPENDED("SUSPENDED", "已暂停"),

    /**
     * 已关闭
     */
    CLOSED("CLOSED", "已关闭");

    private final String code;
    private final String description;

    UserStatus(String code, String description) {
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
    public static UserStatus fromCode(String code) {
        for (UserStatus status : UserStatus.values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown user status code: " + code);
    }
}