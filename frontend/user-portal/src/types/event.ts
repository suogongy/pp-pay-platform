/**
 * 事件相关类型定义
 */

// 事件类型枚举
export type EventType =
  // 支付事件
  | 'PaymentCreated'
  | 'PaymentProcessing'
  | 'PaymentCompleted'
  | 'PaymentFailed'
  | 'PaymentCancelled'
  | 'PaymentExpired'
  | 'PaymentAmountUpdated'
  | 'PaymentMethodUpdated'

  // 退款事件
  | 'RefundRequested'
  | 'RefundProcessing'
  | 'RefundCompleted'
  | 'RefundFailed'
  | 'RefundCancelled'

  // 订单事件
  | 'OrderCreated'
  | 'OrderUpdated'
  | 'OrderPaid'
  | 'OrderCancelled'
  | 'OrderExpired'

  // 商户事件
  | 'MerchantRegistered'
  | 'MerchantActivated'
  | 'MerchantSuspended'
  | 'MerchantUpdated'

  // 通知事件
  | 'NotificationSent'
  | 'NotificationDelivered'
  | 'NotificationFailed'
  | 'NotificationRetried';

// 事件状态
export type EventStatus =
  | 'PENDING'      // 待处理
  | 'PROCESSING'   // 处理中
  | 'PUBLISHED'    // 已发布
  | 'FAILED'       // 处理失败
  | 'IGNORED';     // 已忽略

// 聚合根类型
export type AggregateType =
  | 'PaymentTransaction'
  | 'PaymentOrder'
  | 'PaymentRefund'
  | 'Merchant'
  | 'Notification'
  | 'Order';

// 基础事件接口
export interface BaseEvent {
  eventId: string;                // 事件ID
  aggregateId: string;            // 聚合根ID
  aggregateType: AggregateType;   // 聚合根类型
  eventType: EventType;           // 事件类型
  eventVersion: number;           // 事件版本
  eventData: Record<string, any>; // 事件数据
  metadata?: EventMetadata;       // 事件元数据
  occurredAt: string;             // 事件发生时间
  createdAt: string;              // 事件创建时间
}

// 事件元数据
export interface EventMetadata {
  source?: string;                // 事件来源
  version?: string;               // 版本号
  causationId?: string;           // 因果事件ID
  correlationId?: string;         // 关联ID
  userId?: string;                // 用户ID
  sessionId?: string;             // 会话ID
  requestId?: string;             // 请求ID
  traceId?: string;               // 链路追踪ID
  tags?: Record<string, string>;  // 标签
  [key: string]: any;             // 其他元数据
}

// 支付事件创建
export interface PaymentCreatedEvent extends BaseEvent {
  aggregateType: 'PaymentTransaction';
  eventType: 'PaymentCreated';
  eventData: {
    transactionId: string;
    orderId: string;
    merchantId: number;
    customerId?: string;
    amount: number;
    currency: string;
    paymentMethod: string;
    channelId: string;
    subject?: string;
    description?: string;
    returnUrl?: string;
    notifyUrl?: string;
    expireTime?: string;
    clientInfo: {
      ip: string;
      userAgent: string;
      device: string;
    };
  };
}

// 支付事件处理中
export interface PaymentProcessingEvent extends BaseEvent {
  aggregateType: 'PaymentTransaction';
  eventType: 'PaymentProcessing';
  eventData: {
    transactionId: string;
    channelTransactionId: string;
    processor?: string;
    processingStage: string;
  };
}

// 支付事件完成
export interface PaymentCompletedEvent extends BaseEvent {
  aggregateType: 'PaymentTransaction';
  eventType: 'PaymentCompleted';
  eventData: {
    transactionId: string;
    channelTransactionId: string;
    actualAmount: number;
    feeAmount: number;
    netAmount: number;
    processor?: string;
    completionTime: string;
    paymentDetails?: Record<string, any>;
  };
}

// 支付事件失败
export interface PaymentFailedEvent extends BaseEvent {
  aggregateType: 'PaymentTransaction';
  eventType: 'PaymentFailed';
  eventData: {
    transactionId: string;
    failureReason: string;
    failureCode?: string;
    failureStage?: string;
    retryable: boolean;
    processor?: string;
    errorDetails?: Record<string, any>;
  };
}

// 支付事件取消
export interface PaymentCancelledEvent extends BaseEvent {
  aggregateType: 'PaymentTransaction';
  eventType: 'PaymentCancelled';
  eventData: {
    transactionId: string;
    reason: string;
    cancelReason?: string;
    cancelledBy?: string;
    cancelTime: string;
    refundInfo?: {
      amount?: number;
      reason?: string;
      automaticRefund: boolean;
    };
  };
}

// 支付事件过期
export interface PaymentExpiredEvent extends BaseEvent {
  aggregateType: 'PaymentTransaction';
  eventType: 'PaymentExpired';
  eventData: {
    transactionId: string;
    originalExpireTime: string;
    actualExpireTime: string;
    autoRefund?: boolean;
  };
}

// 退款请求事件
export interface RefundRequestedEvent extends BaseEvent {
  aggregateType: 'PaymentRefund';
  eventType: 'RefundRequested';
  eventData: {
    refundId: string;
    transactionId: string;
    orderId?: string;
    refundAmount: number;
    refundReason?: string;
    externalRefundId?: string;
    requestedBy: string;
    requestTime: string;
  };
}

// 退款完成事件
export interface RefundCompletedEvent extends BaseEvent {
  aggregateType: 'PaymentRefund';
  eventType: 'RefundCompleted';
  eventData: {
    refundId: string;
    transactionId: string;
    channelRefundId?: string;
    refundAmount: number;
    refundTime: string;
    processor?: string;
    refundDetails?: Record<string, any>;
  };
}

// 事件存储查询参数
export interface EventQuery {
  aggregateId?: string;           // 聚合根ID
  aggregateType?: AggregateType;  // 聚合根类型
  eventType?: EventType;          // 事件类型
  eventStatus?: EventStatus;      // 事件状态
  startDate?: string;              // 开始时间
  endDate?: string;                // 结束时间
  page?: number;                   // 页码
  size?: number;                   // 每页大小
  version?: number;                // 事件版本
}

// 事件查询结果
export interface EventQueryResult {
  events: BaseEvent[];             // 事件列表
  total: number;                   // 总记录数
  page: number;                    // 当前页码
  size: number;                    // 每页大小
  hasMore: boolean;                // 是否有更多
}

// 事件处理器配置
export interface EventHandlerConfig {
  eventType: EventType;           // 事件类型
  handlerName: string;             // 处理器名称
  enabled: boolean;                // 是否启用
  retryConfig: RetryConfig;        // 重试配置
  timeout: number;                 // 超时时间（毫秒）
  priority: number;                // 优先级
}

// 重试配置
export interface RetryConfig {
  maxRetries: number;              // 最大重试次数
  initialDelay: number;            // 初始延迟（毫秒）
  maxDelay: number;                // 最大延迟（毫秒）
  multiplier: number;              // 延迟倍数
  backoffType: 'fixed' | 'exponential' | 'linear'; // 退避类型
}

// 事件投影
export interface EventProjection {
  projectionId: string;            // 投影ID
  name: string;                    // 投影名称
  targetEntity: string;            // 目标实体
  eventTypes: EventType[];         // 监听的事件类型
  lastProcessedEventId?: string;   // 最后处理的事件ID
  lastProcessedAt?: string;        // 最后处理时间
  status: ProjectionStatus;        // 投影状态
  config: ProjectionConfig;        // 投影配置
}

// 投影状态
export type ProjectionStatus =
  | 'ACTIVE'       // 激活
  | 'INACTIVE'     // 非激活
  | 'ERROR'        // 错误
  | 'PAUSED';      // 暂停

// 投影配置
export interface ProjectionConfig {
  batchSize: number;               // 批处理大小
  pollingInterval: number;         // 轮询间隔（毫秒）
  enableIdempotency: boolean;      // 启用幂等性
  errorHandling: 'STOP' | 'SKIP' | 'RETRY'; // 错误处理策略
}

// 快照
export interface EventSnapshot {
  aggregateId: string;             // 聚合根ID
  aggregateType: AggregateType;    // 聚合根类型
  version: number;                 // 聚合版本
  snapshotData: Record<string, any>; // 快照数据
  createdAt: string;               // 创建时间
}

// 事件流
export interface EventStream {
  streamId: string;                // 流ID
  aggregateId: string;             // 聚合根ID
  aggregateType: AggregateType;    // 聚合根类型
  events: BaseEvent[];             // 事件列表
  version: number;                 // 当前版本
  createdAt: string;               // 创建时间
  updatedAt: string;               // 更新时间
}

// 事件订阅
export interface EventSubscription {
  subscriptionId: string;          // 订阅ID
  subscriberId: string;            // 订阅者ID
  eventTypes: EventType[];         // 订阅的事件类型
  callbackUrl: string;             // 回调URL
  status: SubscriptionStatus;      // 订阅状态
  config: SubscriptionConfig;      // 订阅配置
  createdAt: string;               // 创建时间
  lastActivityAt?: string;         // 最后活动时间
}

// 订阅状态
export type SubscriptionStatus =
  | 'ACTIVE'       // 激活
  | 'INACTIVE'     // 非激活
  | 'SUSPENDED'    // 暂停
  | 'ERROR';       // 错误

// 订阅配置
export interface SubscriptionConfig {
  deliveryMode: 'PUSH' | 'PULL';   // 投递模式
  filter?: EventFilter;            // 事件过滤器
  retryConfig: RetryConfig;        // 重试配置
  timeout: number;                 // 超时时间（毫秒）
}

// 事件过滤器
export interface EventFilter {
  aggregateIds?: string[];         // 聚合根ID过滤
  eventTypes?: EventType[];        // 事件类型过滤
  startDate?: string;              // 开始时间过滤
  endDate?: string;                // 结束时间过滤
  metadata?: Record<string, any>; // 元数据过滤
}

// 事件统计
export interface EventStatistics {
  totalEvents: number;             // 总事件数
  eventsByType: Record<EventType, number>; // 按类型统计
  eventsByStatus: Record<EventStatus, number>; // 按状态统计
  eventsByDate: Record<string, number>; // 按日期统计
  processingRate: number;          // 处理速率（事件/秒）
  errorRate: number;               // 错误率
  averageProcessingTime: number;   // 平均处理时间（毫秒）
}