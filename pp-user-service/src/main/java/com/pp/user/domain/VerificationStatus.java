package com.pp.user.domain;

/**
 * 认证状态枚举
 *
 * @author PP Payment Platform
 */
public enum VerificationStatus {

    /**
     * 未认证
     */
    UNVERIFIED("UNVERIFIED", "未认证"),

    /**
     * 认证中
     */
    PENDING("PENDING", "认证中"),

    /**
     * 已认证
     */
    VERIFIED("VERIFIED", "已认证"),

    /**
     * 认证失败
     */
    FAILED("FAILED", "认证失败");

    private final String code;
    private final String description;

    VerificationStatus(String code, String description) {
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
    public static VerificationStatus fromCode(String code) {
        for (VerificationStatus status : VerificationStatus.values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown verification status code: " + code);
    }
}