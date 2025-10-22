package com.pp.gateway.controller.settlement;

import com.pp.common.core.result.Result;
import com.pp.common.core.result.page.PageRequest;
import com.pp.common.core.result.page.PageResult;
import com.pp.common.dto.settlement.SettlementBatchDTO;
import com.pp.settlement.api.SettlementDubboService;
import com.pp.settlement.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 结算管理控制器
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/settlement")
@RequiredArgsConstructor
@Tag(name = "结算管理", description = "结算批次管理相关接口")
public class SettlementController {

    private final SettlementDubboService settlementDubboService;

    @PostMapping("/batches")
    @Operation(summary = "创建结算批次", description = "手动创建结算批次")
    public ResponseEntity<Result<SettlementBatchDTO>> createSettlementBatch(
            @Valid @RequestBody CreateSettlementBatchRequest request) {
        log.info("创建结算批次: {}", request);
        Result<SettlementBatchDTO> result = settlementDubboService.createSettlementBatch(request);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/batches/{batchId}/start")
    @Operation(summary = "开始处理结算批次", description = "开始处理指定的结算批次")
    public ResponseEntity<Result<Boolean>> startProcessing(
            @Parameter(description = "批次ID") @PathVariable String batchId) {
        log.info("开始处理结算批次: batchId={}", batchId);
        Result<Boolean> result = settlementDubboService.startProcessing(batchId);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/batches/{batchId}/complete")
    @Operation(summary = "完成结算批次处理", description = "标记结算批次处理完成")
    public ResponseEntity<Result<Boolean>> completeProcessing(
            @Parameter(description = "批次ID") @PathVariable String batchId,
            @Parameter(description = "对账报告ID") @RequestParam String reconciliationReportId) {
        log.info("完成结算批次处理: batchId={}, reconciliationReportId={}", batchId, reconciliationReportId);
        Result<Boolean> result = settlementDubboService.completeProcessing(batchId, reconciliationReportId);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/batches/{batchId}/cancel")
    @Operation(summary = "取消结算批次", description = "取消指定的结算批次")
    public ResponseEntity<Result<Boolean>> cancelSettlementBatch(
            @Parameter(description = "批次ID") @PathVariable String batchId,
            @Parameter(description = "取消原因") @RequestParam String reason) {
        log.info("取消结算批次: batchId={}, reason={}", batchId, reason);
        Result<Boolean> result = settlementDubboService.cancelSettlementBatch(batchId, reason);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/batches/{batchId}/reprocess")
    @Operation(summary = "重新处理结算批次", description = "重新处理失败的结算批次")
    public ResponseEntity<Result<Boolean>> reprocessSettlementBatch(
            @Parameter(description = "批次ID") @PathVariable String batchId,
            @Parameter(description = "操作员") @RequestParam String operator) {
        log.info("重新处理结算批次: batchId={}, operator={}", batchId, operator);
        Result<Boolean> result = settlementDubboService.reprocessSettlementBatch(batchId, operator);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/batches/{batchId}")
    @Operation(summary = "获取结算批次详情", description = "根据批次ID获取结算批次详细信息")
    public ResponseEntity<Result<SettlementBatchDTO>> getSettlementBatch(
            @Parameter(description = "批次ID") @PathVariable String batchId) {
        log.info("获取结算批次详情: batchId={}", batchId);
        Result<SettlementBatchDTO> result = settlementDubboService.getSettlementBatch(batchId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/batches")
    @Operation(summary = "分页查询结算批次", description = "分页查询结算批次列表")
    public ResponseEntity<Result<PageResult<SettlementBatchDTO>>> listSettlementBatches(
            @Parameter(description = "商户ID") @RequestParam(required = false) Long merchantId,
            @Parameter(description = "状态") @RequestParam(required = false) String status,
            @Parameter(description = "结算类型") @RequestParam(required = false) String settlementType,
            @Parameter(description = "开始日期") @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startDate,
            @Parameter(description = "结束日期") @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endDate,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "页大小") @RequestParam(defaultValue = "20") Integer size,
            @Parameter(description = "排序字段") @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "排序方向") @RequestParam(defaultValue = "desc") String sortDir) {

        log.info("分页查询结算批次: merchantId={}, status={}, startDate={}, endDate={}",
                merchantId, status, startDate, endDate);

        // TODO: 构建查询请求对象
        PageRequest pageRequest = PageRequest.builder()
                .page(page)
                .size(size)
                .sortBy(sortBy)
                .sortDir(sortDir)
                .build();

        // Result<PageResult<SettlementBatchDTO>> result = settlementDubboService.listSettlementBatches(request);
        // return ResponseEntity.ok(result);

        return ResponseEntity.ok(Result.success());
    }

    @GetMapping("/merchants/{merchantId}/batches")
    @Operation(summary = "查询商户结算批次", description = "根据商户ID分页查询结算批次")
    public ResponseEntity<Result<PageResult<SettlementBatchDTO>>> listSettlementBatchesByMerchant(
            @Parameter(description = "商户ID") @PathVariable Long merchantId,
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer page,
            @Parameter(description = "页大小") @RequestParam(defaultValue = "20") Integer size) {

        log.info("查询商户结算批次: merchantId={}", merchantId);

        PageRequest pageRequest = PageRequest.builder()
                .page(page)
                .size(size)
                .build();

        // Result<PageResult<SettlementBatchDTO>> result = settlementDubboService.listSettlementBatchesByMerchant(merchantId, pageRequest);
        // return ResponseEntity.ok(result);

        return ResponseEntity.ok(Result.success());
    }

    @GetMapping("/statistics")
    @Operation(summary = "获取结算统计", description = "获取指定时间范围内的结算统计信息")
    public ResponseEntity<Result<SettlementStatisticsDTO>> getSettlementStatistics(
            @Parameter(description = "商户ID") @RequestParam(required = false) Long merchantId,
            @Parameter(description = "开始日期") @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startDate,
            @Parameter(description = "结束日期") @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endDate) {

        log.info("获取结算统计: merchantId={}, startDate={}, endDate={}", merchantId, startDate, endDate);

        Result<SettlementStatisticsDTO> result = settlementDubboService.getSettlementStatistics(
                merchantId, startDate, endDate);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/trend")
    @Operation(summary = "获取结算趋势", description = "获取指定时间范围内的结算趋势数据")
    public ResponseEntity<Result<List<SettlementTrendDTO>>> getSettlementTrend(
            @Parameter(description = "商户ID") @RequestParam(required = false) Long merchantId,
            @Parameter(description = "开始日期") @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startDate,
            @Parameter(description = "结束日期") @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endDate) {

        log.info("获取结算趋势: merchantId={}, startDate={}, endDate={}", merchantId, startDate, endDate);

        Result<List<SettlementTrendDTO>> result = settlementDubboService.getSettlementTrend(
                merchantId, startDate, endDate);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/trigger-daily")
    @Operation(summary = "触发日结算", description = "手动触发指定日期的日结算")
    public ResponseEntity<Result<BatchSettlementResult>> triggerDailySettlement(
            @Parameter(description = "结算日期") @RequestParam @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate settlementDate,
            @Parameter(description = "商户ID列表") @RequestParam(required = false) List<Long> merchantIds) {

        log.info("触发日结算: settlementDate={}, merchantIds={}", settlementDate, merchantIds);

        Result<BatchSettlementResult> result = settlementDubboService.triggerDailySettlement(
                settlementDate, merchantIds);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/batches/batch-retry")
    @Operation(summary = "批量重试失败批次", description = "批量重试失败的结算批次")
    public ResponseEntity<Result<List<String>>> batchRetrySettlementBatches(
            @Parameter(description = "批次ID列表") @RequestParam List<String> batchIds,
            @Parameter(description = "操作员") @RequestParam String operator) {

        log.info("批量重试失败批次: batchIds={}, operator={}", batchIds, operator);

        Result<List<String>> result = settlementDubboService.batchRetrySettlementBatches(batchIds, operator);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/pending")
    @Operation(summary = "获取待处理批次", description = "获取待处理的结算批次列表")
    public ResponseEntity<Result<List<SettlementBatchDTO>>> getPendingSettlementBatches(
            @Parameter(description = "限制数量") @RequestParam(defaultValue = "10") Integer limit) {

        log.info("获取待处理批次: limit={}", limit);

        Result<List<SettlementBatchDTO>> result = settlementDubboService.getPendingSettlementBatches(limit);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/processing")
    @Operation(summary = "获取处理中批次", description = "获取处理中的结算批次列表")
    public ResponseEntity<Result<List<SettlementBatchDTO>>> getProcessingSettlementBatches(
            @Parameter(description = "限制数量") @RequestParam(defaultValue = "10") Integer limit) {

        log.info("获取处理中批次: limit={}", limit);

        Result<List<SettlementBatchDTO>> result = settlementDubboService.getProcessingSettlementBatches(limit);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/failed")
    @Operation(summary = "获取失败批次", description = "获取指定时间内失败的结算批次列表")
    public ResponseEntity<Result<List<SettlementBatchDTO>>> getFailedSettlementBatches(
            @Parameter(description = "小时数") @RequestParam(defaultValue = "24") Integer hours,
            @Parameter(description = "限制数量") @RequestParam(defaultValue = "10") Integer limit) {

        log.info("获取失败批次: hours={}, limit={}", hours, limit);

        Result<List<SettlementBatchDTO>> result = settlementDubboService.getFailedSettlementBatches(hours, limit);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/health")
    @Operation(summary = "获取结算服务健康状态", description = "获取结算服务的健康状态信息")
    public ResponseEntity<Result<SettlementHealthDTO>> getSettlementHealthStatus() {
        log.info("获取结算服务健康状态");

        Result<SettlementHealthDTO> result = settlementDubboService.getSettlementHealthStatus();
        return ResponseEntity.ok(result);
    }

    @PostMapping("/batches/{batchId}/pause")
    @Operation(summary = "暂停结算处理", description = "暂停指定批次的结算处理")
    public ResponseEntity<Result<Boolean>> pauseSettlementProcessing(
            @Parameter(description = "批次ID") @PathVariable String batchId) {
        log.info("暂停结算处理: batchId={}", batchId);

        Result<Boolean> result = settlementDubboService.pauseSettlementProcessing(batchId);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/batches/{batchId}/resume")
    @Operation(summary = "恢复结算处理", description = "恢复指定批次的结算处理")
    public ResponseEntity<Result<Boolean>> resumeSettlementProcessing(
            @Parameter(description = "批次ID") @PathVariable String batchId) {
        log.info("恢复结算处理: batchId={}", batchId);

        Result<Boolean> result = settlementDubboService.resumeSettlementProcessing(batchId);
        return ResponseEntity.ok(result);
    }
}