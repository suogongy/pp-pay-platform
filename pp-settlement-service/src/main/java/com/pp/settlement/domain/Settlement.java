/**
 * 结算聚合根
 *
 * 管理商户结算的完整生命周期，包括对账、清算、打款等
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
 * 结算聚合根
 */
@Slf4j
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Settlement {

    // 结算基本信息
    private String settlementId;
    private String settlementNo;
    private Long merchantId;
    private String settlementDate;

    // 金额信息
    private BigDecimal totalAmount;        // 总交易金额
    private BigDecimal totalFee;           // 总手续费
    private BigDecimal netAmount;          // 净结算金额
    private BigDecimal refundAmount;       // 退款金额
    private BigDecimal chargebackAmount;   // 撤单金额
    private BigDecimal actualAmount;       // 实际结算金额

    // 状态信息
    private SettlementStatus status;
    private String currency;

    // 时间信息
    private LocalDateTime settlementPeriodStart;
    private LocalDateTime settlementPeriodEnd;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;
    private LocalDateTime completedAt;

    // 处理信息
    private String failureReason;
    private String channelBatchId;
    private String channelResponseCode;
    private String channelResponseMessage;

    // 统计信息
    private Integer transactionCount;
    private Integer successCount;
    private Integer failedCount;
    private Integer refundCount;

    // 领域事件
    private final List<SettlementEvent> domainEvents = new ArrayList<>();

    /**
     * 结算状态枚举
     */
    public enum SettlementStatus {
        PENDING,           // 待处理
        PROCESSING,        // 处理中
        COMPLETED,         // 已完成
        FAILED,           // 失败
        CANCELLED         // 已取消
    }

    /**
     * 默认构造函数
     */
    public Settlement() {
        this.createdAt = LocalDateTime.now();
        this.status = SettlementStatus.PENDING;
        this.currency = "CNY";
        this.transactionCount = 0;
        this.successCount = 0;
        this.failedCount = 0;
        this.refundCount = 0;
    }

    /**
     * 创建结算
     */
    public static Settlement create(
            Long merchantId,
            String settlementDate,
            BigDecimal totalAmount,
            BigDecimal totalFee,
            BigDecimal refundAmount,
            BigDecimal chargebackAmount,
            Integer transactionCount,
            Integer successCount,
            Integer failedCount,
            Integer refundCount,
            LocalDateTime periodStart,
            LocalDateTime periodEnd
    ) {
        Settlement settlement = new Settlement();
        settlement.settlementId = generateSettlementId();
        settlement.settlementNo = generateSettlementNo();
        settlement.merchantId = merchantId;
        settlement.settlementDate = settlementDate;
        settlement.totalAmount = totalAmount;
        settlement.totalFee = totalFee;
        settlement.refundAmount = refundAmount;
        settlement.chargebackAmount = chargebackAmount;
        settlement.transactionCount = transactionCount;
        settlement.successCount = successCount;
        settlement.failedCount = failedCount;
        settlement.refundCount = refundCount;
        settlement.settlementPeriodStart = periodStart;
        settlement.settlementPeriodEnd = periodEnd;

        // 计算净结算金额
        settlement.netAmount = totalAmount.subtract(totalFee).subtract(refundAmount).subtract(chargebackAmount);

        // 添加领域事件
        settlement.addDomainEvent(new SettlementCreatedEvent(
                settlement.settlementId,
                settlement.merchantId,
                settlement.settlementDate,
                settlement.netAmount,
                settlement.createdAt
        ));

        log.info("Settlement created: {} for merchant: {}, amount: {}",
                settlement.settlementId, merchantId, settlement.netAmount);
        return settlement;
    }

    /**
     * 开始处理结算
     */
    public void startProcessing() {
        if (this.status != SettlementStatus.PENDING) {
            throw new IllegalStateException("Settlement can only be started from PENDING status");
        }

        this.status = SettlementStatus.PROCESSING;
        this.processedAt = LocalDateTime.now();

        // 添加领域事件
        addDomainEvent(new SettlementProcessingEvent(
                this.settlementId,
                this.merchantId,
                this.settlementDate,
                this.netAmount,
                this.processedAt
        ));

        log.info("Settlement processing started: {}", this.settlementId);
    }

    /**
     * 完成结算
     */
    public void complete(String channelBatchId, String responseCode, String responseMessage) {
        if (this.status != SettlementStatus.PROCESSING) {
            throw new IllegalStateException("Settlement can only be completed from PROCESSING status");
        }

        this.status = SettlementStatus.COMPLETED;
        this.channelBatchId = channelBatchId;
        this.channelResponseCode = responseCode;
        this.channelResponseMessage = responseMessage;
        this.completedAt = LocalDateTime.now();

        // 添加领域事件
        addDomainEvent(new SettlementCompletedEvent(
                this.settlementId,
                this.merchantId,
                this.settlementDate,
                this.netAmount,
                this.channelBatchId,
                this.completedAt
        ));

        log.info("Settlement completed: {}, batchId: {}", this.settlementId, channelBatchId);
    }

    /**
     * 结算失败
     */
    public void fail(String failureReason, String errorCode) {
        this.status = SettlementStatus.FAILED;
        this.failureReason = failureReason;
        this.channelResponseCode = errorCode;

        // 添加领域事件
        addDomainEvent(new SettlementFailedEvent(
                this.settlementId,
                this.merchantId,
                this.settlementDate,
                this.netAmount,
                failureReason,
                errorCode,
                LocalDateTime.now()
        ));

        log.error("Settlement failed: {}, reason: {}", this.settlementId, failureReason);
    }

    /**
     * 取消结算
     */
    public void cancel(String cancelReason) {
        if (this.status == SettlementStatus.COMPLETED || this.status == SettlementStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel completed or already cancelled settlement");
        }

        this.status = SettlementStatus.CANCELLED;
        this.failureReason = cancelReason;

        // 添加领域事件
        addDomainEvent(new SettlementCancelledEvent(
                this.settlementId,
                this.merchantId,
                this.settlementDate,
                this.netAmount,
                cancelReason,
                LocalDateTime.now()
        ));

        log.warn("Settlement cancelled: {}, reason: {}", this.settlementId, cancelReason);
    }

    /**
     * 更新实际结算金额
     */
    public void updateActualAmount(BigDecimal actualAmount) {
        if (this.status != SettlementStatus.PROCESSING) {
            throw new IllegalStateException("Can only update actual amount during PROCESSING status");
        }

        this.actualAmount = actualAmount;
        log.info("Settlement actual amount updated: {}, amount: {}", this.settlementId, actualAmount);
    }

    /**
     * 检查是否可以处理
     */
    public boolean canProcess() {
        return this.status == SettlementStatus.PENDING;
    }

    /**
     * 检查是否已完成
     */
    public boolean isCompleted() {
        return this.status == SettlementStatus.COMPLETED;
    }

    /**
     * 检查是否失败
     */
    public boolean isFailed() {
        return this.status == SettlementStatus.FAILED;
    }

    /**
     * 获取状态描述
     */
    public String getStatusDescription() {
        switch (this.status) {
            case PENDING: return "待处理";
            case PROCESSING: return "处理中";
            case COMPLETED: return "已完成";
            case FAILED: return "失败";
            case CANCELLED: return "已取消";
            default: return "未知状态";
        }
    }

    /**
     * 添加领域事件
     */
    private void addDomainEvent(SettlementEvent event) {
        this.domainEvents.add(event);
    }

    /**
     * 获取领域事件
     */
    public List<SettlementEvent> getDomainEvents() {
        return new ArrayList<>(this.domainEvents);
    }

    /**
     * 清除领域事件
     */
    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    /**
     * 生成结算ID
     */
    private static String generateSettlementId() {
        return "STL_" + System.currentTimeMillis() + "_" +
               UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * 生成结算单号
     */
    private static String generateSettlementNo() {
        return "STL" + LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) +
               String.format("%04d", (int)(Math.random() * 10000));
    }

    @Override
    public String toString() {
        return "Settlement{" +
                "settlementId='" + settlementId + '\'' +
                ", settlementNo='" + settlementNo + '\'' +
                ", merchantId=" + merchantId +
                ", settlementDate='" + settlementDate + '\'' +
                ", netAmount=" + netAmount +
                ", status=" + status +
                ", createdAt=" + createdAt +
                '}';
    }

    // 领域事件接口
    public interface SettlementEvent {
        String getEventId();
        String getSettlementId();
        Long getMerchantId();
        LocalDateTime getOccurredAt();
    }

    // 结算创建事件
    @Data
    @AllArgsConstructor
    public static class SettlementCreatedEvent implements SettlementEvent {
        private String eventId;
        private String settlementId;
        private Long merchantId;
        private String settlementDate;
        private BigDecimal amount;
        private LocalDateTime occurredAt;

        public SettlementCreatedEvent(String settlementId, Long merchantId,
                                    String settlementDate, BigDecimal amount, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.settlementId = settlementId;
            this.merchantId = merchantId;
            this.settlementDate = settlementDate;
            this.amount = amount;
            this.occurredAt = occurredAt;
        }
    }

    // 结算处理事件
    @Data
    @AllArgsConstructor
    public static class SettlementProcessingEvent implements SettlementEvent {
        private String eventId;
        private String settlementId;
        private Long merchantId;
        private String settlementDate;
        private BigDecimal amount;
        private LocalDateTime occurredAt;

        public SettlementProcessingEvent(String settlementId, Long merchantId,
                                       String settlementDate, BigDecimal amount, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.settlementId = settlementId;
            this.merchantId = merchantId;
            this.settlementDate = settlementDate;
            this.amount = amount;
            this.occurredAt = occurredAt;
        }
    }

    // 结算完成事件
    @Data
    @AllArgsConstructor
    public static class SettlementCompletedEvent implements SettlementEvent {
        private String eventId;
        private String settlementId;
        private Long merchantId;
        private String settlementDate;
        private BigDecimal amount;
        private String channelBatchId;
        private LocalDateTime occurredAt;

        public SettlementCompletedEvent(String settlementId, Long merchantId, String settlementDate,
                                      BigDecimal amount, String channelBatchId, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.settlementId = settlementId;
            this.merchantId = merchantId;
            this.settlementDate = settlementDate;
            this.amount = amount;
            this.channelBatchId = channelBatchId;
            this.occurredAt = occurredAt;
        }
    }

    // 结算失败事件
    @Data
    @AllArgsConstructor
    public static class SettlementFailedEvent implements SettlementEvent {
        private String eventId;
        private String settlementId;
        private Long merchantId;
        private String settlementDate;
        private BigDecimal amount;
        private String failureReason;
        private String errorCode;
        private LocalDateTime occurredAt;

        public SettlementFailedEvent(String settlementId, Long merchantId, String settlementDate,
                                    BigDecimal amount, String failureReason, String errorCode, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.settlementId = settlementId;
            this.merchantId = merchantId;
            this.settlementDate = settlementDate;
            this.amount = amount;
            this.failureReason = failureReason;
            this.errorCode = errorCode;
            this.occurredAt = occurredAt;
        }
    }

    // 结算取消事件
    @Data
    @AllArgsConstructor
    public static class SettlementCancelledEvent implements SettlementEvent {
        private String eventId;
        private String settlementId;
        private Long merchantId;
        private String settlementDate;
        private BigDecimal amount;
        private String cancelReason;
        private LocalDateTime occurredAt;

        public SettlementCancelledEvent(String settlementId, Long merchantId, String settlementDate,
                                       BigDecimal amount, String cancelReason, LocalDateTime occurredAt) {
            this.eventId = UUID.randomUUID().toString();
            this.settlementId = settlementId;
            this.merchantId = merchantId;
            this.settlementDate = settlementDate;
            this.amount = amount;
            this.cancelReason = cancelReason;
            this.occurredAt = occurredAt;
        }
    }
}