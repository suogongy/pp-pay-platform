package com.pp.risk.service;

import com.pp.risk.domain.RiskContext;
import com.pp.risk.domain.RiskFactor;
import com.pp.risk.domain.RiskRule;

import java.util.List;
import java.util.Map;

/**
 * 风险引擎服务接口
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface RiskEngineService {

    /**
     * 评估风险
     */
    RiskEngineResult evaluate(RiskContext context);

    /**
     * 执行规则
     */
    List<RiskRuleResult> executeRules(RiskContext context, List<RiskRule> rules);

    /**
     * 计算风险分数
     */
    Integer calculateRiskScore(List<RiskRuleResult> ruleResults);

    /**
     * 检测风险因素
     */
    List<RiskFactor> detectRiskFactors(RiskContext context, List<RiskRuleResult> ruleResults);

    /**
     * 生成建议
     */
    List<String> generateRecommendations(RiskContext context, List<RiskRuleResult> ruleResults, List<RiskFactor> riskFactors);

    /**
     * 获取适用的规则
     */
    List<RiskRule> getApplicableRules(RiskContext context);

    /**
     * 验证规则配置
     */
    boolean validateRuleConfiguration(RiskRule rule);

    /**
     * 获取规则执行统计
     */
    Map<String, Object> getRuleExecutionStatistics(String ruleId, LocalDateTime startTime, LocalDateTime endTime);

    // ========== 内部类定义 ==========

    /**
     * 风险引擎结果
     */
    interface RiskEngineResult {
        String getEngineExecutionId();
        Integer getRiskScore();
        List<RiskRuleResult> getRuleResults();
        List<RiskFactor> getRiskFactors();
        List<String> getRecommendations();
        Map<String, Object> getExecutionDetails();
        LocalDateTime getExecutionTime();
        Long getExecutionDuration();
    }

    /**
     * 规则执行结果
     */
    interface RiskRuleResult {
        String getRuleId();
        String getRuleName();
        boolean isMatched();
        Integer getRiskScore();
        String getMessage();
        Map<String, Object> getExecutionDetails();
        LocalDateTime getExecutionTime();
    }
}