/**
 * 风险决策服务
 *
 * 负责根据风险评分和规则执行结果制定风险决策
 */

package com.pp.risk.service;

import com.pp.risk.domain.RiskAssessment;
import com.pp.risk.service.RiskAssessmentEngine.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 风险决策服务
 */
@Service
public class RiskDecisionService {

    /**
     * 制定风险决策
     */
    public RiskDecisionResult makeDecision(RiskAssessment assessment,
                                         RiskScoreResult scoreResult,
                                         List<RuleExecutionResult> executionResults) {
        try {
            // 基于评分制定基础决策
            RiskDecisionResult baseDecision = makeBaseDecision(scoreResult);

            // 根据规则执行结果调整决策
            RiskDecisionResult adjustedDecision = adjustDecisionByRules(baseDecision, executionResults);

            // 根据业务上下文调整决策
            RiskDecisionResult contextAdjustedDecision = adjustDecisionByContext(
                    adjustedDecision, assessment, executionResults);

            // 计算决策置信度
            double confidence = calculateDecisionConfidence(
                    contextAdjustedDecision, scoreResult, executionResults);

            // 推荐后续动作
            List<String> recommendedActions = recommendActions(
                    contextAdjustedDecision, assessment, executionResults);

            // 构建决策因素
            Map<String, Object> decisionFactors = buildDecisionFactors(
                    contextAdjustedDecision, scoreResult, executionResults);

            return RiskDecisionResult.builder()
                    .decision(contextAdjustedDecision.getDecision())
                    .reason(contextAdjustedDecision.getReason())
                    .confidence(confidence)
                    .recommendedActions(recommendedActions)
                    .decisionFactors(decisionFactors)
                    .build();

        } catch (Exception e) {
            // 异常情况下返回保守决策
            return RiskDecisionResult.builder()
                    .decision(RiskAssessment.RiskDecision.MANUAL_REVIEW)
                    .reason("决策制定异常，需要人工审核: " + e.getMessage())
                    .confidence(0.0)
                    .recommendedActions(List.of("ESCALATE_TO_REVIEW"))
                    .decisionFactors(Map.of("error", e.getMessage()))
                    .build();
        }
    }

    /**
     * 制定基础决策
     */
    private RiskDecisionResult makeBaseDecision(RiskScoreResult scoreResult) {
        RiskAssessment.RiskDecision decision;
        String reason;
        double confidence;

        switch (scoreResult.getRiskLevel()) {
            case CRITICAL:
                decision = RiskAssessment.RiskDecision.FRAUD_ALERT;
                reason = "极高风险，检测到严重欺诈风险";
                confidence = 0.9;
                break;
            case HIGH:
                decision = RiskAssessment.RiskDecision.REJECT;
                reason = "高风险，建议拒绝交易";
                confidence = 0.8;
                break;
            case MEDIUM:
                decision = RiskAssessment.RiskDecision.MANUAL_REVIEW;
                reason = "中等风险，需要人工审核";
                confidence = 0.6;
                break;
            case LOW:
                decision = RiskAssessment.RiskDecision.APPROVE;
                reason = "低风险，可以自动通过";
                confidence = 0.7;
                break;
            case UNKNOWN:
            default:
                decision = RiskAssessment.RiskDecision.MANUAL_REVIEW;
                reason = "风险等级未知，需要人工审核";
                confidence = 0.3;
                break;
        }

        return RiskDecisionResult.builder()
                .decision(decision)
                .reason(reason)
                .confidence(confidence)
                .build();
    }

    /**
     * 根据规则调整决策
     */
    private RiskDecisionResult adjustDecisionByRules(RiskDecisionResult baseDecision,
                                                     List<RuleExecutionResult> executionResults) {
        // 检查是否有关键规则触发
        boolean hasCriticalRule = executionResults.stream()
                .filter(RuleExecutionResult::isMatched)
                .anyMatch(this::isCriticalRule);

        if (hasCriticalRule) {
            // 关键规则触发，提升风险等级
            RiskAssessment.RiskDecision newDecision = upgradeDecision(baseDecision.getDecision());
            return RiskDecisionResult.builder()
                    .decision(newDecision)
                    .reason("关键规则触发: " + baseDecision.getReason())
                    .confidence(Math.min(baseDecision.getConfidence() + 0.1, 1.0))
                    .build();
        }

        // 检查规则组合模式
        RuleCombinationPattern pattern = detectRulePattern(executionResults);
        if (pattern != null) {
            return adjustDecisionByPattern(baseDecision, pattern);
        }

        return baseDecision;
    }

    /**
     * 根据业务上下文调整决策
     */
    private RiskDecisionResult adjustDecisionByContext(RiskDecisionResult decision,
                                                      RiskAssessment assessment,
                                                      List<RuleExecutionResult> executionResults) {
        // 根据用户历史调整决策
        RiskDecisionResult userAdjustedDecision = adjustDecisionByUserHistory(decision, assessment);

        // 根据交易金额调整决策
        RiskDecisionResult amountAdjustedDecision = adjustDecisionByTransactionAmount(
                userAdjustedDecision, assessment);

        // 根据时间因素调整决策
        RiskDecisionResult timeAdjustedDecision = adjustDecisionByTimeFactor(
                amountAdjustedDecision, assessment);

        // 根据商户风险等级调整决策
        return adjustDecisionByMerchantRisk(timeAdjustedDecision, assessment);
    }

    /**
     * 根据用户历史调整决策
     */
    private RiskDecisionResult adjustDecisionByUserHistory(RiskDecisionResult decision,
                                                          RiskAssessment assessment) {
        if (assessment.getUserInfo() == null) {
            return decision;
        }

        RiskAssessment.UserInfo userInfo = assessment.getUserInfo();
        
        // 新用户风险更高
        if (userInfo.getAccountAge() != null && userInfo.getAccountAge() < 7) {
            return upgradeDecision(decision, "新用户账户");
        }

        // 已验证用户风险更低
        if (Boolean.TRUE.equals(userInfo.getIsVerified())) {
            return downgradeDecision(decision, "用户已验证");
        }

        // 历史风险等级影响
        if ("HIGH".equals(userInfo.getRiskLevel()) || "CRITICAL".equals(userInfo.getRiskLevel())) {
            return upgradeDecision(decision, "用户历史风险较高");
        }

        return decision;
    }

    /**
     * 根据交易金额调整决策
     */
    private RiskDecisionResult adjustDecisionByTransactionAmount(RiskDecisionResult decision,
                                                               RiskAssessment assessment) {
        if (assessment.getTransactionInfo() == null) {
            return decision;
        }

        java.math.BigDecimal amount = assessment.getTransactionInfo().getAmount();
        if (amount == null) {
            return decision;
        }

        // 大额交易需要更严格的审核
        if (amount.compareTo(new java.math.BigDecimal("10000")) > 0) {
            return upgradeDecision(decision, "大额交易");
        }

        // 小额交易可以适当放宽
        if (amount.compareTo(new java.math.BigDecimal("100")) < 0) {
            return downgradeDecision(decision, "小额交易");
        }

        return decision;
    }

    /**
     * 根据时间因素调整决策
     */
    private RiskDecisionResult adjustDecisionByTimeFactor(RiskDecisionResult decision,
                                                        RiskAssessment assessment) {
        if (assessment.getTransactionInfo() == null) {
            return decision;
        }

        LocalDateTime transactionTime = assessment.getTransactionInfo().getTransactionTime();
        if (transactionTime == null) {
            transactionTime = LocalDateTime.now();
        }

        int hour = transactionTime.getHour();
        
        // 凌晨交易风险更高
        if (hour >= 2 && hour <= 5) {
            return upgradeDecision(decision, "异常时间交易");
        }

        // 工作时间交易风险相对较低
        if (hour >= 9 && hour <= 17) {
            return downgradeDecision(decision, "工作时间交易");
        }

        return decision;
    }

    /**
     * 根据商户风险等级调整决策
     */
    private RiskDecisionResult adjustDecisionByMerchantRisk(RiskDecisionResult decision,
                                                           RiskAssessment assessment) {
        if (assessment.getMerchantInfo() == null) {
            return decision;
        }

        RiskAssessment.MerchantInfo merchantInfo = assessment.getMerchantInfo();
        
        // 高风险商户的交易需要更严格审核
        if ("HIGH".equals(merchantInfo.getRiskLevel()) || "CRITICAL".equals(merchantInfo.getRiskLevel())) {
            return upgradeDecision(decision, "高风险商户");
        }

        // 活跃优质商户可以适当放宽
        if (Boolean.TRUE.equals(merchantInfo.getIsActive()) && 
            "LOW".equals(merchantInfo.getRiskLevel())) {
            return downgradeDecision(decision, "优质活跃商户");
        }

        return decision;
    }

    /**
     * 计算决策置信度
     */
    private double calculateDecisionConfidence(RiskDecisionResult decision,
                                              RiskScoreResult scoreResult,
                                              List<RuleExecutionResult> executionResults) {
        double baseConfidence = decision.getConfidence();
        
        // 基于评分一致性调整置信度
        double scoreConsistency = calculateScoreConsistency(scoreResult, executionResults);
        
        // 基于规则覆盖率调整置信度
        double ruleCoverage = calculateRuleCoverage(executionResults);
        
        // 基于历史准确率调整置信度
        double historicalAccuracy = getHistoricalAccuracy(decision.getDecision());
        
        // 综合置信度
        double weightedConfidence = baseConfidence * 0.4 +
                                   scoreConsistency * 0.3 +
                                   ruleCoverage * 0.2 +
                                   historicalAccuracy * 0.1;
        
        return Math.max(0.0, Math.min(1.0, weightedConfidence));
    }

    /**
     * 推荐后续动作
     */
    private List<String> recommendActions(RiskDecisionResult decision,
                                        RiskAssessment assessment,
                                        List<RuleExecutionResult> executionResults) {
        List<String> actions = new ArrayList<>();
        
        switch (decision.getDecision()) {
            case APPROVE:
                actions.add("PROCESS_TRANSACTION");
                actions.add("UPDATE_USER_RISK_PROFILE");
                break;
            case REJECT:
                actions.add("BLOCK_TRANSACTION");
                actions.add("NOTIFY_USER");
                actions.add("LOG_RISK_EVENT");
                break;
            case MANUAL_REVIEW:
                actions.add("ESCALATE_TO_REVIEW");
                actions.add("QUEUE_FOR_ANALYST");
                actions.add("NOTIFY_RISK_TEAM");
                break;
            case FRAUD_ALERT:
                actions.add("BLOCK_TRANSACTION");
                actions.add("FREEZE_ACCOUNT_TEMPORARY");
                actions.add("IMMEDIATE_FRAUD_ALERT");
                actions.add("NOTIFY_SECURITY_TEAM");
                actions.add("COLLECT_EVIDENCE");
                break;
        }
        
        // 根据触发的特定规则添加额外动作
        executionResults.stream()
                .filter(RuleExecutionResult::isMatched)
                .forEach(rule -> addRuleSpecificActions(actions, rule));
        
        // 根据用户和交易特征添加动作
        addContextSpecificActions(actions, assessment);
        
        return actions.stream().distinct().collect(Collectors.toList());
    }

    /**
     * 构建决策因素
     */
    private Map<String, Object> buildDecisionFactors(RiskDecisionResult decision,
                                                     RiskScoreResult scoreResult,
                                                     List<RuleExecutionResult> executionResults) {
        Map<String, Object> factors = new HashMap<>();
        
        // 基础决策因素
        factors.put("baseDecision", decision.getDecision().name());
        factors.put("riskLevel", scoreResult.getRiskLevel().name());
        factors.put("riskScore", scoreResult.getTotalScore());
        factors.put("confidence", decision.getConfidence());
        
        // 规则相关因素
        factors.put("totalRules", executionResults.size());
        factors.put("matchedRules", executionResults.stream()
                .mapToInt(rule -> rule.isMatched() ? 1 : 0)
                .sum());
        factors.put("criticalRulesTriggered", executionResults.stream()
                .filter(RuleExecutionResult::isMatched)
                .filter(this::isCriticalRule)
                .count());
        
        // 规则类型分布
        Map<String, Long> ruleTypeDistribution = executionResults.stream()
                .filter(RuleExecutionResult::isMatched)
                .collect(Collectors.groupingBy(
                        rule -> rule.getRuleType().name(),
                        Collectors.counting()
                ));
        factors.put("ruleTypeDistribution", ruleTypeDistribution);
        
        // 决策调整历史
        factors.put("decisionAdjustments", getDecisionAdjustmentHistory(executionResults));
        
        return factors;
    }

    // 辅助方法

    /**
     * 判断是否为关键规则
     */
    private boolean isCriticalRule(RuleExecutionResult rule) {
        // 高风险评分或高权重的规则被认为是关键规则
        return (rule.getRiskScore() != null && rule.getRiskScore() >= 20) ||
               (rule.getWeight() != null && rule.getWeight() >= 5);
    }

    /**
     * 升级决策（更严格）
     */
    private RiskDecisionResult upgradeDecision(RiskDecisionResult decision, String reason) {
        RiskAssessment.RiskDecision newDecision = upgradeDecision(decision.getDecision());
        
        return RiskDecisionResult.builder()
                .decision(newDecision)
                .reason(reason + ": " + decision.getReason())
                .confidence(Math.min(decision.getConfidence() + 0.1, 1.0))
                .build();
    }

    /**
     * 降级决策（更宽松）
     */
    private RiskDecisionResult downgradeDecision(RiskDecisionResult decision, String reason) {
        RiskAssessment.RiskDecision newDecision = downgradeDecision(decision.getDecision());
        
        return RiskDecisionResult.builder()
                .decision(newDecision)
                .reason(reason + ": " + decision.getReason())
                .confidence(Math.max(decision.getConfidence() - 0.1, 0.1))
                .build();
    }

    /**
     * 升级决策等级
     */
    private RiskAssessment.RiskDecision upgradeDecision(RiskAssessment.RiskDecision currentDecision) {
        return switch (currentDecision) {
            case APPROVE -> RiskAssessment.RiskDecision.MANUAL_REVIEW;
            case MANUAL_REVIEW -> RiskAssessment.RiskDecision.REJECT;
            case REJECT -> RiskAssessment.RiskDecision.FRAUD_ALERT;
            case FRAUD_ALERT -> RiskAssessment.RiskDecision.FRAUD_ALERT;
            default -> RiskAssessment.RiskDecision.MANUAL_REVIEW;
        };
    }

    /**
     * 降级决策等级
     */
    private RiskAssessment.RiskDecision downgradeDecision(RiskAssessment.RiskDecision currentDecision) {
        return switch (currentDecision) {
            case FRAUD_ALERT -> RiskAssessment.RiskDecision.REJECT;
            case REJECT -> RiskAssessment.RiskDecision.MANUAL_REVIEW;
            case MANUAL_REVIEW -> RiskAssessment.RiskDecision.APPROVE;
            case APPROVE -> RiskAssessment.RiskDecision.APPROVE;
            default -> RiskAssessment.RiskDecision.MANUAL_REVIEW;
        };
    }

    /**
     * 检测规则组合模式
     */
    private RuleCombinationPattern detectRulePattern(List<RuleExecutionResult> executionResults) {
        List<RuleExecutionResult> matchedRules = executionResults.stream()
                .filter(RuleExecutionResult::isMatched)
                .collect(Collectors.toList());

        // 检测多种高风险规则同时触发
        long highRiskRules = matchedRules.stream()
                .filter(rule -> rule.getRiskScore() != null && rule.getRiskScore() >= 15)
                .count();

        if (highRiskRules >= 3) {
            return RuleCombinationPattern.MULTIPLE_HIGH_RISK;
        }

        // 检测地理位置异常与设备异常同时出现
        boolean hasLocationAnomaly = matchedRules.stream()
                .anyMatch(rule -> "LOCATION_CHECK".equals(rule.getRuleType().name()));
        boolean hasDeviceAnomaly = matchedRules.stream()
                .anyMatch(rule -> "DEVICE_CHECK".equals(rule.getRuleType().name()));

        if (hasLocationAnomaly && hasDeviceAnomaly) {
            return RuleCombinationPattern.LOCATION_DEVICE_ANOMALY;
        }

        // 检测频率异常与金额异常同时出现
        boolean hasFrequencyAnomaly = matchedRules.stream()
                .anyMatch(rule -> "FREQUENCY_CHECK".equals(rule.getRuleType().name()));
        boolean hasAmountAnomaly = matchedRules.stream()
                .anyMatch(rule -> "AMOUNT_THRESHOLD".equals(rule.getRuleType().name()));

        if (hasFrequencyAnomaly && hasAmountAnomaly) {
            return RuleCombinationPattern.FREQUENCY_AMOUNT_ANOMALY;
        }

        return null;
    }

    /**
     * 根据规则模式调整决策
     */
    private RiskDecisionResult adjustDecisionByPattern(RiskDecisionResult decision,
                                                      RuleCombinationPattern pattern) {
        String patternReason = switch (pattern) {
            case MULTIPLE_HIGH_RISK -> "检测到多个高风险规则同时触发";
            case LOCATION_DEVICE_ANOMALY -> "检测到地理位置和设备双重异常";
            case FREQUENCY_AMOUNT_ANOMALY -> "检测到交易频率和金额双重异常";
        };

        return upgradeDecision(decision, patternReason);
    }

    /**
     * 添加规则特定动作
     */
    private void addRuleSpecificActions(List<String> actions, RuleExecutionResult rule) {
        switch (rule.getRuleType()) {
            case BLACKLIST_CHECK:
                actions.add("ADD_TO_BLACKLIST");
                actions.add("NOTIFY_SECURITY_TEAM");
                break;
            case BEHAVIOR_PATTERN:
                actions.add("BEHAVIOR_ANALYSIS");
                actions.add("UPDATE_BEHAVIOR_PROFILE");
                break;
            case FREQUENCY_CHECK:
                actions.add("RATE_LIMITING");
                actions.add("TEMPORARY_RESTRICTION");
                break;
            case DEVICE_CHECK:
                actions.add("DEVICE_FINGERPRINTING");
                actions.add("DEVICE_VERIFICATION");
                break;
        }
    }

    /**
     * 添加上下文特定动作
     */
    private void addContextSpecificActions(List<String> actions, RiskAssessment assessment) {
        // 新用户额外验证
        if (assessment.getUserInfo() != null && 
            assessment.getUserInfo().getAccountAge() != null && 
            assessment.getUserInfo().getAccountAge() < 30) {
            actions.add("ADDITIONAL_VERIFICATION");
            actions.add("ENHANCED_MONITORING");
        }

        // 大额交易额外审核
        if (assessment.getTransactionInfo() != null &&
            assessment.getTransactionInfo().getAmount() != null &&
            assessment.getTransactionInfo().getAmount().compareTo(new java.math.BigDecimal("5000")) > 0) {
            actions.add("ADDITIONAL_APPROVAL");
            actions.add("HIGH_VALUE_MONITORING");
        }
    }

    /**
     * 计算评分一致性
     */
    private double calculateScoreConsistency(RiskScoreResult scoreResult, List<RuleExecutionResult> executionResults) {
        // TODO: 实现评分一致性计算逻辑
        return 0.8;
    }

    /**
     * 计算规则覆盖率
     */
    private double calculateRuleCoverage(List<RuleExecutionResult> executionResults) {
        if (executionResults.isEmpty()) {
            return 0.0;
        }

        long applicableRules = executionResults.stream()
                .filter(RuleExecutionResult::isApplicable)
                .count();

        return (double) applicableRules / executionResults.size();
    }

    /**
     * 获取历史准确率
     */
    private double getHistoricalAccuracy(RiskAssessment.RiskDecision decision) {
        // TODO: 从历史数据中获取决策准确率
        return 0.85;
    }

    /**
     * 获取决策调整历史
     */
    private Map<String, Object> getDecisionAdjustmentHistory(List<RuleExecutionResult> executionResults) {
        Map<String, Object> history = new HashMap<>();
        history.put("userHistoryAdjustment", true);
        history.put("amountAdjustment", false);
        history.put("timeAdjustment", false);
        history.put("merchantAdjustment", false);
        return history;
    }

    // 枚举定义

    /**
     * 规则组合模式
     */
    private enum RuleCombinationPattern {
        MULTIPLE_HIGH_RISK,
        LOCATION_DEVICE_ANOMALY,
        FREQUENCY_AMOUNT_ANOMALY
    }
}