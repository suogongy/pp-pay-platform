/**
 * 风险评估引擎
 *
 * 核心风险评估引擎，负责协调规则执行、评分计算和决策制定
 */

package com.pp.risk.service;

import com.pp.risk.domain.RiskAssessment;
import com.pp.risk.domain.RiskRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * 风险评估引擎
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RiskAssessmentEngine {

    private final RiskRuleService ruleService;
    private final RiskScoringService scoringService;
    private final RiskDecisionService decisionService;
    private final ExecutorService executorService = Executors.newFixedThreadPool(10);

    /**
     * 执行风险评估
     */
    public CompletableFuture<RiskAssessmentResult> assessRisk(RiskAssessment assessment) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Starting risk assessment for: {}", assessment.getAssessmentId());

                // 开始评估
                assessment.startAssessment();

                // 获取适用的规则
                List<RiskRule> applicableRules = getApplicableRules(assessment);
                log.debug("Found {} applicable rules for assessment: {}", applicableRules.size(), assessment.getAssessmentId());

                // 并行执行规则评估
                List<CompletableFuture<RuleExecutionResult>> ruleResults = applicableRules.stream()
                        .map(rule -> executeRule(rule, assessment))
                        .collect(Collectors.toList());

                // 等待所有规则执行完成
                CompletableFuture.allOf(ruleResults.toArray(new CompletableFuture[0])).join();

                // 收集规则执行结果
                List<RuleExecutionResult> executionResults = ruleResults.stream()
                        .map(CompletableFuture::join)
                        .collect(Collectors.toList());

                // 计算风险评分
                RiskScoreResult scoreResult = calculateRiskScore(executionResults);

                // 制定风险决策
                RiskDecisionResult decisionResult = makeRiskDecision(
                        assessment,
                        scoreResult,
                        executionResults
                );

                // 完成评估
                completeAssessment(assessment, scoreResult, decisionResult, executionResults);

                // 构建评估结果
                RiskAssessmentResult result = RiskAssessmentResult.builder()
                        .assessmentId(assessment.getAssessmentId())
                        .success(true)
                        .riskLevel(assessment.getRiskLevel())
                        .riskScore(assessment.getRiskScore())
                        .decision(assessment.getDecision())
                        .decisionReason(assessment.getDecisionReason())
                        .triggeredRules(assessment.getTriggeredRules())
                        .assessmentFactors(assessment.getAssessmentFactors())
                        .assessmentData(assessment.getAssessmentData())
                        .executionResults(executionResults)
                        .assessedAt(LocalDateTime.now())
                        .build();

                log.info("Risk assessment completed for: {}, level: {}, score: {}, decision: {}",
                        assessment.getAssessmentId(), assessment.getRiskLevel(), assessment.getRiskScore(), assessment.getDecision());

                return result;

            } catch (Exception e) {
                log.error("Risk assessment failed for: {}", assessment.getAssessmentId(), e);
                return RiskAssessmentResult.error(assessment.getAssessmentId(), "评估失败: " + e.getMessage());
            }
        }, executorService);
    }

    /**
     * 批量风险评估
     */
    public CompletableFuture<List<RiskAssessmentResult>> batchAssessRisk(List<RiskAssessment> assessments) {
        return CompletableFuture.supplyAsync(() -> {
            log.info("Starting batch risk assessment for {} assessments", assessments.size());

            List<CompletableFuture<RiskAssessmentResult>> results = assessments.stream()
                    .map(this::assessRisk)
                    .collect(Collectors.toList());

            // 等待所有评估完成
            CompletableFuture.allOf(results.toArray(new CompletableFuture[0])).join();

            List<RiskAssessmentResult> assessmentResults = results.stream()
                    .map(CompletableFuture::join)
                    .collect(Collectors.toList());

            long successCount = assessmentResults.stream()
                    .mapToLong(result -> result.isSuccess() ? 1 : 0)
                    .sum();

            log.info("Batch risk assessment completed: {}/{} successful", successCount, assessments.size());
            return assessmentResults;
        }, executorService);
    }

    /**
     * 快速风险评估（用于实时场景）
     */
    public RiskAssessmentResult quickAssess(RiskAssessment assessment) {
        try {
            log.debug("Starting quick risk assessment for: {}", assessment.getAssessmentId());

            // 获取关键规则（高权重规则）
            List<RiskRule> criticalRules = getCriticalRules(assessment);

            // 执行关键规则
            List<RuleExecutionResult> ruleResults = criticalRules.stream()
                    .map(rule -> executeRuleSync(rule, assessment))
                    .collect(Collectors.toList());

            // 如果有关键规则触发，立即进行详细评估
            boolean hasCriticalTrigger = ruleResults.stream()
                    .anyMatch(RuleExecutionResult::isMatched);

            if (hasCriticalTrigger) {
                // 执行完整评估
                return assessRisk(assessment).join();
            } else {
                // 快速通过
                assessment.completeAssessment(
                        RiskAssessment.RiskLevel.LOW,
                        10,
                        RiskAssessment.RiskDecision.APPROVE,
                        "快速评估通过",
                        new ArrayList<>(),
                        new HashMap<>(),
                        new HashMap<>()
                );

                return RiskAssessmentResult.builder()
                        .assessmentId(assessment.getAssessmentId())
                        .success(true)
                        .riskLevel(RiskAssessment.RiskLevel.LOW)
                        .riskScore(10)
                        .decision(RiskAssessment.RiskDecision.APPROVE)
                        .decisionReason("快速评估通过")
                        .triggeredRules(new ArrayList<>())
                        .assessmentFactors(new HashMap<>())
                        .assessmentData(new HashMap<>())
                        .executionResults(ruleResults)
                        .assessedAt(LocalDateTime.now())
                        .build();
            }

        } catch (Exception e) {
            log.error("Quick risk assessment failed for: {}", assessment.getAssessmentId(), e);
            return RiskAssessmentResult.error(assessment.getAssessmentId(), "快速评估失败: " + e.getMessage());
        }
    }

    /**
     * 重新评估
     */
    public CompletableFuture<RiskAssessmentResult> reassess(RiskAssessment assessment, String reason) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                log.info("Starting risk reassessment for: {}, reason: {}", assessment.getAssessmentId(), reason);

                // 标记为重新评估
                assessment.reassessment(reason);

                // 获取最新的规则
                List<RiskRule> applicableRules = getApplicableRules(assessment);

                // 执行重新评估
                List<CompletableFuture<RuleExecutionResult>> ruleResults = applicableRules.stream()
                        .map(rule -> executeRule(rule, assessment))
                        .collect(Collectors.toList());

                CompletableFuture.allOf(ruleResults.toArray(new CompletableFuture[0])).join();

                List<RuleExecutionResult> executionResults = ruleResults.stream()
                        .map(CompletableFuture::join)
                        .collect(Collectors.toList());

                // 计算新的风险评分
                RiskScoreResult scoreResult = calculateRiskScore(executionResults);

                // 制定新的决策
                RiskDecisionResult decisionResult = makeRiskDecision(
                        assessment,
                        scoreResult,
                        executionResults
                );

                // 完成重新评估
                completeAssessment(assessment, scoreResult, decisionResult, executionResults);

                RiskAssessmentResult result = RiskAssessmentResult.builder()
                        .assessmentId(assessment.getAssessmentId())
                        .success(true)
                        .riskLevel(assessment.getRiskLevel())
                        .riskScore(assessment.getRiskScore())
                        .decision(assessment.getDecision())
                        .decisionReason(assessment.getDecisionReason())
                        .triggeredRules(assessment.getTriggeredRules())
                        .assessmentFactors(assessment.getAssessmentFactors())
                        .assessmentData(assessment.getAssessmentData())
                        .executionResults(executionResults)
                        .assessedAt(LocalDateTime.now())
                        .reassessed(true)
                        .reassessmentReason(reason)
                        .build();

                log.info("Risk reassessment completed for: {}, new level: {}, new score: {}",
                        assessment.getAssessmentId(), assessment.getRiskLevel(), assessment.getRiskScore());

                return result;

            } catch (Exception e) {
                log.error("Risk reassessment failed for: {}", assessment.getAssessmentId(), e);
                return RiskAssessmentResult.error(assessment.getAssessmentId(), "重新评估失败: " + e.getMessage());
            }
        }, executorService);
    }

    // 私有方法

    /**
     * 获取适用的规则
     */
    private List<RiskRule> getApplicableRules(RiskAssessment assessment) {
        try {
            return ruleService.getApplicableRules(
                    assessment.getEventType(),
                    assessment.getAssessmentType(),
                    assessment.getUserInfo(),
                    assessment.getDeviceInfo(),
                    assessment.getTransactionInfo()
            );
        } catch (Exception e) {
            log.error("Failed to get applicable rules for assessment: {}", assessment.getAssessmentId(), e);
            return new ArrayList<>();
        }
    }

    /**
     * 获取关键规则
     */
    private List<RiskRule> getCriticalRules(RiskAssessment assessment) {
        try {
            return ruleService.getCriticalRules(
                    assessment.getEventType(),
                    assessment.getAssessmentType()
            );
        } catch (Exception e) {
            log.error("Failed to get critical rules for assessment: {}", assessment.getAssessmentId(), e);
            return new ArrayList<>();
        }
    }

    /**
     * 执行规则（异步）
     */
    private CompletableFuture<RuleExecutionResult> executeRule(RiskRule rule, RiskAssessment assessment) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // 记录规则执行开始
                log.debug("Executing rule: {} for assessment: {}", rule.getRuleId(), assessment.getAssessmentId());

                // 执行规则评估
                RiskRule.RuleEvaluationResult evaluationResult = rule.evaluate(assessment);

                // 更新规则统计
                rule.addStatistics(evaluationResult.isMatched(), LocalDateTime.now());

                // 构建执行结果
                RuleExecutionResult executionResult = RuleExecutionResult.builder()
                        .ruleId(rule.getRuleId())
                        .ruleName(rule.getRuleName())
                        .ruleType(rule.getRuleType())
                        .matched(evaluationResult.isMatched())
                        .applicable(evaluationResult.isApplicable())
                        .riskScore(evaluationResult.getRiskScore())
                        .weight(evaluationResult.getWeight())
                        .evaluationData(evaluationResult.getEvaluationData())
                        .executionTime(LocalDateTime.now())
                        .hasError(evaluationResult.hasError())
                        .errorMessage(evaluationResult.getErrorMessage())
                        .build();

                log.debug("Rule execution completed: {}, matched: {}, score: {}",
                        rule.getRuleId(), evaluationResult.isMatched(), evaluationResult.getRiskScore());

                return executionResult;

            } catch (Exception e) {
                log.error("Rule execution failed: {} for assessment: {}", rule.getRuleId(), assessment.getAssessmentId(), e);
                return RuleExecutionResult.error(rule.getRuleId(), rule.getRuleName(), "规则执行失败: " + e.getMessage());
            }
        }, executorService);
    }

    /**
     * 执行规则（同步）
     */
    private RuleExecutionResult executeRuleSync(RiskRule rule, RiskAssessment assessment) {
        try {
            RiskRule.RuleEvaluationResult evaluationResult = rule.evaluate(assessment);
            rule.addStatistics(evaluationResult.isMatched(), LocalDateTime.now());

            return RuleExecutionResult.builder()
                    .ruleId(rule.getRuleId())
                    .ruleName(rule.getRuleName())
                    .ruleType(rule.getRuleType())
                    .matched(evaluationResult.isMatched())
                    .applicable(evaluationResult.isApplicable())
                    .riskScore(evaluationResult.getRiskScore())
                    .weight(evaluationResult.getWeight())
                    .evaluationData(evaluationResult.getEvaluationData())
                    .executionTime(LocalDateTime.now())
                    .hasError(evaluationResult.hasError())
                    .errorMessage(evaluationResult.getErrorMessage())
                    .build();

        } catch (Exception e) {
            log.error("Synchronous rule execution failed: {} for assessment: {}", rule.getRuleId(), assessment.getAssessmentId(), e);
            return RuleExecutionResult.error(rule.getRuleId(), rule.getRuleName(), "规则执行失败: " + e.getMessage());
        }
    }

    /**
     * 计算风险评分
     */
    private RiskScoreResult calculateRiskScore(List<RuleExecutionResult> executionResults) {
        try {
            return scoringService.calculateScore(executionResults);
        } catch (Exception e) {
            log.error("Failed to calculate risk score", e);
            // 返回默认评分
            return RiskScoreResult.builder()
                    .totalScore(0)
                    .riskLevel(RiskAssessment.RiskLevel.UNKNOWN)
                    .matchedRules(new ArrayList<>())
                    .scoreFactors(new HashMap<>())
                    .build();
        }
    }

    /**
     * 制定风险决策
     */
    private RiskDecisionResult makeRiskDecision(RiskAssessment assessment,
                                                RiskScoreResult scoreResult,
                                                List<RuleExecutionResult> executionResults) {
        try {
            return decisionService.makeDecision(assessment, scoreResult, executionResults);
        } catch (Exception e) {
            log.error("Failed to make risk decision for assessment: {}", assessment.getAssessmentId(), e);
            // 返回默认决策
            return RiskDecisionResult.builder()
                    .decision(RiskAssessment.RiskDecision.MANUAL_REVIEW)
                    .reason("决策制定失败，需要人工审核")
                    .confidence(0.0)
                    .recommendedActions(new ArrayList<>())
                    .build();
        }
    }

    /**
     * 完成评估
     */
    private void completeAssessment(RiskAssessment assessment,
                                   RiskScoreResult scoreResult,
                                   RiskDecisionResult decisionResult,
                                   List<RuleExecutionResult> executionResults) {
        try {
            // 构建触发的规则列表
            List<RiskAssessment.TriggeredRule> triggeredRules = executionResults.stream()
                    .filter(RuleExecutionResult::isMatched)
                    .map(this::convertToTriggeredRule)
                    .collect(Collectors.toList());

            // 构建评估因素
            Map<String, Object> assessmentFactors = new HashMap<>();
            assessmentFactors.put("totalRules", executionResults.size());
            assessmentFactors.put("matchedRules", triggeredRules.size());
            assessmentFactors.put("ruleHitRate", executionResults.isEmpty() ? 0.0 : 
                    (double) triggeredRules.size() / executionResults.size() * 100);
            assessmentFactors.put("decisionConfidence", decisionResult.getConfidence());

            // 构建评估数据
            Map<String, Object> assessmentData = new HashMap<>();
            assessmentData.put("executionResults", executionResults);
            assessmentData.put("scoreResult", scoreResult);
            assessmentData.put("decisionResult", decisionResult);
            assessmentData.put("assessmentTime", LocalDateTime.now());

            // 完成评估
            assessment.completeAssessment(
                    scoreResult.getRiskLevel(),
                    scoreResult.getTotalScore(),
                    decisionResult.getDecision(),
                    decisionResult.getReason(),
                    triggeredRules,
                    assessmentFactors,
                    assessmentData
            );

        } catch (Exception e) {
            log.error("Failed to complete assessment: {}", assessment.getAssessmentId(), e);
            // 手动设置为默认状态
            assessment.completeAssessment(
                    RiskAssessment.RiskLevel.UNKNOWN,
                    0,
                    RiskAssessment.RiskDecision.MANUAL_REVIEW,
                    "评估完成失败，需要人工审核",
                    new ArrayList<>(),
                    new HashMap<>(),
                    new HashMap<>()
            );
        }
    }

    /**
     * 转换为触发规则
     */
    private RiskAssessment.TriggeredRule convertToTriggeredRule(RuleExecutionResult executionResult) {
        return RiskAssessment.TriggeredRule.builder()
                .ruleId(executionResult.getRuleId())
                .ruleName(executionResult.getRuleName())
                .ruleType(executionResult.getRuleType().name())
                .ruleWeight(executionResult.getWeight())
                .ruleScore(executionResult.getRiskScore())
                .ruleCondition("") // 可以从evaluationData中获取
                .ruleData(executionResult.getEvaluationData())
                .triggeredAt(executionResult.getExecutionTime())
                .build();
    }

    /**
     * 关闭资源
     */
    public void shutdown() {
        executorService.shutdown();
    }

    // 嵌套类定义

    /**
     * 风险评估结果
     */
    @lombok.Data
    @lombok.Builder
    public static class RiskAssessmentResult {
        private String assessmentId;
        private boolean success;
        private RiskAssessment.RiskLevel riskLevel;
        private Integer riskScore;
        private RiskAssessment.RiskDecision decision;
        private String decisionReason;
        private List<RiskAssessment.TriggeredRule> triggeredRules;
        private Map<String, Object> assessmentFactors;
        private Map<String, Object> assessmentData;
        private List<RuleExecutionResult> executionResults;
        private LocalDateTime assessedAt;
        private boolean reassessed;
        private String reassessmentReason;
        private String errorMessage;

        public static RiskAssessmentResult error(String assessmentId, String errorMessage) {
            return RiskAssessmentResult.builder()
                    .assessmentId(assessmentId)
                    .success(false)
                    .errorMessage(errorMessage)
                    .assessedAt(LocalDateTime.now())
                    .build();
        }
    }

    /**
     * 规则执行结果
     */
    @lombok.Data
    @lombok.Builder
    public static class RuleExecutionResult {
        private String ruleId;
        private String ruleName;
        private RiskRule.RiskRuleType ruleType;
        private boolean matched;
        private boolean applicable;
        private Integer riskScore;
        private Integer weight;
        private Map<String, Object> evaluationData;
        private LocalDateTime executionTime;
        private boolean hasError;
        private String errorMessage;

        public static RuleExecutionResult error(String ruleId, String ruleName, String errorMessage) {
            return RuleExecutionResult.builder()
                    .ruleId(ruleId)
                    .ruleName(ruleName)
                    .matched(false)
                    .applicable(false)
                    .riskScore(0)
                    .weight(0)
                    .executionTime(LocalDateTime.now())
                    .hasError(true)
                    .errorMessage(errorMessage)
                    .build();
        }
    }

    /**
     * 风险评分结果
     */
    @lombok.Data
    @lombok.Builder
    public static class RiskScoreResult {
        private Integer totalScore;
        private RiskAssessment.RiskLevel riskLevel;
        private List<String> matchedRules;
        private Map<String, Object> scoreFactors;
        private Double confidence;
    }

    /**
     * 风险决策结果
     */
    @lombok.Data
    @lombok.Builder
    public static class RiskDecisionResult {
        private RiskAssessment.RiskDecision decision;
        private String reason;
        private Double confidence;
        private List<String> recommendedActions;
        private Map<String, Object> decisionFactors;
    }
}