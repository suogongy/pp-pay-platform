package com.pp.settlement.service;

import com.pp.settlement.domain.SettlementBatch;
import com.pp.settlement.domain.SettlementBatch.SettlementType;
import com.pp.settlement.domain.SettlementBatch.BatchStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 结算服务接口
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface SettlementServiceInterface {

    /**
     * 创建结算批次
     */
    SettlementBatch createSettlementBatch(Long merchantId, LocalDateTime startTime, LocalDateTime endTime,
                                         SettlementType settlementType, String operator);

    /**
     * 处理结算批次
     */
    SettlementBatch processSettlementBatch(String batchId, String operator);

    /**
     * 取消结算批次
     */
    SettlementBatch cancelSettlementBatch(String batchId, String reason);

    /**
     * 重新处理结算批次
     */
    SettlementBatch reprocessSettlementBatch(String batchId, String operator);

    /**
     * 获取结算批次详情
     */
    SettlementBatch getSettlementBatch(String batchId);

    /**
     * 分页查询结算批次
     */
    Page<SettlementBatch> getSettlementBatches(Long merchantId, LocalDateTime startTime, LocalDateTime endTime,
                                             BatchStatus status, Pageable pageable);

    /**
     * 获取商户结算统计
     */
    SettlementStatistics getSettlementStatistics(Long merchantId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 每日结算任务
     */
    void executeDailySettlement();

    /**
     * 手动结算
     */
    void manualSettlement(Long merchantId, LocalDateTime startTime, LocalDateTime endTime, String operator);

    /**
     * 查询结算交易明细
     */
    List<SettlementDetail> getSettlementDetails(String batchId);

    /**
     * 生成结算报表
     */
    SettlementReport generateSettlementReport(String batchId);

    // ========== 内部类定义 ==========

    /**
     * 结算统计
     */
    @lombok.Data
    @lombok.Builder
    class SettlementStatistics {
        private Long merchantId;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private Integer totalBatches;
        private Integer completedBatches;
        private Integer failedBatches;
        private BigDecimal totalAmount;
        private BigDecimal totalFee;
        private BigDecimal settlementAmount;
        private BigDecimal successRate;
    }

    /**
     * 结算报表
     */
    @lombok.Data
    @lombok.Builder
    class SettlementReport {
        private String batchId;
        private Long merchantId;
        private LocalDateTime settlementDate;
        private SettlementType settlementType;
        private Long totalTransactions;
        private BigDecimal totalAmount;
        private Long successTransactions;
        private BigDecimal successAmount;
        private Long failedTransactions;
        private BigDecimal failedAmount;
        private BigDecimal settlementAmount;
        private BigDecimal feeAmount;
        private Long processingDuration;
        private LocalDateTime generatedAt;
        private List<SettlementDetail> details;
    }

    /**
     * 结算明细
     */
    @lombok.Data
    @lombok.Builder
    @NoArgsConstructor
    @AllArgsConstructor
    class SettlementDetail {
        private String detailId;
        private String batchId;
        private String transactionId;
        private String orderId;
        private BigDecimal amount;
        private BigDecimal fee;
        private BigDecimal netAmount;
        private SettlementStatus status;
        private String errorMessage;
        private LocalDateTime processTime;
        private String paymentChannel;
        private String currency;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public enum SettlementStatus {
            PENDING,
            PROCESSED,
            FAILED,
            IGNORED
        }
    }
}