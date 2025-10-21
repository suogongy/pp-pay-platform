/**
 * 风险管理服务接口
 *
 * 提供风险评估、规则管理、监控告警等功能的RPC接口
 */

package com.pp.risk.api;

import com.pp.common.dto.PageResult;
import com.pp.common.dto.Result;
import com.pp.risk.dto.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 风险管理服务接口
 */
public interface RiskService {

    /**
     * 创建风险评估请求
     */
    Result<RiskAssessmentDTO> createRiskAssessment(CreateRiskAssessmentRequest request);

    /**
     * 执行风险评估
     */
    Result<RiskAssessmentResultDTO> assessRisk(String assessmentId);

    /**
     * 批量风险评估
     */
    Result<Map<String, RiskAssessmentResultDTO>> batchAssessRisk(List<String> assessmentIds);

    /**
     * 快速风险评估
     */
    Result<RiskAssessmentResultDTO> quickAssessRisk(CreateRiskAssessmentRequest request);

    /**
     * 重新评估风险
     */
    Result<RiskAssessmentResultDTO> reassessRisk(String assessmentId, String reason);

    /**
     * 获取风险评估详情
     */
    Result<RiskAssessmentDTO> getRiskAssessment(String assessmentId);

    /**
     * 分页查询风险评估
     */
    Result<PageResult<RiskAssessmentDTO>> listRiskAssessments(ListRiskAssessmentRequest request);

    /**
     * 根据事件ID查询风险评估
     */
    Result<List<RiskAssessmentDTO>> getRiskAssessmentsByEventId(String eventId);

    /**
     * 根据用户ID查询风险评估
     */
    Result<PageResult<RiskAssessmentDTO>> getRiskAssessmentsByUserId(String userId, PageRequest request);

    /**
     * 更新风险评估决策
     */
    Result<Boolean> updateRiskAssessmentDecision(String assessmentId, UpdateDecisionRequest request);

    /**
     * 提交风险评估审核
     */
    Result<Boolean> submitForReview(String assessmentId, String reason);

    /**
     * 完成风险评估审核
     */
    Result<Boolean> completeReview(String assessmentId, ReviewRequest request);

    /**
     * 取消风险评估
     */
    Result<Boolean> cancelRiskAssessment(String assessmentId, String reason);

    /**
     * 获取风险统计
     */
    Result<RiskStatisticsDTO> getRiskStatistics(RiskStatisticsRequest request);

    // 风险规则管理

    /**
     * 创建风险规则
     */
    Result<RiskRuleDTO> createRiskRule(CreateRiskRuleRequest request);

    /**
     * 更新风险规则
     */
    Result<RiskRuleDTO> updateRiskRule(String ruleId, UpdateRiskRuleRequest request);

    /**
     * 获取风险规则详情
     */
    Result<RiskRuleDTO> getRiskRule(String ruleId);

    /**
     * 分页查询风险规则
     */
    Result<PageResult<RiskRuleDTO>> listRiskRules(ListRiskRuleRequest request);

    /**
     * 激活风险规则
     */
    Result<Boolean> activateRiskRule(String ruleId);

    /**
     * 停用风险规则
     */
    Result<Boolean> deactivateRiskRule(String ruleId);

    /**
     * 创建规则新版本
     */
    Result<RiskRuleDTO> createRuleVersion(String ruleId, CreateRuleVersionRequest request);

    /**
     * 批量操作风险规则
     */
    Result<Map<String, Boolean>> batchUpdateRiskRules(BatchUpdateRulesRequest request);

    /**
     * 获取规则统计
     */
    Result<Map<String, Object>> getRuleStatistics();

    /**
     * 导入风险规则
     */
    Result<ImportResultDTO> importRules(ImportRulesRequest request);

    /**
     * 导出风险规则
     */
    Result<byte[]> exportRules(ExportRulesRequest request);

    // 风险监控管理

    /**
     * 创建风险监控
     */
    Result<RiskMonitoringDTO> createRiskMonitoring(CreateRiskMonitoringRequest request);

    /**
     * 更新风险监控
     */
    Result<RiskMonitoringDTO> updateRiskMonitoring(String monitoringId, UpdateRiskMonitoringRequest request);

    /**
     * 获取风险监控详情
     */
    Result<RiskMonitoringDTO> getRiskMonitoring(String monitoringId);

    /**
     * 分页查询风险监控
     */
    Result<PageResult<RiskMonitoringDTO>> listRiskMonitorings(ListRiskMonitoringRequest request);

    /**
     * 启动风险监控
     */
    Result<Boolean> startRiskMonitoring(String monitoringId);

    /**
     * 停用风险监控
     */
    Result<Boolean> stopRiskMonitoring(String monitoringId);

    /**
     * 暂停风险监控
     */
    Result<Boolean> pauseRiskMonitoring(String monitoringId);

    /**
     * 恢复风险监控
     */
    Result<Boolean> resumeRiskMonitoring(String monitoringId);

    /**
     * 执行风险监控
     */
    Result<RiskMonitoringResultDTO> executeRiskMonitoring(String monitoringId);

    /**
     * 批量执行风险监控
     */
    Result<Map<String, RiskMonitoringResultDTO>> batchExecuteMonitoring(List<String> monitoringIds);

    /**
     * 获取监控状态
     */
    Result<MonitoringStatusDTO> getMonitoringStatus(String monitoringId);

    /**
     * 获取所有监控状态
     */
    Result<Map<String, MonitoringStatusDTO>> getAllMonitoringStatuses();

    /**
     * 获取监控统计
     */
    Result<Map<String, Object>> getMonitoringStatistics();

    // 告警管理

    /**
     * 触发告警
     */
    Result<Boolean> triggerAlert(TriggerAlertRequest request);

    /**
     * 解决告警
     */
    Result<Boolean> resolveAlert(ResolveAlertRequest request);

    /**
     * 获取告警历史
     */
    Result<PageResult<AlertHistoryDTO>> getAlertHistory(GetAlertHistoryRequest request);

    /**
     * 获取活跃告警
     */
    Result<List<ActiveAlertDTO>> getActiveAlerts(String monitoringId);

    /**
     * 批量解决告警
     */
    Result<Map<String, Boolean>> batchResolveAlerts(BatchResolveAlertsRequest request);

    // 风险分析

    /**
     * 获取用户风险画像
     */
    Result<UserRiskProfileDTO> getUserRiskProfile(String userId);

    /**
     * 更新用户风险画像
     */
    Result<Boolean> updateUserRiskProfile(String userId, UpdateUserRiskProfileRequest request);

    /**
     * 获取商户风险画像
     */
    Result<MerchantRiskProfileDTO> getMerchantRiskProfile(String merchantId);

    /**
     * 更新商户风险画像
     */
    Result<Boolean> updateMerchantRiskProfile(String merchantId, UpdateMerchantRiskProfileRequest request);

    /**
     * 获取风险趋势分析
     */
    Result<RiskTrendDTO> getRiskTrend(RiskTrendRequest request);

    /**
     * 获取风险热力图数据
     */
    Result<Map<String, Object>> getRiskHeatmap(RiskHeatmapRequest request);

    // 系统配置

    /**
     * 获取风险配置
     */
    Result<Map<String, Object>> getRiskConfig();

    /**
     * 更新风险配置
     */
    Result<Boolean> updateRiskConfig(Map<String, Object> config);

    /**
     * 获取系统状态
     */
    Result<SystemStatusDTO> getSystemStatus();

    // 内部请求类定义

    /**
     * 创建风险评估请求
     */
    class CreateRiskAssessmentRequest {
        private String eventId;
        private String eventType;
        private String assessmentType;
        private UserInfoDTO userInfo;
        private DeviceInfoDTO deviceInfo;
        private TransactionInfoDTO transactionInfo;
        private MerchantInfoDTO merchantInfo;
        private Map<String, Object> metadata;

        // Getters and Setters
        public String getEventId() { return eventId; }
        public void setEventId(String eventId) { this.eventId = eventId; }

        public String getEventType() { return eventType; }
        public void setEventType(String eventType) { this.eventType = eventType; }

        public String getAssessmentType() { return assessmentType; }
        public void setAssessmentType(String assessmentType) { this.assessmentType = assessmentType; }

        public UserInfoDTO getUserInfo() { return userInfo; }
        public void setUserInfo(UserInfoDTO userInfo) { this.userInfo = userInfo; }

        public DeviceInfoDTO getDeviceInfo() { return deviceInfo; }
        public void setDeviceInfo(DeviceInfoDTO deviceInfo) { this.deviceInfo = deviceInfo; }

        public TransactionInfoDTO getTransactionInfo() { return transactionInfo; }
        public void setTransactionInfo(TransactionInfoDTO transactionInfo) { this.transactionInfo = transactionInfo; }

        public MerchantInfoDTO getMerchantInfo() { return merchantInfo; }
        public void setMerchantInfo(MerchantInfoDTO merchantInfo) { this.merchantInfo = merchantInfo; }

        public Map<String, Object> getMetadata() { return metadata; }
        public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
    }

    /**
     * 更新决策请求
     */
    class UpdateDecisionRequest {
        private String decision;
        private String reason;
        private String updatedBy;

        // Getters and Setters
        public String getDecision() { return decision; }
        public void setDecision(String decision) { this.decision = decision; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }

        public String getUpdatedBy() { return updatedBy; }
        public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    }

    /**
     * 审核请求
     */
    class ReviewRequest {
        private String reviewStatus;
        private String reviewComments;
        private String reviewedBy;

        // Getters and Setters
        public String getReviewStatus() { return reviewStatus; }
        public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }

        public String getReviewComments() { return reviewComments; }
        public void setReviewComments(String reviewComments) { this.reviewComments = reviewComments; }

        public String getReviewedBy() { return reviewedBy; }
        public void setReviewedBy(String reviewedBy) { this.reviewedBy = reviewedBy; }
    }

    /**
     * 分页请求
     */
    class PageRequest {
        private Integer pageNum = 1;
        private Integer pageSize = 20;
        private String sortBy;
        private String sortOrder = "ASC";

        // Getters and Setters
        public Integer getPageNum() { return pageNum; }
        public void setPageNum(Integer pageNum) { this.pageNum = pageNum; }

        public Integer getPageSize() { return pageSize; }
        public void setPageSize(Integer pageSize) { this.pageSize = pageSize; }

        public String getSortBy() { return sortBy; }
        public void setSortBy(String sortBy) { this.sortBy = sortBy; }

        public String getSortOrder() { return sortOrder; }
        public void setSortOrder(String sortOrder) { this.sortOrder = sortOrder; }
    }

    /**
     * 列表风险评估请求
     */
    class ListRiskAssessmentRequest extends PageRequest {
        private String eventId;
        private String eventType;
        private String assessmentType;
        private String status;
        private String riskLevel;
        private String decision;
        private String reviewStatus;
        private String userId;
        private String merchantId;
        private LocalDateTime startTime;
        private LocalDateTime endTime;

        // Getters and Setters
        public String getEventId() { return eventId; }
        public void setEventId(String eventId) { this.eventId = eventId; }

        public String getEventType() { return eventType; }
        public void setEventType(String eventType) { this.eventType = eventType; }

        public String getAssessmentType() { return assessmentType; }
        public void setAssessmentType(String assessmentType) { this.assessmentType = assessmentType; }

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getRiskLevel() { return riskLevel; }
        public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

        public String getDecision() { return decision; }
        public void setDecision(String decision) { this.decision = decision; }

        public String getReviewStatus() { return reviewStatus; }
        public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }

        public String getUserId() { return userId; }
        public void setUserId(String userId) { this.userId = userId; }

        public String getMerchantId() { return merchantId; }
        public void setMerchantId(String merchantId) { this.merchantId = merchantId; }

        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
    }

    /**
     * 风险统计请求
     */
    class RiskStatisticsRequest {
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String eventType;
        private String assessmentType;
        private String groupBy;

        // Getters and Setters
        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }

        public String getEventType() { return eventType; }
        public void setEventType(String eventType) { this.eventType = eventType; }

        public String getAssessmentType() { return assessmentType; }
        public void setAssessmentType(String assessmentType) { this.assessmentType = assessmentType; }

        public String getGroupBy() { return groupBy; }
        public void setGroupBy(String groupBy) { this.groupBy = groupBy; }
    }

    // TODO: 继续添加其他请求类定义...
    // 包括规则管理、监控管理、告警管理等相关请求类
}