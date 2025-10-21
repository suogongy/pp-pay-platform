package com.pp.payment.aggregate;

import com.alibaba.fastjson.JSON;
import com.pp.payment.event.DomainEvent;
import com.pp.payment.event.payment.*;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 支付交易聚合根
 *
 * 基于DDD设计模式的支付交易聚合根，负责管理支付交易的生命周期
 * 通过事件溯源模式记录所有状态变更，支持状态重建和快照
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Data
public class PaymentTransactionAggregate {

    // 聚合根标识
    private String transactionId;
    private String orderId;
    private Long merchantId;
    private String customerId;

    // 金额信息
    private BigDecimal amount;
    private String currency;
    private BigDecimal actualAmount;
    private BigDecimal feeAmount;

    // 支付信息
    private String paymentMethod;
    private String channelId;
    private String channelTransactionId;
    private String channelOrderId;

    // 状态信息
    private PaymentStatus status;
    private String subStatus;
    private String failureReason;

    // 时间信息
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime expiredAt;
    private LocalDateTime completedAt;

    // 扩展信息
    private String metadata;
    private String clientIp;
    private String userAgent;
    private String deviceInfo;
    private Integer riskScore;

    // 版本控制
    private final AtomicLong version = new AtomicLong(0);
    private Long uncommittedVersion = 0L;

    // 事件存储
    private final List<DomainEvent> uncommittedEvents = new ArrayList<>();

    /**
     * 创建支付交易聚合根
     */
    public PaymentTransactionAggregate() {
        this.status = PaymentStatus.PENDING;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 通过事件重建聚合根
     */
    public static PaymentTransactionAggregate fromEvents(List<DomainEvent> events) {
        PaymentTransactionAggregate aggregate = new PaymentTransactionAggregate();

        for (DomainEvent event : events) {
            aggregate.applyEvent(event, false);
        }

        // 设置版本号为最后处理的事件版本
        if (!events.isEmpty()) {
            aggregate.version.set(events.get(events.size() - 1).getVersion());
        }

        return aggregate;
    }

    /**
     * 从快照重建聚合根
     */
    public static PaymentTransactionAggregate fromSnapshot(PaymentTransactionSnapshot snapshot,
                                                          List<DomainEvent> eventsAfterSnapshot) {
        PaymentTransactionAggregate aggregate = new PaymentTransactionAggregate();

        // 应用快照数据
        aggregate.applySnapshot(snapshot);

        // 应用快照后的事件
        for (DomainEvent event : eventsAfterSnapshot) {
            aggregate.applyEvent(event, false);
        }

        return aggregate;
    }

    // ========================================
    // 业务方法（命令处理）
    // ========================================

    /**
     * 创建支付交易
     */
    public void createPayment(String orderId, Long merchantId, String customerId,
                             BigDecimal amount, String currency, String paymentMethod,
                             String channelId, String metadata, String clientIp,
                             String userAgent, String deviceInfo) {

        // 验证前置条件
        validateCreatePayment(orderId, merchantId, amount, paymentMethod);

        // 创建事件
        PaymentCreatedEvent event = new PaymentCreatedEvent(
            this.transactionId,
            orderId,
            merchantId,
            customerId,
            amount,
            currency,
            paymentMethod,
            channelId,
            metadata,
            clientIp,
            userAgent,
            deviceInfo,
            LocalDateTime.now()
        );

        // 应用事件
        applyEvent(event, true);
    }

    /**
     * 开始处理支付
     */
    public void startProcessing(String channelOrderId) {
        validateStatusTransition(PaymentStatus.PROCESSING);

        PaymentStartedEvent event = new PaymentStartedEvent(
            this.transactionId,
            channelOrderId,
            LocalDateTime.now()
        );

        applyEvent(event, true);
    }

    /**
     * 完成支付
     */
    public void completePayment(String channelTransactionId,
                               BigDecimal actualAmount,
                               BigDecimal feeAmount) {
        validateStatusTransition(PaymentStatus.SUCCESS);

        PaymentCompletedEvent event = new PaymentCompletedEvent(
            this.transactionId,
            channelTransactionId,
            actualAmount,
            feeAmount,
            LocalDateTime.now()
        );

        applyEvent(event, true);
    }

    /**
     * 支付失败
     */
    public void failPayment(String failureReason) {
        validateStatusTransition(PaymentStatus.FAILED);

        PaymentFailedEvent event = new PaymentFailedEvent(
            this.transactionId,
            failureReason,
            LocalDateTime.now()
        );

        applyEvent(event, true);
    }

    /**
     * 取消支付
     */
    public void cancelPayment(String reason) {
        validateStatusTransition(PaymentStatus.CANCELLED);

        PaymentCancelledEvent event = new PaymentCancelledEvent(
            this.transactionId,
            reason,
            LocalDateTime.now()
        );

        applyEvent(event, true);
    }

    /**
     * 更新风险评分
     */
    public void updateRiskScore(Integer riskScore) {
        PaymentRiskUpdatedEvent event = new PaymentRiskUpdatedEvent(
            this.transactionId,
            riskScore,
            LocalDateTime.now()
        );

        applyEvent(event, true);
    }

    /**
     * 更新元数据
     */
    public void updateMetadata(String metadata) {
        PaymentMetadataUpdatedEvent event = new PaymentMetadataUpdatedEvent(
            this.transactionId,
            metadata,
            LocalDateTime.now()
        );

        applyEvent(event, true);
    }

    // ========================================
    // 事件应用（状态变更）
    // ========================================

    /**
     * 应用事件
     */
    private void applyEvent(DomainEvent event, boolean isNew) {
        switch (event.getEventType()) {
            case "PaymentCreated":
                apply((PaymentCreatedEvent) event);
                break;
            case "PaymentStarted":
                apply((PaymentStartedEvent) event);
                break;
            case "PaymentCompleted":
                apply((PaymentCompletedEvent) event);
                break;
            case "PaymentFailed":
                apply((PaymentFailedEvent) event);
                break;
            case "PaymentCancelled":
                apply((PaymentCancelledEvent) event);
                break;
            case "PaymentRiskUpdated":
                apply((PaymentRiskUpdatedEvent) event);
                break;
            case "PaymentMetadataUpdated":
                apply((PaymentMetadataUpdatedEvent) event);
                break;
            default:
                log.warn("未知事件类型: {}", event.getEventType());
        }

        // 更新版本
        if (isNew) {
            uncommittedVersion = version.incrementAndGet();
            event.setVersion(uncommittedVersion);
            uncommittedEvents.add(event);
        } else {
            version.set(event.getVersion());
        }

        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 应用支付创建事件
     */
    private void apply(PaymentCreatedEvent event) {
        this.transactionId = event.getTransactionId();
        this.orderId = event.getOrderId();
        this.merchantId = event.getMerchantId();
        this.customerId = event.getCustomerId();
        this.amount = event.getAmount();
        this.currency = event.getCurrency();
        this.paymentMethod = event.getPaymentMethod();
        this.channelId = event.getChannelId();
        this.metadata = event.getMetadata();
        this.clientIp = event.getClientIp();
        this.userAgent = event.getUserAgent();
        this.deviceInfo = event.getDeviceInfo();
        this.status = PaymentStatus.PENDING;
    }

    /**
     * 应用支付开始事件
     */
    private void apply(PaymentStartedEvent event) {
        this.channelOrderId = event.getChannelOrderId();
        this.status = PaymentStatus.PROCESSING;
        this.subStatus = "PROCESSING_PAYMENT";
    }

    /**
     * 应用支付完成事件
     */
    private void apply(PaymentCompletedEvent event) {
        this.channelTransactionId = event.getChannelTransactionId();
        this.actualAmount = event.getActualAmount();
        this.feeAmount = event.getFeeAmount();
        this.status = PaymentStatus.SUCCESS;
        this.subStatus = null;
        this.completedAt = event.getOccurredAt();
    }

    /**
     * 应用支付失败事件
     */
    private void apply(PaymentFailedEvent event) {
        this.failureReason = event.getFailureReason();
        this.status = PaymentStatus.FAILED;
        this.subStatus = "PAYMENT_FAILED";
        this.completedAt = event.getOccurredAt();
    }

    /**
     * 应用支付取消事件
     */
    private void apply(PaymentCancelledEvent event) {
        this.failureReason = event.getReason();
        this.status = PaymentStatus.CANCELLED;
        this.subStatus = "USER_CANCELLED";
        this.completedAt = event.getOccurredAt();
    }

    /**
     * 应用风险评分更新事件
     */
    private void apply(PaymentRiskUpdatedEvent event) {
        this.riskScore = event.getRiskScore();
    }

    /**
     * 应用元数据更新事件
     */
    private void apply(PaymentMetadataUpdatedEvent event) {
        this.metadata = event.getMetadata();
    }

    /**
     * 应用快照数据
     */
    private void applySnapshot(PaymentTransactionSnapshot snapshot) {
        this.transactionId = snapshot.getTransactionId();
        this.orderId = snapshot.getOrderId();
        this.merchantId = snapshot.getMerchantId();
        this.customerId = snapshot.getCustomerId();
        this.amount = snapshot.getAmount();
        this.currency = snapshot.getCurrency();
        this.actualAmount = snapshot.getActualAmount();
        this.feeAmount = snapshot.getFeeAmount();
        this.paymentMethod = snapshot.getPaymentMethod();
        this.channelId = snapshot.getChannelId();
        this.channelTransactionId = snapshot.getChannelTransactionId();
        this.channelOrderId = snapshot.getChannelOrderId();
        this.status = PaymentStatus.valueOf(snapshot.getStatus());
        this.subStatus = snapshot.getSubStatus();
        this.failureReason = snapshot.getFailureReason();
        this.createdAt = snapshot.getCreatedAt();
        this.updatedAt = snapshot.getUpdatedAt();
        this.expiredAt = snapshot.getExpiredAt();
        this.completedAt = snapshot.getCompletedAt();
        this.metadata = snapshot.getMetadata();
        this.clientIp = snapshot.getClientIp();
        this.userAgent = snapshot.getUserAgent();
        this.deviceInfo = snapshot.getDeviceInfo();
        this.riskScore = snapshot.getRiskScore();
        this.version.set(snapshot.getVersion());
    }

    // ========================================
    // 验证方法
    // ========================================

    /**
     * 验证创建支付的前置条件
     */
    private void validateCreatePayment(String orderId, Long merchantId,
                                     BigDecimal amount, String paymentMethod) {
        if (orderId == null || orderId.trim().isEmpty()) {
            throw new IllegalArgumentException("订单ID不能为空");
        }
        if (merchantId == null || merchantId <= 0) {
            throw new IllegalArgumentException("商户ID无效");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("支付金额必须大于0");
        }
        if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
            throw new IllegalArgumentException("支付方式不能为空");
        }
        if (this.status != PaymentStatus.PENDING) {
            throw new IllegalStateException("只能创建待处理的支付交易");
        }
    }

    /**
     * 验证状态转换是否合法
     */
    private void validateStatusTransition(PaymentStatus newStatus) {
        if (!isValidStatusTransition(this.status, newStatus)) {
            throw new IllegalStateException(
                String.format("非法的状态转换: %s -> %s", this.status, newStatus)
            );
        }
    }

    /**
     * 检查状态转换是否合法
     */
    private boolean isValidStatusTransition(PaymentStatus current, PaymentStatus next) {
        switch (current) {
            case PENDING:
                return next == PaymentStatus.PROCESSING ||
                       next == PaymentStatus.FAILED ||
                       next == PaymentStatus.CANCELLED;
            case PROCESSING:
                return next == PaymentStatus.SUCCESS ||
                       next == PaymentStatus.FAILED ||
                       next == PaymentStatus.CANCELLED;
            case SUCCESS:
                return false; // 成功状态不能再改变
            case FAILED:
                return next == PaymentStatus.PROCESSING; // 失败后可以重试
            case CANCELLED:
                return false; // 已取消状态不能再改变
            default:
                return false;
        }
    }

    // ========================================
    // 事件溯源相关方法
    // ========================================

    /**
     * 获取未提交的事件
     */
    public List<DomainEvent> getUncommittedEvents() {
        return new ArrayList<>(uncommittedEvents);
    }

    /**
     * 标记事件已提交
     */
    public void markEventsAsCommitted() {
        uncommittedEvents.clear();
        uncommittedVersion = 0L;
    }

    /**
     * 创建快照
     */
    public PaymentTransactionSnapshot createSnapshot() {
        return PaymentTransactionSnapshot.builder()
            .transactionId(this.transactionId)
            .orderId(this.orderId)
            .merchantId(this.merchantId)
            .customerId(this.customerId)
            .amount(this.amount)
            .currency(this.currency)
            .actualAmount(this.actualAmount)
            .feeAmount(this.feeAmount)
            .paymentMethod(this.paymentMethod)
            .channelId(this.channelId)
            .channelTransactionId(this.channelTransactionId)
            .channelOrderId(this.channelOrderId)
            .status(this.status.name())
            .subStatus(this.subStatus)
            .failureReason(this.failureReason)
            .createdAt(this.createdAt)
            .updatedAt(this.updatedAt)
            .expiredAt(this.expiredAt)
            .completedAt(this.completedAt)
            .metadata(this.metadata)
            .clientIp(this.clientIp)
            .userAgent(this.userAgent)
            .deviceInfo(this.deviceInfo)
            .riskScore(this.riskScore)
            .version(this.version.get())
            .build();
    }

    /**
     * 检查是否需要创建快照
     */
    public boolean shouldCreateSnapshot() {
        return this.version.get() % 10 == 0; // 每10个事件创建一次快照
    }

    /**
     * 获取聚合根的JSON表示
     */
    public String toJson() {
        return JSON.toJSONString(this);
    }

    /**
     * 从JSON重建聚合根
     */
    public static PaymentTransactionAggregate fromJson(String json) {
        return JSON.parseObject(json, PaymentTransactionAggregate.class);
    }
}

/**
 * 支付状态枚举
 */
enum PaymentStatus {
    PENDING,        // 待处理
    PROCESSING,     // 处理中
    SUCCESS,        // 成功
    FAILED,         // 失败
    CANCELLED       // 已取消
}