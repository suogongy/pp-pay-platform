package com.pp.risk.service.impl;

import com.pp.risk.domain.*;
import com.pp.risk.repository.RiskRuleRepository;
import com.pp.risk.service.RiskEngineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 风险引擎服务实现
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RiskEngineServiceImpl implements RiskEngineService {

    private final RiskRuleRepository riskRuleRepository;

    /**
     * 评估风险
     */
    @Override
    public RiskEngineResult evaluate(RiskContext context) {
        log.info("开始风险评估引擎: transactionId={}", context.getTransactionId());

        long startTime = System.currentTimeMillis();
        String executionId = "ENGINE-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);

        try {
            // 获取适用的规则
            List<RiskRule> applicableRules = getApplicableRules(context);

            // 执行规则
            List<RiskRuleResult> ruleResults = executeRules(context, applicableRules);

            // 计算风险分数
            Integer riskScore = calculateRiskScore(ruleResults);

            // 检测风险因素
            List<RiskFactor> riskFactors = detectRiskFactors(context, ruleResults);

            // 生成建议
            List<String> recommendations = generateRecommendations(context, ruleResults, riskFactors);

            // 构建执行详情
            Map<String, Object> executionDetails = buildExecutionDetails(applicableRules, ruleResults, riskFactors);

            long executionDuration = System.currentTimeMillis() - startTime;

            RiskEngineResult result = new RiskEngineResultImpl(
                    executionId,
                    riskScore,
                    ruleResults,
                    riskFactors,
                    recommendations,
                    executionDetails,
                    LocalDateTime.now(),
                    executionDuration
            );

            log.info("风险评估引擎完成: executionId={}, riskScore={}, ruleCount={}, duration={}ms",
                    executionId, riskScore, ruleResults.size(), executionDuration);

            return result;

        } catch (Exception e) {
            log.error("风险评估引擎失败: executionId={}", executionId, e);
            throw e;
        }
    }

    /**
     * 执行规则
     */
    @Override
    public List<RiskRuleResult> executeRules(RiskContext context, List<RiskRule> rules) {
        log.debug("执行风险规则: ruleCount={}", rules.size());

        return rules.stream()
                .map(rule -> executeRule(rule, context))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 计算风险分数
     */
    @Override
    public Integer calculateRiskScore(List<RiskRuleResult> ruleResults) {
        if (ruleResults.isEmpty()) {
            return 0;
        }

        // 简单的分数累加，实际可以使用更复杂的算法
        return ruleResults.stream()
                .filter(RiskRuleResult::isMatched)
                .mapToInt(RiskRuleResult::getRiskScore)
                .sum();
    }

    /**
     * 检测风险因素
     */
    @Override
    public List<RiskFactor> detectRiskFactors(RiskContext context, List<RiskRuleResult> ruleResults) {
        List<RiskFactor> riskFactors = new ArrayList<>();

        // 从规则结果中提取风险因素
        for (RiskRuleResult ruleResult : ruleResults) {
            if (ruleResult.isMatched()) {
                RiskFactor riskFactor = extractRiskFactor(ruleResult, context);
                if (riskFactor != null) {
                    riskFactors.add(riskFactor);
                }
            }
        }

        // 检测上下文中的风险因素
        detectContextualRiskFactors(context, riskFactors);

        return riskFactors;
    }

    /**
     * 生成建议
     */
    @Override
    public List<String> generateRecommendations(RiskContext context, List<RiskRuleResult> ruleResults, List<RiskFactor> riskFactors) {
        List<String> recommendations = new ArrayList<>();

        // 基于规则结果生成建议
        for (RiskRuleResult ruleResult : ruleResults) {
            if (ruleResult.isMatched()) {
                String recommendation = generateRuleBasedRecommendation(ruleResult, context);
                if (recommendation != null) {
                    recommendations.add(recommendation);
                }
            }
        }

        // 基于风险因素生成建议
        for (RiskFactor riskFactor : riskFactors) {
            String recommendation = generateFactorBasedRecommendation(riskFactor, context);
            if (recommendation != null) {
                recommendations.add(recommendation);
            }
        }

        // 去重并排序
        return recommendations.stream()
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * 获取适用的规则
     */
    @Override
    public List<RiskRule> getApplicableRules(RiskContext context) {
        // 获取所有激活的规则
        List<RiskRule> allActiveRules = riskRuleRepository.findByStatus(RiskRule.RuleStatus.ACTIVE);

        // 过滤适用的规则
        return allActiveRules.stream()
                .filter(rule -> isRuleApplicable(rule, context))
                .sorted(Comparator.comparing(rule -> rule.getConfiguration() != null ? 
                        rule.getConfiguration().getPriority() : 0))
                .collect(Collectors.toList());
    }

    /**
     * 验证规则配置
     */
    @Override
    public boolean validateRuleConfiguration(RiskRule rule) {
        try {
            // 检查基本字段
            if (rule.getRuleName() == null || rule.getRuleName().trim().isEmpty()) {
                return false;
            }

            if (rule.getRuleCode() == null || rule.getRuleCode().trim().isEmpty()) {
                return false;
            }

            if (rule.getRiskAction() == null) {
                return false;
            }

            if (rule.getRiskScore() == null || rule.getRiskScore() < 0) {
                return false;
            }

            // 检查触发条件
            if (rule.getTriggerCondition() != null && 
                rule.getTriggerCondition().getConditions() != null &&
                rule.getTriggerCondition().getConditions().isEmpty()) {
                return false;
            }

            return true;

        } catch (Exception e) {
            log.error("验证规则配置失败: ruleId={}", rule.getRuleId(), e);
            return false;
        }
    }

    /**
     * 获取规则执行统计
     */
    @Override
    public Map<String, Object> getRuleExecutionStatistics(String ruleId, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("获取规则执行统计: ruleId={}, startTime={}, endTime={}", ruleId, startTime, endTime);

        // 这里应该从数据库或缓存中获取统计数据
        // 暂时返回模拟数据
        Map<String, Object> statistics = new HashMap<>();
        statistics.put("ruleId", ruleId);
        statistics.put("executionCount", 1000);
        statistics.put("matchedCount", 150);
        statistics.put("matchRate", 0.15);
        statistics.put("averageRiskScore", 25);
        statistics.put("startTime", startTime);
        statistics.put("endTime", endTime);

        return statistics;
    }

    // ========== 私有方法 ==========

    /**
     * 执行单个规则
     */
    private RiskRuleResult executeRule(RiskRule rule, RiskContext context) {
        try {
            // 检查规则是否匹配
            if (!rule.matches(context)) {
                return RiskRuleResultImpl.notMatched(rule.getRuleId(), rule.getRuleName());
            }

            // 执行规则
            com.pp.risk.domain.RiskRuleResult result = rule.execute(context);

            // 转换为接口结果
            Map<String, Object> executionDetails = new HashMap<>();
            executionDetails.put("ruleType", rule.getRuleType());
            executionDetails.put("riskType", rule.getRiskType());
            executionDetails.put("riskAction", rule.getRiskAction());
            if (result.getDetails() != null) {
                executionDetails.putAll(result.getDetails());
            }

            return new RiskRuleResultImpl(
                    rule.getRuleId(),
                    rule.getRuleName(),
                    result.isMatched(),
                    result.getRiskScore(),
                    result.getMessage(),
                    executionDetails,
                    result.getExecutionTime()
            );

        } catch (Exception e) {
            log.error("执行规则失败: ruleId={}", rule.getRuleId(), e);
            return null;
        }
    }

    /**
     * 检查规则是否适用
     */
    private boolean isRuleApplicable(RiskRule rule, RiskContext context) {
        // 检查商户范围
        if (rule.getMetadata() != null) {
            // 可以根据规则元数据检查适用性
        }

        // 检查时间窗口
        if (rule.getConfiguration() != null && rule.getConfiguration().getCoolingPeriodMillis() != null) {
            // 检查冷却期
        }

        return true;
    }

    /**
     * 提取风险因素
     */
    private RiskFactor extractRiskFactor(RiskRuleResult ruleResult, RiskContext context) {
        try {
            RiskFactor.RiskType riskType = convertToRiskType(ruleResult);
            if (riskType == null) {
                return null;
            }

            Integer severity = calculateFactorSeverity(ruleResult);
            String description = generateFactorDescription(ruleResult, context);
            Map<String, Object> details = buildFactorDetails(ruleResult, context);

            return new RiskFactor(
                    "FACTOR-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000),
                    riskType,
                    severity,
                    description,
                    details,
                    LocalDateTime.now()
            );

        } catch (Exception e) {
            log.error("提取风险因素失败: ruleId={}", ruleResult.getRuleId(), e);
            return null;
        }
    }

    /**
     * 检测上下文风险因素
     */
    private void detectContextualRiskFactors(RiskContext context, List<RiskFactor> riskFactors) {
        // 检测异常交易金额
        detectAbnormalAmountRisk(context, riskFactors);

        // 检测异常地理位置
        detectAbnormalLocationRisk(context, riskFactors);

        // 检测异常设备
        detectAbnormalDeviceRisk(context, riskFactors);

        // 检测异常时间
        detectAbnormalTimeRisk(context, riskFactors);
    }

    /**
     * 检测异常金额风险
     */
    private void detectAbnormalAmountRisk(RiskContext context, List<RiskFactor> riskFactors) {
        if (context.getTransactionAmount() != null) {
            BigDecimal amount = context.getTransactionAmount();
            
            // 简单的金额阈值检查
            if (amount.compareTo(BigDecimal.valueOf(10000)) > 0) {
                riskFactors.add(new RiskFactor(
                        "FACTOR-AMOUNT-HIGH-" + System.currentTimeMillis(),
                        RiskFactor.RiskType.FRAUD,
                        3,
                        "交易金额过高: " + amount,
                        Map.of("amount", amount, "threshold", 10000),
                        LocalDateTime.now()
                ));
            }
        }
    }

    /**
     * 检测异常位置风险
     */
    private void detectAbnormalLocationRisk(RiskContext context, List<RiskFactor> riskFactors) {
        if (context.getLocation() != null) {
            String location = context.getLocation();
            
            // 检查高风险地区
            List<String> highRiskLocations = List.of("XX", "YY", "ZZ");
            if (highRiskLocations.contains(location)) {
                riskFactors.add(new RiskFactor(
                        "FACTOR-LOCATION-RISK-" + System.currentTimeMillis(),
                        RiskFactor.RiskType.FRAUD,
                        4,
                        "高风险地区交易: " + location,
                        Map.of("location", location, "riskLevel", "HIGH"),
                        LocalDateTime.now()
                ));
            }
        }
    }

    /**
     * 检测异常设备风险
     */
    private void detectAbnormalDeviceRisk(RiskContext context, List<RiskFactor> riskFactors) {
        if (context.getDeviceId() != null) {
            String deviceId = context.getDeviceId();
            
            // 检查新设备
            if (isNewDevice(deviceId)) {
                riskFactors.add(new RiskFactor(
                        "FACTOR-DEVICE-NEW-" + System.currentTimeMillis(),
                        RiskFactor.RiskType.ACCOUNT_TAKEOVER,
                        2,
                        "新设备交易: " + deviceId,
                        Map.of("deviceId", deviceId, "deviceType", "NEW"),
                        LocalDateTime.now()
                ));
            }
        }
    }

    /**
     * 检测异常时间风险
     */
    private void detectAbnormalTimeRisk(RiskContext context, List<RiskFactor> riskFactors) {
        LocalDateTime now = LocalDateTime.now();
        int hour = now.getHour();
        
        // 检查异常交易时间（凌晨2-5点）
        if (hour >= 2 && hour <= 5) {
            riskFactors.add(new RiskFactor(
                    "FACTOR-TIME-UNUSUAL-" + System.currentTimeMillis(),
                    RiskFactor.RiskType.FRAUD,
                    2,
                    "异常交易时间: " + hour + "点",
                    Map.of("hour", hour, "timeRange", "LATE_NIGHT"),
                    LocalDateTime.now()
            ));
        }
    }

    /**
     * 检查是否为新设备
     */
    private boolean isNewDevice(String deviceId) {
        // 这里应该查询数据库检查设备历史
        // 暂时返回false
        return false;
    }

    /**
     * 转换为风险类型
     */
    private RiskFactor.RiskType convertToRiskType(RiskRuleResult ruleResult) {
        // 根据规则执行详情推断风险类型
        Map<String, Object> details = ruleResult.getExecutionDetails();
        if (details != null && details.containsKey("riskType")) {
            Object riskTypeObj = details.get("riskType");
            if (riskTypeObj instanceof com.pp.risk.domain.RiskRule.RiskType) {
                return convertRuleTypeToFactorType((com.pp.risk.domain.RiskRule.RiskType) riskTypeObj);
            }
        }
        return RiskFactor.RiskType.UNKNOWN;
    }

    /**
     * 转换规则类型到因素类型
     */
    private RiskFactor.RiskType convertRuleTypeToFactorType(com.pp.risk.domain.RiskRule.RiskType ruleType) {
        return switch (ruleType) {
            case TRANSACTION_AMOUNT -> RiskFactor.RiskType.FRAUD;
            case TRANSACTION_FREQUENCY -> RiskFactor.RiskType.FRAUD;
            case LOCATION_RISK -> RiskFactor.RiskType.FRAUD;
            case DEVICE_RISK -> RiskFactor.RiskType.ACCOUNT_TAKEOVER;
            case USER_BEHAVIOR -> RiskFactor.RiskType.ACCOUNT_TAKEOVER;
            case BLACKLIST -> RiskFactor.RiskType.FRAUD;
            case VELOCITY_CHECK -> RiskFactor.RiskType.FRAUD;
            default -> RiskFactor.RiskType.UNKNOWN;
        };
    }

    /**
     * 计算因素严重程度
     */
    private Integer calculateFactorSeverity(RiskRuleResult ruleResult) {
        int riskScore = ruleResult.getRiskScore();
        
        if (riskScore >= 80) return 5;
        if (riskScore >= 60) return 4;
        if (riskScore >= 40) return 3;
        if (riskScore >= 20) return 2;
        return 1;
    }

    /**
     * 生成因素描述
     */
    private String generateFactorDescription(RiskRuleResult ruleResult, RiskContext context) {
        return ruleResult.getMessage();
    }

    /**
     * 构建因素详情
     */
    private Map<String, Object> buildFactorDetails(RiskRuleResult ruleResult, RiskContext context) {
        Map<String, Object> details = new HashMap<>();
        details.put("ruleId", ruleResult.getRuleId());
        details.put("ruleName", ruleResult.getRuleName());
        details.put("riskScore", ruleResult.getRiskScore());
        details.put("executionTime", ruleResult.getExecutionTime());
        return details;
    }

    /**
     * 生成基于规则的建议
     */
    private String generateRuleBasedRecommendation(RiskRuleResult ruleResult, RiskContext context) {
        if (ruleResult.getRiskScore() >= 60) {
            return "建议人工审核交易：" + ruleResult.getRuleName();
        }
        return null;
    }

    /**
     * 生成基于因素的建议
     */
    private String generateFactorBasedRecommendation(RiskFactor riskFactor, RiskContext context) {
        return switch (riskFactor.getRiskType()) {
            case FRAUD -> "建议加强身份验证和交易监控";
            case ACCOUNT_TAKEOVER -> "建议立即通知用户进行账户安全验证";
            case MONEY_LAUNDERING -> "建议上报合规部门进行反洗钱审查";
            case CARD_THEFT -> "建议联系卡片持卡人确认交易真实性";
            default -> "建议关注此交易的异常情况";
        };
    }

    /**
     * 构建执行详情
     */
    private Map<String, Object> buildExecutionDetails(List<RiskRule> applicableRules, 
                                                     List<RiskRuleResult> ruleResults,
                                                     List<RiskFactor> riskFactors) {
        Map<String, Object> details = new HashMap<>();
        details.put("totalRules", applicableRules.size());
        details.put("executedRules", ruleResults.size());
        details.put("matchedRules", (int) ruleResults.stream().filter(RiskRuleResult::isMatched).count());
        details.put("riskFactorsCount", riskFactors.size());
        details.put("ruleTypes", applicableRules.stream()
                .map(RiskRule::getRuleType)
                .collect(Collectors.groupingBy(r -> r, Collectors.counting())));
        return details;
    }

    // ========== 内部类实现 ==========

    /**
     * 风险引擎结果实现
     */
    record RiskEngineResultImpl(
            String engineExecutionId,
            Integer riskScore,
            List<RiskRuleResult> ruleResults,
            List<RiskFactor> riskFactors,
            List<String> recommendations,
            Map<String, Object> executionDetails,
            LocalDateTime executionTime,
            Long executionDuration
    ) implements RiskEngineResult {}

    /**
     * 规则执行结果实现
     */
    record RiskRuleResultImpl(
            String ruleId,
            String ruleName,
            boolean matched,
            Integer riskScore,
            String message,
            Map<String, Object> executionDetails,
            LocalDateTime executionTime
    ) implements RiskRuleResult {

        static RiskRuleResultImpl notMatched(String ruleId, String ruleName) {
            return new RiskRuleResultImpl(
                    ruleId,
                    ruleName,
                    false,
                    0,
                    "规则不匹配",
                    Map.of(),
                    LocalDateTime.now()
            );
        }
    }
}