/**
 * 对账服务接口
 *
 * 提供系统对账相关的业务操作接口
 *
 * @author PP Team
 * @version 1.0.0
 */

package com.pp.settlement.service;

import com.pp.common.core.result.Result;
import com.pp.settlement.domain.Reconciliation;
import com.pp.settlement.dto.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 对账服务接口
 */
public interface ReconciliationService {

    /**
     * 创建对账记录
     *
     * @param request 对账请求
     * @return 对账记录
     */
    Result<ReconciliationDTO> createReconciliation(CreateReconciliationRequest request);

    /**
     * 开始数据收集
     *
     * @param reconciliationId 对账ID
     * @return 操作结果
     */
    Result<Boolean> startDataCollection(String reconciliationId);

    /**
     * 完成数据收集并开始处理
     *
     * @param reconciliationId 对账ID
     * @param systemData 系统数据统计
     * @param channelData 渠道数据统计
     * @return 操作结果
     */
    Result<Boolean> completeDataCollection(String reconciliationId,
                                           ReconciliationDataDTO systemData,
                                           ReconciliationDataDTO channelData);

    /**
     * 开始匹配处理
     *
     * @param reconciliationId 对账ID
     * @return 操作结果
     */
    Result<Boolean> startMatching(String reconciliationId);

    /**
     * 更新匹配结果
     *
     * @param reconciliationId 对账ID
     * @param matchResult 匹配结果
     * @return 操作结果
     */
    Result<Boolean> updateMatchingResult(String reconciliationId, MatchingResultDTO matchResult);

    /**
     * 开始审核（有差异时）
     *
     * @param reconciliationId 对账ID
     * @param operatorId 操作员ID
     * @return 操作结果
     */
    Result<Boolean> startReview(String reconciliationId, String operatorId);

    /**
     * 完成对账
     *
     * @param reconciliationId 对账ID
     * @param operatorId 操作员ID
     * @param remark 备注
     * @return 操作结果
     */
    Result<Boolean> completeReconciliation(String reconciliationId, String operatorId, String remark);

    /**
     * 取消对账
     *
     * @param reconciliationId 对账ID
     * @param cancelReason 取消原因
     * @param operatorId 操作员ID
     * @return 操作结果
     */
    Result<Boolean> cancelReconciliation(String reconciliationId, String cancelReason, String operatorId);

    /**
     * 获取对账记录
     *
     * @param reconciliationId 对账ID
     * @return 对账记录
     */
    Result<ReconciliationDTO> getReconciliation(String reconciliationId);

    /**
     * 分页查询对账记录
     *
     * @param request 查询请求
     * @return 分页结果
     */
    Result<PageResult<ReconciliationDTO>> listReconciliations(ListReconciliationRequest request);

    /**
     * 按日期查询对账记录
     *
     * @param reconciliationDate 对账日期
     * @param reconciliationType 对账类型（可选）
     * @return 对账记录列表
     */
    Result<List<ReconciliationDTO>> getReconciliationsByDate(String reconciliationDate,
                                                              Reconciliation.ReconciliationType reconciliationType);

    /**
     * 按状态查询对账记录
     *
     * @param status 状态
     * @param limit 限制数量
     * @return 对账记录列表
     */
    Result<List<ReconciliationDTO>> getReconciliationsByStatus(Reconciliation.ReconciliationStatus status, int limit);

    /**
     * 获取对账详情
     *
     * @param reconciliationId 对账ID
     * @return 对账详情（包含差异明细）
     */
    Result<ReconciliationDetailDTO> getReconciliationDetail(String reconciliationId);

    /**
     * 获取对账差异列表
     *
     * @param reconciliationId 对账ID
     * @param request 分页请求
     * @return 差异列表
     */
    Result<PageResult<ReconciliationDifferenceDTO>> getReconciliationDifferences(String reconciliationId,
                                                                                  PageRequest request);

    /**
     * 处理对账差异
     *
     * @param differenceId 差异ID
     * @param request 处理请求
     * @return 处理结果
     */
    Result<Boolean> handleDifference(String differenceId, HandleDifferenceRequest request);

    /**
     * 批量处理对账差异
     *
     * @param differenceIds 差异ID列表
     * @param request 处理请求
     * @return 处理结果
     */
    Result<Map<String, Boolean>> batchHandleDifferences(List<String> differenceIds,
                                                         HandleDifferenceRequest request);

    /**
     * 自动处理差异
     *
     * @param reconciliationId 对账ID
     * @return 处理结果
     */
    Result<Integer> autoHandleDifferences(String reconciliationId);

    /**
     * 生成对账报告
     *
     * @param reconciliationId 对账ID
     * @return 对账报告
     */
    Result<ReconciliationReportDTO> generateReconciliationReport(String reconciliationId);

    /**
     * 生成对账日报
     *
     * @param date 日期
     * @return 日报
     */
    Result<DailyReconciliationReportDTO> generateDailyReport(LocalDate date);

    /**
     * 生成对账月报
     *
     * @param year 年份
     * @param month 月份
     * @return 月报
     */
    Result<MonthlyReconciliationReportDTO> generateMonthlyReport(int year, int month);

    /**
     * 查询对账统计
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param reconciliationType 对账类型（可选）
     * @return 统计信息
     */
    Result<ReconciliationStatisticsDTO> getReconciliationStatistics(LocalDate startDate,
                                                                    LocalDate endDate,
                                                                    Reconciliation.ReconciliationType reconciliationType);

    /**
     * 查询对账趋势
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param reconciliationType 对账类型（可选）
     * @return 趋势数据
     */
    Result<List<TrendDataDTO>> getReconciliationTrend(LocalDate startDate,
                                                      LocalDate endDate,
                                                      Reconciliation.ReconciliationType reconciliationType);

    /**
     * 触发定时对账
     *
     * @param reconciliationDate 对账日期
     * @param reconciliationTypes 对账类型列表（可选）
     * @return 触发结果
     */
    Result<Map<String, Boolean>> triggerScheduledReconciliation(String reconciliationDate,
                                                                 List<Reconciliation.ReconciliationType> reconciliationTypes);

    /**
     * 重试失败的对账
     *
     * @param reconciliationId 对账ID
     * @return 重试结果
     */
    Result<Boolean> retryReconciliation(String reconciliationId);

    /**
     * 批量重试失败的对账
     *
     * @param reconciliationIds 对账ID列表
     * @return 重试结果
     */
    Result<Map<String, Boolean>> batchRetryReconciliation(List<String> reconciliationIds);

    /**
     * 导出对账数据
     *
     * @param request 导出请求
     * @return 导出文件路径
     */
    Result<String> exportReconciliationData(ExportReconciliationRequest request);

    /**
     * 导出对账差异
     *
     * @param reconciliationId 对账ID
     * @param request 导出请求
     * @return 导出文件路径
     */
    Result<String> exportReconciliationDifferences(String reconciliationId, ExportDifferenceRequest request);

    /**
     * 验证对账数据完整性
     *
     * @param reconciliationId 对账ID
     * @return 验证结果
     */
    Result<ReconciliationValidationDTO> validateReconciliationData(String reconciliationId);

    /**
     * 获取对账配置
     *
     * @param reconciliationType 对账类型
     * @return 配置信息
     */
    Result<ReconciliationConfigDTO> getReconciliationConfig(Reconciliation.ReconciliationType reconciliationType);

    /**
     * 更新对账配置
     *
     * @param reconciliationType 对账类型
     * @param config 配置信息
     * @return 更新结果
     */
    Result<Boolean> updateReconciliationConfig(Reconciliation.ReconciliationType reconciliationType,
                                               ReconciliationConfigDTO config);

    /**
     * 查询数据源状态
     *
     * @param dataSource 数据源
     * @return 状态信息
     */
    Result<DataSourceStatusDTO> getDataSourceStatus(String dataSource);

    /**
     * 测试数据源连接
     *
     * @param dataSource 数据源
     * @return 测试结果
     */
    Result<Boolean> testDataSourceConnection(String dataSource);

    /**
     * 获取对账健康状态
     *
     * @return 健康状态
     */
    Result<ReconciliationHealthDTO> getHealthStatus();

    /**
     * 获取待处理对账列表
     *
     * @param limit 限制数量
     * @return 对账列表
     */
    Result<List<ReconciliationDTO>> getPendingReconciliations(int limit);

    /**
     * 获取待审核对账列表
     *
     * @param limit 限制数量
     * @return 对账列表
     */
    Result<List<ReconciliationDTO>> getReviewingReconciliations(int limit);

    /**
     * 获取失败对账列表
     *
     * @param hours 小时数（查询多少小时内失败的对账）
     * @param limit 限制数量
     * @return 对账列表
     */
    Result<List<ReconciliationDTO>> getFailedReconciliations(int hours, int limit);

    /**
     * 修复对账差异
     *
     * @param differenceId 差异ID
     * @param repairType 修复类型
     * @param repairData 修复数据
     * @return 修复结果
     */
    Result<Boolean> repairDifference(String differenceId, String repairType, Map<String, Object> repairData);

    /**
     * 获取对账进度
     *
     * @param reconciliationId 对账ID
     * @return 进度信息
     */
    Result<ReconciliationProgressDTO> getReconciliationProgress(String reconciliationId);

    /**
     * 取消对账处理
     *
     * @param reconciliationId 对账ID
     * @return 取消结果
     */
    Result<Boolean> cancelProcessing(String reconciliationId);

    /**
     * 暂停对账处理
     *
     * @param reconciliationId 对账ID
     * @return 暂停结果
     */
    Result<Boolean> pauseProcessing(String reconciliationId);

    /**
     * 恢复对账处理
     *
     * @param reconciliationId 对账ID
     * @return 恢复结果
     */
    Result<Boolean> resumeProcessing(String reconciliationId);
}