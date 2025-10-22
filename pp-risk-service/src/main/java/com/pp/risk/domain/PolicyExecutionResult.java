package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 策略执行结果
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PolicyExecutionResult {

    /**
     * 策略ID
     */
    private String policyId;

    /**
     * 策略名称
     */
    private String policyName;

    /**
     * 策略代码
     */
    private String policyCode;

    /**
     * 策略类型
     */
    private SecurityPolicy.PolicyType policyType;

    /**
     * 是否适用
     */
    private boolean applicable;

    /**
     * 规则执行结果
     */
    private List<PolicyRuleResult> ruleResults;

    /**
     * 动作执行结果
     */
    private List<PolicyActionResult> actionResults;

    /**
     * 风险分数
     */
    private Integer riskScore;

    /**
     * 是否强制拒绝
     */
    private boolean forceReject;

    /**
     * 执行时间
     */
    private LocalDateTime executionTime;

    /**
     * 执行时长（毫秒）
     */
    private Long executionDuration;

    /**
     * 执行详情
     */
    private Map<String, Object> executionDetails;

    /**
     * 建议
     */
    private List<String> recommendations;

    /**
     * 添加规则执行结果
     */
    public void addRuleResult(PolicyRuleResult ruleResult) {
        if (this.ruleResults == null) {
            this.ruleResults = new ArrayList<>();
        }
        this.ruleResults.add(ruleResult);
    }

    /**
     * 添加动作执行结果
     */
    public void addActionResult(PolicyActionResult actionResult) {
        if (this.actionResults == null) {
            this.actionResults = new ArrayList<>();
        }
        this.actionResults.add(actionResult);
    }

    /**
     * 添加建议
     */
    public void addRecommendation(String recommendation) {
        if (this.recommendations == null) {
            this.recommendations = new ArrayList<>();
        }
        this.recommendations.add(recommendation);
    }

    /**
     * 检查是否有任何规则失败
     */
    public boolean hasFailedRules() {
        return ruleResults != null && ruleResults.stream().anyMatch(result -> !result.isPassed());
    }

    /**
     * 获取失败规则数量
     */
    public int getFailedRuleCount() {
        if (ruleResults == null) {
            return 0;
        }
        return (int) ruleResults.stream().filter(result -> !result.isPassed()).count();
    }

    /**
     * 获取通过规则数量
     */
    public int getPassedRuleCount() {
        if (ruleResults == null) {
            return 0;
        }
        return (int) ruleResults.stream().filter(PolicyRuleResult::isPassed).count();
    }

    /**
     * 检查是否有任何动作执行失败
     */
    public boolean hasFailedActions() {
        return actionResults != null && actionResults.stream().anyMatch(result -> !result.isExecuted());
    }

    /**
     * 创建不适用的结果
     */
    public static PolicyExecutionResult notApplicable(String policyId) {
        return PolicyExecutionResult.builder()
                .policyId(policyId)
                .applicable(false)
                .executionTime(LocalDateTime.now())
                .build();
    }

    /**
     * 策略规则执行结果
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PolicyRuleResult {
        private String ruleId;
        private String ruleName;
        private boolean passed;
        private String message;
        private LocalDateTime evaluationTime;
        private Map<String, Object> evaluationDetails;
    }

    /**
     * 策略动作执行结果
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PolicyActionResult {
        private String actionId;
        private String actionName;
        private SecurityPolicy.PolicyAction.ActionType actionType;
        private boolean executed;
        private String reason;
        private String errorMessage;
        private Map<String, Object> executionDetails;
        private LocalDateTime executionTime;
    }
}