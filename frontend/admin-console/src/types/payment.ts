/**
 * 支付相关类型定义
 *
 * 定义支付系统中使用的数据结构和接口类型
 */

// ========================================
// 基础枚举类型
// ========================================

/**
 * 支付状态枚举
 */
export enum PaymentStatus {
  PENDING = 'PENDING',         // 待处理
  PROCESSING = 'PROCESSING',   // 处理中
  SUCCESS = 'SUCCESS',         // 成功
  FAILED = 'FAILED',           // 失败
  CANCELLED = 'CANCELLED',     // 已取消
}

/**
 * 支付方式枚举
 */
export enum PaymentMethod {
  WEB = 'WEB',                 // 网页支付
  WAP = 'WAP',                 // 手机网页支付
  SCAN = 'SCAN',               // 扫码支付
  APP = 'APP',                 // APP支付
  DEBIT_CARD = 'DEBIT_CARD',   // 借记卡
  CREDIT_CARD = 'CREDIT_CARD', // 信用卡
  QUICK_PASS = 'QUICK_PASS',   // 快捷支付
}

/**
 * 退款状态枚举
 */
export enum RefundStatus {
  PENDING = 'PENDING',         // 待处理
  PROCESSING = 'PROCESSING',   // 处理中
  SUCCESS = 'SUCCESS',         // 成功
  FAILED = 'FAILED',           // 失败
  CANCELLED = 'CANCELLED',     // 已取消
}

/**
 * 退款类型枚举
 */
export enum RefundType {
  PARTIAL = 'PARTIAL',         // 部分退款
  FULL = 'FULL',               // 全额退款
}

/**
 * 渠道类型枚举
 */
export enum ChannelType {
  ALIPAY = 'ALIPAY',           // 支付宝
  WECHAT = 'WECHAT',           // 微信支付
  BANK = 'BANK',               // 银行支付
  UNIONPAY = 'UNIONPAY',       // 银联支付
}

/**
 * 渠道状态枚举
 */
export enum ChannelStatus {
  ACTIVE = 'ACTIVE',           // 启用
  INACTIVE = 'INACTIVE',       // 禁用
  MAINTENANCE = 'MAINTENANCE', // 维护中
}

/**
 * 事件类型枚举
 */
export enum EventType {
  PAYMENT_CREATED = 'PaymentCreated',
  PAYMENT_STARTED = 'PaymentStarted',
  PAYMENT_COMPLETED = 'PaymentCompleted',
  PAYMENT_FAILED = 'PaymentFailed',
  PAYMENT_CANCELLED = 'PaymentCancelled',
  PAYMENT_RISK_UPDATED = 'PaymentRiskUpdated',
  PAYMENT_METADATA_UPDATED = 'PaymentMetadataUpdated',
  REFUND_CREATED = 'RefundCreated',
  REFUND_COMPLETED = 'RefundCompleted',
  REFUND_FAILED = 'RefundFailed',
}

// ========================================
// 核心数据类型
// ========================================

/**
 * 支付交易实体
 */
export interface PaymentTransaction {
  // 基本信息
  transactionId: string;
  orderId: string;
  merchantId: number;
  customerId?: string;

  // 金额信息
  amount: number;
  currency: string;
  actualAmount?: number;
  feeAmount?: number;

  // 支付信息
  paymentMethod: PaymentMethod;
  channelId: string;
  channelTransactionId?: string;
  channelOrderId?: string;

  // 状态信息
  status: PaymentStatus;
  subStatus?: string;
  failureReason?: string;

  // 时间信息
  createdAt: string;
  updatedAt: string;
  expiredAt?: string;
  completedAt?: string;

  // 扩展信息
  metadata?: string;
  clientIp?: string;
  userAgent?: string;
  deviceInfo?: string;
  riskScore?: number;
}

/**
 * 支付订单实体
 */
export interface PaymentOrder {
  orderId: string;
  transactionId: string;
  merchantId: number;
  merchantOrderId: string;

  // 商品信息
  subject: string;
  description?: string;
  productInfo?: any;

  // 金额信息
  totalAmount: number;
  currency: string;

  // 通知信息
  notifyUrl?: string;
  returnUrl?: string;
  notifyCount?: number;
  lastNotifyAt?: string;
  notifyStatus?: string;

  // 时间信息
  createdAt: string;
  updatedAt: string;
  expiredAt?: string;

  // 扩展信息
  extendParams?: any;
  clientInfo?: any;
}

/**
 * 支付方式信息
 */
export interface PaymentMethodInfo {
  methodId: string;
  transactionId: string;
  merchantId: number;

  // 支付方式信息
  methodType: PaymentMethod;
  methodName: string;
  provider: string;

  // 支付详情
  paymentDetails?: any;
  bankInfo?: any;
  cardInfo?: any;

  // 状态信息
  status: string;
  authCode?: string;
  authResult?: any;

  // 时间信息
  createdAt: string;
  updatedAt: string;
  expiredAt?: string;
}

/**
 * 支付退款实体
 */
export interface PaymentRefund {
  refundId: string;
  originalTransactionId: string;
  orderId: string;
  merchantId: number;
  merchantRefundId: string;

  // 退款信息
  refundAmount: number;
  refundReason?: string;
  refundType: RefundType;
  refundCurrency: string;

  // 状态信息
  status: RefundStatus;
  channelRefundId?: string;
  failureReason?: string;

  // 时间信息
  createdAt: string;
  updatedAt: string;
  completedAt?: string;

  // 操作信息
  operatorId?: string;
  operatorType?: string;
  remark?: string;

  // 扩展信息
  metadata?: any;
}

/**
 * 支付渠道配置
 */
export interface PaymentChannel {
  channelId: string;
  channelName: string;
  channelType: ChannelType;
  status: ChannelStatus;
  priority: number;
  supportedMethods: string[];
  feeConfig: FeeConfig;
  configData: any;
  routingRules: any;
  dailyQuota: number;
  singleQuota: number;
  createdAt: string;
  updatedAt: string;
}

/**
 * 费率配置
 */
export interface FeeConfig {
  rate: number;          // 费率 (例如: 0.006 表示 0.6%)
  fixedFee: number;      // 固定费用
  minFee: number;        // 最低费用
  maxFee: number;        // 最高费用
}

/**
 * 客户信息
 */
export interface CustomerInfo {
  customerId?: string;
  customerName?: string;
  customerEmail?: string;
  customerPhone?: string;
}

/**
 * 风控配置
 */
export interface RiskControlConfig {
  enableRiskCheck: boolean;
  maxRiskScore: number;
  require3DS: boolean;
}

/**
 * 商户信息
 */
export interface MerchantInfo {
  merchantId: number;
  merchantName: string;
  businessLicense: string;
  contactPerson: string;
  contactPhone: string;
  contactEmail: string;
  status: string;
  riskLevel: string;
  feeRate: number;
  dailyLimit: number;
  singleLimit: number;
}

// ========================================
// API 请求和响应类型
// ========================================

/**
 * 创建支付请求
 */
export interface CreatePaymentRequest {
  merchantId: number;
  orderId: string;
  merchantOrderId: string;
  amount: number;
  currency: string;
  subject: string;
  description?: string;
  customerInfo?: CustomerInfo;
  paymentMethod: PaymentMethod;
  channelId: string;
  notifyUrl?: string;
  returnUrl?: string;
  expireTime?: number;
  metadata?: any;
  riskControl?: RiskControlConfig;
}

/**
 * 创建支付响应
 */
export interface CreatePaymentResponse {
  transactionId: string;
  orderId: string;
  paymentUrl?: string;
  qrCode?: string;
  prepayId?: string;
  expireTime: number;
  status: PaymentStatus;
}

/**
 * 支付查询请求
 */
export interface PaymentQueryRequest {
  transactionId?: string;
  orderId?: string;
  merchantOrderId?: string;
  merchantId?: number;
  customerId?: string;
  status?: PaymentStatus;
  paymentMethod?: PaymentMethod;
  channelId?: string;
  startTime?: string;
  endTime?: string;
  page?: number;
  size?: number;
}

/**
 * 支付查询响应
 */
export interface PaymentQueryResponse {
  data: PaymentTransaction[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
}

/**
 * 退款创建请求
 */
export interface CreateRefundRequest {
  originalTransactionId: string;
  refundAmount: number;
  refundReason: string;
  refundType?: RefundType;
  operatorId?: string;
  operatorRemark?: string;
}

/**
 * 退款创建响应
 */
export interface CreateRefundResponse {
  refundId: string;
  originalTransactionId: string;
  refundAmount: number;
  status: RefundStatus;
  createdAt: string;
}

/**
 * 退款查询请求
 */
export interface RefundQueryRequest {
  refundId?: string;
  originalTransactionId?: string;
  merchantId?: number;
  status?: RefundStatus;
  startTime?: string;
  endTime?: string;
  page?: number;
  size?: number;
}

/**
 * 退款查询响应
 */
export interface RefundQueryResponse {
  data: PaymentRefund[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
}

/**
 * 统计查询请求
 */
export interface StatisticsRequest {
  merchantId?: number;
  timeRange?: 'today' | 'week' | 'month' | 'quarter' | 'year';
  startTime?: string;
  endTime?: string;
  groupBy?: 'hour' | 'day' | 'week' | 'month';
}

/**
 * 统计响应数据
 */
export interface StatisticsResponse {
  overview: {
    totalTransactions: number;
    totalAmount: number;
    successRate: number;
    averageAmount: number;
    todayTransactions: number;
    todayAmount: number;
    comparedToYesterday: {
      transactionChange: number;
      amountChange: number;
    };
  };
  trends: Array<{
    date: string;
    transactions: number;
    amount: number;
    successRate: number;
  }>;
  channelStats: Array<{
    channelId: string;
    channelName: string;
    transactions: number;
    amount: number;
    successRate: number;
    averageAmount: number;
  }>;
  methodStats: Array<{
    method: string;
    methodName: string;
    transactions: number;
    amount: number;
    percentage: number;
  }>;
  hourlyStats: Array<{
    hour: number;
    transactions: number;
    amount: number;
  }>;
  riskStats: {
    totalAssessments: number;
    averageRiskScore: number;
    highRiskTransactions: number;
    blockedTransactions: number;
  };
}

/**
 * 渠道查询请求
 */
export interface ChannelQueryRequest {
  channelId?: string;
  channelName?: string;
  channelType?: ChannelType;
  status?: ChannelStatus;
  page?: number;
  size?: number;
}

/**
 * 渠道查询响应
 */
export interface ChannelQueryResponse {
  data: PaymentChannel[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
}

/**
 * 可用渠道请求
 */
export interface AvailableChannelsRequest {
  merchantId: number;
  paymentMethod: PaymentMethod;
  amount?: number;
}

/**
 * 可用渠道响应
 */
export interface AvailableChannelsResponse {
  data: PaymentChannel[];
}

// ========================================
// 事件溯源相关类型
// ========================================

/**
 * 领域事件接口
 */
export interface DomainEvent {
  eventId: string;
  aggregateId: string;
  aggregateType: string;
  eventType: EventType;
  eventVersion: number;
  eventData: any;
  metadata?: any;
  causationId?: string;
  correlationId?: string;
  occurredAt: string;
  createdAt: string;
  processingStatus?: string;
  version?: number;
}

/**
 * 事件快照
 */
export interface EventSnapshot {
  snapshotId: string;
  aggregateId: string;
  aggregateType: string;
  version: number;
  snapshotData: any;
  createdAt: string;
}

/**
 * 命令接口
 */
export interface Command {
  commandId: string;
  commandType: string;
  aggregateId: string;
  aggregateType: string;
  commandData: any;
  metadata?: any;
  correlationId?: string;
  causationId?: string;
  createdAt: string;
}

/**
 * 事件处理状态
 */
export enum EventProcessingStatus {
  PENDING = 'PENDING',
  PROCESSED = 'PROCESSED',
  FAILED = 'FAILED',
}

// ========================================
// UI 相关类型
// ========================================

/**
 * 表格列配置
 */
export interface TableColumn {
  key: string;
  title: string;
  dataIndex: string;
  width?: number;
  fixed?: 'left' | 'right';
  sortable?: boolean;
  filterable?: boolean;
  render?: (value: any, record: any) => React.ReactNode;
}

/**
 * 筛选器配置
 */
export interface FilterConfig {
  key: string;
  title: string;
  type: 'input' | 'select' | 'daterange';
  options?: Array<{ label: string; value: any }>;
  placeholder?: string;
}

/**
 * 分页配置
 */
export interface PaginationConfig {
  current: number;
  pageSize: number;
  total: number;
  showSizeChanger?: boolean;
  showQuickJumper?: boolean;
}

/**
 * 排序配置
 */
export interface SortConfig {
  field: string;
  order: 'asc' | 'desc';
}

/**
 * 表格操作类型
 */
export type TableAction = 'refresh' | 'export' | 'create' | 'edit' | 'delete' | 'view';

// ========================================
// 错误和响应类型
// ========================================

/**
 * API 错误响应
 */
export interface ApiError {
  code: string;
  message: string;
  details?: any;
  timestamp: string;
}

/**
 * 通用 API 响应
 */
export interface ApiResponse<T = any> {
  code: string;
  message: string;
  data?: T;
  timestamp: string;
}

/**
 * 成功响应
 */
export interface SuccessResponse<T = any> extends ApiResponse<T> {
  code: 'SUCCESS';
}

/**
 * 错误响应
 */
export interface ErrorResponse extends ApiResponse {
  code: 'ERROR';
}

// ========================================
// 工具类型
// ========================================

/**
 * 深度部分类型
 */
export type DeepPartial<T> = {
  [P in keyof T]?: T[P] extends object ? DeepPartial<T[P]> : T[P];
};

/**
 * 选择性必需类型
 */
export type RequiredFields<T, K extends keyof T> = T & Required<Pick<T, K>>;

/**
 * 可选字段类型
 */
export type OptionalFields<T, K extends keyof T> = Omit<T, K> & Partial<Pick<T, K>>;

/**
 * 值类型或未定义
 */
export type Maybe<T> = T | undefined | null;

/**
 * 异步函数类型
 */
export type AsyncFunction<T = void> = () => Promise<T>;

/**
 * 事件处理器类型
 */
export type EventHandler<T = any> = (event: T) => void;

/**
 * 表单验证器类型
 */
export type Validator<T = any> = (value: T) => string | null;

/**
 * 转换器类型
 */
export type Transformer<T = any, R = any> = (value: T) => R;

// ========================================
// 常量类型
// ========================================

/**
 * 支持的货币类型
 */
export const SUPPORTED_CURRENCIES = [
  'CNY', // 人民币
  'USD', // 美元
  'EUR', // 欧元
  'GBP', // 英镑
  'JPY', // 日元
  'HKD', // 港币
  'TWD', // 台币
] as const;

export type SupportedCurrency = typeof SUPPORTED_CURRENCIES[number];

/**
 * 默认分页大小
 */
export const DEFAULT_PAGE_SIZE = 10;

/**
 * 最大分页大小
 */
export const MAX_PAGE_SIZE = 100;

/**
 * 支付金额限制
 */
export const PAYMENT_LIMITS = {
  MIN_AMOUNT: 0.01,
  MAX_AMOUNT: 999999.99,
  DEFAULT_CURRENCY: 'CNY' as const,
} as const;

/**
 * 退款限制
 */
export const REFUND_LIMITS = {
  MAX_REFUND_AMOUNT: 999999.99,
  REFUND_TIMEOUT_DAYS: 30,
} as const;

/**
 * 过期时间限制
 */
export const EXPIRE_TIME_LIMITS = {
  MIN_MINUTES: 1,
  MAX_MINUTES: 1440, // 24小时
  DEFAULT_MINUTES: 30,
} as const;