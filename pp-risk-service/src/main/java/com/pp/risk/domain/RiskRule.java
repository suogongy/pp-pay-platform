/**
 * 风险规则实体
 *
 * 定义风险评估的业务规则，包括规则条件、权重、评分等
 */

package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 风险规则实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskRule {

    /**
     * 规则ID
     */
    @Id
    private String ruleId;

    /**
     * 规则名称
     */
    private String ruleName;

    /**
     * 规则描述
     */
    private String description;

    /**
     * 规则类型
     */
    private RiskRuleType ruleType;

    /**
     * 规则分类
     */
    private String category;

    /**
     * 规则状态
     */
    private RiskRuleStatus status;

    /**
     * 规则优先级
     */
    private Integer priority;

    /**
     * 规则权重
     */
    private Integer weight;

    /**
     * 风险评分
     */
    private Integer riskScore;

    /**
     * 规则条件表达式
     */
    private String condition;

    /**
     * 规则条件参数
     */
    private Map<String, Object> conditionParams;

    /**
     * 适用的事件类型
     */
    private List<String> applicableEventTypes;

    /**
     * 适用的时间范围
     */
    private TimeRange timeRange;

    /**
     * 规则动作
     */
    private List<RuleAction> actions;

    /**
     * 规则配置
     */
    private Map<String, Object> configuration;

    /**
     * 统计信息
     */
    private RuleStatistics statistics;

    /**
     * 创建者
     */
    private String createdBy;

    /**
     * 更新者
     */
    private String updatedBy;

    /**
     * 版本号
     */
    private String version;

    /**
     * 标签
     */
    private List<String> tags;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 生效时间
     */
    private LocalDateTime effectiveFrom;

    /**
     * 失效时间
     */
    private LocalDateTime effectiveTo;

    /**
     * 是否启用
     */
    private Boolean enabled;

    /**
     * 创建风险规则
     */
    public static RiskRule create(String ruleName, String description, RiskRuleType ruleType,
                                 String category, String condition, Map<String, Object> conditionParams,
                                 List<String> applicableEventTypes, Integer priority, Integer weight,
                                 Integer riskScore, List<RuleAction> actions, String createdBy) {
        RiskRule rule = RiskRule.builder()
                .ruleId(UUID.randomUUID().toString())
                .ruleName(ruleName)
                .description(description)
                .ruleType(ruleType)
                .category(category)
                .status(RiskRuleStatus.DRAFT)
                .priority(priority != null ? priority : 1)
                .weight(weight != null ? weight : 1)
                .riskScore(riskScore != null ? riskScore : 10)
                .condition(condition)
                .conditionParams(conditionParams != null ? new HashMap<>(conditionParams) : new HashMap<>())
                .applicableEventTypes(applicableEventTypes != null ? new ArrayList<>(applicableEventTypes) : new ArrayList<>())
                .actions(actions != null ? new ArrayList<>(actions) : new ArrayList<>())
                .configuration(new HashMap<>())
                .statistics(new RuleStatistics())
                .createdBy(createdBy)
                .version("1.0")
                .tags(new ArrayList<>())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .effectiveFrom(LocalDateTime.now())
                .enabled(true)
                .build();

        return rule;
    }

    /**
     * 验证规则条件
     */
    public RuleEvaluationResult evaluate(RiskAssessment assessment) {
        try {
            if (!enabled || !isActive()) {
                return RuleEvaluationResult.notApplicable("规则未启用或已过期");
            }

            if (!isApplicableToEventType(assessment.getEventType())) {
                return RuleEvaluationResult.notApplicable("规则不适用于此事件类型");
            }

            if (!isInTimeRange()) {
                return RuleEvaluationResult.notApplicable("不在规则生效时间范围内");
            }

            // 解析并执行条件表达式
            boolean conditionMet = evaluateCondition(assessment);

            if (conditionMet) {
                return RuleEvaluationResult.matched(riskScore, weight, buildEvaluationData(assessment));
            } else {
                return RuleEvaluationResult.notMatched();
            }

        } catch (Exception e) {
            return RuleEvaluationResult.error("规则执行失败: " + e.getMessage());
        }
    }

    /**
     * 激活规则
     */
    public void activate() {
        if (status != RiskRuleStatus.DRAFT) {
            throw new IllegalStateException("只能激活草稿状态的规则");
        }

        this.status = RiskRuleStatus.ACTIVE;
        this.enabled = true;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 停用规则
     */
    public void deactivate() {
        if (status == RiskRuleStatus.DRAFT) {
            throw new IllegalStateException("草稿状态的规则无需停用");
        }

        this.status = RiskRuleStatus.INACTIVE;
        this.enabled = false;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新规则
     */
    public void updateRule(String ruleName, String description, String condition,
                           Map<String, Object> conditionParams, Integer priority, Integer weight,
                           Integer riskScore, List<RuleAction> actions, String updatedBy) {
        if (status == RiskRuleStatus.ACTIVE) {
            throw new IllegalStateException("无法更新已激活的规则");
        }

        this.ruleName = ruleName;
        this.description = description;
        this.condition = condition;
        this.conditionParams = conditionParams != null ? new HashMap<>(conditionParams) : new HashMap<>();
        this.priority = priority;
        this.weight = weight;
        this.riskScore = riskScore;
        this.actions = actions != null ? new ArrayList<>(actions) : new ArrayList<>();
        this.updatedBy = updatedBy;
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 创建新版本
     */
    public RiskRule createNewVersion(String newVersion, String updatedBy) {
        RiskRule newRule = RiskRule.builder()
                .ruleId(UUID.randomUUID().toString())
                .ruleName(this.ruleName)
                .description(this.description)
                .ruleType(this.ruleType)
                .category(this.category)
                .status(RiskRuleStatus.DRAFT)
                .priority(this.priority)
                .weight(this.weight)
                .riskScore(this.riskScore)
                .condition(this.condition)
                .conditionParams(new HashMap<>(this.conditionParams))
                .applicableEventTypes(new ArrayList<>(this.applicableEventTypes))
                .actions(new ArrayList<>(this.actions))
                .configuration(new HashMap<>(this.configuration))
                .statistics(new RuleStatistics())
                .createdBy(updatedBy)
                .version(newVersion)
                .tags(new ArrayList<>(this.tags))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .effectiveFrom(LocalDateTime.now())
                .enabled(true)
                .build();

        return newRule;
    }

    /**
     * 添加统计
     */
    public void addStatistics(boolean matched, LocalDateTime evaluationTime) {
        if (statistics != null) {
            statistics.addEvaluation(matched, evaluationTime);
        }
    }

    /**
     * 获取执行率
     */
    public Double getExecutionRate() {
        if (statistics == null || statistics.getTotalEvaluations() == 0) {
            return 0.0;
        }
        return (double) statistics.getMatchCount() / statistics.getTotalEvaluations() * 100;
    }

    /**
     * 获取命中率
     */
    public Double getHitRate() {
        if (statistics == null || statistics.getTotalEvaluations() == 0) {
            return 0.0;
        }
        return (double) statistics.getHitCount() / statistics.getTotalEvaluations() * 100;
    }

    // 私有辅助方法

    /**
     * 评估条件
     */
    private boolean evaluateCondition(RiskAssessment assessment) {
        // 这里应该实现实际的条件评估逻辑
        // 可以使用表达式引擎如SpEL或MVEL
        
        // 简单示例：根据规则条件类型进行评估
        if (condition == null || condition.trim().isEmpty()) {
            return false;
        }

        try {
            // TODO: 实现复杂条件表达式解析和执行
            // 这里只是示例，实际应该使用专业的规则引擎
            
            switch (ruleType) {
                case AMOUNT_THRESHOLD:
                    return evaluateAmountThreshold(assessment);
                case FREQUENCY_CHECK:
                    return evaluateFrequencyCheck(assessment);
                case LOCATION_CHECK:
                    return evaluateLocationCheck(assessment);
                case DEVICE_CHECK:
                    return evaluateDeviceCheck(assessment);
                case TIME_PATTERN:
                    return evaluateTimePattern(assessment);
                case BLACKLIST_CHECK:
                    return evaluateBlacklistCheck(assessment);
                case BEHAVIOR_PATTERN:
                    return evaluateBehaviorPattern(assessment);
                default:
                    return evaluateCustomCondition(assessment);
            }
        } catch (Exception e) {
            throw new RuntimeException("条件评估失败: " + e.getMessage(), e);
        }
    }

    /**
     * 评估金额阈值条件
     */
    private boolean evaluateAmountThreshold(RiskAssessment assessment) {
        if (assessment.getTransactionInfo() == null) {
            return false;
        }

        java.math.BigDecimal amount = assessment.getTransactionInfo().getAmount();
        if (amount == null) {
            return false;
        }

        // 从条件参数中获取阈值
        Object threshold = conditionParams.get("threshold");
        if (threshold == null) {
            return false;
        }

        java.math.BigDecimal thresholdAmount = new java.math.BigDecimal(threshold.toString());
        return amount.compareTo(thresholdAmount) > 0;
    }

    /**
     * 评估频率检查条件
     */
    private boolean evaluateFrequencyCheck(RiskAssessment assessment) {
        // TODO: 实现频率检查逻辑
        // 需要查询历史数据来判断是否在指定时间范围内超过频率限制
        return false;
    }

    /**
     * 评估地理位置检查条件
     */
    private boolean evaluateLocationCheck(RiskAssessment assessment) {
        if (assessment.getDeviceInfo() == null) {
            return false;
        }

        String location = assessment.getDeviceInfo().getLocation();
        if (location == null) {
            return false;
        }

        // 从条件参数中获取高风险地区列表
        @SuppressWarnings("unchecked")
        List<String> riskLocations = (List<String>) conditionParams.get("riskLocations");
        if (riskLocations == null || riskLocations.isEmpty()) {
            return false;
        }

        return riskLocations.contains(location);
    }

    /**
     * 评估设备检查条件
     */
    private boolean evaluateDeviceCheck(RiskAssessment assessment) {
        if (assessment.getDeviceInfo() == null) {
            return false;
        }

        // 检查是否为代理、VPN或Tor网络
        Boolean isProxy = assessment.getDeviceInfo().getIsProxy();
        Boolean isVpn = assessment.getDeviceInfo().getIsVpn();
        Boolean isTor = assessment.getDeviceInfo().getIsTor();

        return Boolean.TRUE.equals(isProxy) || Boolean.TRUE.equals(isVpn) || Boolean.TRUE.equals(isTor);
    }

    /**
     * 评估时间模式条件
     */
    private boolean evaluateTimePattern(RiskAssessment assessment) {
        // TODO: 实现时间模式检查逻辑
        // 检查交易时间是否在异常时间段（如凌晨2-5点）
        LocalDateTime transactionTime = assessment.getTransactionInfo() != null ? 
                assessment.getTransactionInfo().getTransactionTime() : LocalDateTime.now();
        
        int hour = transactionTime.getHour();
        return hour >= 2 && hour <= 5;
    }

    /**
     * 评估黑名单检查条件
     */
    private boolean evaluateBlacklistCheck(RiskAssessment assessment) {
        // TODO: 实现黑名单检查逻辑
        // 检查用户、设备、IP是否在黑名单中
        return false;
    }

    /**
     * 评估行为模式条件
     */
    private boolean evaluateBehaviorPattern(RiskAssessment assessment) {
        // TODO: 实现行为模式检查逻辑
        // 分析用户行为是否异常
        return false;
    }

    /**
     * 评估自定义条件
     */
    private boolean evaluateCustomCondition(RiskAssessment assessment) {
        // TODO: 实现自定义条件评估
        // 使用表达式引擎解析条件表达式
        return false;
    }

    /**
     * 检查是否适用于事件类型
     */
    private boolean isApplicableToEventType(String eventType) {
        return applicableEventTypes == null || 
               applicableEventTypes.isEmpty() || 
               applicableEventTypes.contains(eventType);
    }

    /**
     * 检查是否在时间范围内
     */
    private boolean isInTimeRange() {
        LocalDateTime now = LocalDateTime.now();
        
        if (effectiveFrom != null && now.isBefore(effectiveFrom)) {
            return false;
        }
        
        if (effectiveTo != null && now.isAfter(effectiveTo)) {
            return false;
        }
        
        return true;
    }

    /**
     * 检查是否激活
     */
    private boolean isActive() {
        return status == RiskRuleStatus.ACTIVE && Boolean.TRUE.equals(enabled);
    }

    /**
     * 构建评估数据
     */
    private Map<String, Object> buildEvaluationData(RiskAssessment assessment) {
        Map<String, Object> evaluationData = new HashMap<>();
        evaluationData.put("ruleId", ruleId);
        evaluationData.put("ruleName", ruleName);
        evaluationData.put("ruleType", ruleType);
        evaluationData.put("assessmentId", assessment.getAssessmentId());
        evaluationData.put("eventId", assessment.getEventId());
        evaluationData.put("evaluationTime", LocalDateTime.now());
        
        // 添加相关的评估信息
        if (assessment.getUserInfo() != null) {
            evaluationData.put("userId", assessment.getUserInfo().getUserId());
        }
        
        if (assessment.getTransactionInfo() != null) {
            evaluationData.put("transactionAmount", assessment.getTransactionInfo().getAmount());
        }
        
        return evaluationData;
    }

    // 枚举定义

    /**
     * 风险规则类型
     */
    public enum RiskRuleType {
        AMOUNT_THRESHOLD("金额阈值"),
        FREQUENCY_CHECK("频率检查"),
        LOCATION_CHECK("地理位置检查"),
        DEVICE_CHECK("设备检查"),
        TIME_PATTERN("时间模式"),
        BLACKLIST_CHECK("黑名单检查"),
        BEHAVIOR_PATTERN("行为模式"),
        CUSTOM("自定义规则");

        private final String description;

        RiskRuleType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 风险规则状态
     */
    public enum RiskRuleStatus {
        DRAFT("草稿"),
        ACTIVE("激活"),
        INACTIVE("停用"),
        ARCHIVED("已归档");

        private final String description;

        RiskRuleStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    // 嵌套类定义

    /**
     * 规则评估结果
     */
    public static class RuleEvaluationResult {
        private final boolean matched;
        private final boolean applicable;
        private final Integer riskScore;
        private final Integer weight;
        private final Map<String, Object> evaluationData;
        private final String errorMessage;

        private RuleEvaluationResult(boolean matched, boolean applicable, Integer riskScore, 
                                   Integer weight, Map<String, Object> evaluationData, String errorMessage) {
            this.matched = matched;
            this.applicable = applicable;
            this.riskScore = riskScore;
            this.weight = weight;
            this.evaluationData = evaluationData;
            this.errorMessage = errorMessage;
        }

        public static RuleEvaluationResult matched(Integer riskScore, Integer weight, Map<String, Object> evaluationData) {
            return new RuleEvaluationResult(true, true, riskScore, weight, evaluationData, null);
        }

        public static RuleEvaluationResult notMatched() {
            return new RuleEvaluationResult(false, true, 0, 0, null, null);
        }

        public static RuleEvaluationResult notApplicable(String reason) {
            Map<String, Object> data = new HashMap<>();
            data.put("reason", reason);
            return new RuleEvaluationResult(false, false, 0, 0, data, null);
        }

        public static RuleEvaluationResult error(String errorMessage) {
            return new RuleEvaluationResult(false, false, 0, 0, null, errorMessage);
        }

        public boolean isMatched() { return matched; }
        public boolean isApplicable() { return applicable; }
        public Integer getRiskScore() { return riskScore; }
        public Integer getWeight() { return weight; }
        public Map<String, Object> getEvaluationData() { return evaluationData; }
        public String getErrorMessage() { return errorMessage; }
        public boolean hasError() { return errorMessage != null; }
    }

    /**
     * 规则动作
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleAction {
        private String actionId;
        private String actionType;
        private String actionName;
        private String description;
        private Map<String, Object> actionParams;
        private Boolean required;
        private Integer priority;
    }

    /**
     * 时间范围
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TimeRange {
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private List<Integer> allowedDays; // 1-7 表示周一到周日
        private List<Integer> allowedHours; // 0-23 表示小时
    }

    /**
     * 规则统计信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleStatistics {
        private Long totalEvaluations;
        private Long matchCount;
        private Long hitCount;
        private LocalDateTime lastEvaluationTime;
        private LocalDateTime lastMatchTime;
        private LocalDateTime lastHitTime;

        public RuleStatistics() {
            this.totalEvaluations = 0L;
            this.matchCount = 0L;
            this.hitCount = 0L;
        }

        public void addEvaluation(boolean matched, LocalDateTime evaluationTime) {
            this.totalEvaluations++;
            if (matched) {
                this.matchCount++;
                this.hitCount++;
                this.lastMatchTime = evaluationTime;
                this.lastHitTime = evaluationTime;
            }
            this.lastEvaluationTime = evaluationTime;
        }

        public Double getMatchRate() {
            return totalEvaluations > 0 ? (double) matchCount / totalEvaluations * 100 : 0.0;
        }

        public Double getHitRate() {
            return totalEvaluations > 0 ? (double) hitCount / totalEvaluations * 100 : 0.0;
        }
    }
}