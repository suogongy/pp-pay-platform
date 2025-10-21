/**
 * 风险评估聚合根
 *
 * 管理风险评估的完整生命周期，包括风险识别、评估、决策和监控
 */

package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.domain.DomainEvents;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 风险评估聚合根
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskAssessment {

    /**
     * 评估ID
     */
    @Id
    private String assessmentId;

    /**
     * 关联的事件ID（支付订单ID、交易ID等）
     */
    private String eventId;

    /**
     * 事件类型
     */
    private String eventType;

    /**
     * 评估类型
     */
    private RiskAssessmentType assessmentType;

    /**
     * 评估状态
     */
    private RiskAssessmentStatus status;

    /**
     * 风险等级
     */
    private RiskLevel riskLevel;

    /**
     * 风险评分（0-100）
     */
    private Integer riskScore;

    /**
     * 评估决策
     */
    private RiskDecision decision;

    /**
     * 决策原因
     */
    private String decisionReason;

    /**
     * 触发的风险规则列表
     */
    private List<TriggeredRule> triggeredRules;

    /**
     * 评估因素
     */
    private Map<String, Object> assessmentFactors;

    /**
     * 评估数据
     */
    private Map<String, Object> assessmentData;

    /**
     * 用户信息
     */
    private UserInfo userInfo;

    /**
     * 设备信息
     */
    private DeviceInfo deviceInfo;

    /**
     * 交易信息
     */
    private TransactionInfo transactionInfo;

    /**
     * 商户信息
     */
    private MerchantInfo merchantInfo;

    /**
     * 处理动作
     */
    private List<RiskAction> actions;

    /**
     * 审核状态
     */
    private ReviewStatus reviewStatus;

    /**
     * 审核人
     */
    private String reviewedBy;

    /**
     * 审核时间
     */
    private LocalDateTime reviewedAt;

    /**
     * 审核意见
     */
    private String reviewComments;

    /**
     * 评估开始时间
     */
    private LocalDateTime startedAt;

    /**
     * 评估完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 下次评估时间
     */
    private LocalDateTime nextAssessmentAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 版本号（乐观锁）
     */
    private Long version;

    /**
     * 领域事件列表
     */
    private transient final List<Object> domainEvents = new ArrayList<>();

    /**
     * 创建风险评估
     */
    public static RiskAssessment create(String eventId, String eventType, RiskAssessmentType assessmentType,
                                       UserInfo userInfo, DeviceInfo deviceInfo,
                                       TransactionInfo transactionInfo, MerchantInfo merchantInfo) {
        RiskAssessment assessment = RiskAssessment.builder()
                .assessmentId(UUID.randomUUID().toString())
                .eventId(eventId)
                .eventType(eventType)
                .assessmentType(assessmentType)
                .status(RiskAssessmentStatus.PENDING)
                .riskLevel(RiskLevel.UNKNOWN)
                .riskScore(0)
                .decision(RiskDecision.PENDING)
                .triggeredRules(new ArrayList<>())
                .assessmentFactors(new HashMap<>())
                .assessmentData(new HashMap<>())
                .userInfo(userInfo)
                .deviceInfo(deviceInfo)
                .transactionInfo(transactionInfo)
                .merchantInfo(merchantInfo)
                .actions(new ArrayList<>())
                .reviewStatus(ReviewStatus.PENDING)
                .startedAt(LocalDateTime.now())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .version(1L)
                .build();

        // 发布风险评估创建事件
        assessment.addDomainEvent(new RiskAssessmentCreatedEvent(
                assessment.getAssessmentId(),
                assessment.getEventId(),
                assessment.getEventType(),
                assessment.getAssessmentType(),
                assessment.getUserInfo().getUserId(),
                LocalDateTime.now()
        ));

        return assessment;
    }

    /**
     * 开始评估
     */
    public void startAssessment() {
        if (status != RiskAssessmentStatus.PENDING) {
            throw new IllegalStateException("只能对待评估状态的风险评估开始评估");
        }

        this.status = RiskAssessmentStatus.ASSESSING;
        this.startedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布评估开始事件
        addDomainEvent(new RiskAssessmentStartedEvent(
                assessmentId,
                eventId,
                eventType,
                assessmentType,
                startedAt
        ));
    }

    /**
     * 完成评估
     */
    public void completeAssessment(RiskLevel riskLevel, Integer riskScore, RiskDecision decision,
                                  String decisionReason, List<TriggeredRule> triggeredRules,
                                  Map<String, Object> assessmentFactors, Map<String, Object> assessmentData) {
        if (status != RiskAssessmentStatus.ASSESSING) {
            throw new IllegalStateException("只能对正在评估状态的风险评估完成评估");
        }

        this.status = RiskAssessmentStatus.COMPLETED;
        this.riskLevel = riskLevel;
        this.riskScore = riskScore;
        this.decision = decision;
        this.decisionReason = decisionReason;
        this.triggeredRules = triggeredRules != null ? new ArrayList<>(triggeredRules) : new ArrayList<>();
        this.assessmentFactors = assessmentFactors != null ? new HashMap<>(assessmentFactors) : new HashMap<>();
        this.assessmentData = assessmentData != null ? new HashMap<>(assessmentData) : new HashMap<>();
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布评估完成事件
        addDomainEvent(new RiskAssessmentCompletedEvent(
                assessmentId,
                eventId,
                eventType,
                riskLevel,
                riskScore,
                decision,
                decisionReason,
                triggeredRules,
                completedAt
        ));

        // 自动执行风险动作
        executeRiskActions(decision);
    }

    /**
     * 更新评估决策
     */
    public void updateDecision(RiskDecision newDecision, String reason, String updatedBy) {
        if (status != RiskAssessmentStatus.COMPLETED) {
            throw new IllegalStateException("只能对已完成状态的风险评估更新决策");
        }

        RiskDecision oldDecision = this.decision;
        this.decision = newDecision;
        this.decisionReason = reason;
        this.updatedAt = LocalDateTime.now();

        // 发布决策更新事件
        addDomainEvent(new RiskDecisionUpdatedEvent(
                assessmentId,
                eventId,
                oldDecision,
                newDecision,
                reason,
                updatedBy,
                LocalDateTime.now()
        ));
    }

    /**
     * 提交审核
     */
    public void submitForReview(String reason) {
        if (status != RiskAssessmentStatus.COMPLETED) {
            throw new IllegalStateException("只能对已完成状态的风险评估提交审核");
        }

        this.reviewStatus = ReviewStatus.SUBMITTED;
        this.updatedAt = LocalDateTime.now();

        // 发布审核提交事件
        addDomainEvent(new RiskAssessmentSubmittedForReviewEvent(
                assessmentId,
                eventId,
                riskLevel,
                decision,
                reason,
                LocalDateTime.now()
        ));
    }

    /**
     * 完成审核
     */
    public void completeReview(ReviewStatus reviewStatus, String reviewedBy, String reviewComments) {
        if (this.reviewStatus != ReviewStatus.SUBMITTED) {
            throw new IllegalStateException("只能对已提交审核状态的风险评估完成审核");
        }

        this.reviewStatus = reviewStatus;
        this.reviewedBy = reviewedBy;
        this.reviewComments = reviewComments;
        this.reviewedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布审核完成事件
        addDomainEvent(new RiskAssessmentReviewCompletedEvent(
                assessmentId,
                eventId,
                reviewStatus,
                reviewedBy,
                reviewComments,
                reviewedAt
        ));

        // 如果审核通过，自动执行相应动作
        if (reviewStatus == ReviewStatus.APPROVED) {
            handleApprovedReview();
        } else if (reviewStatus == ReviewStatus.REJECTED) {
            handleRejectedReview();
        }
    }

    /**
     * 添加风险动作
     */
    public void addRiskAction(RiskActionType actionType, String description, Map<String, Object> actionData) {
        RiskAction action = RiskAction.builder()
                .actionId(UUID.randomUUID().toString())
                .actionType(actionType)
                .description(description)
                .actionData(actionData != null ? new HashMap<>(actionData) : new HashMap<>())
                .status(RiskActionStatus.PENDING)
                .createdAt(LocalDateTime.now())
                .build();

        this.actions.add(action);
        this.updatedAt = LocalDateTime.now();

        // 发布动作添加事件
        addDomainEvent(new RiskActionAddedEvent(
                assessmentId,
                action.getActionId(),
                actionType,
                description,
                LocalDateTime.now()
        ));
    }

    /**
     * 更新动作状态
     */
    public void updateActionStatus(String actionId, RiskActionStatus status, String result) {
        RiskAction action = findActionById(actionId);
        if (action == null) {
            throw new IllegalArgumentException("动作不存在: " + actionId);
        }

        RiskActionStatus oldStatus = action.getStatus();
        action.setStatus(status);
        action.setResult(result);
        action.setUpdatedAt(LocalDateTime.now());
        this.updatedAt = LocalDateTime.now();

        // 发布动作状态更新事件
        addDomainEvent(new RiskActionStatusUpdatedEvent(
                assessmentId,
                actionId,
                oldStatus,
                status,
                result,
                LocalDateTime.now()
        ));
    }

    /**
     * 重新评估
     */
    public void reassessment(String reason) {
        if (status != RiskAssessmentStatus.COMPLETED) {
            throw new IllegalStateException("只能对已完成状态的风险评估重新评估");
        }

        this.status = RiskAssessmentStatus.REASSESSMENT;
        this.startedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布重新评估事件
        addDomainEvent(new RiskAssessmentReassessmentEvent(
                assessmentId,
                eventId,
                reason,
                LocalDateTime.now()
        ));
    }

    /**
     * 取消评估
     */
    public void cancel(String reason) {
        if (status == RiskAssessmentStatus.CANCELLED) {
            throw new IllegalStateException("评估已取消");
        }

        this.status = RiskAssessmentStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();

        // 发布评估取消事件
        addDomainEvent(new RiskAssessmentCancelledEvent(
                assessmentId,
                eventId,
                reason,
                LocalDateTime.now()
        ));
    }

    /**
     * 计划下次评估
     */
    public void scheduleNextAssessment(LocalDateTime nextAssessmentTime) {
        this.nextAssessmentAt = nextAssessmentTime;
        this.updatedAt = LocalDateTime.now();

        // 发布下次评估计划事件
        addDomainEvent(new NextAssessmentScheduledEvent(
                assessmentId,
                eventId,
                nextAssessmentTime,
                LocalDateTime.now()
        ));
    }

    /**
     * 执行风险动作
     */
    private void executeRiskActions(RiskDecision decision) {
        switch (decision) {
            case APPROVE:
                // 审核通过，无需特殊动作
                break;
            case REJECT:
                addRiskAction(RiskActionType.BLOCK_TRANSACTION, "交易被拒绝", 
                        Map.of("reason", decisionReason, "riskScore", riskScore));
                break;
            case MANUAL_REVIEW:
                addRiskAction(RiskActionType.ESCALATE_TO_REVIEW, "需要人工审核", 
                        Map.of("reason", decisionReason, "riskScore", riskScore));
                break;
            case FRAUD_ALERT:
                addRiskAction(RiskActionType.FRAUD_ALERT, "欺诈警报", 
                        Map.of("reason", decisionReason, "riskScore", riskScore));
                addRiskAction(RiskActionType.BLOCK_TRANSACTION, "交易被冻结", 
                        Map.of("reason", "高风险交易，需要人工审核"));
                break;
        }
    }

    /**
     * 处理审核通过
     */
    private void handleApprovedReview() {
        // 审核通过后的处理逻辑
        addDomainEvent(new RiskAssessmentApprovedEvent(
                assessmentId,
                eventId,
                decision,
                reviewedBy,
                LocalDateTime.now()
        ));
    }

    /**
     * 处理审核拒绝
     */
    private void handleRejectedReview() {
        // 审核拒绝后的处理逻辑
        addDomainEvent(new RiskAssessmentRejectedEvent(
                assessmentId,
                eventId,
                decision,
                reviewComments,
                reviewedBy,
                LocalDateTime.now()
        ));
    }

    /**
     * 查找动作
     */
    private RiskAction findActionById(String actionId) {
        return actions.stream()
                .filter(action -> action.getActionId().equals(actionId))
                .findFirst()
                .orElse(null);
    }

    /**
     * 添加领域事件
     */
    private void addDomainEvent(Object event) {
        domainEvents.add(event);
    }

    /**
     * 获取领域事件
     */
    @DomainEvents
    public List<Object> getDomainEvents() {
        return new ArrayList<>(domainEvents);
    }

    /**
     * 清空领域事件
     */
    public void clearDomainEvents() {
        domainEvents.clear();
    }

    // 业务方法

    /**
     * 是否可以重新评估
     */
    public boolean canReassess() {
        return status == RiskAssessmentStatus.COMPLETED;
    }

    /**
     * 是否需要人工审核
     */
    public boolean needsManualReview() {
        return decision == RiskDecision.MANUAL_REVIEW || 
               riskLevel == RiskLevel.HIGH || 
               riskLevel == RiskLevel.CRITICAL;
    }

    /**
     * 是否已完成
     */
    public boolean isCompleted() {
        return status == RiskAssessmentStatus.COMPLETED;
    }

    /**
     * 是否有正在进行的动作
     */
    public boolean hasPendingActions() {
        return actions.stream()
                .anyMatch(action -> action.getStatus() == RiskActionStatus.PENDING ||
                                   action.getStatus() == RiskActionStatus.IN_PROGRESS);
    }

    /**
     * 获取风险等级描述
     */
    public String getRiskLevelDescription() {
        return riskLevel != null ? riskLevel.getDescription() : "未知";
    }

    /**
     * 获取决策描述
     */
    public String getDecisionDescription() {
        return decision != null ? decision.getDescription() : "待决策";
    }

    // 枚举定义

    /**
     * 风险评估类型
     */
    public enum RiskAssessmentType {
        PAYMENT_TRANSACTION("支付交易"),
        USER_REGISTRATION("用户注册"),
        LOGIN_ATTEMPT("登录尝试"),
        MERCHANT_ONBOARDING("商户入驻"),
        TRANSACTION_PATTERN("交易模式"),
        DEVICE_FINGERPRINT("设备指纹"),
        BEHAVIOR_ANALYSIS("行为分析");

        private final String description;

        RiskAssessmentType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 风险评估状态
     */
    public enum RiskAssessmentStatus {
        PENDING("待评估"),
        ASSESSING("评估中"),
        COMPLETED("已完成"),
        REASSESSMENT("重新评估"),
        CANCELLED("已取消");

        private final String description;

        RiskAssessmentStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 风险等级
     */
    public enum RiskLevel {
        UNKNOWN("未知", 0),
        LOW("低风险", 1),
        MEDIUM("中风险", 2),
        HIGH("高风险", 3),
        CRITICAL("极高风险", 4);

        private final String description;
        private final int level;

        RiskLevel(String description, int level) {
            this.description = description;
            this.level = level;
        }

        public String getDescription() {
            return description;
        }

        public int getLevel() {
            return level;
        }
    }

    /**
     * 风险决策
     */
    public enum RiskDecision {
        PENDING("待决策"),
        APPROVE("审核通过"),
        REJECT("拒绝"),
        MANUAL_REVIEW("人工审核"),
        FRAUD_ALERT("欺诈警报");

        private final String description;

        RiskDecision(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 审核状态
     */
    public enum ReviewStatus {
        PENDING("待审核"),
        SUBMITTED("已提交"),
        IN_REVIEW("审核中"),
        APPROVED("已通过"),
        REJECTED("已拒绝"),
        CANCELLED("已取消");

        private final String description;

        ReviewStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 风险动作类型
     */
    public enum RiskActionType {
        BLOCK_TRANSACTION("阻止交易"),
        FREEZE_ACCOUNT("冻结账户"),
        ADD_TO_WATCHLIST("加入观察名单"),
        ESCALATE_TO_REVIEW("提交审核"),
        FRAUD_ALERT("欺诈警报"),
        ADDITIONAL_VERIFICATION("额外验证"),
        LIMIT_TRANSACTION("限制交易"),
        MONITOR_USER("监控用户");

        private final String description;

        RiskActionType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 风险动作状态
     */
    public enum RiskActionStatus {
        PENDING("待执行"),
        IN_PROGRESS("执行中"),
        COMPLETED("已完成"),
        FAILED("执行失败"),
        CANCELLED("已取消");

        private final String description;

        RiskActionStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    // 嵌套类定义

    /**
     * 触发的规则
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TriggeredRule {
        private String ruleId;
        private String ruleName;
        private String ruleType;
        private Integer ruleWeight;
        private Integer ruleScore;
        private String ruleCondition;
        private Map<String, Object> ruleData;
        private LocalDateTime triggeredAt;
    }

    /**
     * 用户信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserInfo {
        private String userId;
        private String userName;
        private String email;
        private String phone;
        private String userType;
        private String registrationTime;
        private String registrationIp;
        private String registrationDevice;
        private Integer accountAge;
        private Boolean isVerified;
        private String riskLevel;
        private Map<String, Object> attributes;
    }

    /**
     * 设备信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeviceInfo {
        private String deviceId;
        private String deviceType;
        private String deviceFingerprint;
        private String operatingSystem;
        private String browser;
        private String ip;
        private String location;
        private String isp;
        private Boolean isProxy;
        private Boolean isVpn;
        private Boolean isTor;
        private Integer deviceRiskScore;
        private Map<String, Object> attributes;
    }

    /**
     * 交易信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TransactionInfo {
        private String transactionId;
        private String transactionType;
        private java.math.BigDecimal amount;
        private String currency;
        private String paymentMethod;
        private String paymentChannel;
        private String merchantId;
        private String description;
        private String sourceAccount;
        private String destinationAccount;
        private LocalDateTime transactionTime;
        private Map<String, Object> attributes;
    }

    /**
     * 商户信息
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MerchantInfo {
        private String merchantId;
        private String merchantName;
        private String businessType;
        private String registrationTime;
        private String licenseNumber;
        private String riskLevel;
        private Boolean isActive;
        private Map<String, Object> attributes;
    }

    /**
     * 风险动作
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RiskAction {
        private String actionId;
        private RiskActionType actionType;
        private String description;
        private Map<String, Object> actionData;
        private RiskActionStatus status;
        private String result;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private LocalDateTime executedAt;
        private String executedBy;
    }
}