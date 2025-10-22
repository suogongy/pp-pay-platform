package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.domain.AbstractAggregateRoot;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

/**
 * 风险规则
 * 聚合根
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Document(collection = "risk_rules")
public class RiskRule extends AbstractAggregateRoot<String> {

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
     * 规则代码
     */
    private String ruleCode;

    /**
     * 规则描述
     */
    private String description;

    /**
     * 规则类型
     */
    private RuleType ruleType;

    /**
     * 风险类型
     */
    private RiskType riskType;

    /**
     * 规则状态
     */
    private RuleStatus status;

    /**
     * 触发条件
     */
    private TriggerCondition triggerCondition;

    /**
     * 风险动作
     */
    private RiskAction riskAction;

    /**
     * 风险分数
     */
    private Integer riskScore;

    /**
     * 规则配置
     */
    private RuleConfiguration configuration;

    /**
     * 规则元数据
     */
    private RuleMetadata metadata;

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
     * 更新者
     */
    private String updatedBy;

    /**
     * 版本号
     */
    private Long version;

    /**
     * 标签
     */
    private Set<String> tags;

    /**
     * 构造方法
     */
    public RiskRule(String ruleName, String ruleCode, RuleType ruleType, RiskType riskType,
                   TriggerCondition triggerCondition, RiskAction riskAction, Integer riskScore,
                   String createdBy) {
        this.ruleId = "RULE-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
        this.ruleName = ruleName;
        this.ruleCode = ruleCode;
        this.ruleType = ruleType;
        this.riskType = riskType;
        this.triggerCondition = triggerCondition;
        this.riskAction = riskAction;
        this.riskScore = riskScore;
        this.status = RuleStatus.ACTIVE;
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.version = 1L;

        // 发布规则创建事件
        registerEvent(new RiskRuleCreatedEvent(this));
    }

    /**
     * 启用规则
     */
    public void activateRule(String operator) {
        if (this.status == RuleStatus.ACTIVE) {
            return;
        }

        this.status = RuleStatus.ACTIVE;
        this.updatedBy = operator;
        this.updatedAt = LocalDateTime.now();
        this.version++;

        // 发布规则启用事件
        registerEvent(new RiskRuleActivatedEvent(this));
    }

    /**
     * 停用规则
     */
    public void deactivateRule(String operator) {
        if (this.status == RuleStatus.INACTIVE) {
            return;
        }

        this.status = RuleStatus.INACTIVE;
        this.updatedBy = operator;
        this.updatedAt = LocalDateTime.now();
        this.version++;

        // 发布规则停用事件
        registerEvent(new RiskRuleDeactivatedEvent(this));
    }

    /**
     * 归档规则
     */
    public void archiveRule(String operator) {
        if (this.status == RuleStatus.ARCHIVED) {
            return;
        }

        this.status = RuleStatus.ARCHIVED;
        this.updatedBy = operator;
        this.updatedAt = LocalDateTime.now();
        this.version++;

        // 发布规则归档事件
        registerEvent(new RiskRuleArchivedEvent(this));
    }

    /**
     * 更新规则配置
     */
    public void updateConfiguration(RuleConfiguration newConfiguration, String operator) {
        if (!this.configuration.equals(newConfiguration)) {
            RuleConfiguration oldConfiguration = this.configuration;
            this.configuration = newConfiguration;
            this.updatedBy = operator;
            this.updatedAt = LocalDateTime.now();
            this.version++;

            // 发布配置更新事件
            registerEvent(new RiskRuleConfigurationUpdatedEvent(this, oldConfiguration, newConfiguration));
        }
    }

    /**
     * 更新风险动作
     */
    public void updateRiskAction(RiskAction newRiskAction, String operator) {
        if (!this.riskAction.equals(newRiskAction)) {
            RiskAction oldAction = this.riskAction;
            this.riskAction = newRiskAction;
            this.updatedBy = operator;
            this.updatedAt = LocalDateTime.now();
            this.version++;

            // 发布风险动作更新事件
            registerEvent(new RiskRuleActionUpdatedEvent(this, oldAction, newRiskAction));
        }
    }

    /**
     * 更新风险分数
     */
    public void updateRiskScore(Integer newRiskScore, String operator) {
        if (!this.riskScore.equals(newRiskScore)) {
            Integer oldScore = this.riskScore;
            this.riskScore = newRiskScore;
            this.updatedBy = operator;
            this.updatedAt = LocalDateTime.now();
            this.version++;

            // 发布风险分数更新事件
            registerEvent(new RiskRuleScoreUpdatedEvent(this, oldScore, newRiskScore));
        }
    }

    /**
     * 检查规则是否匹配
     */
    public boolean matches(RiskContext context) {
        if (this.status != RuleStatus.ACTIVE) {
            return false;
        }

        return evaluateCondition(context, this.triggerCondition);
    }

    /**
     * 执行规则
     */
    public RiskRuleResult execute(RiskContext context) {
        if (!matches(context)) {
            return RiskRuleResult.notMatched(this.ruleId);
        }

        // 计算风险分数
        Integer calculatedScore = calculateRiskScore(context);

        // 应用规则逻辑
        RiskRuleResult result = applyRuleLogic(context, calculatedScore);

        // 发布规则执行事件
        registerEvent(new RiskRuleExecutedEvent(this, context, result));

        return result;
    }

    /**
     * 计算风险分数
     */
    private Integer calculateRiskScore(RiskContext context) {
        // 基础风险分数
        Integer baseScore = this.riskScore;

        // 根据配置调整分数
        if (this.configuration != null && this.configuration.getScoreAdjustment() != null) {
            baseScore = this.configuration.getScoreAdjustment().apply(baseScore, context);
        }

        return baseScore;
    }

    /**
     * 应用规则逻辑
     */
    private RiskRuleResult applyRuleLogic(RiskContext context, Integer calculatedScore) {
        RiskRuleResult.RiskRuleResultBuilder builder = RiskRuleResult.builder()
                .ruleId(this.ruleId)
                .ruleName(this.ruleName)
                .ruleCode(this.ruleCode)
                .riskType(this.riskType)
                .matched(true)
                .riskScore(calculatedScore)
                .riskAction(this.riskAction)
                .executionTime(LocalDateTime.now());

        // 根据规则类型执行特定逻辑
        switch (this.ruleType) {
            case TRANSACTION_AMOUNT:
                return applyTransactionAmountRule(context, builder);
            case TRANSACTION_FREQUENCY:
                return applyTransactionFrequencyRule(context, builder);
            case LOCATION_RISK:
                return applyLocationRiskRule(context, builder);
            case DEVICE_RISK:
                return applyDeviceRiskRule(context, builder);
            case USER_BEHAVIOR:
                return applyUserBehaviorRule(context, builder);
            case BLACKLIST:
                return applyBlacklistRule(context, builder);
            case VELOCITY_CHECK:
                return applyVelocityCheckRule(context, builder);
            case CUSTOM:
                return applyCustomRule(context, builder);
            default:
                return builder.build();
        }
    }

    /**
     * 评估条件
     */
    private boolean evaluateCondition(RiskContext context, TriggerCondition condition) {
        if (condition == null) {
            return true;
        }

        // 实现条件评估逻辑
        for (Map.Entry<String, Object> entry : condition.getConditions().entrySet()) {
            String fieldName = entry.getKey();
            Object expectedValue = entry.getValue();
            Object actualValue = getFieldValue(context, fieldName);

            if (!evaluateValue(actualValue, expectedValue)) {
                return false;
            }
        }

        return true;
    }

    /**
     * 获取字段值
     */
    private Object getFieldValue(RiskContext context, String fieldName) {
        switch (fieldName) {
            case "transactionAmount":
                return context.getTransactionAmount();
            case "userId":
                return context.getUserId();
            case "merchantId":
                return context.getMerchantId();
            case "deviceId":
                return context.getDeviceId();
            case "location":
                return context.getLocation();
            case "paymentMethod":
                return context.getPaymentMethod();
            case "ipAddress":
                return context.getIpAddress();
            default:
                return context.getAttribute(fieldName);
        }
    }

    /**
     * 评估值
     */
    private boolean evaluateValue(Object actualValue, Object expectedValue) {
        if (expectedValue == null) {
            return actualValue == null;
        }

        if (actualValue == null) {
            return false;
        }

        if (expectedValue instanceof Range) {
            return evaluateRange(actualValue, (Range<?>) expectedValue);
        }

        if (expectedValue instanceof Set) {
            return ((Set<?>) expectedValue).contains(actualValue);
        }

        return expectedValue.equals(actualValue);
    }

    /**
     * 评估范围
     */
    @SuppressWarnings("unchecked")
    private boolean evaluateRange(Object actualValue, Range<?> range) {
        if (actualValue instanceof Comparable && range.getMin() instanceof Comparable) {
            Comparable<Comparable> actual = (Comparable<Comparable>) actualValue;
            Comparable<Comparable> min = (Comparable<Comparable>) range.getMin();
            Comparable<Comparable> max = (Comparable<Comparable>) range.getMax();

            return actual.compareTo(min) >= 0 && actual.compareTo(max) <= 0;
        }

        return false;
    }

    /**
     * 应用交易金额规则
     */
    private RiskRuleResult applyTransactionAmountRule(RiskContext context, RiskRuleResult.RiskRuleResultBuilder builder) {
        BigDecimal amount = context.getTransactionAmount();
        if (amount != null) {
            builder.message(String.format("交易金额 %s 触发规则", amount));
        }
        return builder.build();
    }

    /**
     * 应用交易频率规则
     */
    private RiskRuleResult applyTransactionFrequencyRule(RiskContext context, RiskRuleResult.RiskRuleResultBuilder builder) {
        Integer frequency = context.getTransactionFrequency();
        if (frequency != null) {
            builder.message(String.format("交易频率 %s 触发规则", frequency));
        }
        return builder.build();
    }

    /**
     * 应用位置风险规则
     */
    private RiskRuleResult applyLocationRiskRule(RiskContext context, RiskRuleResult.RiskRuleResultBuilder builder) {
        String location = context.getLocation();
        if (location != null) {
            builder.message(String.format("位置 %s 触发规则", location));
        }
        return builder.build();
    }

    /**
     * 应用设备风险规则
     */
    private RiskRuleResult applyDeviceRiskRule(RiskContext context, RiskRuleResult.RiskRuleResultBuilder builder) {
        String deviceId = context.getDeviceId();
        if (deviceId != null) {
            builder.message(String.format("设备 %s 触发规则", deviceId));
        }
        return builder.build();
    }

    /**
     * 应用用户行为规则
     */
    private RiskRuleResult applyUserBehaviorRule(RiskContext context, RiskRuleResult.RiskRuleResultBuilder builder) {
        String behavior = context.getUserBehavior();
        if (behavior != null) {
            builder.message(String.format("用户行为 %s 触发规则", behavior));
        }
        return builder.build();
    }

    /**
     * 应用黑名单规则
     */
    private RiskRuleResult applyBlacklistRule(RiskContext context, RiskRuleResult.RiskRuleResultBuilder builder) {
        String blacklistType = context.getBlacklistType();
        if (blacklistType != null) {
            builder.message(String.format("黑名单类型 %s 触发规则", blacklistType));
        }
        return builder.build();
    }

    /**
     * 应用速度检查规则
     */
    private RiskRuleResult applyVelocityCheckRule(RiskContext context, RiskRuleResult.RiskRuleResultBuilder builder) {
        Integer velocity = context.getVelocity();
        if (velocity != null) {
            builder.message(String.format("速度检查 %s 触发规则", velocity));
        }
        return builder.build();
    }

    /**
     * 应用自定义规则
     */
    private RiskRuleResult applyCustomRule(RiskContext context, RiskRuleResult.RiskRuleResultBuilder builder) {
        if (this.configuration != null && this.configuration.getCustomLogic() != null) {
            return this.configuration.getCustomLogic().apply(context, builder);
        }
        return builder.message("自定义规则执行").build();
    }

    // ========== 枚举定义 ==========

    /**
     * 规则类型
     */
    public enum RuleType {
        TRANSACTION_AMOUNT,      // 交易金额
        TRANSACTION_FREQUENCY,   // 交易频率
        LOCATION_RISK,          // 位置风险
        DEVICE_RISK,            // 设备风险
        USER_BEHAVIOR,          // 用户行为
        BLACKLIST,              // 黑名单
        VELOCITY_CHECK,         // 速度检查
        CUSTOM                  // 自定义
    }

    /**
     * 风险类型
     */
    public enum RiskType {
        FRAUD,                  // 欺诈
        MONEY_LAUNDERING,       // 洗钱
        ACCOUNT_TAKEOVER,       // 账户盗用
        CARD_THEFT,             // 盗卡
        IDENTITY_THEFT,         // 身份盗用
        CHARGEBACK_RISK,        // 退单风险
        COMPLIANCE_RISK,        // 合规风险
        CREDIT_RISK,            // 信用风险
        OPERATION_RISK,         // 操作风险
        SECURITY_RISK           // 安全风险
    }

    /**
     * 规则状态
     */
    public enum RuleStatus {
        ACTIVE,                 // 激活
        INACTIVE,               // 停用
        ARCHIVED,               // 归档
        TESTING                 // 测试中
    }

    // ========== 事件定义 ==========

    /**
     * 规则创建事件
     */
    public static class RiskRuleCreatedEvent extends DomainEvent {
        private final RiskRule rule;

        public RiskRuleCreatedEvent(RiskRule rule) {
            super();
            this.rule = rule;
        }

        public RiskRule getRule() {
            return rule;
        }
    }

    /**
     * 规则启用事件
     */
    public static class RiskRuleActivatedEvent extends DomainEvent {
        private final RiskRule rule;

        public RiskRuleActivatedEvent(RiskRule rule) {
            super();
            this.rule = rule;
        }

        public RiskRule getRule() {
            return rule;
        }
    }

    /**
     * 规则停用事件
     */
    public static class RiskRuleDeactivatedEvent extends DomainEvent {
        private final RiskRule rule;

        public RiskRuleDeactivatedEvent(RiskRule rule) {
            super();
            this.rule = rule;
        }

        public RiskRule getRule() {
            return rule;
        }
    }

    /**
     * 规则归档事件
     */
    public static class RiskRuleArchivedEvent extends DomainEvent {
        private final RiskRule rule;

        public RiskRuleArchivedEvent(RiskRule rule) {
            super();
            this.rule = rule;
        }

        public RiskRule getRule() {
            return rule;
        }
    }

    /**
     * 规则配置更新事件
     */
    public static class RiskRuleConfigurationUpdatedEvent extends DomainEvent {
        private final RiskRule rule;
        private final RuleConfiguration oldConfiguration;
        private final RuleConfiguration newConfiguration;

        public RiskRuleConfigurationUpdatedEvent(RiskRule rule, RuleConfiguration oldConfiguration, RuleConfiguration newConfiguration) {
            super();
            this.rule = rule;
            this.oldConfiguration = oldConfiguration;
            this.newConfiguration = newConfiguration;
        }

        public RiskRule getRule() {
            return rule;
        }

        public RuleConfiguration getOldConfiguration() {
            return oldConfiguration;
        }

        public RuleConfiguration getNewConfiguration() {
            return newConfiguration;
        }
    }

    /**
     * 规则动作更新事件
     */
    public static class RiskRuleActionUpdatedEvent extends DomainEvent {
        private final RiskRule rule;
        private final RiskAction oldAction;
        private final RiskAction newAction;

        public RiskRuleActionUpdatedEvent(RiskRule rule, RiskAction oldAction, RiskAction newAction) {
            super();
            this.rule = rule;
            this.oldAction = oldAction;
            this.newAction = newAction;
        }

        public RiskRule getRule() {
            return rule;
        }

        public RiskAction getOldAction() {
            return oldAction;
        }

        public RiskAction getNewAction() {
            return newAction;
        }
    }

    /**
     * 规则分数更新事件
     */
    public static class RiskRuleScoreUpdatedEvent extends DomainEvent {
        private final RiskRule rule;
        private final Integer oldScore;
        private final Integer newScore;

        public RiskRuleScoreUpdatedEvent(RiskRule rule, Integer oldScore, Integer newScore) {
            super();
            this.rule = rule;
            this.oldScore = oldScore;
            this.newScore = newScore;
        }

        public RiskRule getRule() {
            return rule;
        }

        public Integer getOldScore() {
            return oldScore;
        }

        public Integer getNewScore() {
            return newScore;
        }
    }

    /**
     * 规则执行事件
     */
    public static class RiskRuleExecutedEvent extends DomainEvent {
        private final RiskRule rule;
        private final RiskContext context;
        private final RiskRuleResult result;

        public RiskRuleExecutedEvent(RiskRule rule, RiskContext context, RiskRuleResult result) {
            super();
            this.rule = rule;
            this.context = context;
            this.result = result;
        }

        public RiskRule getRule() {
            return rule;
        }

        public RiskContext getContext() {
            return context;
        }

        public RiskRuleResult getResult() {
            return result;
        }
    }

    // ========== 内部类定义 ==========

    /**
     * 触发条件
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TriggerCondition {
        private Map<String, Object> conditions;
        private String conditionExpression;
        private Boolean caseSensitive;
    }

    /**
     * 规则配置
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleConfiguration {
        private Boolean enabled;
        private Integer priority;
        private Map<String, Object> parameters;
        private ScoreAdjustmentFunction scoreAdjustment;
        private CustomRuleLogic customLogic;
        private Integer maxExecutionsPerDay;
        private Long coolingPeriodMillis;

        @FunctionalInterface
        public interface ScoreAdjustmentFunction {
            Integer apply(Integer baseScore, RiskContext context);
        }

        @FunctionalInterface
        public interface CustomRuleLogic {
            RiskRuleResult apply(RiskContext context, RiskRuleResult.RiskRuleResultBuilder builder);
        }
    }

    /**
     * 规则元数据
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleMetadata {
        private String category;
        private String subcategory;
        private String source;
        private String documentation;
        private Boolean requiresReview;
        private String ownerTeam;
        private String contactEmail;
    }

    /**
     * 范围
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Range<T> {
        private T min;
        private T max;
    }
}