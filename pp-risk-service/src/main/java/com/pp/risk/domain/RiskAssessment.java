package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.AbstractAggregateRoot;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 风险评估聚合根
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RiskAssessment extends AbstractAggregateRoot<String> {

    /**
     * 评估ID
     */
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
    private AssessmentType assessmentType;

    /**
     * 评估状态
     */
    private AssessmentStatus status;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * IP地址
     */
    private String ipAddress;

    /**
     * 设备指纹
     */
    private String deviceFingerprint;

    /**
     * 地理位置
     */
    private GeoLocation geoLocation;

    /**
     * 总体风险分数
     */
    private BigDecimal overallScore;

    /**
     * 风险等级
     */
    private RiskLevel riskLevel;

    /**
     * 风险决策
     */
    private RiskDecision riskDecision;

    /**
     * 决策原因
     */
    private String decisionReason;

    /**
     * 评估开始时间
     */
    private LocalDateTime assessmentStartTime;

    /**
     * 评估完成时间
     */
    private LocalDateTime assessmentEndTime;

    /**
     * 评估耗时（毫秒）
     */
    private Long assessmentDuration;

    /**
     * 评估版本
     */
    private Integer version;

    /**
     * 评估规则列表
     */
    private List<RuleEvaluation> ruleEvaluations;

    /**
     * 风险因素列表
     */
    private List<RiskFactor> riskFactors;

    /**
     * 缓解措施列表
     */
    private List<ResolutionAction> resolutionActions;

    /**
     * 处理建议
     */
    private String processingSuggestion;

    /**
     * 审核要求
     */
    private String verificationRequirement;

    /**
     * 自动处理标志
     */
    private Boolean autoProcessable;

    /**
     * 需要人工审核
     */
    private Boolean requiresManualReview;

    /**
     * 优先级
     */
    private Integer priority;

    /**
     * 到期时间
     */
    private LocalDateTime expiryTime;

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
     * 构造函数 - 创建新的风险评估
     */
    public RiskAssessment(String eventId, String eventType, AssessmentType assessmentType,
                         Long merchantId, String userId, String ipAddress, String deviceFingerprint) {
        this.assessmentId = generateAssessmentId();
        this.eventId = eventId;
        this.eventType = eventType;
        this.assessmentType = assessmentType;
        this.status = AssessmentStatus.PENDING;
        this.merchantId = merchantId;
        this.userId = userId;
        this.ipAddress = ipAddress;
        this.deviceFingerprint = deviceFingerprint;
        this.overallScore = BigDecimal.ZERO;
        this.riskLevel = RiskLevel.UNKNOWN;
        this.riskDecision = RiskDecision.PENDING;
        this.assessmentStartTime = LocalDateTime.now();
        this.version = 1;
        this.ruleEvaluations = new ArrayList<>();
        this.riskFactors = new ArrayList<>();
        this.resolutionActions = new ArrayList<>();
        this.autoProcessable = false;
        this.requiresManualReview = false;
        this.priority = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.createdBy = "SYSTEM";

        // 设置默认到期时间（24小时后）
        this.expiryTime = LocalDateTime.now().plusHours(24);

        // 发布风险评估创建事件
        registerEvent(new RiskAssessmentCreatedEvent(
                assessmentId,
                eventId,
                assessmentType,
                merchantId,
                userId,
                ipAddress,
                createdAt
        ));
    }

    /**
     * 开始评估
     */
    public void startAssessment() {
        if (this.status != AssessmentStatus.PENDING) {
            throw new IllegalStateException("风险评估状态不允许开始评估: " + this.status);
        }

        this.status = AssessmentStatus.IN_PROGRESS;
        this.assessmentStartTime = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();

        // 发布评估开始事件
        registerEvent(new RiskAssessmentStartedEvent(
                assessmentId,
                eventId,
                assessmentType,
                assessmentStartTime
        ));
    }

    /**
     * 添加规则评估结果
     */
    public void addRuleEvaluation(String ruleId, String ruleName, String ruleType,
                                 BigDecimal ruleScore, boolean triggered, String ruleResult) {
        if (this.status != AssessmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("风险评估状态不允许添加规则评估: " + this.status);
        }

        RuleEvaluation evaluation = RuleEvaluation.builder()
                .ruleId(ruleId)
                .ruleName(ruleName)
                .ruleType(ruleType)
                .score(ruleScore)
                .triggered(triggered)
                .result(ruleResult)
                .evaluationTime(LocalDateTime.now())
                .build();

        this.ruleEvaluations.add(evaluation);
        this.updatedAt = LocalDateTime.now();

        // 发布规则评估事件
        registerEvent(new RuleEvaluationAddedEvent(
                assessmentId,
                ruleId,
                ruleName,
                ruleScore,
                triggered,
                ruleResult
        ));
    }

    /**
     * 添加风险因素
     */
    public void addRiskFactor(String factorType, String factorName, BigDecimal factorScore,
                             String description, Map<String, Object> factorData) {
        if (this.status != AssessmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("风险评估状态不允许添加风险因素: " + this.status);
        }

        RiskFactor factor = RiskFactor.builder()
                .factorId(generateFactorId())
                .factorType(factorType)
                .factorName(factorName)
                .score(factorScore)
                .description(description)
                .factorData(factorData)
                .detectedTime(LocalDateTime.now())
                .build();

        this.riskFactors.add(factor);
        this.updatedAt = LocalDateTime.now();

        // 发布风险因素检测事件
        registerEvent(new RiskFactorDetectedEvent(
                assessmentId,
                factorId,
                factorType,
                factorName,
                factorScore,
                description
        ));
    }

    /**
     * 完成评估
     */
    public void completeAssessment() {
        if (this.status != AssessmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("风险评估状态不允许完成评估: " + this.status);
        }

        this.status = AssessmentStatus.COMPLETED;
        this.assessmentEndTime = LocalDateTime.now();
        this.assessmentDuration = calculateAssessmentDuration();
        this.updatedAt = LocalDateTime.now();

        // 计算最终风险分数和等级
        calculateFinalRiskScore();
        determineRiskLevel();
        makeRiskDecision();
        generateProcessingSuggestion();

        // 发布评估完成事件
        registerEvent(new RiskAssessmentCompletedEvent(
                assessmentId,
                eventId,
                overallScore,
                riskLevel,
                riskDecision,
                assessmentEndTime,
                assessmentDuration
        ));
    }

    /**
     * 失败评估
     */
    public void failAssessment(String errorMessage) {
        if (this.status != AssessmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("风险评估状态不允许失败: " + this.status);
        }

        this.status = AssessmentStatus.FAILED;
        this.assessmentEndTime = LocalDateTime.now();
        this.assessmentDuration = calculateAssessmentDuration();
        this.decisionReason = "评估失败: " + errorMessage;
        this.updatedAt = LocalDateTime.now();

        // 发布评估失败事件
        registerEvent(new RiskAssessmentFailedEvent(
                assessmentId,
                eventId,
                errorMessage,
                assessmentEndTime
        ));
    }

    /**
     * 超时评估
     */
    public void timeoutAssessment() {
        if (this.status != AssessmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("风险评估状态不允许超时: " + this.status);
        }

        this.status = AssessmentStatus.TIMEOUT;
        this.assessmentEndTime = LocalDateTime.now();
        this.assessmentDuration = calculateAssessmentDuration();
        this.decisionReason = "评估超时";
        this.updatedAt = LocalDateTime.now();

        // 发布评估超时事件
        registerEvent(new RiskAssessmentTimeoutEvent(
                assessmentId,
                eventId,
                assessmentEndTime
        ));
    }

    /**
     * 重新评估
     */
    public void reevaluate(String operator) {
        if (this.status != AssessmentStatus.COMPLETED &&
            this.status != AssessmentStatus.FAILED &&
            this.status != AssessmentStatus.TIMEOUT) {
            throw new IllegalStateException("风险评估状态不允许重新评估: " + this.status);
        }

        AssessmentStatus previousStatus = this.status;
        this.status = AssessmentStatus.PENDING;
        this.overallScore = BigDecimal.ZERO;
        this.riskLevel = RiskLevel.UNKNOWN;
        this.riskDecision = RiskDecision.PENDING;
        this.decisionReason = null;
        this.ruleEvaluations.clear();
        this.riskFactors.clear();
        this.resolutionActions.clear();
        this.version = this.version + 1;
        this.updatedBy = operator;
        this.updatedAt = LocalDateTime.now();

        // 发布重新评估事件
        registerEvent(new RiskAssessmentReevaluatedEvent(
                assessmentId,
                eventId,
                previousStatus,
                operator,
                updatedAt
        ));
    }

    /**
     * 添加缓解措施
     */
    public void addResolutionAction(String actionType, String actionDescription, String assignee) {
        ResolutionAction action = ResolutionAction.builder()
                .actionId(generateActionId())
                .actionType(actionType)
                .description(actionDescription)
                .assignee(assignee)
                .status(ResolutionStatus.PENDING)
                .createdTime(LocalDateTime.now())
                .build();

        this.resolutionActions.add(action);
        this.updatedAt = LocalDateTime.now();

        // 发布缓解措施添加事件
        registerEvent(new ResolutionActionAddedEvent(
                assessmentId,
                actionId,
                actionType,
                actionDescription,
                assignee
        ));
    }

    /**
     * 更新地理位置
     */
    public void updateGeoLocation(String country, String region, String city, double latitude, double longitude) {
        this.geoLocation = GeoLocation.builder()
                .country(country)
                .region(region)
                .city(city)
                .latitude(latitude)
                .longitude(longitude)
                .detectedTime(LocalDateTime.now())
                .build();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 计算最终风险分数
     */
    private void calculateFinalRiskScore() {
        // 基于规则评估分数计算
        BigDecimal ruleScoreSum = ruleEvaluations.stream()
                .filter(RuleEvaluation::getTriggered)
                .map(RuleEvaluation::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 基于风险因素分数计算
        BigDecimal factorScoreSum = riskFactors.stream()
                .map(RiskFactor::getScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 综合计算最终分数（规则权重70%，因素权重30%）
        this.overallScore = ruleScoreSum.multiply(BigDecimal.valueOf(0.7))
                .add(factorScoreSum.multiply(BigDecimal.valueOf(0.3)))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 确定风险等级
     */
    private void determineRiskLevel() {
        BigDecimal score = this.overallScore;

        if (score.compareTo(BigDecimal.valueOf(80)) >= 0) {
            this.riskLevel = RiskLevel.HIGH;
        } else if (score.compareTo(BigDecimal.valueOf(60)) >= 0) {
            this.riskLevel = RiskLevel.MEDIUM;
        } else if (score.compareTo(BigDecimal.valueOf(40)) >= 0) {
            this.riskLevel = RiskLevel.LOW;
        } else {
            this.riskLevel = RiskLevel.VERY_LOW;
        }

        // 检查高风险因素
        boolean hasHighRiskFactors = riskFactors.stream()
                .any(factor -> factor.getScore().compareTo(BigDecimal.valueOf(50)) >= 0);

        if (hasHighRiskFactors && this.riskLevel == RiskLevel.LOW) {
            this.riskLevel = RiskLevel.MEDIUM;
        } else if (hasHighRiskFactors) {
            this.riskLevel = RiskLevel.HIGH;
        }
    }

    /**
     * 做出风险决策
     */
    private void makeRiskDecision() {
        switch (riskLevel) {
            case VERY_LOW:
                this.riskDecision = RiskDecision.APPROVE;
                this.autoProcessable = true;
                this.requiresManualReview = false;
                break;
            case LOW:
                this.riskDecision = RiskDecision.APPROVE;
                this.autoProcessable = true;
                this.requiresManualReview = false;
                break;
            case MEDIUM:
                this.riskDecision = RiskDecision.REVIEW;
                this.autoProcessable = false;
                this.requiresManualReview = true;
                break;
            case HIGH:
                this.riskDecision = RiskDecision.REJECT;
                this.autoProcessable = false;
                this.requiresManualReview = true;
                break;
            default:
                this.riskDecision = RiskDecision.PENDING;
                this.autoProcessable = false;
                this.requiresManualReview = true;
        }

        // 设置决策原因
        this.decisionReason = String.format("基于风险等级%s（分数：%s）的决策",
                riskLevel.getDescription(), overallScore.toString());

        // 设置优先级
        this.priority = riskLevel.getPriority();
    }

    /**
     * 生成处理建议
     */
    private void generateProcessingSuggestion() {
        StringBuilder suggestion = new StringBuilder();

        switch (riskDecision) {
            case APPROVE:
                suggestion.append("交易风险较低，可以正常处理。");
                if (autoProcessable) {
                    suggestion.append("建议启用自动化处理。");
                }
                break;
            case REVIEW:
                suggestion.append("交易存在一定风险，建议进行人工审核。");
                suggestion.append("请检查相关风险因素和规则评估结果。");
                break;
            case REJECT:
                suggestion.append("交易风险较高，建议拒绝处理。");
                suggestion.append("请联系客户核实交易信息。");
                break;
            default:
                suggestion.append("无法确定处理建议，请进行人工审核。");
        }

        // 添加具体建议
        if (!riskFactors.isEmpty()) {
            suggestion.append("主要风险因素：");
            riskFactors.stream()
                    .sorted((f1, f2) -> f2.getScore().compareTo(f1.getScore()))
                    .limit(3)
                    .forEach(factor -> suggestion.append(factor.getFactorName()).append("、"));
        }

        this.processingSuggestion = suggestion.toString();
    }

    /**
     * 计算评估耗时
     */
    private Long calculateAssessmentDuration() {
        if (assessmentStartTime != null && assessmentEndTime != null) {
            return java.time.Duration.between(assessmentStartTime, assessmentEndTime).toMillis();
        }
        return null;
    }

    /**
     * 检查是否已过期
     */
    public boolean isExpired() {
        return expiryTime != null && LocalDateTime.now().isAfter(expiryTime);
    }

    /**
     * 检查是否可以重新评估
     */
    public boolean canReevaluate() {
        return status == AssessmentStatus.COMPLETED ||
               status == AssessmentStatus.FAILED ||
               status == AssessmentStatus.TIMEOUT;
    }

    /**
     * 生成评估ID
     */
    private String generateAssessmentId() {
        return "RA-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 生成因素ID
     */
    private String generateFactorId() {
        return "RF-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 生成动作ID
     */
    private String generateActionId() {
        return "AC-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    // ========== 枚举定义 ==========

    /**
     * 评估类型枚举
     */
    public enum AssessmentType {
        TRANSACTION("交易风险评估"),
        USER("用户风险评估"),
        MERCHANT("商户风险评估"),
        DEVICE("设备风险评估"),
        LOCATION("地理位置风险评估"),
        BEHAVIOR("行为风险评估"),
        REAL_TIME("实时风险评估"),
        BATCH("批量风险评估");

        private final String description;

        AssessmentType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 评估状态枚举
     */
    public enum AssessmentStatus {
        PENDING("待评估"),
        IN_PROGRESS("评估中"),
        COMPLETED("已完成"),
        FAILED("评估失败"),
        TIMEOUT("评估超时"),
        CANCELLED("已取消");

        private final String description;

        AssessmentStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 风险等级枚举
     */
    public enum RiskLevel {
        VERY_LOW("极低风险", 10, 1),
        LOW("低风险", 30, 2),
        MEDIUM("中风险", 60, 3),
        HIGH("高风险", 80, 4),
        UNKNOWN("未知风险", 0, 0);

        private final String description;
        private final Integer priority;
        private final Integer scoreThreshold;

        RiskLevel(String description, Integer priority, Integer scoreThreshold) {
            this.description = description;
            this.priority = priority;
            this.scoreThreshold = scoreThreshold;
        }

        public String getDescription() {
            return description;
        }

        public Integer getPriority() {
            return priority;
        }

        public Integer getScoreThreshold() {
            return scoreThreshold;
        }
    }

    /**
     * 风险决策枚举
     */
    public enum RiskDecision {
        APPROVE("批准", "风险较低，可以正常处理"),
        REVIEW("审核", "需要人工审核"),
        REJECT("拒绝", "风险较高，建议拒绝"),
        PENDING("待定", "无法确定处理方式"),
        BLOCK("阻止", "存在严重风险，立即阻止");

        private final String description;
        private final String reason;

        RiskDecision(String description, String reason) {
            this.description = description;
            this.reason = reason;
        }

        public String getDescription() {
            return description;
        }

        public String getReason() {
            return reason;
        }
    }

    /**
     * 解决状态枚举
     */
    public enum ResolutionStatus {
        PENDING("待处理"),
        IN_PROGRESS("处理中"),
        COMPLETED("已完成"),
        FAILED("处理失败"),
        CANCELLED("已取消");

        private final String description;

        ResolutionStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    // ========== 事件类 ==========

    /**
     * 风险评估创建事件
     */
    @Data
    @AllArgsConstructor
    public static class RiskAssessmentCreatedEvent {
        private String assessmentId;
        private String eventId;
        private AssessmentType assessmentType;
        private Long merchantId;
        private String userId;
        private String ipAddress;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 风险评估开始事件
     */
    @Data
    @AllArgsConstructor
    public static class RiskAssessmentStartedEvent {
        private String assessmentId;
        private String eventId;
        private AssessmentType assessmentType;
        private LocalDateTime assessmentStartTime;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 规则评估添加事件
     */
    @Data
    @AllArgsConstructor
    public static class RuleEvaluationAddedEvent {
        private String assessmentId;
        private String ruleId;
        private String ruleName;
        private BigDecimal ruleScore;
        private boolean triggered;
        private String ruleResult;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 风险因素检测事件
     */
    @Data
    @AllArgsConstructor
    public static class RiskFactorDetectedEvent {
        private String assessmentId;
        private String factorId;
        private String factorType;
        private String factorName;
        private BigDecimal factorScore;
        private String description;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 风险评估完成事件
     */
    @Data
    @AllArgsConstructor
    public static class RiskAssessmentCompletedEvent {
        private String assessmentId;
        private String eventId;
        private BigDecimal overallScore;
        private RiskLevel riskLevel;
        private RiskDecision riskDecision;
        private LocalDateTime assessmentEndTime;
        private Long assessmentDuration;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 风险评估失败事件
     */
    @Data
    @AllArgsConstructor
    public static class RiskAssessmentFailedEvent {
        private String assessmentId;
        private String eventId;
        private String errorMessage;
        private LocalDateTime assessmentEndTime;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 风险评估超时事件
     */
    @Data
    @AllArgsConstructor
    public static class RiskAssessmentTimeoutEvent {
        private String assessmentId;
        private String eventId;
        private LocalDateTime assessmentEndTime;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 风险评估重新评估事件
     */
    @Data
    @AllArgsConstructor
    public static class RiskAssessmentReevaluatedEvent {
        private String assessmentId;
        private String eventId;
        private AssessmentStatus previousStatus;
        private String operator;
        private LocalDateTime reevaluatedAt;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    /**
     * 缓解措施添加事件
     */
    @Data
    @AllArgsConstructor
    public static class ResolutionActionAddedEvent {
        private String assessmentId;
        private String actionId;
        private String actionType;
        private String actionDescription;
        private String assignee;
        private LocalDateTime occurredAt = LocalDateTime.now();
    }

    // ========== 内部类定义 ==========

    /**
     * 地理位置
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GeoLocation {
        private String country;
        private String region;
        private String city;
        private double latitude;
        private double longitude;
        private String isp;
        private String timezone;
        private LocalDateTime detectedTime;
    }

    /**
     * 规则评估
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleEvaluation {
        private String ruleId;
        private String ruleName;
        private String ruleType;
        private BigDecimal score;
        private boolean triggered;
        private String result;
        private String evaluationDetails;
        private LocalDateTime evaluationTime;
    }

    /**
     * 风险因素
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RiskFactor {
        private String factorId;
        private String factorType;
        private String factorName;
        private BigDecimal score;
        private String description;
        private Map<String, Object> factorData;
        private LocalDateTime detectedTime;
    }

    /**
     * 缓解措施
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResolutionAction {
        private String actionId;
        private String actionType;
        private String description;
        private String assignee;
        private ResolutionStatus status;
        private LocalDateTime createdTime;
        private LocalDateTime completedTime;
        private String result;
    }
}