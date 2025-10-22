package com.pp.settlement.service;

import com.pp.settlement.domain.*;
import com.pp.settlement.repository.SettlementBatchRepository;
import com.pp.settlement.repository.MerchantAccountRepository;
import com.pp.settlement.repository.SettlementDetailRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 结算服务实现
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SettlementServiceImpl implements SettlementServiceInterface {

    private final SettlementBatchRepository settlementBatchRepository;
    private final MerchantAccountRepository merchantAccountRepository;
    private final SettlementDetailRepository settlementDetailRepository;
    private final ReconciliationService reconciliationService;

    /**
     * 创建结算批次
     */
    @Transactional
    @Override
    public SettlementBatch createSettlementBatch(Long merchantId, LocalDateTime startTime, LocalDateTime endTime,
                                                   SettlementBatch.SettlementType settlementType, String operator) {
        log.info("创建结算批次: merchantId={}, startTime={}, endTime={}, type={}",
                merchantId, startTime, endTime, settlementType);

        // 验证参数
        validateSettlementBatchParams(merchantId, startTime, endTime, settlementType);

        // 检查是否有重复的结算批次
        checkDuplicateSettlementBatch(merchantId, startTime, endTime, settlementType);

        // 创建结算批次
        SettlementBatch settlementBatch = new SettlementBatch(
                merchantId,
                LocalDateTime.now(),
                startTime,
                endTime,
                settlementType,
                operator
        );

        // 保存结算批次
        SettlementBatch savedBatch = settlementBatchRepository.save(settlementBatch);

        log.info("结算批次创建成功: batchId={}", savedBatch.getBatchId());
        return savedBatch;
    }

    /**
     * 处理结算批次
     */
    @Transactional
    @Override
    public SettlementBatch processSettlementBatch(String batchId, String operator) {
        log.info("开始处理结算批次: batchId={}, operator={}", batchId, operator);

        SettlementBatch settlementBatch = getSettlementBatchById(batchId);

        // 检查批次状态
        if (settlementBatch.getStatus() != SettlementBatch.BatchStatus.PENDING) {
            throw new IllegalStateException("结算批次状态不允许处理: " + settlementBatch.getStatus());
        }

        // 开始处理
        settlementBatch.startProcessing();
        settlementBatchRepository.save(settlementBatch);

        try {
            // 获取商户账户
            MerchantAccount merchantAccount = getMerchantAccountByMerchantId(settlementBatch.getMerchantId());

            // 查询需要结算的交易
            List<SettlementDetail> settlementDetails = findSettlementTransactions(
                    settlementBatch.getMerchantId(),
                    settlementBatch.getStartTime(),
                    settlementBatch.getEndTime()
            );

            // 处理每笔交易
            for (SettlementDetail detail : settlementDetails) {
                processSettlementDetail(settlementBatch, detail, merchantAccount);
            }

            // 完成结算批次处理
            String reconciliationReportId = generateReconciliationReport(settlementBatch);
            settlementBatch.completeProcessing(reconciliationReportId);
            settlementBatchRepository.save(settlementBatch);

            // 如果满足结算条件，执行账户结算
            if (merchantAccount.canSettle()) {
                executeAccountSettlement(merchantAccount, operator);
            }

            log.info("结算批次处理完成: batchId={}, successCount={}, failedCount={}",
                    batchId,
                    settlementBatch.getSuccessTransactionCount(),
                    settlementBatch.getFailedTransactionCount());

            return settlementBatch;

        } catch (Exception e) {
            log.error("结算批次处理失败: batchId={}", batchId, e);
            settlementBatch.failProcessing(e.getMessage());
            settlementBatchRepository.save(settlementBatch);
            throw e;
        }
    }

    /**
     * 取消结算批次
     */
    @Transactional
    @Override
    public SettlementBatch cancelSettlementBatch(String batchId, String reason) {
        log.info("取消结算批次: batchId={}, reason={}", batchId, reason);

        SettlementBatch settlementBatch = getSettlementBatchById(batchId);
        settlementBatch.cancel(reason);
        return settlementBatchRepository.save(settlementBatch);
    }

    /**
     * 重新处理结算批次
     */
    @Transactional
    @Override
    public SettlementBatch reprocessSettlementBatch(String batchId, String operator) {
        log.info("重新处理结算批次: batchId={}, operator={}", batchId, operator);

        SettlementBatch settlementBatch = getSettlementBatchById(batchId);
        settlementBatch.reprocess(operator);
        settlementBatchRepository.save(settlementBatch);

        // 重新开始处理
        return processSettlementBatch(batchId, operator);
    }

    /**
     * 获取结算批次详情
     */
    @Override
    public SettlementBatch getSettlementBatch(String batchId) {
        return getSettlementBatchById(batchId);
    }

    /**
     * 分页查询结算批次
     */
    @Override
    public Page<SettlementBatch> getSettlementBatches(Long merchantId, LocalDateTime startTime, LocalDateTime endTime,
                                                       SettlementBatch.BatchStatus status, Pageable pageable) {
        return settlementBatchRepository.findByConditions(merchantId, startTime, endTime, status, pageable);
    }

    /**
     * 获取商户结算统计
     */
    @Override
    public SettlementStatistics getSettlementStatistics(Long merchantId, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("获取结算统计: merchantId={}, startTime={}, endTime={}", merchantId, startTime, endTime);

        List<SettlementBatch> batches = settlementBatchRepository.findByMerchantIdAndTimeRange(merchantId, startTime, endTime);

        SettlementStatistics.SettlementStatisticsBuilder builder = SettlementStatistics.builder()
                .merchantId(merchantId)
                .startTime(startTime)
                .endTime(endTime)
                .totalBatches(batches.size())
                .completedBatches((int) batches.stream()
                        .filter(b -> b.getStatus() == SettlementBatch.BatchStatus.COMPLETED)
                        .count())
                .failedBatches((int) batches.stream()
                        .filter(b -> b.getStatus() == SettlementBatch.BatchStatus.FAILED)
                        .count())
                .totalAmount(batches.stream()
                        .map(SettlementBatch::getTotalAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
                .totalFee(batches.stream()
                        .map(SettlementBatch::getTotalFee)
                        .reduce(BigDecimal.ZERO, BigDecimal::add))
                .settlementAmount(batches.stream()
                        .map(SettlementBatch::getSettlementAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));

        // 计算成功率
        long totalCompleted = builder.completedBatches + builder.failedBatches;
        if (totalCompleted > 0) {
            builder.successRate(BigDecimal.valueOf(builder.completedBatches)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(totalCompleted), 2, RoundingMode.HALF_UP));
        } else {
            builder.successRate(BigDecimal.ZERO);
        }

        return builder.build();
    }

    /**
     * 每日结算任务
     */
    @Transactional
    @Override
    public void executeDailySettlement() {
        log.info("执行每日结算任务");

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = now.toLocalDate().atStartOfDay();
        LocalDateTime endTime = startTime.plusDays(1).minusSeconds(1);

        // 查询所有活跃商户
        List<Long> merchantIds = merchantAccountRepository.findActiveMerchantIds();

        for (Long merchantId : merchantIds) {
            try {
                // 检查是否已有今日结算批次
                boolean hasTodayBatch = settlementBatchRepository.existsByMerchantIdAndDate(
                        merchantId, startTime, endTime, SettlementBatch.SettlementType.DAILY);

                if (!hasTodayBatch) {
                    // 创建今日结算批次
                    SettlementBatch batch = createSettlementBatch(
                            merchantId, startTime, endTime,
                            SettlementBatch.SettlementType.DAILY, "SYSTEM"
                    );

                    // 自动处理结算批次
                    processSettlementBatch(batch.getBatchId(), "SYSTEM");
                } else {
                    log.debug("商户 {} 今日已有结算批次，跳过", merchantId);
                }
            } catch (Exception e) {
                log.error("商户 {} 每日结算失败", merchantId, e);
            }
        }

        log.info("每日结算任务完成");
    }

    /**
     * 手动结算
     */
    @Transactional
    @Override
    public void manualSettlement(Long merchantId, LocalDateTime startTime, LocalDateTime endTime, String operator) {
        log.info("手动结算: merchantId={}, startTime={}, endTime={}, operator={}",
                merchantId, startTime, endTime, operator);

        // 创建手动结算批次
        SettlementBatch batch = createSettlementBatch(
                merchantId, startTime, endTime,
                SettlementBatch.SettlementType.MANUAL, operator
        );

        // 处理结算批次
        processSettlementBatch(batch.getBatchId(), operator);
    }

    /**
     * 查询结算交易明细
     */
    @Override
    public List<SettlementDetail> getSettlementDetails(String batchId) {
        return settlementDetailRepository.findByBatchId(batchId);
    }

    /**
     * 生成结算报表
     */
    @Override
    public SettlementReport generateSettlementReport(String batchId) {
        log.info("生成结算报表: batchId={}", batchId);

        SettlementBatch settlementBatch = getSettlementBatchById(batchId);
        List<SettlementDetail> details = getSettlementDetails(batchId);

        return SettlementReport.builder()
                .batchId(batchId)
                .merchantId(settlementBatch.getMerchantId())
                .settlementDate(settlementBatch.getSettlementDate())
                .settlementType(settlementBatch.getSettlementType())
                .totalTransactions(settlementBatch.getTotalTransactionCount())
                .totalAmount(settlementBatch.getTotalAmount())
                .successTransactions(settlementBatch.getSuccessTransactionCount())
                .successAmount(settlementBatch.getSuccessAmount())
                .failedTransactions(settlementBatch.getFailedTransactionCount())
                .failedAmount(settlementBatch.getFailedAmount())
                .settlementAmount(settlementBatch.getSettlementAmount())
                .feeAmount(settlementBatch.getTotalFee())
                .processingDuration(settlementBatch.getProcessingDuration())
                .generatedAt(LocalDateTime.now())
                .details(details)
                .build();
    }

    // ========== 私有方法 ==========

    /**
     * 验证结算批次参数
     */
    private void validateSettlementBatchParams(Long merchantId, LocalDateTime startTime, LocalDateTime endTime,
                                                 SettlementBatch.SettlementType settlementType) {
        if (merchantId == null) {
            throw new IllegalArgumentException("商户ID不能为空");
        }
        if (startTime == null || endTime == null) {
            throw new IllegalArgumentException("结算时间范围不能为空");
        }
        if (startTime.isAfter(endTime)) {
            throw new IllegalArgumentException("开始时间不能晚于结束时间");
        }
        if (settlementType == null) {
            throw new IllegalArgumentException("结算类型不能为空");
        }
        if (startTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("结算开始时间不能晚于当前时间");
        }
    }

    /**
     * 检查重复的结算批次
     */
    private void checkDuplicateSettlementBatch(Long merchantId, LocalDateTime startTime, LocalDateTime endTime,
                                                SettlementBatch.SettlementType settlementType) {
        boolean exists = settlementBatchRepository.existsByMerchantIdAndDate(
                merchantId, startTime, endTime, settlementType);

        if (exists) {
            throw new IllegalStateException("指定时间范围内已存在结算批次，不能重复创建");
        }
    }

    /**
     * 获取结算批次
     */
    private SettlementBatch getSettlementBatchById(String batchId) {
        return settlementBatchRepository.findById(batchId)
                .orElseThrow(() -> new IllegalArgumentException("结算批次不存在: " + batchId));
    }

    /**
     * 获取商户账户
     */
    private MerchantAccount getMerchantAccountByMerchantId(Long merchantId) {
        return merchantAccountRepository.findByMerchantIdAndType(
                merchantId, MerchantAccount.AccountType.SETTLEMENT)
                .orElseThrow(() -> new IllegalArgumentException("商户结算账户不存在: " + merchantId));
    }

    /**
     * 查询需要结算的交易
     */
    private List<SettlementDetail> findSettlementTransactions(Long merchantId, LocalDateTime startTime, LocalDateTime endTime) {
        // 这里应该查询支付系统中已完成的交易
        // 实际实现需要调用支付服务的API或查询数据库
        // 暂时返回空列表，实际实现需要完善
        return List.of();
    }

    /**
     * 处理结算明细
     */
    private void processSettlementDetail(SettlementBatch settlementBatch, SettlementDetail detail, MerchantAccount merchantAccount) {
        try {
            // 验证交易状态
            if (detail.getStatus() != SettlementDetail.SettlementStatus.PENDING) {
                log.warn("交易状态不允许结算: transactionId={}, status={}", detail.getTransactionId(), detail.getStatus());
                return;
            }

            // 计算手续费
            BigDecimal fee = merchantAccount.calculateFee(detail.getAmount());

            // 更新结算明细
            detail.setStatus(SettlementDetail.SettlementStatus.PROCESSED);
            detail.setFee(fee);
            detail.setNetAmount(detail.getAmount().subtract(fee));
            detail.setProcessTime(LocalDateTime.now());

            // 添加到结算批次
            settlementBatch.addSettlementDetail(detail);

            // 保存结算明细
            settlementDetailRepository.save(detail);

            // 增加商户账户待结算金额
            merchantAccount.addPendingSettlementAmount(detail.getNetAmount());
            merchantAccountRepository.save(merchantAccount);

        } catch (Exception e) {
            log.error("处理结算明细失败: transactionId={}", detail.getTransactionId(), e);
            detail.setStatus(SettlementDetail.SettlementStatus.FAILED);
            detail.setErrorMessage(e.getMessage());
            settlementDetailRepository.save(detail);
        }
    }

    /**
     * 执行账户结算
     */
    private void executeAccountSettlement(MerchantAccount merchantAccount, String operator) {
        log.info("执行账户结算: accountId={}, amount={}",
                merchantAccount.getAccountId(), merchantAccount.getPendingSettlementAmount());

        BigDecimal pendingAmount = merchantAccount.getPendingSettlementAmount();
        BigDecimal feeAmount = merchantAccount.calculateFee(pendingAmount);
        BigDecimal netAmount = pendingAmount.subtract(feeAmount);

        // 生成结算批次ID
        String settlementBatchId = "SETTLE-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // 完成结算
        merchantAccount.completeSettlement(pendingAmount, feeAmount, settlementBatchId);
        merchantAccountRepository.save(merchantAccount);

        // 发布结算事件
        // 这里可以通过事件发布器发布结算完成事件

        log.info("账户结算完成: accountId={}, netAmount={}", merchantAccount.getAccountId(), netAmount);
    }

    /**
     * 生成对账报告
     */
    private String generateReconciliationReport(SettlementBatch settlementBatch) {
        try {
            // 调用对账服务生成对账报告
            ReconciliationReport report = reconciliationService.createReconciliationReport(
                    settlementBatch.getMerchantId(),
                    settlementBatch.getStartTime(),
                    settlementBatch.getEndTime(),
                    ReconciliationReport.ReconciliationType.SETTLEMENT,
                    "SETTLEMENT_SERVICE"
            );

            return report.getReportId();
        } catch (Exception e) {
            log.error("生成对账报告失败: batchId={}", settlementBatch.getBatchId(), e);
            return null;
        }
    }

    // ========== 内部类定义 ==========

    /**
     * 结算统计
     */
    @lombok.Data
    @lombok.Builder
    public static class SettlementStatistics {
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
    public static class SettlementReport {
        private String batchId;
        private Long merchantId;
        private LocalDateTime settlementDate;
        private SettlementBatch.SettlementType settlementType;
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
    public static class SettlementDetail {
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