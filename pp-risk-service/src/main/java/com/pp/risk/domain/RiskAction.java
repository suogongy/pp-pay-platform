package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 风险动作
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskAction {

    /**
     * 动作ID
     */
    private String actionId;

    /**
     * 动作名称
     */
    private String actionName;

    /**
     * 动作类型
     */
    private ActionType actionType;

    /**
     * 动作描述
     */
    private String description;

    /**
     * 动作参数
     */
    private Map<String, Object> parameters;

    /**
     * 执行条件
     */
    private ExecutionCondition executionCondition;

    /**
     * 优先级
     */
    private Integer priority;

    /**
     * 是否自动执行
     */
    private Boolean autoExecute;

    /**
     * 执行时间限制（毫秒）
     */
    private Long timeoutMillis;

    /**
     * 重试次数
     */
    private Integer retryCount;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 创建者
     */
    private String createdBy;

    /**
     * 构造方法
     */
    public RiskAction(String actionName, ActionType actionType, String description, 
                     ExecutionCondition executionCondition, String createdBy) {
        this.actionId = "ACTION-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
        this.actionName = actionName;
        this.actionType = actionType;
        this.description = description;
        this.executionCondition = executionCondition;
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.priority = 0;
        this.autoExecute = true;
        this.retryCount = 0;
        this.timeoutMillis = 30000L; // 默认30秒超时
    }

    /**
     * 检查是否应该执行
     */
    public boolean shouldExecute(RiskAssessment assessment) {
        if (this.executionCondition == null) {
            return true;
        }

        return switch (this.executionCondition) {
            case HIGH_RISK -> assessment.getRiskLevel() == RiskAssessment.RiskLevel.HIGH;
            case MEDIUM_OR_HIGH_RISK -> assessment.getRiskLevel() == RiskAssessment.RiskLevel.HIGH ||
                                       assessment.getRiskLevel() == RiskAssessment.RiskLevel.MEDIUM;
            case SPECIFIC_RISK_SCORE -> assessment.getRiskScore() != null && 
                                        assessment.getRiskScore() >= getThresholdScore();
            case SPECIFIC_RISK_TYPE -> assessment.getRiskType() != null && 
                                        isMatchingRiskType(assessment.getRiskType());
            case ALWAYS -> true;
            case CUSTOM -> evaluateCustomCondition(assessment);
        };
    }

    /**
     * 获取阈值分数
     */
    private Integer getThresholdScore() {
        if (this.parameters != null && this.parameters.containsKey("thresholdScore")) {
            return (Integer) this.parameters.get("thresholdScore");
        }
        return 60; // 默认阈值
    }

    /**
     * 检查是否匹配风险类型
     */
    private boolean isMatchingRiskType(RiskAssessment.RiskType assessmentRiskType) {
        if (this.parameters != null && this.parameters.containsKey("riskTypes")) {
            @SuppressWarnings("unchecked")
            java.util.List<String> targetTypes = (java.util.List<String>) this.parameters.get("riskTypes");
            return targetTypes.contains(assessmentRiskType.name());
        }
        return false;
    }

    /**
     * 评估自定义条件
     */
    private boolean evaluateCustomCondition(RiskAssessment assessment) {
        // 这里可以实现自定义条件评估逻辑
        // 暂时返回true
        return true;
    }

    /**
     * 更新动作参数
     */
    public void updateParameters(Map<String, Object> newParameters, String operator) {
        this.parameters = newParameters;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新优先级
     */
    public void updatePriority(Integer newPriority, String operator) {
        this.priority = newPriority;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 设置自动执行
     */
    public void setAutoExecute(Boolean autoExecute, String operator) {
        this.autoExecute = autoExecute;
        this.updatedAt = LocalDateTime.now();
    }

    // ========== 枚举定义 ==========

    /**
     * 动作类型
     */
    public enum ActionType {
        BLOCK_TRANSACTION,           // 阻止交易
        ALLOW_TRANSACTION,           // 允许交易
        REQUIRE_ADDITIONAL_VERIFICATION,  // 要求额外验证
        LIMIT_AMOUNT,                // 限制金额
        NOTIFY_ADMIN,                // 通知管理员
        NOTIFY_USER,                 // 通知用户
        LOG_EVENT,                   // 记录事件
        UPDATE_RISK_SCORE,           // 更新风险分数
        FREEZE_ACCOUNT,              // 冻结账户
        RESTRICT_ACCESS,             // 限制访问
        ESCALATE_TO_REVIEW,          // 升级审核
        CREATE_ALERT,                // 创建警报
        SEND_SMS,                    // 发送短信
        SEND_EMAIL,                  // 发送邮件
        CUSTOM_ACTION                // 自定义动作
    }

    /**
     * 执行条件
     */
    public enum ExecutionCondition {
        HIGH_RISK,                   // 高风险
        MEDIUM_OR_HIGH_RISK,         // 中等或高风险
        SPECIFIC_RISK_SCORE,         // 特定风险分数
        SPECIFIC_RISK_TYPE,          // 特定风险类型
        ALWAYS,                      // 总是执行
        CUSTOM                       // 自定义条件
    }
}