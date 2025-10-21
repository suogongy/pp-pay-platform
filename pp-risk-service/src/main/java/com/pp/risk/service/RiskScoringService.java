/**
 * 风险评分服务
 *
 * 负责计算风险评分和确定风险等级
 */

package com.pp.risk.service;

import com.pp.risk.service.RiskAssessmentEngine.RuleExecutionResult;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 风险评分服务
 */
@Service
public class RiskScoringService {

    /**
     * 计算风险评分
     */
    public RiskAssessmentEngine.RiskScoreResult calculateScore(List<RuleExecutionResult> executionResults) {
        try {
            // 过滤出匹配的规则
            List<RuleExecutionResult> matchedRules = executionResults.stream()
                    .filter(RuleExecutionResult::isMatched)
                    .collect(Collectors.toList());

            // 计算基础评分
            int baseScore = calculateBaseScore(matchedRules);

            // 应用权重调整
            int weightedScore = applyWeightAdjustment(baseScore, matchedRules);

            // 应用风险因素调整
            int adjustedScore = applyRiskFactorAdjustment(weightedScore, matchedRules);

            // 确定风险等级
            com.pp.risk.domain.RiskAssessment.RiskLevel riskLevel = determineRiskLevel(adjustedScore);

            // 计算置信度
            double confidence = calculateConfidence(executionResults, matchedRules);

            // 构建评分因素
            Map<String, Object> scoreFactors = buildScoreFactors(executionResults, matchedRules);

            // 获取匹配的规则ID列表
            List<String> matchedRuleIds = matchedRules.stream()
                    .map(RuleExecutionResult::getRuleId)
                    .collect(Collectors.toList());

            return RiskAssessmentEngine.RiskScoreResult.builder()
                    .totalScore(Math.max(0, Math.min(100, adjustedScore))) // 确保评分在0-100范围内
                    .riskLevel(riskLevel)
                    .matchedRules(matchedRuleIds)
                    .scoreFactors(scoreFactors)
                    .confidence(confidence)
                    .build();

        } catch (Exception e) {
            throw new RuntimeException("风险评分计算失败", e);
        }
    }

    /**
     * 计算基础评分
     */
    private int calculateBaseScore(List<RuleExecutionResult> matchedRules) {
        if (matchedRules.isEmpty()) {
            return 0;
        }

        // 简单求和所有匹配规则的评分
        return matchedRules.stream()
                .mapToInt(rule -> rule.getRiskScore() != null ? rule.getRiskScore() : 0)
                .sum();
    }

    /**
     * 应用权重调整
     */
    private int applyWeightAdjustment(int baseScore, List<RuleExecutionResult> matchedRules) {
        if (matchedRules.isEmpty()) {
            return baseScore;
        }

        // 计算加权平均
        double weightedSum = 0.0;
        double totalWeight = 0.0;

        for (RuleExecutionResult rule : matchedRules) {
            int score = rule.getRiskScore() != null ? rule.getRiskScore() : 0;
            int weight = rule.getWeight() != null ? rule.getWeight() : 1;
            
            weightedSum += score * weight;
            totalWeight += weight;
        }

        if (totalWeight > 0) {
            return (int) Math.round(weightedSum / totalWeight);
        } else {
            return baseScore;
        }
    }

    /**
     * 应用风险因素调整
     */
    private int applyRiskFactorAdjustment(int weightedScore, List<RuleExecutionResult> matchedRules) {
        // 根据规则类型应用不同的调整因子
        Map<String, Double> adjustmentFactors = getAdjustmentFactors();

        double adjustment = 1.0;
        for (RuleExecutionResult rule : matchedRules) {
            String ruleType = rule.getRuleType().name();
            Double factor = adjustmentFactors.get(ruleType);
            if (factor != null) {
                adjustment *= factor;
            }
        }

        return (int) Math.round(weightedScore * adjustment);
    }

    /**
     * 获取调整因子
     */
    private Map<String, Double> getAdjustmentFactors() {
        Map<String, Double> factors = new HashMap<>();
        
        // 欺诈相关规则权重更高
        factors.put("BLACKLIST_CHECK", 1.5);
        factors.put("BEHAVIOR_PATTERN", 1.3);
        factors.put("FREQUENCY_CHECK", 1.2);
        
        // 基础检查规则权重正常
        factors.put("AMOUNT_THRESHOLD", 1.0);
        factors.put("LOCATION_CHECK", 1.0);
        factors.put("DEVICE_CHECK", 1.0);
        factors.put("TIME_PATTERN", 1.0);
        
        // 自定义规则权重稍低
        factors.put("CUSTOM", 0.8);
        
        return factors;
    }

    /**
     * 确定风险等级
     */
    private com.pp.risk.domain.RiskAssessment.RiskLevel determineRiskLevel(int score) {
        if (score >= 80) {
            return com.pp.risk.domain.RiskAssessment.RiskLevel.CRITICAL;
        } else if (score >= 60) {
            return com.pp.risk.domain.RiskAssessment.RiskLevel.HIGH;
        } else if (score >= 30) {
            return com.pp.risk.domain.RiskAssessment.RiskLevel.MEDIUM;
        } else if (score >= 10) {
            return com.pp.risk.domain.RiskAssessment.RiskLevel.LOW;
        } else {
            return com.pp.risk.domain.RiskAssessment.RiskLevel.UNKNOWN;
        }
    }

    /**
     * 计算置信度
     */
    private double calculateConfidence(List<RuleExecutionResult> allResults, List<RuleExecutionResult> matchedRules) {
        if (allResults.isEmpty()) {
            return 0.0;
        }

        // 基于规则覆盖率计算置信度
        double coverageRate = (double) matchedRules.size() / allResults.size();

        // 基于规则执行成功率计算置信度
        long successCount = allResults.stream()
                .filter(result -> !result.hasError())
                .count();
        double successRate = (double) successCount / allResults.size();

        // 综合置信度
        return (coverageRate * 0.6 + successRate * 0.4);
    }

    /**
     * 构建评分因素
     */
    private Map<String, Object> buildScoreFactors(List<RuleExecutionResult> allResults, List<RuleExecutionResult> matchedRules) {
        Map<String, Object> factors = new HashMap<>();
        
        // 基础统计信息
        factors.put("totalRules", allResults.size());
        factors.put("matchedRules", matchedRules.size());
        factors.put("ruleHitRate", allResults.isEmpty() ? 0.0 : (double) matchedRules.size() / allResults.size());
        
        // 按规则类型统计
        Map<String, Long> ruleTypeCount = matchedRules.stream()
                .collect(Collectors.groupingBy(
                        rule -> rule.getRuleType().name(),
                        Collectors.counting()
                ));
        factors.put("ruleTypeDistribution", ruleTypeCount);
        
        // 按评分区间统计
        Map<String, Long> scoreDistribution = matchedRules.stream()
                .collect(Collectors.groupingBy(
                        rule -> {
                            int score = rule.getRiskScore() != null ? rule.getRiskScore() : 0;
                            if (score >= 20) return "HIGH";
                            if (score >= 10) return "MEDIUM";
                            return "LOW";
                        },
                        Collectors.counting()
                ));
        factors.put("scoreDistribution", scoreDistribution);
        
        // 最高和最低评分
        OptionalInt maxScore = matchedRules.stream()
                .filter(rule -> rule.getRiskScore() != null)
                .mapToInt(RuleExecutionResult::getRiskScore)
                .max();
        
        OptionalInt minScore = matchedRules.stream()
                .filter(rule -> rule.getRiskScore() != null)
                .mapToInt(RuleExecutionResult::getRiskScore)
                .min();
        
        factors.put("maxRuleScore", maxScore.orElse(0));
        factors.put("minRuleScore", minScore.orElse(0));
        
        // 平均评分
        OptionalDouble avgScore = matchedRules.stream()
                .filter(rule -> rule.getRiskScore() != null)
                .mapToInt(RuleExecutionResult::getRiskScore)
                .average();
        
        factors.put("averageRuleScore", avgScore.orElse(0.0));
        
        return factors;
    }

    /**
     * 验证评分结果
     */
    public boolean validateScoreResult(RiskAssessmentEngine.RiskScoreResult scoreResult) {
        if (scoreResult == null) {
            return false;
        }

        // 检查评分范围
        if (scoreResult.getTotalScore() < 0 || scoreResult.getTotalScore() > 100) {
            return false;
        }

        // 检查风险等级
        if (scoreResult.getRiskLevel() == null) {
            return false;
        }

        // 检查置信度范围
        if (scoreResult.getConfidence() < 0.0 || scoreResult.getConfidence() > 1.0) {
            return false;
        }

        // 检查评分因素一致性
        if (scoreResult.getScoreFactors() != null) {
            Object totalRules = scoreResult.getScoreFactors().get("totalRules");
            Object matchedRules = scoreResult.getScoreFactors().get("matchedRules");
            
            if (totalRules != null && matchedRules != null) {
                int total = ((Number) totalRules).intValue();
                int matched = ((Number) matchedRules).intValue();
                
                if (total < 0 || matched < 0 || matched > total) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * 获取评分阈值配置
     */
    public Map<String, Integer> getScoreThresholds() {
        Map<String, Integer> thresholds = new HashMap<>();
        thresholds.put("CRITICAL_MIN", 80);
        thresholds.put("HIGH_MIN", 60);
        thresholds.put("MEDIUM_MIN", 30);
        thresholds.put("LOW_MIN", 10);
        return thresholds;
    }

    /**
     * 更新评分阈值配置
     */
    public void updateScoreThresholds(Map<String, Integer> newThresholds) {
        // TODO: 实现配置更新逻辑
        // 可以将配置保存到数据库或配置中心
    }

    /**
     * 获取评分历史趋势
     */
    public Map<String, Object> getScoreTrends(String userId, LocalDateTime startTime, LocalDateTime endTime) {
        // TODO: 实现评分历史趋势查询
        // 需要查询历史评估数据并计算趋势
        
        Map<String, Object> trends = new HashMap<>();
        trends.put("userId", userId);
        trends.put("startTime", startTime);
        trends.put("endTime", endTime);
        trends.put("averageScore", 25.5);
        trends.put("scoreTrend", "STABLE");
        trends.put("riskLevelDistribution", Map.of(
                "LOW", 10,
                "MEDIUM", 5,
                "HIGH", 2,
                "CRITICAL", 1
        ));
        
        return trends;
    }
}