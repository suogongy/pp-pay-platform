package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 风险规则执行结果
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskRuleResult {

    /**
     * 规则ID
     */
    private String ruleId;

    /**
     * 规则名称
     */
    private String ruleName;

    /**
     * 规则代码
     */
    private String ruleCode;

    /**
     * 风险类型
     */
    private RiskRule.RiskType riskType;

    /**
     * 是否匹配
     */
    private boolean matched;

    /**
     * 风险分数
     */
    private Integer riskScore;

    /**
     * 风险动作
     */
    private RiskAction riskAction;

    /**
     * 执行消息
     */
    private String message;

    /**
     * 执行详情
     */
    private Map<String, Object> details;

    /**
     * 执行时间
     */
    private LocalDateTime executionTime;

    /**
     * 执行时长（毫秒）
     */
    private Long executionDuration;

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 错误消息
     */
    private String errorMessage;

    /**
     * 创建未匹配结果
     */
    public static RiskRuleResult notMatched(String ruleId) {
        return RiskRuleResult.builder()
                .ruleId(ruleId)
                .matched(false)
                .riskScore(0)
                .success(true)
                .executionTime(LocalDateTime.now())
                .build();
    }

    /**
     * 创建失败结果
     */
    public static RiskRuleResult failed(String ruleId, String errorMessage) {
        return RiskRuleResult.builder()
                .ruleId(ruleId)
                .matched(false)
                .riskScore(0)
                .success(false)
                .errorMessage(errorMessage)
                .executionTime(LocalDateTime.now())
                .build();
    }
}