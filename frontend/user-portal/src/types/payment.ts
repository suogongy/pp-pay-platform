/**
 * 支付相关类型定义
 */

// 支付状态枚举
export type PaymentStatus =
  | 'PENDING'      // 待支付
  | 'PROCESSING'   // 处理中
  | 'COMPLETED'    // 支付成功
  | 'FAILED'       // 支付失败
  | 'CANCELLED'    // 已取消
  | 'EXPIRED';     // 已过期

// 支付方式枚举
export type PaymentMethodType =
  | 'alipay'       // 支付宝
  | 'wechat'       // 微信支付
  | 'bankcard'     // 银行卡
  | 'unionpay'     // 银联
  | 'applepay'     // Apple Pay
  | 'googlepay';   // Google Pay

// 货币类型
export type Currency = 'CNY' | 'USD' | 'EUR' | 'GBP' | 'JPY' | 'HKD' | 'TWD';

// 客户信息
export interface CustomerInfo {
  name: string;           // 客户姓名
  email: string;          // 邮箱地址
  phone: string;          // 手机号码
  idCard?: string;        // 身份证号
  userId?: string;        // 用户ID
}

// 客户端信息
export interface ClientInfo {
  userAgent: string;      // 用户代理
  ip: string;            // IP地址
  device: string;        // 设备类型
  platform?: string;     // 平台信息
  version?: string;       // 应用版本
}

// 支付请求
export interface PaymentRequest {
  orderId: string;                  // 订单ID
  amount: number;                   // 支付金额
  currency: Currency;               // 货币类型
  subject: string;                  // 支付主题
  description?: string;             // 支付描述
  paymentMethod: PaymentMethodType; // 支付方式
  customerInfo: CustomerInfo;       // 客户信息
  returnUrl?: string;               // 同步返回URL
  notifyUrl?: string;               // 异步通知URL
  remark?: string;                  // 备注
  clientInfo: ClientInfo;           // 客户端信息
  expireTime?: number;              // 过期时间（Unix时间戳）
  metadata?: Record<string, any>;   // 扩展元数据
}

// 支付响应
export interface PaymentResponse {
  transactionId: string;    // 交易ID
  orderId: string;          // 订单ID
  paymentUrl?: string;      // 支付URL
  qrCode?: string;          // 二维码
  prepayId?: string;        // 预支付ID
  status: PaymentStatus;    // 支付状态
  amount: number;           // 支付金额
  currency: Currency;       // 货币类型
  paymentMethod: PaymentMethodType; // 支付方式
  createdAt: string;        // 创建时间
  expireTime?: string;      // 过期时间
}

// 支付记录
export interface PaymentRecord {
  transactionId: string;           // 交易ID
  orderId?: string;                // 订单ID
  merchantId: number;              // 商户ID
  customerId?: string;             // 客户ID
  amount: number;                  // 支付金额
  currency: Currency;              // 货币类型
  actualAmount?: number;           // 实际金额
  feeAmount?: number;              // 手续费
  paymentMethod: PaymentMethodType; // 支付方式
  channelId: string;               // 渠道ID
  channelTransactionId?: string;   // 渠道交易ID
  status: PaymentStatus;           // 支付状态
  subStatus?: string;              // 子状态
  failureReason?: string;          // 失败原因
  subject?: string;                // 支付主题
  description?: string;            // 支付描述
  createdAt: string;               // 创建时间
  updatedAt: string;               // 更新时间
  expiredAt?: string;              // 过期时间
  completedAt?: string;            // 完成时间
  metadata?: Record<string, any>;  // 扩展元数据
  clientIp?: string;               // 客户端IP
  userAgent?: string;              // 用户代理
  canRetry?: boolean;              // 是否可重试
}

// 支付方式信息
export interface PaymentMethod {
  id: string;                      // 支付方式ID
  name: string;                    // 支付方式名称
  type: PaymentMethodType;         // 支付方式类型
  icon?: string;                   // 图标URL
  enabled: boolean;                // 是否启用
  description?: string;            // 描述
  minAmount?: number;              // 最小金额
  maxAmount?: number;              // 最大金额
  feeRate?: number;                // 手续费率
  fixedFee?: number;               // 固定手续费
}

// 支付查询参数
export interface PaymentQuery {
  customerId?: string;             // 客户ID
  merchantId?: number;             // 商户ID
  orderId?: string;                // 订单ID
  status?: PaymentStatus;          // 支付状态
  paymentMethod?: PaymentMethodType; // 支付方式
  startDate?: string;              // 开始时间
  endDate?: string;                // 结束时间
  page?: number;                   // 页码
  size?: number;                   // 每页大小
  minAmount?: number;              // 最小金额
  maxAmount?: number;              // 最大金额
}

// 支付查询结果
export interface PaymentQueryResult {
  records: PaymentRecord[];        // 支付记录列表
  total: number;                   // 总记录数
  page: number;                    // 当前页码
  size: number;                    // 每页大小
  hasMore: boolean;                // 是否有更多
}

// 支付统计信息
export interface PaymentStatistics {
  totalPayments: number;           // 总支付次数
  successfulPayments: number;      // 成功支付次数
  failedPayments: number;          // 失败支付次数
  cancelledPayments: number;       // 取消支付次数
  totalAmount: number;             // 总支付金额
  successfulAmount: number;        // 成功支付金额
  failedAmount: number;            // 失败支付金额
  averageAmount: number;           // 平均支付金额
  paymentMethods: PaymentMethodStatistics[]; // 支付方式统计
}

// 支付方式统计
export interface PaymentMethodStatistics {
  method: PaymentMethodType;       // 支付方式
  count: number;                   // 支付次数
  amount: number;                  // 支付金额
  successCount: number;            // 成功次数
  successAmount: number;           // 成功金额
  successRate: number;             // 成功率
}

// 退款请求
export interface RefundRequest {
  transactionId: string;           // 原交易ID
  refundAmount: number;            // 退款金额
  refundReason?: string;           // 退款原因
  externalRefundId?: string;       // 外部退款ID
  operatorId?: string;             // 操作员ID
  remark?: string;                 // 备注
}

// 退款记录
export interface RefundRecord {
  refundId: string;                // 退款ID
  transactionId: string;           // 原交易ID
  orderId?: string;                // 订单ID
  merchantId: number;              // 商户ID
  refundAmount: number;            // 退款金额
  refundReason?: string;           // 退款原因
  externalRefundId?: string;       // 外部退款ID
  status: RefundStatus;            // 退款状态
  channelRefundId?: string;        // 渠道退款ID
  failureReason?: string;          // 失败原因
  createdAt: string;               // 创建时间
  updatedAt: string;               // 更新时间
  completedAt?: string;            // 完成时间
  operatorId?: string;             // 操作员ID
  remark?: string;                 // 备注
}

// 退款状态
export type RefundStatus =
  | 'PENDING'      // 退款处理中
  | 'PROCESSING'   // 退款中
  | 'COMPLETED'    // 退款成功
  | 'FAILED'       // 退款失败
  | 'CANCELLED';   // 退款取消

// 银行卡信息
export interface BankCardInfo {
  cardNumber: string;              // 卡号（脱敏）
  cardHolder: string;              // 持卡人姓名
  expiryMonth: number;             // 有效期月份
  expiryYear: number;              // 有效期年份
  cvv: string;                     // CVV码
  bankCode?: string;               // 银行代码
  cardType: CardType;              // 卡类型
}

// 卡类型
export type CardType =
  | 'DEBIT'        // 借记卡
  | 'CREDIT';      // 信用卡

// API响应基础类型
export interface ApiResponse<T = any> {
  success: boolean;               // 是否成功
  code: string;                    // 响应码
  message: string;                 // 响应消息
  data?: T;                       // 响应数据
  timestamp: number;              // 时间戳
  requestId?: string;             // 请求ID
}

// 支付错误类型
export interface PaymentError {
  code: string;                    // 错误码
  message: string;                 // 错误消息
  details?: Record<string, any>;  // 错误详情
  timestamp: number;              // 时间戳
}

// 支付配置
export interface PaymentConfig {
  enabledMethods: PaymentMethodType[]; // 启用的支付方式
  defaultMethod?: PaymentMethodType;   // 默认支付方式
  minAmount: number;              // 最小支付金额
  maxAmount: number;              // 最大支付金额
  supportedCurrencies: Currency[];      // 支持的货币
  expireMinutes: number;           // 支付过期时间（分钟）
  callbackUrls: {
    returnUrl: string;            // 同步返回URL
    notifyUrl: string;            // 异步通知URL
  };
  security: {
    enableSignature: boolean;     // 启用签名验证
    enableIpWhitelist: boolean;   // 启用IP白名单
    enableRateLimit: boolean;     // 启用限流
  };
}

// 事件类型（用于事件溯源）
export interface PaymentEvent {
  eventId: string;                // 事件ID
  aggregateId: string;            // 聚合根ID
  aggregateType: string;          // 聚合根类型
  eventType: string;              // 事件类型
  eventVersion: number;           // 事件版本
  eventData: Record<string, any>; // 事件数据
  metadata?: Record<string, any>; // 事件元数据
  occurredAt: string;             // 事件发生时间
  createdAt: string;              // 事件创建时间
}

// Webhook事件
export interface WebhookEvent {
  eventType: string;              // 事件类型
  eventId: string;                // 事件ID
  resource: {
    // 根据事件类型不同，资源结构不同
    [key: string]: any;
  };
  createdTime: number;            // 创建时间
}

// 分页参数
export interface PaginationParams {
  page: number;                   // 页码（从1开始）
  size: number;                   // 每页大小
}

// 分页结果
export interface PaginatedResult<T> {
  items: T[];                     // 数据列表
  total: number;                  // 总记录数
  page: number;                   // 当前页码
  size: number;                   // 每页大小
  totalPages: number;             // 总页数
  hasNext: boolean;               // 是否有下一页
  hasPrevious: boolean;           // 是否有上一页
}

// 金额范围
export interface AmountRange {
  min: number;                    // 最小金额
  max: number;                    // 最大金额
}

// 时间范围
export interface DateRange {
  start: string;                  // 开始时间（ISO格式）
  end: string;                    // 结束时间（ISO格式）
}

// 排序参数
export interface SortParams {
  field: string;                  // 排序字段
  order: 'asc' | 'desc';          // 排序方向
}