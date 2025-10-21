/**
 * 对账聚合根
 *
 * 管理系统对账的完整生命周期，包括数据收集、差异处理、结果确认等
 *
 * @author PP Team
 * @version 1.0.0
 */

package com.pp.settlement.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 对账聚合根
 */
@Slf4j
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Reconciliation {

    // 对账基本信息
    private String reconciliationId;
    private String reconciliationNo;
    private String reconciliationDate;
    private ReconciliationType reconciliationType;
    private String dataSource;        // 数据源：系统、渠道、银行等

    // 统计信息
    private Integer systemCount;      // 系统交易笔数
    private Integer channelCount;     // 渠道交易笔数
    private Integer matchCount;       // 匹配笔数
    private Integer mismatchCount;    // 差异笔数
    private BigDecimal systemAmount;  // 系统交易总金额
    private BigDecimal channelAmount; // 渠道交易总金额
    private BigDecimal matchAmount;   // 匹配总金额
    private BigDecimal mismatchAmount;// 差异总金额

    // 状态信息
    private ReconciliationStatus status;
    private String currency;

    // 时间信息
    private LocalDateTime reconciliationPeriodStart;
    private LocalDateTime reconciliationPeriodEnd;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;
    private LocalDateTime completedAt;

    // 处理信息
    private String failureReason;
    private String operatorId;
    private String remark;

    // 领域事件
    private final List<ReconciliationEvent> domainEvents = new ArrayList<>();

    /**
     * 对账类型枚举
     */
    public enum ReconciliationType {
        PAYMENT_RECONCILIATION,    // 支付对账
        REFUND_RECONCILIATION,     // 退款对账
        SETTLEMENT_RECONCILIATION, // 结算对账
        FEE_RECONCILIATION,        // 手续费对账
        ACCOUNT_RECONCILIATION     // 账户对账
    }

    /**
     * 对账状态枚举
     */
    public enum ReconciliationStatus {
        PENDING,           // 待处理
        COLLECTING,        // 数据收集中
        PROCESSING,        // 处理中
        MATCHING,          // 匹配中
        REVIEWING,         // 审核中
        COMPLETED,         // 已完成
        FAILED,           // 失败
        CANCELLED         // 已取消
    }

    /**
     * 默认构造函数
     */
    public Reconciliation() {
        this.createdAt = LocalDateTime.now();
        this.status = ReconciliationStatus.PENDING;
        this.currency = "CNY";
        this.systemCount = 0;
        this.channelCount = 0;
        this.matchCount = 0;
        this.mismatchCount = 0;
        this.systemAmount = BigDecimal.ZERO;
        this.channelAmount = BigDecimal.ZERO;
        this.matchAmount = BigDecimal.ZERO;
        this.mismatchAmount = BigDecimal.ZERO;
    }

    /**
     * 创建对账
     */
    public static Reconciliation create(
            String reconciliationDate,
            ReconciliationType reconciliationType,
            String dataSource,
            LocalDateTime periodStart,
            LocalDateTime periodEnd
    ) {
        Reconciliation reconciliation = new Reconciliation();
        reconciliation.reconciliationId = generateReconciliationId();
        reconciliation.reconciliationNo = generateReconciliationNo();
        reconciliation.reconciliationDate = reconciliationDate;
        reconciliation.reconciliationType = reconciliationType;
        reconciliation.dataSource = dataSource;
        reconciliation.reconciliationPeriodStart = periodStart;
        reconciliation.reconciliationPeriodEnd = periodEnd;

        // 添加领域事件
        reconciliation.addDomainEvent(new ReconciliationCreatedEvent(
                reconciliation.reconciliationId,
                reconciliation.reconciliationNo,
                reconciliation.reconciliationType,
                reconciliation.dataSource,
                reconciliation.createdAt
        ));

        log.info("Reconciliation created: {} for date: {}, type: {}, source: {}",
                reconciliation.reconciliationId, reconciliationDate, reconciliationType, dataSource);
        return reconciliation;
    }

    /**
     * 开始数据收集
     */
    public void startCollecting() {
        if (this.status != ReconciliationStatus.PENDING) {
            throw new IllegalStateException("Reconciliation can only start collecting from PENDING status");
        }

        this.status = ReconciliationStatus.COLLECTING;

        // 添加领域事件
        addDomainEvent(new ReconciliationCollectingEvent(
                this.reconciliationId,
                this.reconciliationNo,
                this.reconciliationType,
                this.dataSource,
                LocalDateTime.now()
        ));

        log.info("Reconciliation data collection started: {}", this.reconciliationId);
    }

    /**
     * 开始处理对账
     */
    public void startProcessing(Integer systemCount, Integer channelCount,
                               BigDecimal systemAmount, BigDecimal channelAmount) {
        if (this.status != ReconciliationStatus.COLLECTING) {
            throw new IllegalStateException("Reconciliation can only start processing from COLLECTING status");
        }

        this.status = ReconciliationStatus.PROCESSING;
        this.systemCount = systemCount;
        this.channelCount = channelCount;
        this.systemAmount = systemAmount;
        this.channelAmount = channelAmount;

        // 添加领域事件
        addDomainEvent(new ReconciliationProcessingEvent(
                this.reconciliationId,
                this.reconciliationNo,
                this.reconciliationType,
                this.dataSource,
                systemCount,
                channelCount,
                systemAmount,
                channelAmount,
                LocalDateTime.now()
        ));

        log.info("Reconciliation processing started: {}, system: {}({}), channel: {}({})",
                this.reconciliationId, systemCount, systemAmount, channelCount, channelAmount);
    }

    /**
     * 开始匹配处理
     */
    public void startMatching() {
        if (this.status != ReconciliationStatus.PROCESSING) {
            throw new IllegalStateException("Reconciliation can only start matching from PROCESSING status");
        }

        this.status = ReconciliationStatus.MATCHING;

        log.info("Reconciliation matching started: {}", this.reconciliationId);
    }

    /**
     * 更新匹配结果
     */
    public void updateMatchingResult(Integer matchCount, Integer mismatchCount,
                                     BigDecimal matchAmount, BigDecimal mismatchAmount) {
        if (this.status != ReconciliationStatus.MATCHING) {
            throw new IllegalStateException("Can only update matching result during MATCHING status");
        }

        this.matchCount = matchCount;
        this.mismatchCount = mismatchCount;
        this.matchAmount = matchAmount;
        this.mismatchAmount = mismatchAmount;

        log.info("Reconciliation matching result updated: {}, matches: {}({}), mismatches: {}({})",
                this.reconciliationId, matchCount, matchAmount, mismatchCount, mismatchAmount);
    }

    /**
     * 开始审核（有差异时需要人工审核）
     */
    public void startReviewing(String operatorId) {
        if (this.status != ReconciliationStatus.MATCHING) {
            throw new IllegalStateException("Reconciliation can only start reviewing from MATCHING status");
        }

        if (this.mismatchCount == 0) {
            throw new IllegalStateException("Cannot review reconciliation without mismatches");
        }

        this.status = ReconciliationStatus.REVIEWING;
        this.operatorId = operatorId;

        // 添加领域事件
        addDomainEvent(new ReconciliationReviewingEvent(
                this.reconciliationId,
                this.reconciliationNo,
                this.reconciliationType,
                this.dataSource,
                operatorId,
                this.mismatchCount,
                this.mismatchAmount,
                LocalDateTime.now()
        ));

        log.info("Reconciliation review started: {}, operator: {}, mismatches: {}",
                this.reconciliationId, operatorId, this.mismatchCount);
    }

    /**
     * 完成对账
     */
    public void complete(String operatorId, String remark) {
        if (this.status != ReconciliationStatus.MATCHING && this.status != ReconciliationStatus.REVIEWING) {
            throw new IllegalStateException("Reconciliation can only be completed from MATCHING or REVIEWING status");
        }

        this.status = ReconciliationStatus.COMPLETED;
        this.operatorId = operatorId;
        this.remark = remark;
        this.completedAt = LocalDateTime.now();

        // 添加领域事件
        addDomainEvent(new ReconciliationCompletedEvent(
                this.reconciliationId,
                this.reconciliationNo,
                this.reconciliationType,
                this.dataSource,
                this.systemCount,
                this.channelCount,
                this.matchCount,
                this.mismatchCount,
                this.systemAmount,
                this.channelAmount,
                this.matchAmount,
                this.mismatchAmount,
                operatorId,
                this.completedAt
        ));

        log.info("Reconciliation completed: {}, operator: {}, matches: {}, mismatches: {}",
                this.reconciliationId, operatorId, this.matchCount, this.mismatchCount);
    }

    /**
     * 对账失败
     */
    public void fail(String failureReason) {
        this.status = ReconciliationStatus.FAILED;
        this.failureReason = failureReason;

        // 添加领域事件
        addDomainEvent(new ReconciliationFailedEvent(
                this.reconciliationId,
                this.reconciliationNo,
                this.reconciliationType,
                this.dataSource,
                failureReason,
                LocalDateTime.now()
        ));

        log.error("Reconciliation failed: {}, reason: {}", this.reconciliationId, failureReason);
    }

    /**
     * 取消对账
     */
    public void cancel(String cancelReason, String operatorId) {
        if (this.status == ReconciliationStatus.COMPLETED || this.status == ReconciliationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel completed or already cancelled reconciliation");
        }

        this.status = ReconciliationStatus.CANCELLED;
        this.failureReason = cancelReason;
        this.operatorId = operatorId;

        // 添加领域事件
        addDomainEvent(new ReconciliationCancelledEvent(
                this.reconciliationId,
                this.reconciliationNo,
                this.reconciliationType,
                this.dataSource,
                cancelReason,
                operatorId,
                LocalDateTime.now()
        ));

        log.warn("Reconciliation cancelled: {}, reason: {}, operator: {}",
                this.reconciliationId, cancelReason, operatorId);
    }

    /**
     * 检查是否有差异
     */
    public boolean hasMismatches() {
        return this.mismatchCount != null && this.mismatchCount > 0;
    }

    /**
     * 检查是否需要审核
     */
    public boolean requiresReview() {
        return this.mismatchCount != null && this.mismatchCount > 0;
    }

    /**
     * 获取匹配率
     */
    public double getMatchRate() {
        if (this.systemCount == null || this.systemCount == 0) {
            return 0.0;
        }
        return (double) this.matchCount / this.systemCount * 100;
    }

    /**
     * 获取金额匹配率
     */
    public double getAmountMatchRate() {
        if (this.systemAmount == null || this.systemAmount.compareTo(BigDecimal.ZERO) == 0) {
            return 0.0;
        }
        return this.matchAmount.divide(this.systemAmount, 4, BigDecimal.ROUND_HALF_UP)
                .multiply(new BigDecimal(100)).doubleValue();
    }

    /**
     * 获取状态描述
     */
    public String getStatusDescription() {
        switch (this.status) {
            case PENDING: return "待处理";
            case COLLECTING: return "数据收集中";
            case PROCESSING: return "处理中";
            case MATCHING: return "匹配中";
            case REVIEWING: return "审核中";
            case COMPLETED: return "已完成";
            case FAILED: return "失败";
            case CANCELLED: return "已取消";
            default: return "未知状态";
        }
    }

    /**
     * 获取类型描述
     */
    public String getTypeDescription() {
        switch (this.reconciliationType) {
            case PAYMENT_RECONCILIATION: return "支付对账";
            case REFUND_RECONCILIATION: return "退款对账";
            case SETTLEMENT_RECONCILIATION: return "结算对账";
            case FEE_RECONCILIATION: return "手续费对账";
            case ACCOUNT_RECONCILIATION: return "账户对账";
            default: return "未知类型";
        }
    }

    /**
     * 添加领域事件
     */
    private void addDomainEvent(ReconciliationEvent event) {
        this.domainEvents.add(event);
    }

    /**
     * 获取领域事件
     */
    public List<ReconciliationEvent> getDomainEvents() {
        return new ArrayList<>(this.domainEvents);
    }

    /**
     * 清除领域事件
     */
    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    /**
     * 生成对账ID
     */
    private static String generateReconciliationId() {
        return "REC_" + System.currentTimeMillis() + "_" +
               UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 生成对账单号
     */
    private static String generateReconciliationNo() {
        return "REC" + LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) +
               String.format("%04d", (int)(Math.random() * 10000));
    }

    @Override
    public String toString() {
        return "Reconciliation{" +
                "reconciliationId='" + reconciliationId + '\'' +
                ", reconciliationNo='" + reconciliationNo + '\'' +
                ", reconciliationDate='" + reconciliationDate + '\'' +
                ", reconciliationType=" + reconciliationType +
                ", dataSource='" + dataSource + '\'' +
                ", matchCount=" + matchCount +
                ", mismatchCount=" + mismatchCount +
                ", status=" + status +
                ", createdAt=" + createdAt +
                '}';
    }

    // 领域事件接口
    public interface ReconciliationEvent {
        String getEventId();
        String getReconciliationId();
        String getReconciliationNo();
        ReconciliationType getReconciliationType();
        String getDataSource();
        LocalDateTime getOccurredAt();
    }

    // 对账创建事件
    @Data
    @AllArgsConstructor
    public static class ReconciliationCreatedEvent implements ReconciliationEvent {
        private String eventId;
        private String reconciliationId;
        private String reconciliationNo;
        private ReconciliationType reconciliationType;
        private String dataSource;
        private LocalDateTime occurredAt;

        public ReconciliationCreatedEvent(String reconciliationId, String reconciliationNo,
                                        ReconciliationType reconciliationType, String dataSource, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.reconciliationId = reconciliationId;
            this.reconciliationNo = reconciliationNo;
            this.reconciliationType = reconciliationType;
            this.dataSource = dataSource;
            this.occurredAt = occurredAt;
        }
    }

    // 对账数据收集事件
    @Data
    @AllArgsConstructor
    public static class ReconciliationCollectingEvent implements ReconciliationEvent {
        private String eventId;
        private String reconciliationId;
        private String reconciliationNo;
        private ReconciliationType reconciliationType;
        private String dataSource;
        private LocalDateTime occurredAt;

        public ReconciliationCollectingEvent(String reconciliationId, String reconciliationNo,
                                           ReconciliationType reconciliationType, String dataSource, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.reconciliationId = reconciliationId;
            this.reconciliationNo = reconciliationNo;
            this.reconciliationType = reconciliationType;
            this.dataSource = dataSource;
            this.occurredAt = occurredAt;
        }
    }

    // 对账处理事件
    @Data
    @AllArgsConstructor
    public static class ReconciliationProcessingEvent implements ReconciliationEvent {
        private String eventId;
        private String reconciliationId;
        private String reconciliationNo;
        private ReconciliationType reconciliationType;
        private String dataSource;
        private Integer systemCount;
        private Integer channelCount;
        private BigDecimal systemAmount;
        private BigDecimal channelAmount;
        private LocalDateTime occurredAt;

        public ReconciliationProcessingEvent(String reconciliationId, String reconciliationNo,
                                           ReconciliationType reconciliationType, String dataSource,
                                           Integer systemCount, Integer channelCount,
                                           BigDecimal systemAmount, BigDecimal channelAmount, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.reconciliationId = reconciliationId;
            this.reconciliationNo = reconciliationNo;
            this.reconciliationType = reconciliationType;
            this.dataSource = dataSource;
            this.systemCount = systemCount;
            this.channelCount = channelCount;
            this.systemAmount = systemAmount;
            this.channelAmount = channelAmount;
            this.occurredAt = occurredAt;
        }
    }

    // 对账审核事件
    @Data
    @AllArgsConstructor
    public static class ReconciliationReviewingEvent implements ReconciliationEvent {
        private String eventId;
        private String reconciliationId;
        private String reconciliationNo;
        private ReconciliationType reconciliationType;
        private String dataSource;
        private String operatorId;
        private Integer mismatchCount;
        private BigDecimal mismatchAmount;
        private LocalDateTime occurredAt;

        public ReconciliationReviewingEvent(String reconciliationId, String reconciliationNo,
                                          ReconciliationType reconciliationType, String dataSource,
                                          String operatorId, Integer mismatchCount, BigDecimal mismatchAmount, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.reconciliationId = reconciliationId;
            this.reconciliationNo = reconciliationNo;
            this.reconciliationType = reconciliationType;
            this.dataSource = dataSource;
            this.operatorId = operatorId;
            this.mismatchCount = mismatchCount;
            this.mismatchAmount = mismatchAmount;
            this.occurredAt = occurredAt;
        }
    }

    // 对账完成事件
    @Data
    @AllArgsConstructor
    public static class ReconciliationCompletedEvent implements ReconciliationEvent {
        private String eventId;
        private String reconciliationId;
        private String reconciliationNo;
        private ReconciliationType reconciliationType;
        private String dataSource;
        private Integer systemCount;
        private Integer channelCount;
        private Integer matchCount;
        private Integer mismatchCount;
        private BigDecimal systemAmount;
        private BigDecimal channelAmount;
        private BigDecimal matchAmount;
        private BigDecimal mismatchAmount;
        private String operatorId;
        private LocalDateTime occurredAt;

        public ReconciliationCompletedEvent(String reconciliationId, String reconciliationNo,
                                          ReconciliationType reconciliationType, String dataSource,
                                          Integer systemCount, Integer channelCount, Integer matchCount, Integer mismatchCount,
                                          BigDecimal systemAmount, BigDecimal channelAmount, BigDecimal matchAmount, BigDecimal mismatchAmount,
                                          String operatorId, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.reconciliationId = reconciliationId;
            this.reconciliationNo = reconciliationNo;
            this.reconciliationType = reconciliationType;
            this.dataSource = dataSource;
            this.systemCount = systemCount;
            this.channelCount = channelCount;
            this.matchCount = matchCount;
            this.mismatchCount = mismatchCount;
            this.systemAmount = systemAmount;
            this.channelAmount = channelAmount;
            this.matchAmount = matchAmount;
            this.mismatchAmount = mismatchAmount;
            this.operatorId = operatorId;
            this.occurredAt = occurredAt;
        }
    }

    // 对账失败事件
    @Data
    @AllArgsConstructor
    public static class ReconciliationFailedEvent implements ReconciliationEvent {
        private String eventId;
        private String reconciliationId;
        private String reconciliationNo;
        private ReconciliationType reconciliationType;
        private String dataSource;
        private String failureReason;
        private LocalDateTime occurredAt;

        public ReconciliationFailedEvent(String reconciliationId, String reconciliationNo,
                                       ReconciliationType reconciliationType, String dataSource,
                                       String failureReason, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.reconciliationId = reconciliationId;
            this.reconciliationNo = reconciliationNo;
            this.reconciliationType = reconciliationType;
            this.dataSource = dataSource;
            this.failureReason = failureReason;
            this.occurredAt = occurredAt;
        }
    }

    // 对账取消事件
    @Data
    @AllArgsConstructor
    public static class ReconciliationCancelledEvent implements ReconciliationEvent {
        private String eventId;
        private String reconciliationId;
        private String reconciliationNo;
        private ReconciliationType reconciliationType;
        private String dataSource;
        private String cancelReason;
        private String operatorId;
        private LocalDateTime occurredAt;

        public ReconciliationCancelledEvent(String reconciliationId, String reconciliationNo,
                                          ReconciliationType reconciliationType, String dataSource,
                                          String cancelReason, String operatorId, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.reconciliationId = reconciliationId;
            this.reconciliationNo = reconciliationNo;
            this.reconciliationType = reconciliationType;
            this.dataSource = dataSource;
            this.cancelReason = cancelReason;
            this.operatorId = operatorId;
            this.occurredAt = occurredAt;
        }
    }
}