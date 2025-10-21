/**
 * 结算服务接口
 *
 * 提供商户结算相关的业务操作接口
 *
 * @author PP Team
 * @version 1.0.0
 */

package com.pp.settlement.service;

import com.pp.common.core.result.Result;
import com.pp.settlement.domain.Settlement;
import com.pp.settlement.dto.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 结算服务接口
 */
public interface SettlementService {

    /**
     * 创建结算记录
     *
     * @param request 结算请求
     * @return 结算记录
     */
    Result<SettlementDTO> createSettlement(CreateSettlementRequest request);

    /**
     * 处理结算
     *
     * @param settlementId 结算ID
     * @return 处理结果
     */
    Result<Boolean> processSettlement(String settlementId);

    /**
     * 批量处理结算
     *
     * @param settlementIds 结算ID列表
     * @return 处理结果
     */
    Result<Map<String, Boolean>> batchProcessSettlement(List<String> settlementIds);

    /**
     * 完成结算
     *
     * @param settlementId 结算ID
     * @param channelBatchId 渠道批次ID
     * @param responseCode 响应码
     * @param responseMessage 响应消息
     * @return 完成结果
     */
    Result<Boolean> completeSettlement(String settlementId, String channelBatchId,
                                       String responseCode, String responseMessage);

    /**
     * 取消结算
     *
     * @param settlementId 结算ID
     * @param cancelReason 取消原因
     * @return 取消结果
     */
    Result<Boolean> cancelSettlement(String settlementId, String cancelReason);

    /**
     * 获取结算记录
     *
     * @param settlementId 结算ID
     * @return 结算记录
     */
    Result<SettlementDTO> getSettlement(String settlementId);

    /**
     * 根据商户查询结算记录
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param status 状态（可选）
     * @return 结算记录列表
     */
    Result<List<SettlementDTO>> getSettlementsByMerchant(Long merchantId,
                                                         LocalDate startDate,
                                                         LocalDate endDate,
                                                         Settlement.SettlementStatus status);

    /**
     * 分页查询结算记录
     *
     * @param request 查询请求
     * @return 分页结果
     */
    Result<PageResult<SettlementDTO>> listSettlements(ListSettlementRequest request);

    /**
     * 生成商户结算报告
     *
     * @param merchantId 商户ID
     * @param settlementDate 结算日期
     * @return 结算报告
     */
    Result<SettlementReportDTO> generateSettlementReport(Long merchantId, String settlementDate);

    /**
     * 批量生成结算记录
     *
     * @param settlementDate 结算日期
     * @param merchantIds 商户ID列表（可选，不传则为所有商户）
     * @return 生成结果
     */
    Result<Map<String, Boolean>> batchGenerateSettlement(String settlementDate, List<Long> merchantIds);

    /**
     * 查询商户结算统计
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 统计信息
     */
    Result<SettlementStatisticsDTO> getMerchantSettlementStatistics(Long merchantId,
                                                                   LocalDate startDate,
                                                                   LocalDate endDate);

    /**
     * 查询结算渠道状态
     *
     * @param channelId 渠道ID
     * @return 渠道状态
     */
    Result<ChannelStatusDTO> getChannelStatus(String channelId);

    /**
     * 更新实际结算金额
     *
     * @param settlementId 结算ID
     * @param actualAmount 实际金额
     * @return 更新结果
     */
    Result<Boolean> updateActualAmount(String settlementId, BigDecimal actualAmount);

    /**
     * 重试失败的结算
     *
     * @param settlementId 结算ID
     * @return 重试结果
     */
    Result<Boolean> retrySettlement(String settlementId);

    /**
     * 批量重试失败的结算
     *
     * @param settlementIds 结算ID列表
     * @return 重试结果
     */
    Result<Map<String, Boolean>> batchRetrySettlement(List<String> settlementIds);

    /**
     * 获取待处理结算列表
     *
     * @param limit 限制数量
     * @return 结算列表
     */
    Result<List<SettlementDTO>> getPendingSettlements(int limit);

    /**
     * 获取失败结算列表
     *
     * @param hours 小时数（查询多少小时内失败的结算）
     * @param limit 限制数量
     * @return 结算列表
     */
    Result<List<SettlementDTO>> getFailedSettlements(int hours, int limit);

    /**
     * 导出结算数据
     *
     * @param request 导出请求
     * @return 导出文件路径
     */
    Result<String> exportSettlements(ExportSettlementRequest request);

    /**
     * 验证结算数据
     *
     * @param settlementId 结算ID
     * @return 验证结果
     */
    Result<SettlementValidationDTO> validateSettlementData(String settlementId);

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
     * 计算预计结算金额
     *
     * @param merchantId 商户ID
     * @param settlementDate 结算日期
     * @return 预计结算金额
     */
    Result<BigDecimal> calculateEstimatedAmount(Long merchantId, String settlementDate);

    /**
     * 查询结算历史
     *
     * @param merchantId 商户ID
     * @param months 月数（查询几个月内的历史）
     * @return 历史数据
     */
    Result<List<SettlementHistoryDTO>> getSettlementHistory(Long merchantId, int months);

    /**
     * 获取结算健康状态
     *
     * @return 健康状态
     */
    Result<SettlementHealthDTO> getHealthStatus();
}