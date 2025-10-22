package com.pp.risk.service;

import com.pp.risk.domain.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 风险评估服务接口
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface RiskAssessmentService {

    /**
     * 创建风险评估
     */
    RiskAssessment createRiskAssessment(Long merchantId, Long userId, String transactionId,
                                       BigDecimal transactionAmount, RiskContext context);

    /**
     * 处理风险评估
     */
    RiskAssessment processRiskAssessment(String assessmentId);

    /**
     * 获取风险评估
     */
    RiskAssessment getRiskAssessment(String assessmentId);

    /**
     * 分页查询风险评估
     */
    Page<RiskAssessment> getRiskAssessments(Long merchantId, Long userId, LocalDateTime startTime,
                                           LocalDateTime endTime, RiskAssessment.RiskLevel riskLevel,
                                           RiskAssessment.AssessmentStatus status, Pageable pageable);

    /**
     * 批量风险评估
     */
    List<RiskAssessment> batchRiskAssessment(List<RiskAssessmentRequest> requests);

    /**
     * 实时风险评估
     */
    RiskAssessment realTimeRiskAssessment(RiskContext context);

    /**
     * 异步风险评估
     */
    String asyncRiskAssessment(RiskContext context);

    /**
     * 获取风险评估结果
     */
    RiskAssessmentResult getAssessmentResult(String assessmentId);

    /**
     * 更新风险评估状态
     */
    RiskAssessment updateAssessmentStatus(String assessmentId, RiskAssessment.AssessmentStatus status, String operator);

    /**
     * 取消风险评估
     */
    RiskAssessment cancelRiskAssessment(String assessmentId, String reason);

    /**
     * 重新评估
     */
    RiskAssessment reassess(String assessmentId, String operator);

    /**
     * 获取风险统计
     */
    RiskStatistics getRiskStatistics(Long merchantId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 获取风险趋势
     */
    List<RiskTrend> getRiskTrend(Long merchantId, LocalDateTime startTime, LocalDateTime endTime, TrendPeriod period);

    /**
     * 获取高风险交易
     */
    List<RiskAssessment> getHighRiskTransactions(Long merchantId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 获取风险分布
     */
    Map<RiskAssessment.RiskLevel, Long> getRiskDistribution(Long merchantId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 导出风险评估报告
     */
    RiskAssessmentReport exportAssessmentReport(Long merchantId, LocalDateTime startTime, LocalDateTime endTime);

    // ========== 内部类定义 ==========

    /**
     * 风险评估请求
     */
    interface RiskAssessmentRequest {
        Long getMerchantId();
        Long getUserId();
        String getTransactionId();
        BigDecimal getTransactionAmount();
        RiskContext getContext();
    }

    /**
     * 风险评估结果
     */
    interface RiskAssessmentResult {
        String getAssessmentId();
        RiskAssessment.RiskLevel getRiskLevel();
        Integer getRiskScore();
        RiskAssessment.RiskDecision getDecision();
        String getReason();
        List<RiskFactor> getRiskFactors();
        List<String> getRecommendations();
        LocalDateTime getAssessmentTime();
    }

    /**
     * 风险统计
     */
    interface RiskStatistics {
        Long getTotalAssessments();
        Long getHighRiskCount();
        Long getMediumRiskCount();
        Long getLowRiskCount();
        BigDecimal getAverageRiskScore();
        Map<RiskAssessment.RiskType, Long> getRiskTypeDistribution();
        Double getApprovalRate();
        Double getRejectionRate();
    }

    /**
     * 风险趋势
     */
    interface RiskTrend {
        LocalDateTime getPeriod();
        Long getTotalCount();
        Long getHighRiskCount();
        Long getMediumRiskCount();
        Long getLowRiskCount();
        BigDecimal getAverageRiskScore();
    }

    /**
     * 趋势周期
     */
    enum TrendPeriod {
        HOURLY,     // 小时
        DAILY,      // 日
        WEEKLY,     // 周
        MONTHLY     // 月
    }

    /**
     * 风险评估报告
     */
    interface RiskAssessmentReport {
        String getReportId();
        Long getMerchantId();
        LocalDateTime getStartTime();
        LocalDateTime getEndTime();
        RiskStatistics getStatistics();
        List<RiskTrend> getTrends();
        List<RiskAssessment> getHighRiskCases();
        Map<String, Object> getAdditionalData();
        LocalDateTime getGeneratedAt();
    }
}