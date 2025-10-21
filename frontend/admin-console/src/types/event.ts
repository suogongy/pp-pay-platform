/**
 * 事件系统相关类型定义
 *
 * 定义领域事件、命令和事件处理相关的类型结构
 */

// ========================================
// 基础事件类型
// ========================================

/**
 * 事件类型枚举
 */
export enum EventType {
  // 支付事件
  PAYMENT_CREATED = 'PaymentCreated',
  PAYMENT_STARTED = 'PaymentStarted',
  PAYMENT_COMPLETED = 'PaymentCompleted',
  PAYMENT_FAILED = 'PaymentFailed',
  PAYMENT_CANCELLED = 'PaymentCancelled',
  PAYMENT_RISK_UPDATED = 'PaymentRiskUpdated',
  PAYMENT_METADATA_UPDATED = 'PaymentMetadataUpdated',
  PAYMENT_EXPIRED = 'PaymentExpired',

  // 退款事件
  REFUND_CREATED = 'RefundCreated',
  REFUND_STARTED = 'RefundStarted',
  REFUND_COMPLETED = 'RefundCompleted',
  REFUND_FAILED = 'RefundFailed',
  REFUND_CANCELLED = 'RefundCancelled',

  // 商户事件
  MERCHANT_CREATED = 'MerchantCreated',
  MERCHANT_UPDATED = 'MerchantUpdated',
  MERCHANT_ACTIVATED = 'MerchantActivated',
  MERCHANT_SUSPENDED = 'MerchantSuspended',
  MERCHANT_DELETED = 'MerchantDeleted',

  // 渠道事件
  CHANNEL_CREATED = 'ChannelCreated',
  CHANNEL_UPDATED = 'ChannelUpdated',
  CHANNEL_ACTIVATED = 'ChannelActivated',
  CHANNEL_DEACTIVATED = 'ChannelDeactivated',
  CHANNEL_DELETED = 'ChannelDeleted',

  // 账户事件
  ACCOUNT_CREATED = 'AccountCreated',
  ACCOUNT_UPDATED = 'AccountUpdated',
  ACCOUNT_BALANCE_CHANGED = 'AccountBalanceChanged',
  ACCOUNT_FROZEN = 'AccountFrozen',
  ACCOUNT_UNFROZEN = 'AccountUnfrozen',

  // 通知事件
  NOTIFICATION_CREATED = 'NotificationCreated',
  NOTIFICATION_SENT = 'NotificationSent',
  NOTIFICATION_FAILED = 'NotificationFailed',
  NOTIFICATION_RETRY = 'NotificationRetry',

  // 风控事件
  RISK_ASSESSMENT_CREATED = 'RiskAssessmentCreated',
  RISK_ASSESSMENT_UPDATED = 'RiskAssessmentUpdated',
  RISK_RULE_TRIGGERED = 'RiskRuleTriggered',
  RISK_ACTION_TAKEN = 'RiskActionTaken',
  RISK_ALERT_CREATED = 'RiskAlertCreated',

  // 结算事件
  SETTLEMENT_BATCH_CREATED = 'SettlementBatchCreated',
  SETTLEMENT_BATCH_PROCESSED = 'SettlementBatchProcessed',
  SETTLEMENT_COMPLETED = 'SettlementCompleted',
  RECONCILIATION_STARTED = 'ReconciliationStarted',
  RECONCILIATION_COMPLETED = 'ReconciliationCompleted',
}

/**
 * 事件版本
 */
export enum EventVersion {
  V1_0 = 1,
  V1_1 = 2,
  V2_0 = 3,
}

/**
 * 事件处理状态
 */
export enum EventProcessingStatus {
  PENDING = 'PENDING',
  PROCESSING = 'PROCESSING',
  PROCESSED = 'PROCESSED',
  FAILED = 'FAILED',
  SKIPPED = 'SKIPPED',
}

// ========================================
// 领域事件接口
// ========================================

/**
 * 基础领域事件接口
 */
export interface DomainEvent {
  // 事件标识
  eventId: string;

  // 聚合根信息
  aggregateId: string;
  aggregateType: string;

  // 事件类型和版本
  eventType: EventType;
  eventVersion: EventVersion;

  // 事件数据
  eventData: any;
  metadata?: EventMetadata;

  // 关联信息
  causationId?: string;
  correlationId?: string;

  // 时间信息
  occurredAt: string;
  createdAt: string;

  // 处理状态
  processingStatus?: EventProcessingStatus;
  retryCount?: number;
  maxRetries?: number;
  nextRetryAt?: string;
  processedAt?: string;
  errorMessage?: string;
}

/**
 * 事件元数据
 */
export interface EventMetadata {
  version: EventVersion;
  source: string;
  timestamp: number;
  userId?: string;
  sessionId?: string;
  requestId?: string;
  traceId?: string;
  clientInfo?: {
    ip?: string;
    userAgent?: string;
    platform?: string;
    version?: string;
  };
  custom?: Record<string, any>;
}

/**
 * 支付创建事件
 */
export interface PaymentCreatedEvent {
  transactionId: string;
  orderId: string;
  merchantId: number;
  customerId?: string;
  amount: number;
  currency: string;
  paymentMethod: string;
  channelId: string;
  metadata?: string;
  clientIp?: string;
  userAgent?: string;
  deviceInfo?: string;
  occurredAt: string;
}

/**
 * 支付完成事件
 */
export interface PaymentCompletedEvent {
  transactionId: string;
  channelTransactionId?: string;
  actualAmount?: number;
  feeAmount?: number;
  occurredAt: string;
}

/**
 * 支付失败事件
 */
export interface PaymentFailedEvent {
  transactionId: string;
  failureReason: string;
  errorCode?: string;
  occurredAt: string;
}

/**
 * 支付取消事件
 */
export interface PaymentCancelledEvent {
  transactionId: string;
  reason: string;
  cancelledBy?: string;
  occurredAt: string;
}

/**
 * 退款创建事件
 */
export interface RefundCreatedEvent {
  refundId: string;
  originalTransactionId: string;
  refundAmount: number;
  refundReason: string;
  refundType: string;
  operatorId?: string;
  occurredAt: string;
}

/**
 * 退款完成事件
 */
export interface RefundCompletedEvent {
  refundId: string;
  channelRefundId?: string;
  actualRefundAmount?: number;
  refundFeeAmount?: number;
  occurredAt: string;
}

// ========================================
// 命令接口
// ========================================

/**
 * 基础命令接口
 */
export interface Command {
  // 命令标识
  commandId: string;

  // 命令类型
  commandType: string;

  // 聚合根信息
  aggregateId: string;
  aggregateType: string;

  // 命令数据
  commandData: any;
  metadata?: CommandMetadata;

  // 关联信息
  causationId?: string;
  correlationId?: string;

  // 时间信息
  createdAt: string;

  // 处理状态
  processingStatus?: CommandProcessingStatus;
  processingStartedAt?: string;
  processingCompletedAt?: string;
  errorMessage?: string;
}

/**
 * 命令元数据
 */
export interface CommandMetadata {
  userId?: string;
  sessionId?: string;
  requestId?: string;
  traceId?: string;
  clientInfo?: {
    ip?: string;
    userAgent?: string;
    platform?: string;
    version?: string;
  };
  custom?: Record<string, any>;
}

/**
 * 命令处理状态
 */
export enum CommandProcessingStatus {
  PENDING = 'PENDING',
  PROCESSING = 'PROCESSING',
  COMPLETED = 'COMPLETED',
  FAILED = 'FAILED',
  REJECTED = 'REJECTED',
}

/**
 * 创建支付命令
 */
export interface CreatePaymentCommand {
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
 * 创建退款命令
 */
export interface CreateRefundCommand {
  originalTransactionId: string;
  refundAmount: number;
  refundReason: string;
  refundType?: 'PARTIAL' | 'FULL';
  operatorId?: string;
  operatorRemark?: string;
  metadata?: Record<string, any>;
}

// ========================================
// 事件存储相关类型
// ========================================

/**
 * 事件存储查询
 */
export interface EventStoreQuery {
  aggregateId?: string;
  aggregateType?: string;
  eventType?: EventType;
  correlationId?: string;
  fromVersion?: number;
  toVersion?: number;
  startTime?: string;
  endTime?: string;
  processingStatus?: EventProcessingStatus;
  limit?: number;
  offset?: number;
}

/**
 * 事件存储响应
 */
export interface EventStoreResponse {
  events: DomainEvent[];
  totalCount: number;
  hasNextPage: boolean;
  hasPreviousPage: boolean;
  nextPageOffset?: number;
  previousPageOffset?: number;
}

/**
 * 快照查询
 */
export interface SnapshotQuery {
  aggregateId?: string;
  aggregateType?: string;
  fromVersion?: number;
  toVersion?: number;
  includeData?: boolean;
  limit?: number;
  offset?: number;
}

/**
 * 快照存储响应
 */
export interface SnapshotStoreResponse {
  snapshots: EventSnapshot[];
  totalCount: number;
  hasNextPage: boolean;
  hasPreviousPage: boolean;
  nextPageOffset?: number;
  previousPageOffset?: number;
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

// ========================================
// 事件处理器相关类型
// ========================================

/**
 * 事件处理器
 */
export interface EventHandler<TEvent extends DomainEvent = DomainEvent> {
  eventType: EventType;
  handle: (event: TEvent) => Promise<void>;
}

/**
 * 事件处理器注册
 */
export interface EventHandlerRegistry {
  register: <TEvent extends DomainEvent>(handler: EventHandler<TEvent>) => void;
  unregister: <TEvent extends DomainEvent>(handler: EventHandler<TEvent>) => void;
  getHandler: (eventType: EventType) => EventHandler<DomainEvent> | null;
  getHandlers: () => EventHandler<DomainEvent>[];
}

/**
 * 事件发布配置
 */
export interface EventPublishConfig {
  retryCount?: number;
  retryInterval?: number;
  timeout?: number;
  priority?: 'LOW' | 'NORMAL' | 'HIGH' | 'URGENT';
  metadata?: any;
}

/**
 * 事件订阅者
 */
export interface EventSubscriber {
  subscriberId: string;
  eventType: EventType;
  handler: (event: DomainEvent) => Promise<void>;
  config?: EventSubscriptionConfig;
}

/**
 * 事件订阅配置
 */
export interface EventSubscriptionConfig {
  filter?: (event: DomainEvent) => boolean;
  transform?: (event: DomainEvent) => DomainEvent;
  retryCount?: number;
  timeout?: number;
  metadata?: any;
}

// ========================================
// 事件总线相关类型
// ========================================

/**
 * 事件总线配置
 */
export interface EventBusConfig {
  defaultRetryCount?: number;
  defaultRetryInterval?: number;
  defaultTimeout?: number;
  enableMetrics?: boolean;
  enableLogging?: boolean;
  middleware?: EventMiddleware[];
}

/**
 * 事件中间件
 */
export interface EventMiddleware {
  name: string;
  execute: (event: DomainEvent, next: () => Promise<void>) => Promise<void>;
}

/**
 * 事件发布结果
 */
export interface EventPublishResult {
  eventId: string;
  eventType: EventType;
  aggregateId: string;
  success: boolean;
  error?: Error;
  publishedAt: string;
  processingDuration?: number;
}

/**
 * 事件统计信息
 */
export interface EventStatistics {
  totalEvents: number;
  eventsByType: Record<EventType, number>;
  eventsByAggregateType: Record<string, number>;
  eventsByStatus: Record<EventProcessingStatus, number>;
  averageProcessingTime: number;
  successRate: number;
  retryRate: number;
  errorRate: number;
  publishRate: number;
}

// ========================================
// 事件溯源配置类型
// ========================================

/**
 * 事件溯源配置
 */
export interface EventSourcingConfig {
  // 快照配置
  snapshot: {
    enabled: boolean;
    frequency: number; // 每多少个事件创建一次快照
    maxAge: number; // 快照最大保存时间（小时）
    compression: boolean;
  };

  // 事件存储配置
  storage: {
    batchSize: number; // 批量保存事件数量
    compression: boolean;
    encryption: boolean;
    retention: {
      events: number; // 事件保留天数
      snapshots: number; // 快照保留天数
    };
  };

  // 性能配置
  performance: {
    maxEventsPerLoad: number;
    cacheSize: number;
    enableCaching: boolean;
  };

  // 监控配置
  monitoring: {
    enableMetrics: boolean;
    enableTracing: boolean;
    enableAlerts: boolean;
  };
}

/**
 * 聚合根配置
 */
export interface AggregateConfig {
  aggregateType: string;
  snapshotStrategy: 'VERSION_BASED' | 'TIME_BASED' | 'SIZE_BASED';
  snapshotFrequency: number;
  maxEventsBeforeSnapshot: number;
  eventValidation: boolean;
  commandValidation: boolean;
}

// ========================================
// 事件投影相关类型
// ========================================

/**
 * 事件投影
 */
export interface EventProjection {
  projectionId: string;
  name: string;
  aggregateTypes: string[];
  eventTypes: EventType[];
  lastProcessedEventId?: string;
  lastProcessedVersion?: Record<string, number>;
  status: ProjectionStatus;
  error?: string;
  createdAt: string;
  updatedAt: string;
}

/**
 * 投影状态
 */
export enum ProjectionStatus {
  ACTIVE = 'ACTIVE',
  INACTIVE = 'INACTIVE',
  ERROR = 'ERROR',
  REBUILDING = 'REBUILDING',
}

/**
 * 投影配置
 */
export interface ProjectionConfig {
  projectionId: string;
  name: string;
  description?: string;
  aggregateTypes: string[];
  eventTypes: EventType[];
  handler: (events: DomainEvent[]) => Promise<void>;
  parallel?: boolean;
  batchSize?: number;
  enableRebuild?: boolean;
  enableMetrics?: boolean;
}