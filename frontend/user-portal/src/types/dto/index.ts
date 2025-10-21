/**
 * 数据传输对象（DTO）类型定义
 */

// API响应基础类型
export interface BaseResponse<T = any> {
  code: string;                    // 响应码
  message: string;                 // 响应消息
  data?: T;                       // 响应数据
  success: boolean;               // 是否成功
  timestamp: number;              // 时间戳
  requestId?: string;             // 请求ID
}

// 分页请求DTO
export interface PageRequestDTO {
  page: number;                    // 页码（从1开始）
  size: number;                   // 每页大小
  sortBy?: string;                // 排序字段
  sortOrder?: 'asc' | 'desc';     // 排序方向
}

// 分页响应DTO
export interface PageResponseDTO<T> {
  items: T[];                     // 数据列表
  total: number;                  // 总记录数
  page: number;                   // 当前页码
  size: number;                   // 每页大小
  totalPages: number;             // 总页数
  hasNext: boolean;               // 是否有下一页
  hasPrevious: boolean;           // 是否有上一页
}

// 错误响应DTO
export interface ErrorResponseDTO {
  code: string;                    // 错误码
  message: string;                 // 错误消息
  error?: {
    type: string;                  // 错误类型
    details?: any[];              // 错误详情
  };
  timestamp: number;              // 时间戳
  requestId?: string;             // 请求ID
}

// 支付相关DTO

// 支付请求DTO
export interface PaymentRequestDTO {
  orderId: string;                 // 订单ID
  amount: number;                  // 支付金额
  currency: string;                // 货币类型
  subject: string;                 // 支付主题
  description?: string;            // 支付描述
  paymentMethod: string;           // 支付方式
  customerInfo?: {
    name: string;                  // 客户姓名
    email: string;                 // 邮箱
    phone: string;                 // 手机号
    idCard?: string;               // 身份证号
  };
  returnUrl?: string;             // 同步返回URL
  notifyUrl?: string;              // 异步通知URL
  expireTime?: number;            // 过期时间
  remark?: string;                 // 备注
  clientInfo?: {
    userAgent: string;             // 用户代理
    ip: string;                    // IP地址
    device: string;                // 设备类型
  };
  metadata?: Record<string, any>;  // 扩展元数据
}

// 支付响应DTO
export interface PaymentResponseDTO {
  transactionId: string;           // 交易ID
  orderId: string;                 // 订单ID
  amount: number;                  // 支付金额
  currency: string;                // 货币类型
  status: string;                  // 支付状态
  paymentMethod: string;           // 支付方式
  channelId: string;               // 渠道ID
  channelTransactionId?: string;   // 渠道交易ID
  paymentUrl?: string;             // 支付URL
  qrCode?: string;                 // 二维码
  prepayId?: string;               // 预支付ID
  createdAt: string;               // 创建时间
  updatedAt: string;               // 更新时间
  expiredAt?: string;              // 过期时间
  completedAt?: string;            // 完成时间
  actualAmount?: number;           // 实际金额
  feeAmount?: number;              // 手续费
  failureReason?: string;          // 失败原因
  clientIp?: string;               // 客户端IP
  metadata?: Record<string, any>;  // 扩展元数据
}

// 支付查询DTO
export interface PaymentQueryDTO {
  customerId?: string;             // 客户ID
  merchantId?: number;             // 商户ID
  orderId?: string;                // 订单ID
  transactionId?: string;          // 交易ID
  status?: string;                 // 支付状态
  paymentMethod?: string;          // 支付方式
  startDate?: string;              // 开始时间
  endDate?: string;                // 结束时间
  minAmount?: number;              // 最小金额
  maxAmount?: number;              // 最大金额
  page?: number;                   // 页码
  size?: number;                   // 每页大小
  sortBy?: string;                 // 排序字段
  sortOrder?: 'asc' | 'desc';     // 排序方向
}

// 退款请求DTO
export interface RefundRequestDTO {
  transactionId: string;           // 原交易ID
  refundAmount: number;            // 退款金额
  refundReason?: string;           // 退款原因
  externalRefundId?: string;       // 外部退款ID
  operatorId?: string;             // 操作员ID
  remark?: string;                 // 备注
}

// 退款响应DTO
export interface RefundResponseDTO {
  refundId: string;                // 退款ID
  transactionId: string;           // 原交易ID
  orderId?: string;                // 订单ID
  refundAmount: number;            // 退款金额
  currency: string;                // 货币类型
  status: string;                  // 退款状态
  channelRefundId?: string;        // 渠道退款ID
  failureReason?: string;          // 失败原因
  createdAt: string;               // 创建时间
  updatedAt: string;               // 更新时间
  completedAt?: string;            // 完成时间
  operatorId?: string;             // 操作员ID
  remark?: string;                 // 备注
}

// 退款查询DTO
export interface RefundQueryDTO {
  transactionId?: string;          // 原交易ID
  refundId?: string;               // 退款ID
  orderId?: string;                // 订单ID
  merchantId?: number;             // 商户ID
  status?: string;                 // 退款状态
  startDate?: string;              // 开始时间
  endDate?: string;                // 结束时间
  minAmount?: number;              // 最小金额
  maxAmount?: number;              // 最大金额
  page?: number;                   // 页码
  size?: number;                   // 每页大小
  sortBy?: string;                 // 排序字段
  sortOrder?: 'asc' | 'desc';     // 排序方向
}

// 通知相关DTO

// 通知发送DTO
export interface NotificationSendDTO {
  notificationId: string;          // 通知ID
  recipientType: string;           // 接收者类型
  recipientAddress: string;        // 接收者地址
  subject: string;                 // 主题
  content: string;                 // 内容
  contentType: string;             // 内容类型
  templateId?: string;             // 模板ID
  templateData?: Record<string, any>; // 模板数据
  priority?: string;               // 优先级
  scheduledAt?: string;            // 计划发送时间
  metadata?: Record<string, any>;  // 扩展元数据
}

// 通知响应DTO
export interface NotificationResponseDTO {
  notificationId: string;          // 通知ID
  status: string;                  // 通知状态
  recipientType: string;           // 接收者类型
  recipientAddress: string;        // 接收者地址
  subject: string;                 // 主题
  contentType: string;             // 内容类型
  sendAttempts: number;            // 发送尝试次数
  maxAttempts: number;             // 最大尝试次数
  nextRetryAt?: string;            // 下次重试时间
  createdAt: string;               // 创建时间
  updatedAt: string;               // 更新时间
  sentAt?: string;                 // 发送时间
  completedAt?: string;            // 完成时间
  errorInfo?: {
    code: string;                  // 错误码
    message: string;               // 错误消息
    details?: any;                 // 错误详情
  };
}

// 统计相关DTO

// 支付统计请求DTO
export interface PaymentStatisticsRequestDTO {
  merchantId?: number;             // 商户ID
  customerId?: string;             // 客户ID
  startDate: string;               // 开始时间
  endDate: string;                 // 结束时间
  groupBy?: string[];              // 分组字段
  metrics?: string[];              // 统计指标
  filters?: Record<string, any>;   // 过滤条件
}

// 支付统计响应DTO
export interface PaymentStatisticsResponseDTO {
  summary: {
    totalPayments: number;         // 总支付次数
    successfulPayments: number;    // 成功支付次数
    failedPayments: number;        // 失败支付次数
    totalAmount: number;           // 总支付金额
    successfulAmount: number;      // 成功支付金额
    averageAmount: number;         // 平均支付金额
    successRate: number;           // 成功率
  };
  paymentMethods: Array<{
    method: string;                // 支付方式
    count: number;                 // 支付次数
    amount: number;                // 支付金额
    successCount: number;          // 成功次数
    successAmount: number;         // 成功金额
    successRate: number;           // 成功率
  }>;
  dailyStats: Array<{
    date: string;                  // 日期
    payments: number;              // 支付次数
    amount: number;                // 支付金额
    successCount: number;          // 成功次数
    successAmount: number;         // 成功金额
  }>;
  hourlyStats?: Array<{
    hour: string;                  // 小时
    payments: number;              // 支付次数
    amount: number;                // 支付金额
    successCount: number;          // 成功次数
    successAmount: number;         // 成功金额
  }>;
}

// 配置相关DTO

// 支付配置请求DTO
export interface PaymentConfigRequestDTO {
  enabledMethods: string[];        // 启用的支付方式
  defaultMethod?: string;          // 默认支付方式
  minAmount: number;              // 最小支付金额
  maxAmount: number;              // 最大支付金额
  supportedCurrencies: string[];   // 支持的货币
  expireMinutes: number;           // 支付过期时间
  callbackUrls: {
    returnUrl: string;            // 同步返回URL
    notifyUrl: string;            // 异步通知URL
  };
  security: {
    enableSignature: boolean;     // 启用签名验证
    enableIpWhitelist: boolean;   // 启用IP白名单
    enableRateLimit: boolean;     // 启用限流
  };
  features?: {
    enableRefund: boolean;         // 启用退款
    enableInstallment: boolean;    // 启用分期
    enableSubscription: boolean;  // 启用订阅
  };
}

// 支付配置响应DTO
export interface PaymentConfigResponseDTO {
  merchantId: number;              // 商户ID
  enabledMethods: Array<{
    method: string;                // 支付方式
    name: string;                  // 名称
    icon?: string;                 // 图标
    enabled: boolean;              // 是否启用
    minAmount?: number;            // 最小金额
    maxAmount?: number;            // 最大金额
    feeRate?: number;              // 手续费率
    fixedFee?: number;             // 固定手续费
  }>;
  defaultMethod?: string;          // 默认支付方式
  minAmount: number;              // 最小支付金额
  maxAmount: number;              // 最大支付金额
  supportedCurrencies: string[];   // 支持的货币
  expireMinutes: number;           // 支付过期时间
  callbackUrls: {
    returnUrl: string;            // 同步返回URL
    notifyUrl: string;            // 异步通知URL
  };
  security: {
    enableSignature: boolean;     // 启用签名验证
    enableIpWhitelist: boolean;   // 启用IP白名单
    enableRateLimit: boolean;     // 启用限流
    ipWhitelist?: string[];        // IP白名单
    rateLimit?: {
      requestsPerMinute: number;  // 每分钟请求数
      burstCapacity: number;     // 突发容量
    };
  };
  features: {
    enableRefund: boolean;         // 启用退款
    enableInstallment: boolean;    // 启用分期
    enableSubscription: boolean;  // 启用订阅
  };
  updatedAt: string;               // 更新时间
}