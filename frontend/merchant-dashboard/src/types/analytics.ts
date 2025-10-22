/**
 * 商户分析相关类型定义
 */

// 时间范围类型
export type DateRange = {
  start: string;
  end: string;
};

// 时间周期类型
export type PeriodType = 'day' | 'week' | 'month' | 'year';

// 报表类型
export type ReportType = 'transaction' | 'revenue' | 'customer' | 'product';

// 支付方式类型
export type PaymentMethodType = 'ALIPAY' | 'WECHAT' | 'BANK_CARD' | 'BALANCE' | 'OTHER';

// ============ 交易概览 ============

export interface TransactionOverview {
  totalOrders: number;           // 总订单数
  paidOrders: number;            // 已支付订单数
  pendingOrders: number;         // 待支付订单数
  totalAmount: number;           // 总金额
  paidAmount: number;            // 已支付金额
  averageOrderAmount: number;    // 平均订单金额
  successRate: number;           // 成功率 (百分比)
  startDate: string;             // 开始日期
  endDate: string;               // 结束日期
}

// ============ 销售趋势 ============

export interface SalesTrend {
  period: string;                // 时间周期
  orderCount: number;            // 订单数量
  totalAmount: number;           // 总金额
  paidAmount: number;            // 已支付金额
}

// ============ 热门商品 ============

export interface HotProduct {
  productId: string;             // 商品ID
  productName: string;           // 商品名称
  totalQuantity: number;         // 总数量
  totalAmount: number;           // 总金额
  orderCount: number;            // 订单数量
  imageUrl?: string;             // 商品图片
  category?: string;             // 商品分类
}

// ============ 支付方式分析 ============

export interface PaymentMethodAnalysis {
  paymentMethod: PaymentMethodType; // 支付方式
  orderCount: number;            // 订单数量
  totalAmount: number;           // 总金额
  percentage: number;            // 占比 (百分比)
}

// ============ 客户分析 ============

export interface CustomerAnalytics {
  totalCustomers: number;        // 总客户数
  newCustomers: number;          // 新客户数
  returningCustomers: number;    // 回头客数量
  averageOrdersPerCustomer: number; // 平均每客户订单数
  retentionRate: number;         // 留存率 (百分比)
  startDate: string;             // 开始日期
  endDate: string;               // 结束日期
}

// ============ 收入分析 ============

export interface RevenueAnalysis {
  totalRevenue: number;          // 总收入
  paidRevenue: number;           // 已支付收入
  refundAmount: number;          // 退款金额
  netRevenue: number;            // 净收入
  dailyAverageRevenue: number;   // 日均收入
  startDate: string;             // 开始日期
  endDate: string;               // 结束日期
}

// ============ 业务报表 ============

export interface BusinessReport {
  reportType: ReportType;        // 报表类型
  reportName: string;            // 报表名称
  generatedAt: string;           // 生成时间
  period: string;                // 时间范围
  data: Record<string, any>;     // 报表数据
}

// ============ 业务仪表板 ============

export interface BusinessDashboard {
  transactionOverview: TransactionOverview; // 交易概览
  salesTrend: SalesTrend[];       // 销售趋势
  hotProducts: HotProduct[];       // 热门商品
  paymentMethods: PaymentMethodAnalysis[]; // 支付方式分析
  customerAnalytics: CustomerAnalytics; // 客户分析
  revenueAnalysis: RevenueAnalysis; // 收入分析
  recentOrders: any[];            // 最近订单
  alerts: BusinessAlert[];        // 业务警报
}

// ============ 业务警报 ============

export interface BusinessAlert {
  id: string;                    // 警报ID
  type: 'warning' | 'error' | 'info'; // 警报类型
  title: string;                  // 警报标题
  message: string;                // 警报消息
  timestamp: string;              // 时间戳
  read: boolean;                  // 是否已读
}

// ============ 查询参数 ============

export interface AnalyticsQueryParams {
  merchantId: number;             // 商户ID
  startDate: string;              // 开始日期
  endDate: string;                // 结束日期
  periodType?: PeriodType;        // 周期类型
  comparisonEnabled?: boolean;    // 是否启用对比
  comparisonStartDate?: string;   // 对比开始日期
  comparisonEndDate?: string;     // 对比结束日期
}

// ============ 导出配置 ============

export interface ExportConfig {
  format: 'excel' | 'csv' | 'pdf'; // 导出格式
  reportType: ReportType;         // 报表类型
  dateRange: DateRange;           // 时间范围
  includeCharts?: boolean;        // 是否包含图表
  includeDetails?: boolean;       // 是否包含详细信息
  customFields?: string[];        // 自定义字段
}

// ============ 图表数据 ============

export interface ChartData {
  labels: string[];               // 标签数组
  datasets: ChartDataset[];       // 数据集数组
}

export interface ChartDataset {
  label: string;                  // 数据集标签
  data: number[];                 // 数据数组
  backgroundColor?: string | string[]; // 背景颜色
  borderColor?: string | string[];   // 边框颜色
  borderWidth?: number;           // 边框宽度
  fill?: boolean;                 // 是否填充
}

// ============ 图表配置 ============

export interface ChartConfig {
  type: 'line' | 'bar' | 'pie' | 'doughnut' | 'area'; // 图表类型
  title?: string;                 // 图表标题
  height?: number;                // 图表高度
  width?: number;                 // 图表宽度
  responsive?: boolean;           // 是否响应式
  legend?: boolean;               // 是否显示图例
  animation?: boolean;            // 是否启用动画
  options?: ChartOptions;         // 图表选项
}

export interface ChartOptions {
  scales?: any;                   // 坐标轴配置
  plugins?: any;                  // 插件配置
  interaction?: any;              // 交互配置
}

// ============ 分析卡片 ============

export interface AnalyticsCard {
  id: string;                     // 卡片ID
  title: string;                  // 卡片标题
  value: string | number;         // 主要数值
  change?: number;                // 变化值
  changeType?: 'increase' | 'decrease' | 'neutral'; // 变化类型
  changeText?: string;            // 变化文本
  icon?: string;                  // 图标
  color?: string;                 // 主题色
  chartData?: ChartData;          // 图表数据
  chartConfig?: ChartConfig;      // 图表配置
}

// ============ KPI 指标 ============

export interface KPI {
  id: string;                     // KPI ID
  name: string;                   // KPI 名称
  value: number;                  // 当前值
  target?: number;                // 目标值
  previousValue?: number;         // 上期值
  unit?: string;                  // 单位
  format?: 'number' | 'currency' | 'percentage'; // 格式化类型
  trend?: 'up' | 'down' | 'stable'; // 趋势
  status?: 'good' | 'warning' | 'danger'; // 状态
  description?: string;           // 描述
}

// ============ 分页参数 ============

export interface PaginationParams {
  page: number;                   // 页码
  size: number;                   // 每页大小
  total?: number;                 // 总数
}

// ============ API 响应 ============

export interface AnalyticsApiResponse<T> {
  success: boolean;               // 是否成功
  data?: T;                       // 数据
  message?: string;               // 消息
  code?: number;                  // 状态码
  error?: {                       // 错误信息
    type: string;
    details: any;
  };
  timestamp?: number;             // 时间戳
  requestId?: string;             // 请求ID
}

// ============ 导出任务 ============

export interface ExportTask {
  taskId: string;                 // 任务ID
  fileName: string;               // 文件名
  status: 'pending' | 'processing' | 'completed' | 'failed'; // 状态
  progress: number;               // 进度 (0-100)
  downloadUrl?: string;           // 下载链接
  error?: string;                 // 错误信息
  createdAt: string;              // 创建时间
  completedAt?: string;           // 完成时间
}

// ============ 默认导出 ============

export default {
  AnalyticsQueryParams,
  TransactionOverview,
  SalesTrend,
  HotProduct,
  PaymentMethodAnalysis,
  CustomerAnalytics,
  RevenueAnalysis,
  BusinessDashboard,
  ExportConfig,
  ChartData,
  ChartConfig,
  AnalyticsCard,
  KPI
};