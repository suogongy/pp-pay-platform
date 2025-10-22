/**
 * 商户分析服务
 * 封装商户数据分析相关的API调用
 */

import { apiClient } from './apiClient';
import {
  AnalyticsApiResponse,
  AnalyticsQueryParams,
  TransactionOverview,
  SalesTrend,
  HotProduct,
  PaymentMethodAnalysis,
  CustomerAnalytics,
  RevenueAnalysis,
  BusinessDashboard,
  BusinessReport,
  ExportConfig,
  ExportTask,
  KPI,
  DateRange,
  ReportType,
  PeriodType
} from '@/types/analytics';

// 基础API响应类型
interface ApiResponse<T> {
  success: boolean;
  data?: T;
  message?: string;
  code?: number;
  timestamp?: number;
  requestId?: string;
}

/**
 * 商户分析服务类
 */
class AnalyticsService {
  /**
   * 获取商户业务仪表板
   */
  async getBusinessDashboard(params: AnalyticsQueryParams): Promise<AnalyticsApiResponse<BusinessDashboard>> {
    return apiClient.get('/api/v1/analytics/dashboard', { params });
  }

  /**
   * 获取交易概览
   */
  async getTransactionOverview(params: AnalyticsQueryParams): Promise<AnalyticsApiResponse<TransactionOverview>> {
    return apiClient.get('/api/v1/analytics/transaction-overview', { params });
  }

  /**
   * 获取销售趋势
   */
  async getSalesTrend(params: AnalyticsQueryParams & {
    periodType: PeriodType;
    comparisonEnabled?: boolean;
  }): Promise<AnalyticsApiResponse<SalesTrend[]>> {
    return apiClient.get('/api/v1/analytics/sales-trend', { params });
  }

  /**
   * 获取热门商品
   */
  async getHotProducts(params: AnalyticsQueryParams & {
    limit?: number;
    category?: string;
  }): Promise<AnalyticsApiResponse<HotProduct[]>> {
    return apiClient.get('/api/v1/analytics/hot-products', { params });
  }

  /**
   * 获取支付方式分析
   */
  async getPaymentMethodAnalysis(params: AnalyticsQueryParams): Promise<AnalyticsApiResponse<PaymentMethodAnalysis[]>> {
    return apiClient.get('/api/v1/analytics/payment-methods', { params });
  }

  /**
   * 获取客户分析
   */
  async getCustomerAnalytics(params: AnalyticsQueryParams): Promise<AnalyticsApiResponse<CustomerAnalytics>> {
    return apiClient.get('/api/v1/analytics/customers', { params });
  }

  /**
   * 获取收入分析
   */
  async getRevenueAnalysis(params: AnalyticsQueryParams): Promise<AnalyticsApiResponse<RevenueAnalysis>> {
    return apiClient.get('/api/v1/analytics/revenue', { params });
  }

  /**
   * 获取KPI指标
   */
  async getKPIs(params: AnalyticsQueryParams & {
    kpiTypes?: string[];
  }): Promise<AnalyticsApiResponse<KPI[]>> {
    return apiClient.get('/api/v1/analytics/kpis', { params });
  }

  /**
   * 生成业务报表
   */
  async generateBusinessReport(params: AnalyticsQueryParams & {
    reportType: ReportType;
    format?: 'json' | 'html';
  }): Promise<AnalyticsApiResponse<BusinessReport>> {
    return apiClient.post('/api/v1/analytics/reports/generate', params);
  }

  /**
   * 导出报表数据
   */
  async exportReport(config: ExportConfig): Promise<AnalyticsApiResponse<ExportTask>> {
    return apiClient.post('/api/v1/analytics/export', config);
  }

  /**
   * 获取导出任务状态
   */
  async getExportTaskStatus(taskId: string): Promise<AnalyticsApiResponse<ExportTask>> {
    return apiClient.get(`/api/v1/analytics/export/${taskId}/status`);
  }

  /**
   * 下载导出文件
   */
  async downloadExportFile(taskId: string): Promise<Blob> {
    return apiClient.get(`/api/v1/analytics/export/${taskId}/download`, {
      responseType: 'blob'
    });
  }

  /**
   * 获取对比数据
   */
  async getComparisonData(params: AnalyticsQueryParams & {
    comparisonStartDate: string;
    comparisonEndDate: string;
    metrics: string[];
  }): Promise<AnalyticsApiResponse<Record<string, any>>> {
    return apiClient.get('/api/v1/analytics/comparison', { params });
  }

  /**
   * 获取实时数据
   */
  async getRealTimeData(merchantId: number): Promise<AnalyticsApiResponse<{
    currentOrders: number;
    todayRevenue: number;
    activeCustomers: number;
    pendingPayments: number;
    recentTransactions: any[];
  }>> {
    return apiClient.get(`/api/v1/analytics/realtime/${merchantId}`);
  }

  /**
   * 获取预测数据
   */
  async getForecastData(params: AnalyticsQueryParams & {
    forecastDays: number;
    metrics: string[];
  }): Promise<AnalyticsApiResponse<{
    revenue: Array<{ date: string; predicted: number; confidence: number }>;
    orders: Array<{ date: string; predicted: number; confidence: number }>;
    customers: Array<{ date: string; predicted: number; confidence: number }>;
  }>> {
    return apiClient.get('/api/v1/analytics/forecast', { params });
  }

  /**
   * 获取异常检测结果
   */
  async getAnomalyDetection(params: AnalyticsQueryParams): Promise<AnalyticsApiResponse<{
    anomalies: Array<{
      id: string;
      type: string;
      description: string;
      severity: 'low' | 'medium' | 'high';
      detectedAt: string;
      confidence: number;
      metrics: Record<string, any>;
    }>;
    summary: {
      totalAnomalies: number;
      highSeverity: number;
      mediumSeverity: number;
      lowSeverity: number;
    };
  }>> {
    return apiClient.get('/api/v1/analytics/anomalies', { params });
  }

  /**
   * 获取客户细分数据
   */
  async getCustomerSegmentation(merchantId: number, params?: {
    startDate?: string;
    endDate?: string;
    segmentationType?: 'rfm' | 'value' | 'behavior';
  }): Promise<AnalyticsApiResponse<{
    segments: Array<{
      name: string;
      size: number;
      percentage: number;
      characteristics: Record<string, any>;
      avgOrderValue: number;
      orderFrequency: number;
      totalValue: number;
    }>;
    insights: string[];
  }>> {
    return apiClient.get(`/api/v1/analytics/customers/${merchantId}/segmentation`, { params });
  }

  /**
   * 获取产品性能分析
   */
  async getProductPerformance(params: AnalyticsQueryParams & {
    category?: string;
    sortBy?: 'revenue' | 'quantity' | 'profit';
    limit?: number;
  }): Promise<AnalyticsApiResponse<{
    products: Array<{
      productId: string;
      productName: string;
      category: string;
      totalRevenue: number;
      totalQuantity: number;
      orderCount: number;
      avgPrice: number;
      profitMargin: number;
      growth: number;
    }>>;
    summary: {
      totalProducts: number;
      totalRevenue: number;
      topCategory: string;
      avgGrowth: number;
    };
  }>> {
    return apiClient.get('/api/v1/analytics/products/performance', { params });
  }

  /**
   * 获取渠道分析数据
   */
  async getChannelAnalysis(params: AnalyticsQueryParams): Promise<AnalyticsApiResponse<{
    channels: Array<{
      channel: string;
      orderCount: number;
      revenue: number;
      avgOrderValue: number;
      conversionRate: number;
      customerAcquisitionCost: number;
      returnOnAdSpend: number;
    }>;
    trends: Array<{
      date: string;
      channel: string;
      metric: string;
      value: number;
    }>;
  }>> {
    return apiClient.get('/api/v1/analytics/channels', { params });
  }

  /**
   * 获取库存分析数据
   */
  async getInventoryAnalysis(merchantId: number): Promise<AnalyticsApiResponse<{
    summary: {
      totalProducts: number;
      lowStockProducts: number;
      outOfStockProducts: number;
      overstockProducts: number;
      totalInventoryValue: number;
    };
    products: Array<{
      productId: string;
      productName: string;
      currentStock: number;
      reorderLevel: number;
      maxStock: number;
      stockStatus: 'optimal' | 'low' | 'out' | 'over';
      daysOfSupply: number;
      inventoryValue: number;
    }>;
    recommendations: string[];
  }>> {
    return apiClient.get(`/api/v1/analytics/inventory/${merchantId}`);
  }

  /**
   * 获取财务健康度分析
   */
  async getFinancialHealth(params: AnalyticsQueryParams): Promise<AnalyticsApiResponse<{
    overallScore: number;
    metrics: {
      revenue: { score: number; value: number; trend: 'up' | 'down' | 'stable' };
      profitability: { score: number; value: number; trend: 'up' | 'down' | 'stable' };
      liquidity: { score: number; value: number; trend: 'up' | 'down' | 'stable' };
      efficiency: { score: number; value: number; trend: 'up' | 'down' | 'stable' };
      growth: { score: number; value: number; trend: 'up' | 'down' | 'stable' };
    };
    insights: string[];
    recommendations: string[];
  }>> {
    return apiClient.get('/api/v1/analytics/financial-health', { params });
  }

  /**
   * 保存自定义报表配置
   */
  async saveCustomReportConfig(config: {
    name: string;
    description?: string;
    reportType: ReportType;
    parameters: Record<string, any>;
    schedule?: {
      frequency: 'daily' | 'weekly' | 'monthly';
      enabled: boolean;
      recipients: string[];
    };
  }): Promise<AnalyticsApiResponse<{ configId: string }>> {
    return apiClient.post('/api/v1/analytics/custom-reports', config);
  }

  /**
   * 获取自定义报表列表
   */
  async getCustomReports(merchantId: number): Promise<AnalyticsApiResponse<Array<{
    configId: string;
    name: string;
    description?: string;
    reportType: ReportType;
    createdAt: string;
    lastRunAt?: string;
    schedule?: any;
  }>>> {
    return apiClient.get(`/api/v1/analytics/custom-reports/${merchantId}`);
  }

  /**
   * 删除自定义报表配置
   */
  async deleteCustomReportConfig(configId: string): Promise<AnalyticsApiResponse<void>> {
    return apiClient.delete(`/api/v1/analytics/custom-reports/${configId}`);
  }

  /**
   * 获取分析数据缓存状态
   */
  async getCacheStatus(merchantId: number): Promise<AnalyticsApiResponse<{
    lastUpdated: string;
    cacheHits: number;
    cacheMisses: number;
    processingTime: number;
    nextUpdate: string;
  }>> {
    return apiClient.get(`/api/v1/analytics/cache/${merchantId}/status`);
  }

  /**
   * 刷新分析数据缓存
   */
  async refreshCache(merchantId: number): Promise<AnalyticsApiResponse<{ taskId: string }>> {
    return apiClient.post(`/api/v1/analytics/cache/${merchantId}/refresh`);
  }
}

// 创建单例实例
const analyticsService = new AnalyticsService();

export default analyticsService;

// 导出类型
export { AnalyticsService };