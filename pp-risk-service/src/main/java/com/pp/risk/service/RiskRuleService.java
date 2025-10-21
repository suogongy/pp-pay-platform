/**
 * 风险规则服务
 *
 * 负责风险规则的管理、查询和执行
 */

package com.pp.risk.service;

import com.pp.risk.domain.RiskRule;
import com.pp.risk.domain.RiskAssessment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 风险规则服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RiskRuleService {

    // TODO: 注入规则仓库
    // private final RiskRuleRepository ruleRepository;

    /**
     * 获取适用的规则
     */
    public List<RiskRule> getApplicableRules(String eventType,
                                          RiskAssessment.RiskAssessmentType assessmentType,
                                          RiskAssessment.UserInfo userInfo,
                                          RiskAssessment.DeviceInfo deviceInfo,
                                          RiskAssessment.TransactionInfo transactionInfo) {
        try {
            log.debug("Getting applicable rules for event type: {}, assessment type: {}", 
                    eventType, assessmentType);

            // TODO: 从数据库查询适用的规则
            // 这里返回模拟数据
            List<RiskRule> allRules = getAllActiveRules();
            
            return allRules.stream()
                    .filter(rule -> isRuleApplicable(rule, eventType, assessmentType, userInfo, deviceInfo, transactionInfo))
                    .sorted(Comparator.comparing(RiskRule::getPriority).reversed())
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Failed to get applicable rules", e);
            return new ArrayList<>();
        }
    }

    /**
     * 获取关键规则
     */
    public List<RiskRule> getCriticalRules(String eventType, RiskAssessment.RiskAssessmentType assessmentType) {
        try {
            log.debug("Getting critical rules for event type: {}, assessment type: {}", 
                    eventType, assessmentType);

            // TODO: 从数据库查询关键规则
            List<RiskRule> allRules = getAllActiveRules();
            
            return allRules.stream()
                    .filter(rule -> rule.getPriority() != null && rule.getPriority() >= 8)
                    .filter(rule -> rule.getWeight() != null && rule.getWeight() >= 5)
                    .filter(rule -> isRuleApplicableForEventType(rule, eventType))
                    .filter(rule -> isRuleApplicableForAssessmentType(rule, assessmentType))
                    .sorted(Comparator.comparing(RiskRule::getPriority).reversed())
                    .collect(Collectors.toList());

        } catch (Exception e) {
            log.error("Failed to get critical rules", e);
            return new ArrayList<>();
        }
    }

    /**
     * 获取所有激活的规则
     */
    public List<RiskRule> getAllActiveRules() {
        try {
            // TODO: 从数据库查询所有激活的规则
            // 这里返回模拟数据
            return createMockRules();
            
        } catch (Exception e) {
            log.error("Failed to get all active rules", e);
            return new ArrayList<>();
        }
    }

    /**
     * 根据规则ID获取规则
     */
    public Optional<RiskRule> getRuleById(String ruleId) {
        try {
            // TODO: 从数据库查询规则
            return getAllActiveRules().stream()
                    .filter(rule -> rule.getRuleId().equals(ruleId))
                    .findFirst();
                    
        } catch (Exception e) {
            log.error("Failed to get rule by ID: {}", ruleId, e);
            return Optional.empty();
        }
    }

    /**
     * 根据规则类型获取规则
     */
    public List<RiskRule> getRulesByType(RiskRule.RiskRuleType ruleType) {
        try {
            return getAllActiveRules().stream()
                    .filter(rule -> rule.getRuleType() == ruleType)
                    .collect(Collectors.toList());
                    
        } catch (Exception e) {
            log.error("Failed to get rules by type: {}", ruleType, e);
            return new ArrayList<>();
        }
    }

    /**
     * 根据分类获取规则
     */
    public List<RiskRule> getRulesByCategory(String category) {
        try {
            return getAllActiveRules().stream()
                    .filter(rule -> category.equals(rule.getCategory()))
                    .collect(Collectors.toList());
                    
        } catch (Exception e) {
            log.error("Failed to get rules by category: {}", category, e);
            return new ArrayList<>();
        }
    }

    /**
     * 创建风险规则
     */
    public RiskRule createRule(String ruleName, String description, RiskRule.RiskRuleType ruleType,
                              String category, String condition, Map<String, Object> conditionParams,
                              List<String> applicableEventTypes, Integer priority, Integer weight,
                              Integer riskScore, List<RiskRule.RuleAction> actions, String createdBy) {
        try {
            log.info("Creating risk rule: {}", ruleName);

            RiskRule rule = RiskRule.create(
                    ruleName, description, ruleType, category, condition, conditionParams,
                    applicableEventTypes, priority, weight, riskScore, actions, createdBy
            );

            // TODO: 保存到数据库
            // RiskRule savedRule = ruleRepository.save(rule);

            log.info("Risk rule created successfully: {}", rule.getRuleId());
            return rule;

        } catch (Exception e) {
            log.error("Failed to create risk rule: {}", ruleName, e);
            throw new RuntimeException("创建风险规则失败", e);
        }
    }

    /**
     * 更新风险规则
     */
    public RiskRule updateRule(String ruleId, String ruleName, String description, String condition,
                              Map<String, Object> conditionParams, Integer priority, Integer weight,
                              Integer riskScore, List<RiskRule.RuleAction> actions, String updatedBy) {
        try {
            log.info("Updating risk rule: {}", ruleId);

            RiskRule rule = getRuleById(ruleId)
                    .orElseThrow(() -> new IllegalArgumentException("规则不存在: " + ruleId));

            rule.updateRule(ruleName, description, condition, conditionParams, 
                          priority, weight, riskScore, actions, updatedBy);

            // TODO: 保存到数据库
            // RiskRule updatedRule = ruleRepository.save(rule);

            log.info("Risk rule updated successfully: {}", ruleId);
            return rule;

        } catch (Exception e) {
            log.error("Failed to update risk rule: {}", ruleId, e);
            throw new RuntimeException("更新风险规则失败", e);
        }
    }

    /**
     * 激活规则
     */
    public void activateRule(String ruleId) {
        try {
            log.info("Activating risk rule: {}", ruleId);

            RiskRule rule = getRuleById(ruleId)
                    .orElseThrow(() -> new IllegalArgumentException("规则不存在: " + ruleId));

            rule.activate();

            // TODO: 保存到数据库
            // ruleRepository.save(rule);

            log.info("Risk rule activated successfully: {}", ruleId);

        } catch (Exception e) {
            log.error("Failed to activate risk rule: {}", ruleId, e);
            throw new RuntimeException("激活风险规则失败", e);
        }
    }

    /**
     * 停用规则
     */
    public void deactivateRule(String ruleId) {
        try {
            log.info("Deactivating risk rule: {}", ruleId);

            RiskRule rule = getRuleById(ruleId)
                    .orElseThrow(() -> new IllegalArgumentException("规则不存在: " + ruleId));

            rule.deactivate();

            // TODO: 保存到数据库
            // ruleRepository.save(rule);

            log.info("Risk rule deactivated successfully: {}", ruleId);

        } catch (Exception e) {
            log.error("Failed to deactivate risk rule: {}", ruleId, e);
            throw new RuntimeException("停用风险规则失败", e);
        }
    }

    /**
     * 创建规则新版本
     */
    public RiskRule createRuleVersion(String ruleId, String newVersion, String updatedBy) {
        try {
            log.info("Creating new version for rule: {}, version: {}", ruleId, newVersion);

            RiskRule existingRule = getRuleById(ruleId)
                    .orElseThrow(() -> new IllegalArgumentException("规则不存在: " + ruleId));

            RiskRule newRule = existingRule.createNewVersion(newVersion, updatedBy);

            // TODO: 保存到数据库
            // RiskRule savedRule = ruleRepository.save(newRule);

            log.info("New rule version created successfully: {}", newRule.getRuleId());
            return newRule;

        } catch (Exception e) {
            log.error("Failed to create new version for rule: {}", ruleId, e);
            throw new RuntimeException("创建规则新版本失败", e);
        }
    }

    /**
     * 获取规则统计信息
     */
    public Map<String, Object> getRuleStatistics() {
        try {
            List<RiskRule> allRules = getAllActiveRules();
            
            Map<String, Object> statistics = new HashMap<>();
            statistics.put("totalRules", allRules.size());
            
            // 按类型统计
            Map<String, Long> typeStats = allRules.stream()
                    .collect(Collectors.groupingBy(
                            rule -> rule.getRuleType().name(),
                            Collectors.counting()
                    ));
            statistics.put("rulesByType", typeStats);
            
            // 按分类统计
            Map<String, Long> categoryStats = allRules.stream()
                    .collect(Collectors.groupingBy(
                            rule -> rule.getCategory() != null ? rule.getCategory() : "UNKNOWN",
                            Collectors.counting()
                    ));
            statistics.put("rulesByCategory", categoryStats);
            
            // 按优先级统计
            Map<String, Long> priorityStats = allRules.stream()
                    .collect(Collectors.groupingBy(
                            rule -> rule.getPriority() != null ? rule.getPriority().toString() : "0",
                            Collectors.counting()
                    ));
            statistics.put("rulesByPriority", priorityStats);
            
            // 平均权重和评分
            OptionalDouble avgWeight = allRules.stream()
                    .filter(rule -> rule.getWeight() != null)
                    .mapToInt(RiskRule::getWeight)
                    .average();
            statistics.put("averageWeight", avgWeight.orElse(0.0));
            
            OptionalDouble avgScore = allRules.stream()
                    .filter(rule -> rule.getRiskScore() != null)
                    .mapToInt(RiskRule::getRiskScore)
                    .average();
            statistics.put("averageRiskScore", avgScore.orElse(0.0));
            
            return statistics;
            
        } catch (Exception e) {
            log.error("Failed to get rule statistics", e);
            return new HashMap<>();
        }
    }

    /**
     * 批量操作规则
     */
    public Map<String, Boolean> batchUpdateRules(List<String> ruleIds, String operation, String updatedBy) {
        Map<String, Boolean> results = new HashMap<>();
        
        for (String ruleId : ruleIds) {
            try {
                switch (operation.toUpperCase()) {
                    case "ACTIVATE":
                        activateRule(ruleId);
                        results.put(ruleId, true);
                        break;
                    case "DEACTIVATE":
                        deactivateRule(ruleId);
                        results.put(ruleId, true);
                        break;
                    default:
                        results.put(ruleId, false);
                        log.warn("Unknown batch operation: {}", operation);
                }
            } catch (Exception e) {
                log.error("Batch operation failed for rule: {}, operation: {}", ruleId, operation, e);
                results.put(ruleId, false);
            }
        }
        
        return results;
    }

    // 私有辅助方法

    /**
     * 判断规则是否适用
     */
    private boolean isRuleApplicable(RiskRule rule, String eventType,
                                    RiskAssessment.RiskAssessmentType assessmentType,
                                    RiskAssessment.UserInfo userInfo,
                                    RiskAssessment.DeviceInfo deviceInfo,
                                    RiskAssessment.TransactionInfo transactionInfo) {
        return rule.isActive() &&
               isRuleApplicableForEventType(rule, eventType) &&
               isRuleApplicableForAssessmentType(rule, assessmentType) &&
               isRuleApplicableForContext(rule, userInfo, deviceInfo, transactionInfo);
    }

    /**
     * 判断规则是否适用于事件类型
     */
    private boolean isRuleApplicableForEventType(RiskRule rule, String eventType) {
        return rule.getApplicableEventTypes() == null ||
               rule.getApplicableEventTypes().isEmpty() ||
               rule.getApplicableEventTypes().contains(eventType);
    }

    /**
     * 判断规则是否适用于评估类型
     */
    private boolean isRuleApplicableForAssessmentType(RiskRule rule, RiskAssessment.RiskAssessmentType assessmentType) {
        // TODO: 根据规则配置和评估类型判断适用性
        return true;
    }

    /**
     * 判断规则是否适用于当前上下文
     */
    private boolean isRuleApplicableForContext(RiskRule rule,
                                              RiskAssessment.UserInfo userInfo,
                                              RiskAssessment.DeviceInfo deviceInfo,
                                              RiskAssessment.TransactionInfo transactionInfo) {
        // TODO: 根据规则配置和上下文信息判断适用性
        return true;
    }

    /**
     * 创建模拟规则（用于测试）
     */
    private List<RiskRule> createMockRules() {
        List<RiskRule> rules = new ArrayList<>();

        // 金额阈值规则
        rules.add(RiskRule.builder()
                .ruleId("RULE_001")
                .ruleName("大额交易检测")
                .description("检测超过阈值的交易金额")
                .ruleType(RiskRule.RiskRuleType.AMOUNT_THRESHOLD)
                .category("TRANSACTION")
                .status(RiskRule.RiskRuleStatus.ACTIVE)
                .priority(5)
                .weight(3)
                .riskScore(15)
                .condition("amount > threshold")
                .conditionParams(Map.of("threshold", 10000))
                .applicableEventTypes(Arrays.asList("PAYMENT_TRANSACTION"))
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .build());

        // 频率检查规则
        rules.add(RiskRule.builder()
                .ruleId("RULE_002")
                .ruleName("高频交易检测")
                .description("检测短时间内的大量交易")
                .ruleType(RiskRule.RiskRuleType.FREQUENCY_CHECK)
                .category("BEHAVIOR")
                .status(RiskRule.RiskRuleStatus.ACTIVE)
                .priority(7)
                .weight(5)
                .riskScore(20)
                .condition("frequency > maxFrequency")
                .conditionParams(Map.of("maxFrequency", 10, "timeWindow", "1h"))
                .applicableEventTypes(Arrays.asList("PAYMENT_TRANSACTION"))
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .build());

        // 地理位置检查规则
        rules.add(RiskRule.builder()
                .ruleId("RULE_003")
                .ruleName("异常地理位置检测")
                .description("检测来自高风险地区的交易")
                .ruleType(RiskRule.RiskRuleType.LOCATION_CHECK)
                .category("LOCATION")
                .status(RiskRule.RiskRuleStatus.ACTIVE)
                .priority(6)
                .weight(4)
                .riskScore(18)
                .condition("location in riskLocations")
                .conditionParams(Map.of("riskLocations", Arrays.asList("XX", "YY")))
                .applicableEventTypes(Arrays.asList("PAYMENT_TRANSACTION", "LOGIN_ATTEMPT"))
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .build());

        // 设备检查规则
        rules.add(RiskRule.builder()
                .ruleId("RULE_004")
                .ruleName("异常设备检测")
                .description("检测使用代理、VPN或Tor网络的设备")
                .ruleType(RiskRule.RiskRuleType.DEVICE_CHECK)
                .category("DEVICE")
                .status(RiskRule.RiskRuleStatus.ACTIVE)
                .priority(8)
                .weight(6)
                .riskScore(25)
                .condition("isProxy || isVpn || isTor")
                .conditionParams(Map.of())
                .applicableEventTypes(Arrays.asList("PAYMENT_TRANSACTION", "LOGIN_ATTEMPT", "USER_REGISTRATION"))
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .build());

        // 黑名单检查规则
        rules.add(RiskRule.builder()
                .ruleId("RULE_005")
                .ruleName("黑名单检测")
                .description("检测用户、设备或IP是否在黑名单中")
                .ruleType(RiskRule.RiskRuleType.BLACKLIST_CHECK)
                .category("SECURITY")
                .status(RiskRule.RiskRuleStatus.ACTIVE)
                .priority(10)
                .weight(10)
                .riskScore(50)
                .condition("isBlacklisted")
                .conditionParams(Map.of())
                .applicableEventTypes(Arrays.asList("PAYMENT_TRANSACTION", "LOGIN_ATTEMPT", "USER_REGISTRATION", "MERCHANT_ONBOARDING"))
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .build());

        // 时间模式规则
        rules.add(RiskRule.builder()
                .ruleId("RULE_006")
                .ruleName("异常时间检测")
                .description("检测在异常时间段的交易")
                .ruleType(RiskRule.RiskRuleType.TIME_PATTERN)
                .category("TEMPORAL")
                .status(RiskRule.RiskRuleStatus.ACTIVE)
                .priority(4)
                .weight(2)
                .riskScore(12)
                .condition("hour in abnormalHours")
                .conditionParams(Map.of("abnormalHours", Arrays.asList(2, 3, 4, 5)))
                .applicableEventTypes(Arrays.asList("PAYMENT_TRANSACTION"))
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .build());

        // 行为模式规则
        rules.add(RiskRule.builder()
                .ruleId("RULE_007")
                .ruleName("异常行为模式检测")
                .description("检测用户的异常行为模式")
                .ruleType(RiskRule.RiskRuleType.BEHAVIOR_PATTERN)
                .category("BEHAVIOR")
                .status(RiskRule.RiskRuleStatus.ACTIVE)
                .priority(9)
                .weight(8)
                .riskScore(30)
                .condition("behaviorScore < threshold")
                .conditionParams(Map.of("threshold", 0.3))
                .applicableEventTypes(Arrays.asList("PAYMENT_TRANSACTION", "LOGIN_ATTEMPT"))
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .build());

        return rules;
    }

    /**
     * 验证规则配置
     */
    public boolean validateRuleConfig(RiskRule rule) {
        if (rule == null) {
            return false;
        }

        // 基础字段验证
        if (rule.getRuleName() == null || rule.getRuleName().trim().isEmpty()) {
            return false;
        }

        if (rule.getRuleType() == null) {
            return false;
        }

        if (rule.getCondition() == null || rule.getCondition().trim().isEmpty()) {
            return false;
        }

        // 评分验证
        if (rule.getRiskScore() == null || rule.getRiskScore() < 0 || rule.getRiskScore() > 100) {
            return false;
        }

        // 权重验证
        if (rule.getWeight() == null || rule.getWeight() < 1 || rule.getWeight() > 10) {
            return false;
        }

        // 优先级验证
        if (rule.getPriority() == null || rule.getPriority() < 1 || rule.getPriority() > 10) {
            return false;
        }

        return true;
    }

    /**
     * 导入规则配置
     */
    public Map<String, Object> importRules(List<Map<String, Object>> ruleConfigs, String createdBy) {
        Map<String, Object> importResult = new HashMap<>();
        int successCount = 0;
        int failureCount = 0;
        List<String> errors = new ArrayList<>();

        for (Map<String, Object> config : ruleConfigs) {
            try {
                // 解析配置
                String ruleName = (String) config.get("ruleName");
                String description = (String) config.get("description");
                String ruleTypeStr = (String) config.get("ruleType");
                String category = (String) config.get("category");
                String condition = (String) config.get("condition");
                @SuppressWarnings("unchecked")
                Map<String, Object> conditionParams = (Map<String, Object>) config.get("conditionParams");
                @SuppressWarnings("unchecked")
                List<String> applicableEventTypes = (List<String>) config.get("applicableEventTypes");
                Integer priority = (Integer) config.get("priority");
                Integer weight = (Integer) config.get("weight");
                Integer riskScore = (Integer) config.get("riskScore");

                RiskRule.RiskRuleType ruleType = RiskRule.RiskRuleType.valueOf(ruleTypeStr);

                // 创建规则
                RiskRule rule = createRule(
                        ruleName, description, ruleType, category, condition, conditionParams,
                        applicableEventTypes, priority, weight, riskScore, new ArrayList<>(), createdBy
                );

                successCount++;
                log.info("Rule imported successfully: {}", rule.getRuleId());

            } catch (Exception e) {
                failureCount++;
                String errorMsg = "导入规则失败: " + e.getMessage();
                errors.add(errorMsg);
                log.error(errorMsg, e);
            }
        }

        importResult.put("total", ruleConfigs.size());
        importResult.put("success", successCount);
        importResult.put("failure", failureCount);
        importResult.put("errors", errors);

        return importResult;
    }

    /**
     * 导出规则配置
     */
    public List<Map<String, Object>> exportRules(List<String> ruleIds) {
        List<Map<String, Object>> exportedRules = new ArrayList<>();

        for (String ruleId : ruleIds) {
            try {
                Optional<RiskRule> ruleOpt = getRuleById(ruleId);
                if (ruleOpt.isPresent()) {
                    RiskRule rule = ruleOpt.get();
                    Map<String, Object> config = new HashMap<>();
                    
                    config.put("ruleId", rule.getRuleId());
                    config.put("ruleName", rule.getRuleName());
                    config.put("description", rule.getDescription());
                    config.put("ruleType", rule.getRuleType().name());
                    config.put("category", rule.getCategory());
                    config.put("condition", rule.getCondition());
                    config.put("conditionParams", rule.getConditionParams());
                    config.put("applicableEventTypes", rule.getApplicableEventTypes());
                    config.put("priority", rule.getPriority());
                    config.put("weight", rule.getWeight());
                    config.put("riskScore", rule.getRiskScore());
                    config.put("status", rule.getStatus().name());
                    config.put("enabled", rule.getEnabled());
                    config.put("createdAt", rule.getCreatedAt());
                    config.put("updatedAt", rule.getUpdatedAt());
                    
                    exportedRules.add(config);
                }
            } catch (Exception e) {
                log.error("Failed to export rule: {}", ruleId, e);
            }
        }

        return exportedRules;
    }
}