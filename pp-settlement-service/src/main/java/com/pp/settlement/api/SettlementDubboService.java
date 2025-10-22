package com.pp.settlement.api;

import com.pp.common.core.result.Result;
import com.pp.common.core.result.page.PageRequest;
import com.pp.common.core.result.page.PageResult;
import com.pp.common.dto.settlement.SettlementBatchDTO;
import com.pp.settlement.dto.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 结算服务Dubbo接口
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface SettlementDubboService {

    /**
     * 创建结算批次
     *
     * @param request 创建请求
     * @return 结算批次
     */
    Result<SettlementBatchDTO> createSettlementBatch(CreateSettlementBatchRequest request);

    /**
     * 开始处理结算批次
     *
     * @param batchId 批次ID
     * @return 操作结果
     */
    Result<Boolean> startProcessing(String batchId);

    /**
     * 完成结算批次处理
     *
     * @param batchId 批次ID
     * @param reconciliationReportId 对账报告ID
     * @return 操作结果
     */
    Result<Boolean> completeProcessing(String batchId, String reconciliationReportId);

    /**
     * 失败结算批次处理
     *
     * @param batchId 批次ID
     * @param errorMessage 错误信息
     * @return 操作结果
     */
    Result<Boolean> failProcessing(String batchId, String errorMessage);

    /**
     * 取消结算批次
     *
     * @param batchId 批次ID
     * @param reason 取消原因
     * @return 操作结果
     */
    Result<Boolean> cancelSettlementBatch(String batchId, String reason);

    /**
     * 重新处理结算批次
     *
     * @param batchId 批次ID
     * @param operator 操作员
     * @return 操作结果
     */
    Result<Boolean> reprocessSettlementBatch(String batchId, String operator);

    /**
     * 获取结算批次
     *
     * @param batchId 批次ID
     * @return 结算批次
     */
    Result<SettlementBatchDTO> getSettlementBatch(String batchId);

    /**
     * 分页查询结算批次
     *
     * @param request 查询请求
     * @return 分页结果
     */
    Result<PageResult<SettlementBatchDTO>> listSettlementBatches(ListSettlementBatchRequest request);

    /**
     * 根据商户ID查询结算批次
     *
     * @param merchantId 商户ID
     * @param request 分页请求
     * @return 结算批次列表
     */
    Result<PageResult<SettlementBatchDTO>> listSettlementBatchesByMerchant(Long merchantId, PageRequest request);

    /**
     * 根据状态查询结算批次
     *
     * @param status 状态
     * @param request 分页请求
     * @return 结算批次列表
     */
    Result<PageResult<SettlementBatchDTO>> listSettlementBatchesByStatus(String status, PageRequest request);

    /**
     * 根据日期范围查询结算批次
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param request 分页请求
     * @return 结算批次列表
     */
    Result<PageResult<SettlementBatchDTO>> listSettlementBatchesByDateRange(LocalDateTime startDate,
                                                                           LocalDateTime endDate,
                                                                           PageRequest request);

    /**
     * 获取结算批次统计
     *
     * @param merchantId 商户ID（可选）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 统计信息
     */
    Result<SettlementStatisticsDTO> getSettlementStatistics(Long merchantId,
                                                            LocalDateTime startDate,
                                                            LocalDateTime endDate);

    /**
     * 获取结算趋势数据
     *
     * @param merchantId 商户ID（可选）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 趋势数据
     */
    Result<List<SettlementTrendDTO>> getSettlementTrend(Long merchantId,
                                                        LocalDateTime startDate,
                                                        LocalDateTime endDate);

    /**
     * 获取待处理的结算批次
     *
     * @param limit 限制数量
     * @return 结算批次列表
     */
    Result<List<SettlementBatchDTO>> getPendingSettlementBatches(int limit);

    /**
     * 获取处理中的结算批次
     *
     * @param limit 限制数量
     * @return 结算批次列表
     */
    Result<List<SettlementBatchDTO>> getProcessingSettlementBatches(int limit);

    /**
     * 获取失败的结算批次
     *
     * @param hours 小时数（查询多少小时内失败的批次）
     * @param limit 限制数量
     * @return 失败的结算批次列表
     */
    Result<List<SettlementBatchDTO>> getFailedSettlementBatches(int hours, int limit);

    /**
     * 批量重试失败的结算批次
     *
     * @param batchIds 批次ID列表
     * @param operator 操作员
     * @return 重试结果
     */
    Result<List<String>> batchRetrySettlementBatches(List<String> batchIds, String operator);

    /**
     * 触发日结算
     *
     * @param settlementDate 结算日期
     * @param merchantIds 商户ID列表（可选，为空则处理所有商户）
     * @return 触发结果
     */
    Result<BatchSettlementResult> triggerDailySettlement(LocalDate settlementDate, List<Long> merchantIds);

    /**
     * 手动创建结算批次
     *
     * @param request 手动结算请求
     * @return 结算批次
     */
    Result<SettlementBatchDTO> createManualSettlementBatch(CreateManualSettlementRequest request);

    /**
     * 获取结算详情
     *
     * @param batchId 批次ID
     * @return 结算详情
     */
    Result<SettlementDetailDTO> getSettlementDetail(String batchId);

    /**
     * 导出结算数据
     *
     * @param request 导出请求
     * @return 文件下载路径
     */
    Result<String> exportSettlementData(ExportSettlementRequest request);

    /**
     * 验证结算数据
     *
     * @param batchId 批次ID
     * @return 验证结果
     */
    Result<SettlementValidationDTO> validateSettlementData(String batchId);

    /**
     * 获取结算配置
     *
     * @param merchantId 商户ID
     * @return 配置信息
     */
    Result<SettlementConfigDTO> getSettlementConfig(Long merchantId);

    /**
     * 更新结算配置
     *
     * @param merchantId 商户ID
     * @param config 配置信息
     * @return 更新结果
     */
    Result<Boolean> updateSettlementConfig(Long merchantId, SettlementConfigDTO config);

    /**
     * 获取结算健康状态
     *
     * @return 健康状态
     */
    Result<SettlementHealthDTO> getSettlementHealthStatus();

    /**
     * 检查商户是否可以结算
     *
     * @param merchantId 商户ID
     * @param settlementDate 结算日期
     * @return 检查结果
     */
    Result<SettlementEligibilityDTO> checkSettlementEligibility(Long merchantId, LocalDate settlementDate);

    /**
     * 预估结算金额
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 预估结果
     */
    Result<SettlementEstimateDTO> estimateSettlementAmount(Long merchantId,
                                                           LocalDateTime startDate,
                                                           LocalDateTime endDate);

    /**
     * 获取结算处理进度
     *
     * @param batchId 批次ID
     * @return 进度信息
     */
    Result<SettlementProgressDTO> getSettlementProgress(String batchId);

    /**
     * 暂停结算处理
     *
     * @param batchId 批次ID
     * @return 暂停结果
     */
    Result<Boolean> pauseSettlementProcessing(String batchId);

    /**
     * 恢复结算处理
     *
     * @param batchId 批次ID
     * @return 恢复结果
     */
    Result<Boolean> resumeSettlementProcessing(String batchId);

    /**
     * 取消结算处理
     *
     * @param batchId 批次ID
     * @param reason 取消原因
     * @return 取消结果
     */
    Result<Boolean> cancelSettlementProcessing(String batchId, String reason);

    /**
     * 获取结算异常日志
     *
     * @param batchId 批次ID
     * @param request 分页请求
     * @return 异常日志列表
     */
    Result<PageResult<SettlementErrorLogDTO>> getSettlementErrorLogs(String batchId, PageRequest request);

    /**
     * 重试结算异常
     *
     * @param errorLogId 异常日志ID
     * @param operator 操作员
     * @return 重试结果
     */
    Result<Boolean> retrySettlementError(String errorLogId, String operator);

    /**
     * 获取结算报表
     *
     * @param request 报表请求
     * @return 报表数据
     */
    Result<SettlementReportDTO> generateSettlementReport(SettlementReportRequest request);

    /**
     * 获取商户结算汇总
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 汇总信息
     */
    Result<MerchantSettlementSummaryDTO> getMerchantSettlementSummary(Long merchantId,
                                                                      LocalDateTime startDate,
                                                                      LocalDateTime endDate);
}