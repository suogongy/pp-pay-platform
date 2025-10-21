package com.pp.user.domain;

/**
 * 风险等级枚举
 *
 * @author PP Payment Platform
 */
public enum RiskLevel {

    /**
     * 低风险
     */
    LOW("LOW", "低风险"),

    /**
     * 中等风险
     */
    MEDIUM("MEDIUM", "中等风险"),

    /**
     * 高风险
     */
    HIGH("HIGH", "高风险"),

    /**
     * 严重风险
     */
    CRITICAL("CRITICAL", "严重风险");

    private final String code;
    private final String description;

    RiskLevel(String code, String description) {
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
    public static RiskLevel fromCode(String code) {
        for (RiskLevel level : RiskLevel.values()) {
            if (level.getCode().equals(code)) {
                return level;
            }
        }
        throw new IllegalArgumentException("Unknown risk level code: " + code);
    }
}