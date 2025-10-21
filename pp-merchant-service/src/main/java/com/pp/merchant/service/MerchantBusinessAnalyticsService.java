package com.pp.merchant.service;

import com.pp.merchant.service.MerchantAnalyticsService.*;
import com.pp.order.domain.Order;
import com.pp.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 商户业务分析服务
 * 提供高级业务分析和报表功能
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MerchantBusinessAnalyticsService {

    private final OrderRepository orderRepository;
    private final MerchantAnalyticsService merchantAnalyticsService;

    /**
     * 获取商户业务概览仪表板
     *
     * @param merchantId 商户ID
     * @return 仪表板数据
     */
    public BusinessDashboard getBusinessDashboard(Long merchantId) {
        log.info("获取商户业务仪表板: merchantId={}", merchantId);

        LocalDate today = LocalDate.now();
        LocalDate yesterday = today.minusDays(1);
        LocalDate weekStart = today.minusWeeks(1);
        LocalDate monthStart = today.minusMonths(1);
        LocalDate yearStart = today.minusYears(1);

        // 今日数据
        TransactionOverview todayOverview = merchantAnalyticsService.getTransactionOverview(merchantId, today, today);

        // 昨日数据
        TransactionOverview yesterdayOverview = merchantAnalyticsService.getTransactionOverview(merchantId, yesterday, yesterday);

        // 本周数据
        TransactionOverview weekOverview = merchantAnalyticsService.getTransactionOverview(merchantId, weekStart, today);

        // 本月数据
        TransactionOverview monthOverview = merchantAnalyticsService.getTransactionOverview(merchantId, monthStart, today);

        // 本年数据
        TransactionOverview yearOverview = merchantAnalyticsService.getTransactionOverview(merchantId, yearStart, today);

        // 销售趋势（最近30天）
        List<SalesTrend> salesTrend = merchantAnalyticsService.getSalesTrend(
                merchantId, today.minusDays(29), today, "day");

        // 热销商品（Top 10）
        List<HotProduct> hotProducts = merchantAnalyticsService.getHotProducts(merchantId, monthStart, today, 10);

        // 支付方式分析
        List<PaymentMethodAnalysis> paymentMethods = merchantAnalyticsService.getPaymentMethodAnalysis(
                merchantId, monthStart, today);

        return BusinessDashboard.builder()
                .merchantId(merchantId)
                .todayOverview(todayOverview)
                .yesterdayOverview(yesterdayOverview)
                .weekOverview(weekOverview)
                .monthOverview(monthOverview)
                .yearOverview(yearOverview)
                .salesTrend(salesTrend)
                .hotProducts(hotProducts)
                .paymentMethods(paymentMethods)
                .lastUpdated(LocalDateTime.now())
                .build();
    }

    /**
     * 获取商户业绩分析
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 业绩分析报告
     */
    public PerformanceAnalysis getPerformanceAnalysis(Long merchantId, LocalDate startDate, LocalDate endDate) {
        log.info("获取商户业绩分析: merchantId={}, startDate={}, endDate={}", merchantId, startDate, endDate);

        // 基础交易数据
        TransactionOverview overview = merchantAnalyticsService.getTransactionOverview(merchantId, startDate, endDate);

        // 销售趋势
        List<SalesTrend> salesTrend = merchantAnalyticsService.getSalesTrend(merchantId, startDate, endDate, "day");

        // 收入分析
        RevenueAnalysis revenueAnalysis = merchantAnalyticsService.getRevenueAnalysis(merchantId, startDate, endDate);

        // 客户分析
        CustomerAnalytics customerAnalytics = merchantAnalyticsService.getCustomerAnalytics(merchantId, startDate, endDate);

        // 计算增长率（与上期对比）
        LocalDate previousStartDate = startDate.minus(ChronoUnit.DAYS.between(startDate, endDate) + 1);
        LocalDate previousEndDate = startDate.minusDays(1);

        TransactionOverview previousOverview = merchantAnalyticsService.getTransactionOverview(
                merchantId, previousStartDate, previousEndDate);

        BigDecimal orderGrowthRate = calculateGrowthRate(
                BigDecimal.valueOf(overview.getTotalOrders()),
                BigDecimal.valueOf(previousOverview.getTotalOrders())
        );

        BigDecimal revenueGrowthRate = calculateGrowthRate(
                overview.getPaidAmount(),
                previousOverview.getPaidAmount()
        );

        return PerformanceAnalysis.builder()
                .merchantId(merchantId)
                .currentPeriod(startDate + " 至 " + endDate)
                .previousPeriod(previousStartDate + " 至 " + previousEndDate)
                .currentOverview(overview)
                .previousOverview(previousOverview)
                .orderGrowthRate(orderGrowthRate)
                .revenueGrowthRate(revenueGrowthRate)
                .salesTrend(salesTrend)
                .revenueAnalysis(revenueAnalysis)
                .customerAnalytics(customerAnalytics)
                .build();
    }

    /**
     * 生成商户年度报告
     *
     * @param merchantId 商户ID
     * @param year 年份
     * @return 年度报告
     */
    public AnnualReport generateAnnualReport(Long merchantId, int year) {
        log.info("生成商户年度报告: merchantId={}, year={}", merchantId, year);

        LocalDate yearStart = LocalDate.of(year, 1, 1);
        LocalDate yearEnd = LocalDate.of(year, 12, 31);

        // 全年概览
        TransactionOverview yearOverview = merchantAnalyticsService.getTransactionOverview(merchantId, yearStart, yearEnd);

        // 月度趋势
        List<MonthlyTrend> monthlyTrends = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LocalDate monthStart = LocalDate.of(year, month, 1);
            LocalDate monthEnd = YearMonth.of(year, month).atEndOfMonth();

            TransactionOverview monthOverview = merchantAnalyticsService.getTransactionOverview(
                    merchantId, monthStart, monthEnd);

            monthlyTrends.add(MonthlyTrend.builder()
                    .month(month)
                    .monthName(monthStart.format(DateTimeFormatter.ofPattern("MMM")))
                    .orders(monthOverview.getTotalOrders())
                    .revenue(monthOverview.getPaidAmount())
                    .successRate(monthOverview.getSuccessRate())
                    .build());
        }

        // 季度分析
        List<QuarterlyAnalysis> quarterlyAnalyses = generateQuarterlyAnalysis(merchantId, year);

        // 客户分析
        CustomerAnalytics customerAnalytics = merchantAnalyticsService.getCustomerAnalytics(
                merchantId, yearStart, yearEnd);

        // 热销商品（年度Top 20）
        List<HotProduct> topProducts = merchantAnalyticsService.getHotProducts(
                merchantId, yearStart, yearEnd, 20);

        return AnnualReport.builder()
                .merchantId(merchantId)
                .year(year)
                .yearOverview(yearOverview)
                .monthlyTrends(monthlyTrends)
                .quarterlyAnalyses(quarterlyAnalyses)
                .customerAnalytics(customerAnalytics)
                .topProducts(topProducts)
                .generatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 获取商户对比分析
     *
     * @param merchantIds 商户ID列表
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 商户对比分析
     */
    public MerchantComparison compareMerchants(List<Long> merchantIds, LocalDate startDate, LocalDate endDate) {
        log.info("获取商户对比分析: merchantIds={}, startDate={}, endDate={}", merchantIds, startDate, endDate);

        List<MerchantMetrics> merchantMetrics = new ArrayList<>();

        for (Long merchantId : merchantIds) {
            TransactionOverview overview = merchantAnalyticsService.getTransactionOverview(merchantId, startDate, endDate);
            RevenueAnalysis revenueAnalysis = merchantAnalyticsService.getRevenueAnalysis(merchantId, startDate, endDate);
            CustomerAnalytics customerAnalytics = merchantAnalyticsService.getCustomerAnalytics(merchantId, startDate, endDate);

            merchantMetrics.add(MerchantMetrics.builder()
                    .merchantId(merchantId)
                    .overview(overview)
                    .revenueAnalysis(revenueAnalysis)
                    .customerAnalytics(customerAnalytics)
                    .build());
        }

        // 计算各项指标的排名
        calculateMerchantRankings(merchantMetrics);

        return MerchantComparison.builder()
                .merchantIds(merchantIds)
                .comparisonPeriod(startDate + " 至 " + endDate)
                .merchantMetrics(merchantMetrics)
                .totalMerchants(merchantIds.size())
                .generatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 获取商户预测分析
     *
     * @param merchantId 商户ID
     * @param forecastPeriod 预测周期（月数）
     * @return 预测分析结果
     */
    public ForecastAnalysis getForecastAnalysis(Long merchantId, int forecastPeriod) {
        log.info("获取商户预测分析: merchantId={}, forecastPeriod={}", merchantId, forecastPeriod);

        LocalDate today = LocalDate.now();
        LocalDate analysisStartDate = today.minusMonths(11); // 使用过去12个月的数据进行分析
        LocalDate analysisEndDate = today;

        // 获取历史数据用于预测
        List<SalesTrend> historicalTrend = merchantAnalyticsService.getSalesTrend(
                merchantId, analysisStartDate, analysisEndDate, "month");

        // 简单的线性预测（实际应用中可以使用更复杂的预测模型）
        List<ForecastData> forecastData = generateSimpleForecast(historicalTrend, forecastPeriod);

        return ForecastAnalysis.builder()
                .merchantId(merchantId)
                .historicalPeriod(analysisStartDate + " 至 " + analysisEndDate)
                .forecastPeriod(forecastPeriod + " 个月")
                .historicalTrend(historicalTrend)
                .forecastData(forecastData)
                .generatedAt(LocalDateTime.now())
                .build();
    }

    /**
     * 生成商户健康度评分
     *
     * @param merchantId 商户ID
     * @return 健康度评分报告
     */
    public HealthScoreReport generateHealthScoreReport(Long merchantId) {
        log.info("生成商户健康度评分: merchantId={}", merchantId);

        LocalDate today = LocalDate.now();
        LocalDate lastMonth = today.minusMonths(1);
        LocalDate lastThreeMonths = today.minusMonths(3);

        // 获取不同时期的业绩数据
        TransactionOverview lastMonthOverview = merchantAnalyticsService.getTransactionOverview(
                merchantId, lastMonth, today);

        TransactionOverview lastThreeMonthsOverview = merchantAnalyticsService.getTransactionOverview(
                merchantId, lastThreeMonths, lastMonth);

        // 计算各项健康度指标
        double salesGrowthScore = calculateSalesGrowthScore(lastMonthOverview, lastThreeMonthsOverview);
        double successRateScore = calculateSuccessRateScore(lastMonthOverview);
        double activityScore = calculateActivityScore(lastMonthOverview);
        double customerRetentionScore = calculateCustomerRetentionScore(merchantId, lastThreeMonths, lastMonth);

        // 综合健康度评分
        double overallScore = (salesGrowthScore * 0.3) + (successRateScore * 0.25) +
                               (activityScore * 0.25) + (customerRetentionScore * 0.2);

        HealthGrade grade = determineHealthGrade(overallScore);

        return HealthScoreReport.builder()
                .merchantId(merchantId)
                .overallScore(Math.round(overallScore * 100) / 100.0)
                .healthGrade(grade)
                .salesGrowthScore(salesGrowthScore)
                .successRateScore(successRateScore)
                .activityScore(activityScore)
                .customerRetentionScore(customerRetentionScore)
                .recommendations(generateHealthRecommendations(overallScore))
                .evaluationPeriod(lastMonth + " 至 " + today)
                .generatedAt(LocalDateTime.now())
                .build();
    }

    // ========== 私有辅助方法 ==========

    /**
     * 生成季度分析
     */
    private List<QuarterlyAnalysis> generateQuarterlyAnalysis(Long merchantId, int year) {
        List<QuarterlyAnalysis> quarterlyAnalyses = new ArrayList<>();

        for (int quarter = 1; quarter <= 4; quarter++) {
            LocalDate quarterStart = LocalDate.of(year, (quarter - 1) * 3 + 1, 1);
            LocalDate quarterEnd = quarterStart.plusMonths(2).withDayOfMonth(
                    YearMonth.of(year, (quarter - 1) * 3 + 3).atEndOfMonth().getDayOfMonth());

            TransactionOverview quarterOverview = merchantAnalyticsService.getTransactionOverview(
                    merchantId, quarterStart, quarterEnd);

            quarterlyAnalyses.add(QuarterlyAnalysis.builder()
                    .quarter(quarter)
                    .quarterName("Q" + quarter)
                    .startDate(quarterStart)
                    .endDate(quarterEnd)
                    .overview(quarterOverview)
                    .build());
        }

        return quarterlyAnalyses;
    }

    /**
     * 计算增长率
     */
    private BigDecimal calculateGrowthRate(BigDecimal current, BigDecimal previous) {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        return current.subtract(previous)
                .divide(previous, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    /**
     * 计算商户排名
     */
    private void calculateMerchantRankings(List<MerchantMetrics> merchantMetrics) {
        // 按订单数排序
        merchantMetrics.sort((a, b) ->
                Long.compare(b.getOverview().getTotalOrders(), a.getOverview().getTotalOrders()));

        IntStream.range(0, merchantMetrics.size())
                .forEach(i -> merchantMetrics.get(i).setOrderRank(i + 1));

        // 按收入排序
        merchantMetrics.sort((a, b) ->
                b.getOverview().getPaidAmount().compareTo(a.getOverview().getPaidAmount()));

        IntStream.range(0, merchantMetrics.size())
                .forEach(i -> merchantMetrics.get(i).setRevenueRank(i + 1));

        // 按成功率排序
        merchantMetrics.sort((a, b) ->
                b.getOverview().getSuccessRate().compareTo(a.getOverview().getSuccessRate()));

        IntStream.range(0, merchantMetrics.size())
                .forEach(i -> merchantMetrics.get(i).setSuccessRateRank(i + 1));
    }

    /**
     * 生成简单预测
     */
    private List<ForecastData> generateSimpleForecast(List<SalesTrend> historicalTrend, int forecastPeriod) {
        List<ForecastData> forecastData = new ArrayList<>();

        if (historicalTrend.size() < 2) {
            return forecastData;
        }

        // 计算平均增长率
        double totalGrowthRate = 0.0;
        int growthCount = 0;

        for (int i = 1; i < historicalTrend.size(); i++) {
            BigDecimal current = historicalTrend.get(i).getPaidAmount();
            BigDecimal previous = historicalTrend.get(i - 1).getPaidAmount();

            if (previous.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal growthRate = current.subtract(previous)
                        .divide(previous, 4, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(100));
                totalGrowthRate += growthRate.doubleValue();
                growthCount++;
            }
        }

        double averageGrowthRate = growthCount > 0 ? totalGrowthRate / growthCount : 0.05; // 默认5%增长

        // 生成预测数据
        LocalDate lastDate = LocalDate.now();
        BigDecimal lastAmount = historicalTrend.get(historicalTrend.size() - 1).getPaidAmount();

        for (int i = 1; i <= forecastPeriod; i++) {
            LocalDate forecastDate = lastDate.plusMonths(i);
            BigDecimal forecastAmount = lastAmount.multiply(
                    BigDecimal.valueOf(1 + averageGrowthRate / 100));

            forecastData.add(ForecastData.builder()
                    .period(forecastDate.format(DateTimeFormatter.ofPattern("yyyy-MM")))
                    .forecastAmount(forecastAmount)
                    .growthRate(BigDecimal.valueOf(averageGrowthRate))
                    .confidenceLevel(BigDecimal.valueOf(Math.max(80 - i * 2, 50))) // 置信度递减
                    .build());
        }

        return forecastData;
    }

    /**
     * 计算销售增长评分
     */
    private double calculateSalesGrowthScore(TransactionOverview current, TransactionOverview previous) {
        if (previous.getTotalOrders() == 0) {
            return 100.0; // 新商户给满分
        }

        double growthRate = ((double) (current.getTotalOrders() - previous.getTotalOrders())) / previous.getTotalOrders();
        return Math.min(100, Math.max(0, 50 + growthRate * 1000)); // 转换为0-100分
    }

    /**
     * 计算成功率评分
     */
    private double calculateSuccessRateScore(TransactionOverview overview) {
        return overview.getSuccessRate().doubleValue(); // 直接使用成功率作为评分
    }

    /**
     * 计算活跃度评分
     */
    private double calculateActivityScore(TransactionOverview overview) {
        // 基于订单数量的活跃度评分
        long orders = overview.getTotalOrders();
        if (orders >= 1000) return 100;
        if (orders >= 500) return 80;
        if (orders >= 100) return 60;
        if (orders >= 50) return 40;
        if (orders >= 10) return 20;
        return 0;
    }

    /**
     * 计算客户留存评分
     */
    private double calculateCustomerRetentionScore(Long merchantId, LocalDate periodStart, LocalDate periodEnd) {
        // 这里简化处理，实际应该基于客户复购数据计算
        return 75.0; // 默认良好分数
    }

    /**
     * 确定健康等级
     */
    private HealthGrade determineHealthGrade(double score) {
        if (score >= 90) return HealthGrade.EXCELLENT;
        if (score >= 80) return HealthGrade.GOOD;
        if (score >= 70) return HealthGrade.FAIR;
        if (score >= 60) return HealthGrade.POOR;
        return HealthGrade.VERY_POOR;
    }

    /**
     * 生成健康建议
     */
    private List<String> generateHealthRecommendations(double score) {
        List<String> recommendations = new ArrayList<>();

        if (score < 60) {
            recommendations.add("建议优化营销策略，提升订单量");
            recommendations.add("关注支付成功率，改善用户体验");
            recommendations.add("加强客户关系维护，提高复购率");
        } else if (score < 80) {
            recommendations.add("适度增加营销投入，扩大客户基础");
            recommendations.add("关注商品质量，提升客户满意度");
        }

        if (recommendations.isEmpty()) {
            recommendations.add("商户运营状况良好，请继续保持");
        }

        return recommendations;
    }

    // ========== 数据类定义 ==========

    @lombok.Data
    @lombok.Builder
    public static class BusinessDashboard {
        private Long merchantId;
        private TransactionOverview todayOverview;
        private TransactionOverview yesterdayOverview;
        private TransactionOverview weekOverview;
        private TransactionOverview monthOverview;
        private TransactionOverview yearOverview;
        private List<SalesTrend> salesTrend;
        private List<HotProduct> hotProducts;
        private List<PaymentMethodAnalysis> paymentMethods;
        private LocalDateTime lastUpdated;
    }

    @lombok.Data
    @lombok.Builder
    public static class PerformanceAnalysis {
        private Long merchantId;
        private String currentPeriod;
        private String previousPeriod;
        private TransactionOverview currentOverview;
        private TransactionOverview previousOverview;
        private BigDecimal orderGrowthRate;
        private BigDecimal revenueGrowthRate;
        private List<SalesTrend> salesTrend;
        private RevenueAnalysis revenueAnalysis;
        private CustomerAnalytics customerAnalytics;
    }

    @lombok.Data
    @lombok.Builder
    public static class AnnualReport {
        private Long merchantId;
        private int year;
        private TransactionOverview yearOverview;
        private List<MonthlyTrend> monthlyTrends;
        private List<QuarterlyAnalysis> quarterlyAnalyses;
        private CustomerAnalytics customerAnalytics;
        private List<HotProduct> topProducts;
        private LocalDateTime generatedAt;
    }

    @lombok.Data
    @lombok.Builder
    public static class MerchantComparison {
        private List<Long> merchantIds;
        private String comparisonPeriod;
        private List<MerchantMetrics> merchantMetrics;
        private int totalMerchants;
        private LocalDateTime generatedAt;
    }

    @lombok.Data
    @lombok.Builder
    public static class ForecastAnalysis {
        private Long merchantId;
        private String historicalPeriod;
        private String forecastPeriod;
        private List<SalesTrend> historicalTrend;
        private List<ForecastData> forecastData;
        private LocalDateTime generatedAt;
    }

    @lombok.Data
    @lombok.Builder
    public static class HealthScoreReport {
        private Long merchantId;
        private double overallScore;
        private HealthGrade healthGrade;
        private double salesGrowthScore;
        private double successRateScore;
        private double activityScore;
        private double customerRetentionScore;
        private List<String> recommendations;
        private String evaluationPeriod;
        private LocalDateTime generatedAt;
    }

    @lombok.Data
    @lombok.Builder
    public static class MonthlyTrend {
        private int month;
        private String monthName;
        private long orders;
        private BigDecimal revenue;
        private BigDecimal successRate;
    }

    @lombok.Data
    @lombok.Builder
    public static class QuarterlyAnalysis {
        private int quarter;
        private String quarterName;
        private LocalDate startDate;
        private LocalDate endDate;
        private TransactionOverview overview;
    }

    @lombok.Data
    @lombok.Builder
    public static class MerchantMetrics {
        private Long merchantId;
        private TransactionOverview overview;
        private RevenueAnalysis revenueAnalysis;
        private CustomerAnalytics customerAnalytics;
        private int orderRank;
        private int revenueRank;
        private int successRateRank;
    }

    @lombok.Data
    @lombok.Builder
    public static class ForecastData {
        private String period;
        private BigDecimal forecastAmount;
        private BigDecimal growthRate;
        private BigDecimal confidenceLevel;
    }

    public enum HealthGrade {
        EXCELLENT("优秀", "A"),
        GOOD("良好", "B"),
        FAIR("一般", "C"),
        POOR("较差", "D"),
        VERY_POOR("很差", "E");

        private final String description;
        private final String grade;

        HealthGrade(String description, String grade) {
            this.description = description;
            this.grade = grade;
        }
    }
}