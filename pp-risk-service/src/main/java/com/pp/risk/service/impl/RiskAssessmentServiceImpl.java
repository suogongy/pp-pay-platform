package com.pp.risk.service.impl;

import com.pp.risk.domain.*;
import com.pp.risk.repository.RiskAssessmentRepository;
import com.pp.risk.repository.RiskRuleRepository;
import com.pp.risk.repository.SecurityPolicyRepository;
import com.pp.risk.service.RiskAssessmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 风险评估服务实现
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RiskAssessmentServiceImpl implements RiskAssessmentService {

    private final RiskAssessmentRepository riskAssessmentRepository;
    private final RiskRuleRepository riskRuleRepository;
    private final SecurityPolicyRepository securityPolicyRepository;
    private final RiskEngineService riskEngineService;
    private final RiskModelService riskModelService;

    /**
     * 创建风险评估
     */
    @Transactional
    @Override
    public RiskAssessment createRiskAssessment(Long merchantId, Long userId, String transactionId,
                                             BigDecimal transactionAmount, RiskContext context) {
        log.info("创建风险评估: merchantId={}, userId={}, transactionId={}, amount={}",
                merchantId, userId, transactionId, transactionAmount);

        // 创建风险评估实体
        RiskAssessment assessment = new RiskAssessment(
                merchantId,
                userId,
                transactionId,
                transactionAmount,
                context
        );

        // 保存风险评估
        RiskAssessment savedAssessment = riskAssessmentRepository.save(assessment);

        log.info("风险评估创建成功: assessmentId={}", savedAssessment.getAssessmentId());
        return savedAssessment;
    }

    /**
     * 处理风险评估
     */
    @Transactional
    @Override
    public RiskAssessment processRiskAssessment(String assessmentId) {
        log.info("开始处理风险评估: assessmentId={}", assessmentId);

        RiskAssessment assessment = getAssessmentById(assessmentId);

        // 检查状态
        if (assessment.getStatus() != RiskAssessment.AssessmentStatus.PENDING) {
            throw new IllegalStateException("风险评估状态不允许处理: " + assessment.getStatus());
        }

        // 开始处理
        assessment.startProcessing();

        try {
            // 获取风险上下文
            RiskContext context = buildRiskContext(assessment);

            // 执行风险引擎评估
            RiskEngineResult engineResult = riskEngineService.evaluate(context);

            // 执行机器学习模型评估
            RiskModelResult modelResult = riskModelService.predict(context);

            // 应用安全策略
            List<PolicyExecutionResult> policyResults = applySecurityPolicies(context);

            // 整合评估结果
            integrateAssessmentResults(assessment, engineResult, modelResult, policyResults);

            // 完成评估
            assessment.completeAssessment();

            // 保存结果
            RiskAssessment savedAssessment = riskAssessmentRepository.save(assessment);

            log.info("风险评估处理完成: assessmentId={}, riskLevel={}, score={}, decision={}",
                    savedAssessment.getAssessmentId(),
                    savedAssessment.getRiskLevel(),
                    savedAssessment.getRiskScore(),
                    savedAssessment.getDecision());

            return savedAssessment;

        } catch (Exception e) {
            log.error("风险评估处理失败: assessmentId={}", assessmentId, e);
            assessment.failAssessment(e.getMessage());
            riskAssessmentRepository.save(assessment);
            throw e;
        }
    }

    /**
     * 获取风险评估
     */
    @Override
    public RiskAssessment getRiskAssessment(String assessmentId) {
        return getAssessmentById(assessmentId);
    }

    /**
     * 分页查询风险评估
     */
    @Override
    public Page<RiskAssessment> getRiskAssessments(Long merchantId, Long userId, LocalDateTime startTime,
                                                 LocalDateTime endTime, RiskAssessment.RiskLevel riskLevel,
                                                 RiskAssessment.AssessmentStatus status, Pageable pageable) {
        log.info("查询风险评估: merchantId={}, userId={}, startTime={}, endTime={}, riskLevel={}, status={}",
                merchantId, userId, startTime, endTime, riskLevel, status);

        return riskAssessmentRepository.findByConditions(
                merchantId, userId, startTime, endTime, riskLevel, status, pageable);
    }

    /**
     * 批量风险评估
     */
    @Transactional
    @Override
    public List<RiskAssessment> batchRiskAssessment(List<RiskAssessmentRequest> requests) {
        log.info("批量风险评估: requestCount={}", requests.size());

        List<RiskAssessment> results = new ArrayList<>();

        for (RiskAssessmentRequest request : requests) {
            try {
                // 创建风险评估
                RiskAssessment assessment = createRiskAssessment(
                        request.getMerchantId(),
                        request.getUserId(),
                        request.getTransactionId(),
                        request.getTransactionAmount(),
                        request.getContext()
                );

                // 处理评估
                RiskAssessment processedAssessment = processRiskAssessment(assessment.getAssessmentId());
                results.add(processedAssessment);

            } catch (Exception e) {
                log.error("批量风险评估失败: transactionId={}", request.getTransactionId(), e);
                // 继续处理其他请求
            }
        }

        log.info("批量风险评估完成: successCount={}, totalCount={}", results.size(), requests.size());
        return results;
    }

    /**
     * 实时风险评估
     */
    @Transactional
    @Override
    public RiskAssessment realTimeRiskAssessment(RiskContext context) {
        log.info("实时风险评估: transactionId={}", context.getTransactionId());

        // 创建风险评估
        RiskAssessment assessment = createRiskAssessment(
                context.getMerchantId(),
                context.getUserId(),
                context.getTransactionId(),
                context.getTransactionAmount(),
                context
        );

        // 立即处理评估
        return processRiskAssessment(assessment.getAssessmentId());
    }

    /**
     * 异步风险评估
     */
    @Override
    public String asyncRiskAssessment(RiskContext context) {
        log.info("异步风险评估: transactionId={}", context.getTransactionId());

        // 创建风险评估
        RiskAssessment assessment = createRiskAssessment(
                context.getMerchantId(),
                context.getUserId(),
                context.getTransactionId(),
                context.getTransactionAmount(),
                context
        );

        // 异步处理评估
        // 这里可以使用消息队列或异步任务框架
        // 暂时返回评估ID
        return assessment.getAssessmentId();
    }

    /**
     * 获取风险评估结果
     */
    @Override
    public RiskAssessmentResult getAssessmentResult(String assessmentId) {
        RiskAssessment assessment = getAssessmentById(assessmentId);

        return new RiskAssessmentResultImpl(
                assessment.getAssessmentId(),
                assessment.getRiskLevel(),
                assessment.getRiskScore(),
                assessment.getDecision(),
                assessment.getReason(),
                assessment.getRiskFactors(),
                assessment.getRecommendations(),
                assessment.getCompletedAt()
        );
    }

    /**
     * 更新风险评估状态
     */
    @Transactional
    @Override
    public RiskAssessment updateAssessmentStatus(String assessmentId, RiskAssessment.AssessmentStatus status, String operator) {
        log.info("更新风险评估状态: assessmentId={}, status={}, operator={}", assessmentId, status, operator);

        RiskAssessment assessment = getAssessmentById(assessmentId);

        switch (status) {
            case APPROVED:
                assessment.approveAssessment(operator);
                break;
            case REJECTED:
                assessment.rejectAssessment(operator);
                break;
            case REVIEWED:
                assessment.reviewAssessment(operator);
                break;
            case CANCELLED:
                assessment.cancelAssessment("手动取消");
                break;
            default:
                throw new IllegalArgumentException("不支持的状态更新: " + status);
        }

        return riskAssessmentRepository.save(assessment);
    }

    /**
     * 取消风险评估
     */
    @Transactional
    @Override
    public RiskAssessment cancelRiskAssessment(String assessmentId, String reason) {
        log.info("取消风险评估: assessmentId={}, reason={}", assessmentId, reason);

        RiskAssessment assessment = getAssessmentById(assessmentId);
        assessment.cancelAssessment(reason);

        return riskAssessmentRepository.save(assessment);
    }

    /**
     * 重新评估
     */
    @Transactional
    @Override
    public RiskAssessment reassess(String assessmentId, String operator) {
        log.info("重新评估: assessmentId={}, operator={}", assessmentId, operator);

        RiskAssessment assessment = getAssessmentById(assessmentId);
        assessment.reprocessAssessment(operator);

        // 重新处理评估
        return processRiskAssessment(assessmentId);
    }

    /**
     * 获取风险统计
     */
    @Override
    public RiskStatistics getRiskStatistics(Long merchantId, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("获取风险统计: merchantId={}, startTime={}, endTime={}", merchantId, startTime, endTime);

        List<RiskAssessment> assessments = riskAssessmentRepository
                .findByMerchantIdAndTimeRange(merchantId, startTime, endTime);

        // 计算统计数据
        long totalCount = assessments.size();
        long highRiskCount = assessments.stream()
                .filter(a -> a.getRiskLevel() == RiskAssessment.RiskLevel.HIGH)
                .count();
        long mediumRiskCount = assessments.stream()
                .filter(a -> a.getRiskLevel() == RiskAssessment.RiskLevel.MEDIUM)
                .count();
        long lowRiskCount = assessments.stream()
                .filter(a -> a.getRiskLevel() == RiskAssessment.RiskLevel.LOW)
                .count();

        // 计算平均风险分数
        BigDecimal averageRiskScore = assessments.stream()
                .filter(a -> a.getRiskScore() != null)
                .map(RiskAssessment::getRiskScore)
                .map(BigDecimal::valueOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP);

        // 风险类型分布
        Map<RiskAssessment.RiskType, Long> riskTypeDistribution = assessments.stream()
                .filter(a -> a.getRiskType() != null)
                .collect(Collectors.groupingBy(
                        RiskAssessment::getRiskType,
                        Collectors.counting()
                ));

        // 计算通过率和拒绝率
        long approvedCount = assessments.stream()
                .filter(a -> a.getDecision() == RiskAssessment.RiskDecision.APPROVE)
                .count();
        long rejectedCount = assessments.stream()
                .filter(a -> a.getDecision() == RiskAssessment.RiskDecision.REJECT)
                .count();

        double approvalRate = totalCount > 0 ? (double) approvedCount / totalCount * 100 : 0;
        double rejectionRate = totalCount > 0 ? (double) rejectedCount / totalCount * 100 : 0;

        return new RiskStatisticsImpl(
                totalCount,
                highRiskCount,
                mediumRiskCount,
                lowRiskCount,
                averageRiskScore,
                riskTypeDistribution,
                approvalRate,
                rejectionRate
        );
    }

    /**
     * 获取风险趋势
     */
    @Override
    public List<RiskTrend> getRiskTrend(Long merchantId, LocalDateTime startTime, LocalDateTime endTime, TrendPeriod period) {
        log.info("获取风险趋势: merchantId={}, startTime={}, endTime={}, period={}", merchantId, startTime, endTime, period);

        // 根据周期分组统计
        List<RiskAssessment> assessments = riskAssessmentRepository
                .findByMerchantIdAndTimeRange(merchantId, startTime, endTime);

        // 按时间分组统计
        Map<LocalDateTime, List<RiskAssessment>> groupedAssessments = groupAssessmentsByPeriod(assessments, period);

        // 生成趋势数据
        return groupedAssessments.entrySet().stream()
                .map(entry -> {
                    LocalDateTime periodTime = entry.getKey();
                    List<RiskAssessment> periodAssessments = entry.getValue();

                    long totalCount = periodAssessments.size();
                    long highRiskCount = periodAssessments.stream()
                            .filter(a -> a.getRiskLevel() == RiskAssessment.RiskLevel.HIGH)
                            .count();
                    long mediumRiskCount = periodAssessments.stream()
                            .filter(a -> a.getRiskLevel() == RiskAssessment.RiskLevel.MEDIUM)
                            .count();
                    long lowRiskCount = periodAssessments.stream()
                            .filter(a -> a.getRiskLevel() == RiskAssessment.RiskLevel.LOW)
                            .count();

                    BigDecimal averageRiskScore = periodAssessments.stream()
                            .filter(a -> a.getRiskScore() != null)
                            .map(RiskAssessment::getRiskScore)
                            .map(BigDecimal::valueOf)
                            .reduce(BigDecimal.ZERO, BigDecimal::add)
                            .divide(BigDecimal.valueOf(totalCount), 2, RoundingMode.HALF_UP);

                    return new RiskTrendImpl(
                            periodTime,
                            totalCount,
                            highRiskCount,
                            mediumRiskCount,
                            lowRiskCount,
                            averageRiskScore
                    );
                })
                .sorted(Comparator.comparing(RiskTrend::getPeriod))
                .collect(Collectors.toList());
    }

    /**
     * 获取高风险交易
     */
    @Override
    public List<RiskAssessment> getHighRiskTransactions(Long merchantId, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("获取高风险交易: merchantId={}, startTime={}, endTime={}", merchantId, startTime, endTime);

        return riskAssessmentRepository.findByMerchantIdAndRiskLevelAndTimeRange(
                merchantId, RiskAssessment.RiskLevel.HIGH, startTime, endTime);
    }

    /**
     * 获取风险分布
     */
    @Override
    public Map<RiskAssessment.RiskLevel, Long> getRiskDistribution(Long merchantId, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("获取风险分布: merchantId={}, startTime={}, endTime={}", merchantId, startTime, endTime);

        List<RiskAssessment> assessments = riskAssessmentRepository
                .findByMerchantIdAndTimeRange(merchantId, startTime, endTime);

        return assessments.stream()
                .filter(a -> a.getRiskLevel() != null)
                .collect(Collectors.groupingBy(
                        RiskAssessment::getRiskLevel,
                        Collectors.counting()
                ));
    }

    /**
     * 导出风险评估报告
     */
    @Override
    public RiskAssessmentReport exportAssessmentReport(Long merchantId, LocalDateTime startTime, LocalDateTime endTime) {
        log.info("导出风险评估报告: merchantId={}, startTime={}, endTime={}", merchantId, startTime, endTime);

        // 获取统计数据
        RiskStatistics statistics = getRiskStatistics(merchantId, startTime, endTime);

        // 获取趋势数据
        List<RiskTrend> trends = getRiskTrend(merchantId, startTime, endTime, TrendPeriod.DAILY);

        // 获取高风险案例
        List<RiskAssessment> highRiskCases = getHighRiskTransactions(merchantId, startTime, endTime);

        // 生成报告ID
        String reportId = "REPORT-" + System.currentTimeMillis() + "-" + (int)(Math.random() * 10000);

        return new RiskAssessmentReportImpl(
                reportId,
                merchantId,
                startTime,
                endTime,
                statistics,
                trends,
                highRiskCases,
                new HashMap<>(), // 额外数据
                LocalDateTime.now()
        );
    }

    // ========== 私有方法 ==========

    /**
     * 获取风险评估
     */
    private RiskAssessment getAssessmentById(String assessmentId) {
        return riskAssessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new IllegalArgumentException("风险评估不存在: " + assessmentId));
    }

    /**
     * 构建风险上下文
     */
    private RiskContext buildRiskContext(RiskAssessment assessment) {
        RiskContext.RiskContextBuilder builder = RiskContext.builder()
                .merchantId(assessment.getMerchantId())
                .userId(assessment.getUserId())
                .transactionId(assessment.getTransactionId())
                .transactionAmount(assessment.getTransactionAmount())
                .assessmentId(assessment.getAssessmentId());

        // 添加额外属性
        if (assessment.getContextData() != null) {
            assessment.getContextData().forEach(builder::attribute);
        }

        return builder.build();
    }

    /**
     * 应用安全策略
     */
    private List<PolicyExecutionResult> applySecurityPolicies(RiskContext context) {
        // 获取适用的安全策略
        List<SecurityPolicy> applicablePolicies = securityPolicyRepository.findApplicablePolicies(context);

        // 执行策略
        return applicablePolicies.stream()
                .map(policy -> policy.execute(context))
                .collect(Collectors.toList());
    }

    /**
     * 整合评估结果
     */
    private void integrateAssessmentResults(RiskAssessment assessment, RiskEngineResult engineResult,
                                          RiskModelResult modelResult, List<PolicyExecutionResult> policyResults) {
        // 整合风险分数
        Integer finalRiskScore = calculateFinalRiskScore(engineResult, modelResult, policyResults);
        assessment.setRiskScore(finalRiskScore);

        // 整合风险因素
        List<RiskFactor> allRiskFactors = new ArrayList<>();
        if (engineResult.getRiskFactors() != null) {
            allRiskFactors.addAll(engineResult.getRiskFactors());
        }
        if (modelResult.getRiskFactors() != null) {
            allRiskFactors.addAll(modelResult.getRiskFactors());
        }
        assessment.setRiskFactors(allRiskFactors);

        // 整合建议
        List<String> allRecommendations = new ArrayList<>();
        if (engineResult.getRecommendations() != null) {
            allRecommendations.addAll(engineResult.getRecommendations());
        }
        if (modelResult.getRecommendations() != null) {
            allRecommendations.addAll(modelResult.getRecommendations());
        }
        policyResults.forEach(result -> {
            if (result.getRecommendations() != null) {
                allRecommendations.addAll(result.getRecommendations());
            }
        });
        assessment.setRecommendations(allRecommendations);

        // 设置风险类型和决策
        assessment.setRiskType(determinePrimaryRiskType(allRiskFactors));
        assessment.setDecision(makeRiskDecision(finalRiskScore, policyResults));
    }

    /**
     * 计算最终风险分数
     */
    private Integer calculateFinalRiskScore(RiskEngineResult engineResult, RiskModelResult modelResult,
                                          List<PolicyExecutionResult> policyResults) {
        // 加权平均计算最终分数
        double engineWeight = 0.4;
        double modelWeight = 0.4;
        double policyWeight = 0.2;

        double engineScore = engineResult.getRiskScore() != null ? engineResult.getRiskScore() : 0;
        double modelScore = modelResult.getRiskScore() != null ? modelResult.getRiskScore() : 0;
        double policyScore = calculatePolicyScore(policyResults);

        double finalScore = engineScore * engineWeight + modelScore * modelWeight + policyScore * policyWeight;

        return (int) Math.round(finalScore);
    }

    /**
     * 计算策略分数
     */
    private double calculatePolicyScore(List<PolicyExecutionResult> policyResults) {
        if (policyResults.isEmpty()) {
            return 0;
        }

        return policyResults.stream()
                .mapToDouble(result -> result.getRiskScore() != null ? result.getRiskScore() : 0)
                .average()
                .orElse(0);
    }

    /**
     * 确定主要风险类型
     */
    private RiskAssessment.RiskType determinePrimaryRiskType(List<RiskFactor> riskFactors) {
        if (riskFactors.isEmpty()) {
            return RiskAssessment.RiskType.UNKNOWN;
        }

        // 找到权重最高的风险类型
        return riskFactors.stream()
                .max(Comparator.comparing(RiskFactor::getWeight))
                .map(RiskFactor::getRiskType)
                .map(this::convertToAssessmentRiskType)
                .orElse(RiskAssessment.RiskType.UNKNOWN);
    }

    /**
     * 转换风险类型
     */
    private RiskAssessment.RiskType convertToAssessmentRiskType(RiskFactor.RiskType factorRiskType) {
        return switch (factorRiskType) {
            case FRAUD -> RiskAssessment.RiskType.FRAUD;
            case MONEY_LAUNDERING -> RiskAssessment.RiskType.MONEY_LAUNDERING;
            case ACCOUNT_TAKEOVER -> RiskAssessment.RiskType.ACCOUNT_TAKEOVER;
            case CARD_THEFT -> RiskAssessment.RiskType.CARD_THEFT;
            case IDENTITY_THEFT -> RiskAssessment.RiskType.IDENTITY_THEFT;
            case CHARGEBACK_RISK -> RiskAssessment.RiskType.CHARGEBACK_RISK;
            case COMPLIANCE_RISK -> RiskAssessment.RiskType.COMPLIANCE_RISK;
            case CREDIT_RISK -> RiskAssessment.RiskType.CREDIT_RISK;
            case OPERATION_RISK -> RiskAssessment.RiskType.OPERATION_RISK;
            case SECURITY_RISK -> RiskAssessment.RiskType.SECURITY_RISK;
            default -> RiskAssessment.RiskType.UNKNOWN;
        };
    }

    /**
     * 做出风险决策
     */
    private RiskAssessment.RiskDecision makeRiskDecision(Integer riskScore, List<PolicyExecutionResult> policyResults) {
        // 检查是否有策略强制拒绝
        boolean hasForceReject = policyResults.stream()
                .anyMatch(result -> result.isForceReject());

        if (hasForceReject) {
            return RiskAssessment.RiskDecision.REJECT;
        }

        // 根据风险分数做决策
        if (riskScore >= 80) {
            return RiskAssessment.RiskDecision.REJECT;
        } else if (riskScore >= 60) {
            return RiskAssessment.RiskDecision.MANUAL_REVIEW;
        } else {
            return RiskAssessment.RiskDecision.APPROVE;
        }
    }

    /**
     * 按周期分组评估
     */
    private Map<LocalDateTime, List<RiskAssessment>> groupAssessmentsByPeriod(List<RiskAssessment> assessments, TrendPeriod period) {
        return assessments.stream()
                .collect(Collectors.groupingBy(assessment -> {
                    LocalDateTime time = assessment.getCreatedAt();
                    return switch (period) {
                        case HOURLY -> time.withMinute(0).withSecond(0).withNano(0);
                        case DAILY -> time.toLocalDate().atStartOfDay();
                        case WEEKLY -> time.toLocalDate().atStartOfDay().minusDays(time.getDayOfWeek().getValue() - 1);
                        case MONTHLY -> time.toLocalDate().withDayOfMonth(1).atStartOfDay();
                    };
                }));
    }

    // ========== 内部类实现 ==========

    /**
     * 风险评估结果实现
     */
    record RiskAssessmentResultImpl(
            String assessmentId,
            RiskAssessment.RiskLevel riskLevel,
            Integer riskScore,
            RiskAssessment.RiskDecision decision,
            String reason,
            List<RiskFactor> riskFactors,
            List<String> recommendations,
            LocalDateTime assessmentTime
    ) implements RiskAssessmentResult {}

    /**
     * 风险统计实现
     */
    record RiskStatisticsImpl(
            Long totalAssessments,
            Long highRiskCount,
            Long mediumRiskCount,
            Long lowRiskCount,
            BigDecimal averageRiskScore,
            Map<RiskAssessment.RiskType, Long> riskTypeDistribution,
            Double approvalRate,
            Double rejectionRate
    ) implements RiskStatistics {}

    /**
     * 风险趋势实现
     */
    record RiskTrendImpl(
            LocalDateTime period,
            Long totalCount,
            Long highRiskCount,
            Long mediumRiskCount,
            Long lowRiskCount,
            BigDecimal averageRiskScore
    ) implements RiskTrend {}

    /**
     * 风险评估报告实现
     */
    record RiskAssessmentReportImpl(
            String reportId,
            Long merchantId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            RiskStatistics statistics,
            List<RiskTrend> trends,
            List<RiskAssessment> highRiskCases,
            Map<String, Object> additionalData,
            LocalDateTime generatedAt
    ) implements RiskAssessmentReport {}
}