package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.domain.AbstractAggregateRoot;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 安全策略
 * 聚合根
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Document(collection = "security_policies")
public class SecurityPolicy extends AbstractAggregateRoot<String> {

    /**
     * 策略ID
     */
    @Id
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
     * 策略描述
     */
    private String description;

    /**
     * 策略类型
     */
    private PolicyType policyType;

    /**
     * 策略状态
     */
    private PolicyStatus status;

    /**
     * 适用范围
     */
    private PolicyScope scope;

    /**
     * 策略规则
     */
    private List<PolicyRule> rules;

    /**
     * 策略配置
     */
    private PolicyConfiguration configuration;

    /**
     * 执行动作
     */
    private List<PolicyAction> actions;

    /**
     * 策略元数据
     */
    private PolicyMetadata metadata;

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
    public SecurityPolicy(String policyName, String policyCode, PolicyType policyType,
                          PolicyScope scope, List<PolicyRule> rules, List<PolicyAction> actions,
                          String createdBy) {
        this.policyId = "POLICY-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);
        this.policyName = policyName;
        this.policyCode = policyCode;
        this.policyType = policyType;
        this.scope = scope;
        this.rules = rules;
        this.actions = actions;
        this.status = PolicyStatus.DRAFT;
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.version = 1L;

        // 发布策略创建事件
        registerEvent(new SecurityPolicyCreatedEvent(this));
    }

    /**
     * 激活策略
     */
    public void activatePolicy(String operator) {
        if (this.status == PolicyStatus.ACTIVE) {
            return;
        }

        // 验证策略配置
        validatePolicyConfiguration();

        this.status = PolicyStatus.ACTIVE;
        this.updatedBy = operator;
        this.updatedAt = LocalDateTime.now();
        this.version++;

        // 发布策略激活事件
        registerEvent(new SecurityPolicyActivatedEvent(this));
    }

    /**
     * 停用策略
     */
    public void deactivatePolicy(String operator) {
        if (this.status == PolicyStatus.INACTIVE) {
            return;
        }

        this.status = PolicyStatus.INACTIVE;
        this.updatedBy = operator;
        this.updatedAt = LocalDateTime.now();
        this.version++;

        // 发布策略停用事件
        registerEvent(new SecurityPolicyDeactivatedEvent(this));
    }

    /**
     * 归档策略
     */
    public void archivePolicy(String operator) {
        if (this.status == PolicyStatus.ARCHIVED) {
            return;
        }

        this.status = PolicyStatus.ARCHIVED;
        this.updatedBy = operator;
        this.updatedAt = LocalDateTime.now();
        this.version++;

        // 发布策略归档事件
        registerEvent(new SecurityPolicyArchivedEvent(this));
    }

    /**
     * 更新策略规则
     */
    public void updateRules(List<PolicyRule> newRules, String operator) {
        List<PolicyRule> oldRules = this.rules;
        this.rules = newRules;
        this.updatedBy = operator;
        this.updatedAt = LocalDateTime.now();
        this.version++;

        // 发布规则更新事件
        registerEvent(new SecurityPolicyRulesUpdatedEvent(this, oldRules, newRules));
    }

    /**
     * 更新策略配置
     */
    public void updateConfiguration(PolicyConfiguration newConfiguration, String operator) {
        PolicyConfiguration oldConfiguration = this.configuration;
        this.configuration = newConfiguration;
        this.updatedBy = operator;
        this.updatedAt = LocalDateTime.now();
        this.version++;

        // 发布配置更新事件
        registerEvent(new SecurityPolicyConfigurationUpdatedEvent(this, oldConfiguration, newConfiguration));
    }

    /**
     * 更新策略动作
     */
    public void updateActions(List<PolicyAction> newActions, String operator) {
        List<PolicyAction> oldActions = this.actions;
        this.actions = newActions;
        this.updatedBy = operator;
        this.updatedAt = LocalDateTime.now();
        this.version++;

        // 发布动作更新事件
        registerEvent(new SecurityPolicyActionsUpdatedEvent(this, oldActions, newActions));
    }

    /**
     * 检查策略是否适用
     */
    public boolean isApplicable(RiskContext context) {
        if (this.status != PolicyStatus.ACTIVE) {
            return false;
        }

        // 检查时间有效性
        LocalDateTime now = LocalDateTime.now();
        if (this.effectiveFrom != null && now.isBefore(this.effectiveFrom)) {
            return false;
        }
        if (this.effectiveTo != null && now.isAfter(this.effectiveTo)) {
            return false;
        }

        // 检查适用范围
        return isWithinScope(context);
    }

    /**
     * 执行策略
     */
    public PolicyExecutionResult execute(RiskContext context) {
        if (!isApplicable(context)) {
            return PolicyExecutionResult.notApplicable(this.policyId);
        }

        PolicyExecutionResult.PolicyExecutionResultBuilder builder = PolicyExecutionResult.builder()
                .policyId(this.policyId)
                .policyName(this.policyName)
                .policyCode(this.policyCode)
                .policyType(this.policyType)
                .applicable(true)
                .executionTime(LocalDateTime.now());

        // 评估所有规则
        boolean allRulesPassed = true;
        for (PolicyRule rule : this.rules) {
            PolicyRuleResult ruleResult = evaluateRule(rule, context);
            builder.addRuleResult(ruleResult);
            
            if (!ruleResult.isPassed()) {
                allRulesPassed = false;
            }
        }

        // 执行相应动作
        List<PolicyActionResult> actionResults = executeActions(context, allRulesPassed);
        builder.actionResults(actionResults);

        PolicyExecutionResult result = builder.build();

        // 发布策略执行事件
        registerEvent(new SecurityPolicyExecutedEvent(this, context, result));

        return result;
    }

    /**
     * 验证策略配置
     */
    private void validatePolicyConfiguration() {
        if (this.rules == null || this.rules.isEmpty()) {
            throw new IllegalStateException("策略必须包含至少一个规则");
        }

        if (this.actions == null || this.actions.isEmpty()) {
            throw new IllegalStateException("策略必须包含至少一个动作");
        }

        // 验证规则逻辑
        for (PolicyRule rule : this.rules) {
            if (rule.getCondition() == null) {
                throw new IllegalStateException("规则必须包含条件表达式");
            }
        }
    }

    /**
     * 检查是否在适用范围内
     */
    private boolean isWithinScope(RiskContext context) {
        if (this.scope == null) {
            return true; // 默认全局适用
        }

        // 检查商户范围
        if (this.scope.getMerchantIds() != null && !this.scope.getMerchantIds().isEmpty()) {
            Long merchantId = context.getMerchantId();
            if (merchantId == null || !this.scope.getMerchantIds().contains(merchantId)) {
                return false;
            }
        }

        // 检查用户范围
        if (this.scope.getUserIds() != null && !this.scope.getUserIds().isEmpty()) {
            Long userId = context.getUserId();
            if (userId == null || !this.scope.getUserIds().contains(userId)) {
                return false;
            }
        }

        // 检查地域范围
        if (this.scope.getRegions() != null && !this.scope.getRegions().isEmpty()) {
            String location = context.getLocation();
            if (location == null || !this.scope.getRegions().contains(location)) {
                return false;
            }
        }

        // 检查支付渠道范围
        if (this.scope.getPaymentChannels() != null && !this.scope.getPaymentChannels().isEmpty()) {
            String paymentMethod = context.getPaymentMethod();
            if (paymentMethod == null || !this.scope.getPaymentChannels().contains(paymentMethod)) {
                return false;
            }
        }

        return true;
    }

    /**
     * 评估规则
     */
    private PolicyRuleResult evaluateRule(PolicyRule rule, RiskContext context) {
        try {
            boolean passed = evaluateCondition(rule.getCondition(), context);
            
            return PolicyRuleResult.builder()
                    .ruleId(rule.getRuleId())
                    .ruleName(rule.getRuleName())
                    .passed(passed)
                    .evaluationTime(LocalDateTime.now())
                    .build();

        } catch (Exception e) {
            return PolicyRuleResult.builder()
                    .ruleId(rule.getRuleId())
                    .ruleName(rule.getRuleName())
                    .passed(false)
                    .errorMessage(e.getMessage())
                    .evaluationTime(LocalDateTime.now())
                    .build();
        }
    }

    /**
     * 评估条件
     */
    private boolean evaluateCondition(String condition, RiskContext context) {
        // 简化的条件评估实现
        // 实际项目中应该使用更复杂的表达式引擎
        
        // 替换变量占位符
        String evaluatedCondition = condition
                .replace("${transactionAmount}", context.getTransactionAmount() != null ? context.getTransactionAmount().toString() : "0")
                .replace("${userId}", context.getUserId() != null ? context.getUserId().toString() : "0")
                .replace("${merchantId}", context.getMerchantId() != null ? context.getMerchantId().toString() : "0")
                .replace("${location}", context.getLocation() != null ? "\"" + context.getLocation() + "\"" : "\"\"")
                .replace("${paymentMethod}", context.getPaymentMethod() != null ? "\"" + context.getPaymentMethod() + "\"" : "\"\"");

        // 这里应该实现完整的表达式评估逻辑
        // 为了简化，返回true，实际应该解析和评估表达式
        return true;
    }

    /**
     * 执行动作
     */
    private List<PolicyActionResult> executeActions(RiskContext context, boolean allRulesPassed) {
        return this.actions.stream()
                .map(action -> executeAction(action, context, allRulesPassed))
                .toList();
    }

    /**
     * 执行单个动作
     */
    private PolicyActionResult executeAction(PolicyAction action, RiskContext context, boolean allRulesPassed) {
        try {
            // 检查动作触发条件
            if (action.getTriggerCondition() != null && !evaluateTriggerCondition(action.getTriggerCondition(), allRulesPassed)) {
                return PolicyActionResult.builder()
                        .actionId(action.getActionId())
                        .actionName(action.getActionName())
                        .executed(false)
                        .reason("触发条件不满足")
                        .executionTime(LocalDateTime.now())
                        .build();
            }

            // 执行动作
            boolean success = performAction(action, context);

            return PolicyActionResult.builder()
                    .actionId(action.getActionId())
                    .actionName(action.getActionName())
                    .executed(success)
                    .executionTime(LocalDateTime.now())
                    .build();

        } catch (Exception e) {
            return PolicyActionResult.builder()
                    .actionId(action.getActionId())
                    .actionName(action.getActionName())
                    .executed(false)
                    .errorMessage(e.getMessage())
                    .executionTime(LocalDateTime.now())
                    .build();
        }
    }

    /**
     * 评估触发条件
     */
    private boolean evaluateTriggerCondition(PolicyAction.TriggerCondition triggerCondition, boolean allRulesPassed) {
        return switch (triggerCondition) {
            case ALL_RULES_PASSED -> allRulesPassed;
            case ANY_RULE_FAILED -> !allRulesPassed;
            case ALWAYS -> true;
        };
    }

    /**
     * 执行具体动作
     */
    private boolean performAction(PolicyAction action, RiskContext context) {
        return switch (action.getActionType()) {
            case BLOCK_TRANSACTION -> blockTransaction(context);
            case REQUIRE_ADDITIONAL_VERIFICATION -> requireAdditionalVerification(context);
            case LIMIT_AMOUNT -> limitAmount(context, action.getParameters());
            case NOTIFY_ADMIN -> notifyAdmin(context, action.getParameters());
            case LOG_EVENT -> logEvent(context, action.getParameters());
            case UPDATE_RISK_SCORE -> updateRiskScore(context, action.getParameters());
            case CUSTOM_ACTION -> performCustomAction(action, context);
        };
    }

    /**
     * 阻止交易
     */
    private boolean blockTransaction(RiskContext context) {
        // 实现交易阻止逻辑
        return true;
    }

    /**
     * 要求额外验证
     */
    private boolean requireAdditionalVerification(RiskContext context) {
        // 实现额外验证要求逻辑
        return true;
    }

    /**
     * 限制金额
     */
    private boolean limitAmount(RiskContext context, Map<String, Object> parameters) {
        // 实现金额限制逻辑
        return true;
    }

    /**
     * 通知管理员
     */
    private boolean notifyAdmin(RiskContext context, Map<String, Object> parameters) {
        // 实现管理员通知逻辑
        return true;
    }

    /**
     * 记录事件
     */
    private boolean logEvent(RiskContext context, Map<String, Object> parameters) {
        // 实现事件记录逻辑
        return true;
    }

    /**
     * 更新风险分数
     */
    private boolean updateRiskScore(RiskContext context, Map<String, Object> parameters) {
        // 实现风险分数更新逻辑
        return true;
    }

    /**
     * 执行自定义动作
     */
    private boolean performCustomAction(PolicyAction action, RiskContext context) {
        // 实现自定义动作逻辑
        return true;
    }

    // ========== 枚举定义 ==========

    /**
     * 策略类型
     */
    public enum PolicyType {
        TRANSACTION_SECURITY,    // 交易安全
        ACCOUNT_SECURITY,        // 账户安全
        FRAUD_PREVENTION,        // 欺诈防范
        COMPLIANCE,              // 合规管理
        RISK_CONTROL,            // 风险控制
        ACCESS_CONTROL,          // 访问控制
        DATA_PROTECTION,         // 数据保护
        OPERATION_SECURITY       // 运营安全
    }

    /**
     * 策略状态
     */
    public enum PolicyStatus {
        DRAFT,                   // 草稿
        ACTIVE,                  // 激活
        INACTIVE,                // 停用
        ARCHIVED,                // 归档
        TESTING                  // 测试中
    }

    // ========== 事件定义 ==========

    /**
     * 策略创建事件
     */
    public static class SecurityPolicyCreatedEvent extends DomainEvent {
        private final SecurityPolicy policy;

        public SecurityPolicyCreatedEvent(SecurityPolicy policy) {
            super();
            this.policy = policy;
        }

        public SecurityPolicy getPolicy() {
            return policy;
        }
    }

    /**
     * 策略激活事件
     */
    public static class SecurityPolicyActivatedEvent extends DomainEvent {
        private final SecurityPolicy policy;

        public SecurityPolicyActivatedEvent(SecurityPolicy policy) {
            super();
            this.policy = policy;
        }

        public SecurityPolicy getPolicy() {
            return policy;
        }
    }

    /**
     * 策略停用事件
     */
    public static class SecurityPolicyDeactivatedEvent extends DomainEvent {
        private final SecurityPolicy policy;

        public SecurityPolicyDeactivatedEvent(SecurityPolicy policy) {
            super();
            this.policy = policy;
        }

        public SecurityPolicy getPolicy() {
            return policy;
        }
    }

    /**
     * 策略归档事件
     */
    public static class SecurityPolicyArchivedEvent extends DomainEvent {
        private final SecurityPolicy policy;

        public SecurityPolicyArchivedEvent(SecurityPolicy policy) {
            super();
            this.policy = policy;
        }

        public SecurityPolicy getPolicy() {
            return policy;
        }
    }

    /**
     * 策略规则更新事件
     */
    public static class SecurityPolicyRulesUpdatedEvent extends DomainEvent {
        private final SecurityPolicy policy;
        private final List<PolicyRule> oldRules;
        private final List<PolicyRule> newRules;

        public SecurityPolicyRulesUpdatedEvent(SecurityPolicy policy, List<PolicyRule> oldRules, List<PolicyRule> newRules) {
            super();
            this.policy = policy;
            this.oldRules = oldRules;
            this.newRules = newRules;
        }

        public SecurityPolicy getPolicy() {
            return policy;
        }

        public List<PolicyRule> getOldRules() {
            return oldRules;
        }

        public List<PolicyRule> getNewRules() {
            return newRules;
        }
    }

    /**
     * 策略配置更新事件
     */
    public static class SecurityPolicyConfigurationUpdatedEvent extends DomainEvent {
        private final SecurityPolicy policy;
        private final PolicyConfiguration oldConfiguration;
        private final PolicyConfiguration newConfiguration;

        public SecurityPolicyConfigurationUpdatedEvent(SecurityPolicy policy, PolicyConfiguration oldConfiguration, PolicyConfiguration newConfiguration) {
            super();
            this.policy = policy;
            this.oldConfiguration = oldConfiguration;
            this.newConfiguration = newConfiguration;
        }

        public SecurityPolicy getPolicy() {
            return policy;
        }

        public PolicyConfiguration getOldConfiguration() {
            return oldConfiguration;
        }

        public PolicyConfiguration getNewConfiguration() {
            return newConfiguration;
        }
    }

    /**
     * 策略动作更新事件
     */
    public static class SecurityPolicyActionsUpdatedEvent extends DomainEvent {
        private final SecurityPolicy policy;
        private final List<PolicyAction> oldActions;
        private final List<PolicyAction> newActions;

        public SecurityPolicyActionsUpdatedEvent(SecurityPolicy policy, List<PolicyAction> oldActions, List<PolicyAction> newActions) {
            super();
            this.policy = policy;
            this.oldActions = oldActions;
            this.newActions = newActions;
        }

        public SecurityPolicy getPolicy() {
            return policy;
        }

        public List<PolicyAction> getOldActions() {
            return oldActions;
        }

        public List<PolicyAction> getNewActions() {
            return newActions;
        }
    }

    /**
     * 策略执行事件
     */
    public static class SecurityPolicyExecutedEvent extends DomainEvent {
        private final SecurityPolicy policy;
        private final RiskContext context;
        private final PolicyExecutionResult result;

        public SecurityPolicyExecutedEvent(SecurityPolicy policy, RiskContext context, PolicyExecutionResult result) {
            super();
            this.policy = policy;
            this.context = context;
            this.result = result;
        }

        public SecurityPolicy getPolicy() {
            return policy;
        }

        public RiskContext getContext() {
            return context;
        }

        public PolicyExecutionResult getResult() {
            return result;
        }
    }

    // ========== 内部类定义 ==========

    /**
     * 适用范围
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PolicyScope {
        private Set<Long> merchantIds;
        private Set<Long> userIds;
        private Set<String> regions;
        private Set<String> paymentChannels;
        private Set<String> deviceTypes;
        private String description;
    }

    /**
     * 策略规则
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PolicyRule {
        private String ruleId;
        private String ruleName;
        private String condition;
        private String description;
        private Integer priority;
        private Boolean mandatory;
    }

    /**
     * 策略配置
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PolicyConfiguration {
        private Boolean strictMode;
        private Integer maxExecutionTime;
        private Boolean allowExceptions;
        private Map<String, Object> parameters;
    }

    /**
     * 策略动作
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PolicyAction {
        private String actionId;
        private String actionName;
        private ActionType actionType;
        private TriggerCondition triggerCondition;
        private Map<String, Object> parameters;
        private String description;
        private Integer priority;

        public enum TriggerCondition {
            ALL_RULES_PASSED,
            ANY_RULE_FAILED,
            ALWAYS
        }

        public enum ActionType {
            BLOCK_TRANSACTION,
            REQUIRE_ADDITIONAL_VERIFICATION,
            LIMIT_AMOUNT,
            NOTIFY_ADMIN,
            LOG_EVENT,
            UPDATE_RISK_SCORE,
            CUSTOM_ACTION
        }
    }

    /**
     * 策略元数据
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PolicyMetadata {
        private String category;
        private String subcategory;
        private String source;
        private String documentation;
        private Boolean requiresReview;
        private String ownerTeam;
        private String contactEmail;
        private String version;
    }
}