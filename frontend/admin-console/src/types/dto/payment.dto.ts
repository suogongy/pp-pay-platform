/**
 * 支付数据传输对象 (DTO) 类型定义
 *
 * 定义支付系统前后端数据传输的对象结构
 */

import { PaymentTransaction, PaymentRefund, PaymentChannel } from '../payment';

// ========================================
// 支付相关 DTO
// ========================================

/**
 * 支付请求 DTO
 */
export interface PaymentRequestDTO {
  orderId: string;
  merchantId: number;
  merchantOrderId: string;
  amount: number;
  currency: string;
  subject: string;
  description?: string;
  customerInfo?: {
    customerId?: string;
    customerName?: string;
    customerEmail?: string;
    customerPhone?: string;
  };
  paymentMethod: string;
  channelId: string;
  notifyUrl?: string;
  returnUrl?: string;
  expireTime?: number;
  metadata?: Record<string, any>;
  riskControl?: {
    enableRiskCheck?: boolean;
    maxRiskScore?: number;
    require3DS?: boolean;
  };
}

/**
 * 支付响应 DTO
 */
export interface PaymentResponseDTO {
  transactionId: string;
  orderId: string;
  merchantId: number;
  amount: number;
  currency: string;
  status: string;
  paymentMethod: string;
  channelId: string;
  paymentUrl?: string;
  qrCode?: string;
  prepayId?: string;
  expireTime: number;
  createdAt: string;
}

/**
 * 支付查询 DTO
 */
export interface PaymentQueryDTO {
  transactionId?: string;
  orderId?: string;
  merchantOrderId?: string;
  merchantId?: number;
  customerId?: string;
  status?: string;
  paymentMethod?: string;
  channelId?: string;
  startTime?: string;
  endTime?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortOrder?: 'asc' | 'desc';
}

/**
 * 支付详情响应 DTO
 */
export interface PaymentDetailDTO extends PaymentTransaction {
  // 订单信息
  orderInfo?: {
    subject: string;
    description?: string;
    productInfo?: any;
    notifyUrl?: string;
    returnUrl?: string;
  };

  // 渠道信息
  channelInfo?: {
    channelName: string;
    channelType: string;
    transactionFee?: number;
  };

  // 客户信息
  customerInfo?: {
    customerName?: string;
    customerEmail?: string;
    customerPhone?: string;
  };

  // 风控信息
  riskInfo?: {
    riskScore: number;
    riskLevel: string;
    riskFactors?: string[];
  };

  // 操作日志
  operationLogs?: Array<{
    operation: string;
    operatorId: string;
    operatorName?: string;
    operateTime: string;
    remark?: string;
  }>;
}

/**
 * 支付统计查询 DTO
 */
export interface PaymentStatisticsQueryDTO {
  merchantId?: number;
  timeRange?: 'today' | 'week' | 'month' | 'quarter' | 'year';
  startTime?: string;
  endTime?: string;
  groupBy?: 'hour' | 'day' | 'week' | 'month';
  includeChannels?: string[];
  includeMethods?: string[];
}

/**
 * 支付统计响应 DTO
 */
export interface PaymentStatisticsDTO {
  // 总览统计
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

  // 趋势数据
  trends: Array<{
    date: string;
    transactions: number;
    amount: number;
    successRate: number;
  }>;

  // 渠道统计
  channelStats: Array<{
    channelId: string;
    channelName: string;
    transactions: number;
    amount: number;
    successRate: number;
    averageAmount: number;
    transactionFee: number;
  }>;

  // 支付方式统计
  methodStats: Array<{
    method: string;
    methodName: string;
    transactions: number;
    amount: number;
    percentage: number;
    successRate: number;
  }>;

  // 时间分布统计
  hourlyStats: Array<{
    hour: number;
    transactions: number;
    amount: number;
  }>;

  // 风控统计
  riskStats: {
    totalAssessments: number;
    averageRiskScore: number;
    highRiskTransactions: number;
    blockedTransactions: number;
    riskDistribution: Array<{
      level: string;
      count: number;
      percentage: number;
    }>;
  };
}

// ========================================
// 退款相关 DTO
// ========================================

/**
 * 退款请求 DTO
 */
export interface RefundRequestDTO {
  originalTransactionId: string;
  refundAmount: number;
  refundReason: string;
  refundType?: 'PARTIAL' | 'FULL';
  operatorId?: string;
  operatorRemark?: string;
  metadata?: Record<string, any>;
}

/**
 * 退款响应 DTO
 */
export interface RefundResponseDTO {
  refundId: string;
  originalTransactionId: string;
  refundAmount: number;
  refundCurrency: string;
  status: string;
  channelRefundId?: string;
  createdAt: string;
  completedAt?: string;
}

/**
 * 退款查询 DTO
 */
export interface RefundQueryDTO {
  refundId?: string;
  originalTransactionId?: string;
  merchantId?: number;
  status?: string;
  refundType?: string;
  startTime?: string;
  endTime?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortOrder?: 'asc' | 'desc';
}

/**
 * 退款详情响应 DTO
 */
export interface RefundDetailDTO extends PaymentRefund {
  // 原交易信息
  originalTransaction?: {
    transactionId: string;
    orderId: string;
    amount: number;
    currency: string;
    paymentMethod: string;
    createdAt: string;
  };

  // 渠道信息
  channelInfo?: {
    channelName: string;
    channelRefundId?: string;
    channelStatus?: string;
    channelMessage?: string;
  };

  // 操作信息
  operatorInfo?: {
    operatorId: string;
    operatorName?: string;
    operatorType?: string;
  };

  // 处理日志
  processLogs?: Array<{
    step: string;
    status: string;
    message?: string;
    processTime: string;
  }>;
}

/**
 * 退款统计响应 DTO
 */
export interface RefundStatisticsDTO {
  // 总览统计
  overview: {
    totalRefunds: number;
    totalRefundAmount: number;
    successRate: number;
    averageRefundAmount: number;
    todayRefunds: number;
    todayRefundAmount: number;
    refundRate: number; // 退款率 = 退款金额 / 总交易金额
  };

  // 趋势数据
  trends: Array<{
    date: string;
    refunds: number;
    refundAmount: number;
    successRate: number;
  }>;

  // 退款原因统计
  reasonStats: Array<{
    reason: string;
    count: number;
    amount: number;
    percentage: number;
  }>;

  // 渠道退款统计
  channelStats: Array<{
    channelId: string;
    channelName: string;
    refunds: number;
    refundAmount: number;
    successRate: number;
    averageRefundAmount: number;
  }>;
}

// ========================================
// 渠道相关 DTO
// ========================================

/**
 * 渠道创建请求 DTO
 */
export interface ChannelCreateDTO {
  channelId: string;
  channelName: string;
  channelType: string;
  status: string;
  priority: number;
  supportedMethods: string[];
  feeConfig: {
    rate: number;
    fixedFee: number;
    minFee: number;
    maxFee: number;
  };
  configData: Record<string, any>;
  routingRules: Record<string, any>;
  dailyQuota: number;
  singleQuota: number;
}

/**
 * 渠道更新请求 DTO
 */
export interface ChannelUpdateDTO extends Partial<ChannelCreateDTO> {
  // 继承所有创建字段，都是可选的
}

/**
 * 渠道查询 DTO
 */
export interface ChannelQueryDTO {
  channelId?: string;
  channelName?: string;
  channelType?: string;
  status?: string;
  paymentMethod?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortOrder?: 'asc' | 'desc';
}

/**
 * 渠道响应 DTO
 */
export interface ChannelResponseDTO extends PaymentChannel {
  // 使用渠道类型，添加额外的统计信息
  statistics?: {
    totalTransactions: number;
    totalAmount: number;
    successRate: number;
    todayTransactions: number;
    todayAmount: number;
    lastTransactionTime?: string;
  };

  // 配置验证信息
  validation?: {
    isValid: boolean;
    errors?: string[];
    warnings?: string[];
  };

  // 健康状态
  healthStatus?: {
    isHealthy: boolean;
    lastCheckTime: string;
    responseTime?: number;
    errorRate?: number;
  };
}

/**
 * 可用渠道查询 DTO
 */
export interface AvailableChannelsQueryDTO {
  merchantId: number;
  paymentMethod: string;
  amount?: number;
  currency?: string;
  customerInfo?: {
    customerId?: string;
    customerLevel?: string;
  };
}

/**
 * 可用渠道响应 DTO
 */
export interface AvailableChannelsResponseDTO {
  channels: Array<{
    channelId: string;
    channelName: string;
    channelType: string;
    priority: number;
    feeConfig: {
      rate: number;
      fixedFee: number;
      minFee: number;
      maxFee: number;
    };
    estimatedFee: number;
    estimatedTotalAmount: number;
    availability: {
      isAvailable: boolean;
      reason?: string;
      quotaRemaining?: number;
    };
  }>;

  // 推荐信息
  recommendedChannel?: {
    channelId: string;
    reason: string;
    score: number;
  };

  // 路由信息
  routing?: {
    strategy: string;
    rules: Array<{
      rule: string;
      matched: boolean;
      weight: number;
    }>;
  };
}

// ========================================
// 通知相关 DTO
// ========================================

/**
 * 通知请求 DTO
 */
export interface NotificationRequestDTO {
  businessId: string;
  businessType: string;
  merchantId: number;
  notifyUrl: string;
  notifyMethod: 'POST' | 'GET';
  contentType: string;
  notifyData: Record<string, any>;
  priority?: 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT';
  maxRetries?: number;
  retryInterval?: number;
}

/**
 * 通知响应 DTO
 */
export interface NotificationResponseDTO {
  notificationId: string;
  businessId: string;
  businessType: string;
  merchantId: number;
  status: string;
  responseCode?: string;
  responseBody?: string;
  errorMessage?: string;
  retryCount: number;
  maxRetries: number;
  nextRetryAt?: string;
  createdAt: string;
  sentAt?: string;
  completedAt?: string;
}

/**
 * 通知查询 DTO
 */
export interface NotificationQueryDTO {
  notificationId?: string;
  businessId?: string;
  businessType?: string;
  merchantId?: number;
  status?: string;
  priority?: string;
  startTime?: string;
  endTime?: string;
  page?: number;
  size?: number;
}

/**
 * 通知统计响应 DTO
 */
export interface NotificationStatisticsDTO {
  overview: {
    totalNotifications: number;
    successNotifications: number;
    failedNotifications: number;
    pendingNotifications: number;
    successRate: number;
    averageRetries: number;
  };

  // 状态分布
  statusDistribution: Array<{
    status: string;
    count: number;
    percentage: number;
  }>;

  // 业务类型分布
  businessTypeDistribution: Array<{
    businessType: string;
    count: number;
    percentage: number;
  }>;

  // 重试统计
  retryStats: Array<{
    retryCount: number;
    notifications: number;
    percentage: number;
  }>;
}

// ========================================
// 批量操作 DTO
// ========================================

/**
 * 批量支付查询请求 DTO
 */
export interface BatchPaymentQueryDTO {
  transactionIds: string[];
  includeDetails?: boolean;
}

/**
 * 批量支付查询响应 DTO
 */
export interface BatchPaymentQueryResponseDTO {
  results: Array<{
    transactionId: string;
    success: boolean;
    data?: PaymentDetailDTO;
    error?: string;
  }>;
  summary: {
    total: number;
    success: number;
    failed: number;
  };
}

/**
 * 批量退款创建请求 DTO
 */
export interface BatchRefundCreateDTO {
  refunds: Array<{
    originalTransactionId: string;
    refundAmount: number;
    refundReason: string;
    refundType?: 'PARTIAL' | 'FULL';
  }>;
  operatorId?: string;
  batchRemark?: string;
}

/**
 * 批量退款创建响应 DTO
 */
export interface BatchRefundCreateResponseDTO {
  batchId: string;
  results: Array<{
    originalTransactionId: string;
    success: boolean;
    refundId?: string;
    error?: string;
  }>;
  summary: {
    total: number;
    success: number;
    failed: number;
    totalAmount: number;
  };
}

// ========================================
// 导出相关 DTO
// ========================================

/**
 * 支付数据导出请求 DTO
 */
export interface PaymentExportDTO {
  merchantId?: number;
  status?: string;
  paymentMethod?: string;
  channelId?: string;
  startTime?: string;
  endTime?: string;
  format?: 'excel' | 'csv' | 'pdf';
  includeDetails?: boolean;
  fields?: string[];
}

/**
 * 退款数据导出请求 DTO
 */
export interface RefundExportDTO {
  merchantId?: number;
  status?: string;
  refundType?: string;
  startTime?: string;
  endTime?: string;
  format?: 'excel' | 'csv' | 'pdf';
  includeDetails?: boolean;
  fields?: string[];
}

/**
 * 导出任务响应 DTO
 */
export interface ExportTaskResponseDTO {
  taskId: string;
  fileName: string;
  downloadUrl?: string;
  status: 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';
  progress?: number;
  errorMessage?: string;
  createdAt: string;
  completedAt?: string;
  expiresAt?: string;
}