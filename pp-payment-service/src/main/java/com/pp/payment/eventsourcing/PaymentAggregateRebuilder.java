package com.pp.payment.eventsourcing;

import com.pp.common.events.payment.*;
import com.pp.payment.domain.PaymentTransaction;
import com.pp.payment.eventsourcing.PaymentSnapshotService.PaymentSnapshot;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * 支付聚合重建器
 *
 * 负责从快照或事件重建支付聚合根状态
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class PaymentAggregateRebuilder {

    /**
     * 从快照重建支付聚合
     */
    public PaymentTransaction rebuildFromSnapshot(String transactionId, PaymentSnapshot snapshot) {
        try {
            log.debug("从快照重建支付聚合: transactionId={}, version={}", transactionId, snapshot.getVersion());

            PaymentTransaction aggregate = new PaymentTransaction();

            // 解析快照数据并设置聚合状态
            parseSnapshotData(aggregate, snapshot.getSnapshotData());

            // 设置版本信息
            aggregate.setVersion(snapshot.getVersion());

            log.debug("从快照重建支付聚合成功: transactionId={}, status={}",
                transactionId, aggregate.getStatus());

            return aggregate;
        } catch (Exception e) {
            log.error("从快照重建支付聚合失败: transactionId={}", transactionId, e);
            throw new RuntimeException("从快照重建聚合失败", e);
        }
    }

    /**
     * 重放事件到聚合
     */
    public void replayEvents(PaymentTransaction aggregate, List<PaymentDomainEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        try {
            log.debug("重放事件到支付聚合: transactionId={}, eventCount={}",
                aggregate.getTransactionId(), events.size());

            for (PaymentDomainEvent event : events) {
                applyEvent(aggregate, event);
            }

            log.debug("重放事件完成: transactionId={}, finalVersion={}, finalStatus={}",
                aggregate.getTransactionId(), aggregate.getVersion(), aggregate.getStatus());
        } catch (Exception e) {
            log.error("重放事件失败: transactionId={}", aggregate.getTransactionId(), e);
            throw new RuntimeException("重放事件失败", e);
        }
    }

    /**
     * 应用单个事件到聚合
     */
    private void applyEvent(PaymentTransaction aggregate, PaymentDomainEvent event) {
        try {
            log.debug("应用事件: transactionId={}, eventType={}, version={}",
                aggregate.getTransactionId(), event.getEventType(), event.getEventVersion());

            switch (event.getEventType()) {
                case "PaymentCreated":
                    applyPaymentCreated(aggregate, (PaymentCreatedEvent) event);
                    break;
                case "PaymentProcessing":
                    applyPaymentProcessing(aggregate, (PaymentProcessingEvent) event);
                    break;
                case "PaymentCompleted":
                    applyPaymentCompleted(aggregate, (PaymentCompletedEvent) event);
                    break;
                case "PaymentFailed":
                    applyPaymentFailed(aggregate, (PaymentFailedEvent) event);
                    break;
                case "PaymentCancelled":
                    applyPaymentCancelled(aggregate, (PaymentCancelledEvent) event);
                    break;
                case "PaymentExpired":
                    applyPaymentExpired(aggregate, (PaymentExpiredEvent) event);
                    break;
                case "PaymentAmountUpdated":
                    applyPaymentAmountUpdated(aggregate, (PaymentAmountUpdatedEvent) event);
                    break;
                case "PaymentMethodUpdated":
                    applyPaymentMethodUpdated(aggregate, (PaymentMethodUpdatedEvent) event);
                    break;
                default:
                    log.warn("未知事件类型: {}", event.getEventType());
                    break;
            }

            // 更新聚合版本
            aggregate.setVersion(event.getEventVersion());

        } catch (Exception e) {
            log.error("应用事件失败: transactionId={}, eventType={}",
                aggregate.getTransactionId(), event.getEventType(), e);
            throw new RuntimeException("应用事件失败", e);
        }
    }

    /**
     * 解析快照数据
     */
    private void parseSnapshotData(PaymentTransaction aggregate, String snapshotData) {
        try {
            // 简化的JSON解析实现
            // 在实际项目中应该使用专业的JSON库如Jackson或Gson

            if (snapshotData.contains("\"transactionId\"")) {
                String transactionId = extractJsonValue(snapshotData, "transactionId");
                aggregate.setTransactionId(transactionId);
            }

            if (snapshotData.contains("\"orderId\"")) {
                String orderId = extractJsonValue(snapshotData, "orderId");
                aggregate.setOrderId(orderId);
            }

            if (snapshotData.contains("\"merchantId\"")) {
                String merchantIdStr = extractJsonValue(snapshotData, "merchantId");
                aggregate.setMerchantId(Long.parseLong(merchantIdStr));
            }

            if (snapshotData.contains("\"amount\"")) {
                String amountStr = extractJsonValue(snapshotData, "amount");
                aggregate.setAmount(new BigDecimal(amountStr));
            }

            if (snapshotData.contains("\"currency\"")) {
                String currency = extractJsonValue(snapshotData, "currency");
                aggregate.setCurrency(currency);
            }

            if (snapshotData.contains("\"status\"")) {
                String status = extractJsonValue(snapshotData, "status");
                aggregate.setStatus(status);
            }

            if (snapshotData.contains("\"paymentMethod\"")) {
                String paymentMethod = extractJsonValue(snapshotData, "paymentMethod");
                aggregate.setPaymentMethod(paymentMethod);
            }

            if (snapshotData.contains("\"channelId\"")) {
                String channelId = extractJsonValue(snapshotData, "channelId");
                aggregate.setChannelId(channelId);
            }

            if (snapshotData.contains("\"createdAt\"")) {
                String createdAtStr = extractJsonValue(snapshotData, "createdAt");
                aggregate.setCreatedAt(Instant.parse(createdAtStr));
            }

            if (snapshotData.contains("\"completedAt\"")) {
                String completedAtStr = extractJsonValue(snapshotData, "completedAt");
                aggregate.setCompletedAt(Instant.parse(completedAtStr));
            }

        } catch (Exception e) {
            log.error("解析快照数据失败", e);
            throw new RuntimeException("解析快照数据失败", e);
        }
    }

    /**
     * 简化的JSON值提取方法
     */
    private String extractJsonValue(String json, String key) {
        String pattern = "\"" + key + "\":\"";
        int startIndex = json.indexOf(pattern);
        if (startIndex == -1) {
            return "";
        }

        startIndex += pattern.length();
        int endIndex = json.indexOf("\"", startIndex);
        if (endIndex == -1) {
            return "";
        }

        return json.substring(startIndex, endIndex);
    }

    // 事件应用方法

    private void applyPaymentCreated(PaymentTransaction aggregate, PaymentCreatedEvent event) {
        aggregate.setTransactionId(event.getTransactionId());
        aggregate.setOrderId(event.getOrderId());
        aggregate.setMerchantId(event.getMerchantId());
        aggregate.setAmount(event.getAmount());
        aggregate.setCurrency(event.getCurrency());
        aggregate.setPaymentMethod(event.getPaymentMethod());
        aggregate.setChannelId(event.getChannelId());
        aggregate.setStatus("PENDING");
        aggregate.setCreatedAt(event.getOccurredAt());
    }

    private void applyPaymentProcessing(PaymentTransaction aggregate, PaymentProcessingEvent event) {
        aggregate.setStatus("PROCESSING");
        aggregate.setChannelTransactionId(event.getChannelTransactionId());
    }

    private void applyPaymentCompleted(PaymentTransaction aggregate, PaymentCompletedEvent event) {
        aggregate.setStatus("COMPLETED");
        aggregate.setCompletedAt(event.getOccurredAt());
        aggregate.setActualAmount(event.getActualAmount());
        aggregate.setFeeAmount(event.getFeeAmount());
        aggregate.setChannelTransactionId(event.getChannelTransactionId());
    }

    private void applyPaymentFailed(PaymentTransaction aggregate, PaymentFailedEvent event) {
        aggregate.setStatus("FAILED");
        aggregate.setFailureReason(event.getFailureReason());
        aggregate.setCompletedAt(event.getOccurredAt());
    }

    private void applyPaymentCancelled(PaymentTransaction aggregate, PaymentCancelledEvent event) {
        aggregate.setStatus("CANCELLED");
        aggregate.setCancellationReason(event.getReason());
        aggregate.setCompletedAt(event.getOccurredAt());
    }

    private void applyPaymentExpired(PaymentTransaction aggregate, PaymentExpiredEvent event) {
        aggregate.setStatus("EXPIRED");
        aggregate.setCompletedAt(event.getOccurredAt());
    }

    private void applyPaymentAmountUpdated(PaymentTransaction aggregate, PaymentAmountUpdatedEvent event) {
        aggregate.setAmount(event.getNewAmount());
        aggregate.setActualAmount(event.getActualAmount());
        aggregate.setFeeAmount(event.getFeeAmount());
    }

    private void applyPaymentMethodUpdated(PaymentTransaction aggregate, PaymentMethodUpdatedEvent event) {
        aggregate.setPaymentMethod(event.getNewPaymentMethod());
        aggregate.setChannelId(event.getNewChannelId());
    }

    /**
     * 验证聚合状态一致性
     */
    public boolean validateAggregateConsistency(PaymentTransaction aggregate, List<PaymentDomainEvent> events) {
        try {
            // 创建临时聚合来验证
            PaymentTransaction tempAggregate = new PaymentTransaction();
            tempAggregate.setTransactionId(aggregate.getTransactionId());

            // 重放所有事件
            replayEvents(tempAggregate, events);

            // 比较关键字段
            return aggregate.getTransactionId().equals(tempAggregate.getTransactionId()) &&
                   aggregate.getOrderId().equals(tempAggregate.getOrderId()) &&
                   aggregate.getMerchantId().equals(tempAggregate.getMerchantId()) &&
                   aggregate.getAmount().equals(tempAggregate.getAmount()) &&
                   aggregate.getStatus().equals(tempAggregate.getStatus()) &&
                   aggregate.getVersion() == tempAggregate.getVersion();

        } catch (Exception e) {
            log.error("验证聚合状态一致性失败: transactionId={}", aggregate.getTransactionId(), e);
            return false;
        }
    }
}