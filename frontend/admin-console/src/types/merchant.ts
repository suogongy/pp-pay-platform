/**
 * 商户相关类型定义
 *
 * 定义商户系统中使用的数据结构和接口类型
 */

// ========================================
// 基础枚举类型
// ========================================

/**
 * 商户状态枚举
 */
export enum MerchantStatus {
  PENDING = 'PENDING',           // 待审核
  ACTIVE = 'ACTIVE',             // 正常
  SUSPENDED = 'SUSPENDED',       // 暂停
  REJECTED = 'REJECTED',         // 拒绝
  DELETED = 'DELETED',           // 已删除
}

/**
 * 商户风险等级枚举
 */
export enum MerchantRiskLevel {
  LOW = 'LOW',                   // 低风险
  MEDIUM = 'MEDIUM',             // 中风险
  HIGH = 'HIGH',                 // 高风险
}

/**
 * API密钥类型枚举
 */
export enum ApiKeyType {
  PAYMENT = 'PAYMENT',           // 支付密钥
  ADMIN = 'ADMIN',               // 管理密钥
  READ_ONLY = 'READ_ONLY',       // 只读密钥
}

/**
 * API密钥状态枚举
 */
export enum ApiKeyStatus {
  ACTIVE = 'ACTIVE',             // 激活
  INACTIVE = 'INACTIVE',         // 未激活
  REVOKED = 'REVOKED',           // 已撤销
  EXPIRED = 'EXPIRED',           // 已过期
}

/**
 * 商户申请状态枚举
 */
export enum ApplicationStatus {
  SUBMITTED = 'SUBMITTED',       // 已提交
  UNDER_REVIEW = 'UNDER_REVIEW', // 审核中
  APPROVED = 'APPROVED',         // 已通过
  REJECTED = 'REJECTED',         // 已拒绝
  CANCELLED = 'CANCELLED',       // 已取消
}

/**
 * 通知方式枚举
 */
export enum NotificationMethod {
  EMAIL = 'EMAIL',               // 邮件
  SMS = 'SMS',                   // 短信
  WEBHOOK = 'WEBHOOK',           // Webhook
  DINGTALK = 'DINGTALK',         // 钉钉
  WECHAT = 'WECHAT',             // 微信
}

/**
 * 结算周期枚举
 */
export enum SettlementCycle {
  DAILY = 'DAILY',               // 日结
  WEEKLY = 'WEEKLY',             // 周结
  MONTHLY = 'MONTHLY',           // 月结
}

/**
 * 报告类型枚举
 */
export enum ReportType {
  TRANSACTION = 'TRANSACTION',   // 交易报告
  SETTLEMENT = 'SETTLEMENT',     // 结算报告
  FEE = 'FEE',                   // 费用报告
  RISK = 'RISK',                 // 风控报告
}

// ========================================
// 核心数据类型
// ========================================

/**
 * 商户实体
 */
export interface Merchant {
  // 基本信息
  merchantId: number;
  merchantNo: string;
  merchantName: string;
  businessLicense: string;
  contactPerson: string;
  contactPhone: string;
  contactEmail: string;
  businessAddress: string;

  // 状态信息
  status: MerchantStatus;
  riskLevel: MerchantRiskLevel;

  // 费率和限额
  feeRate: number;
  dailyLimit: number;
  singleLimit: number;

  // 时间信息
  createdAt: string;
  updatedAt: string;
  activatedAt?: string;

  // 扩展信息
  remark?: string;
}

/**
 * 商户申请实体
 */
export interface MerchantApplication {
  applicationId: number;
  applicationNo: string;
  merchantName: string;
  businessLicense: string;
  contactPerson: string;
  contactPhone: string;
  contactEmail: string;
  businessAddress: string;
  status: ApplicationStatus;
  applicationData: string;
  reviewComment?: string;
  reviewerId?: string;
  reviewedAt?: string;
  createdAt: string;
  updatedAt: string;
}

/**
 * API密钥实体
 */
export interface ApiKey {
  keyId: number;
  merchantId: number;
  apiKey: string;
  keyType: ApiKeyType;
  status: ApiKeyStatus;
  permissions: string;
  rateLimit: number;
  ipWhitelist: string;
  expiresAt?: string;
  lastUsedAt?: string;
  createdAt: string;
  updatedAt: string;
}

// ========================================
// API 请求和响应类型
// ========================================

/**
 * 创建商户请求
 */
export interface CreateMerchantRequest {
  merchantName: string;
  businessLicense: string;
  contactPerson: string;
  contactPhone: string;
  contactEmail: string;
  businessAddress: string;
}

/**
 * 更新商户请求
 */
export interface UpdateMerchantRequest {
  merchantName: string;
  contactPerson: string;
  contactPhone: string;
  contactEmail: string;
  businessAddress: string;
}

/**
 * 创建API密钥请求
 */
export interface CreateApiKeyRequest {
  keyType: ApiKeyType;
  permissions: string;
  rateLimit: number;
  ipWhitelist: string;
  expiresAt?: string;
}

/**
 * API密钥响应
 */
export interface ApiKeyResponse {
  keyId: number;
  apiKey: string;
  apiSecret: string;
  keyType: ApiKeyType;
  expiresAt?: string;
}

/**
 * 商户查询请求
 */
export interface MerchantQueryRequest {
  merchantId?: number;
  merchantNo?: string;
  merchantName?: string;
  contactPerson?: string;
  contactPhone?: string;
  contactEmail?: string;
  status?: MerchantStatus;
  riskLevel?: MerchantRiskLevel;
  startTime?: string;
  endTime?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortOrder?: 'asc' | 'desc';
}

/**
 * 商户查询响应
 */
export interface MerchantQueryResponse {
  data: Merchant[];
  total: number;
  page: number;
  size: number;
  totalPages: number;
}

/**
 * 商户详情响应 DTO
 */
export interface MerchantDetailDTO extends Merchant {
  // 账户信息
  accountInfo?: {
    balance: number;
    frozenAmount: number;
    availableAmount: number;
    totalIncome: number;
    totalExpense: number;
  };

  // 渠道配置
  channelConfig?: {
    enabledChannels: string[];
    channelPriority: Record<string, number>;
    routingRules: any;
  };

  // 风控信息
  riskInfo?: {
    riskScore: number;
    riskLevel: string;
    riskFactors?: string[];
    lastAssessmentAt?: string;
  };

  // 统计信息
  statistics?: {
    totalTransactions: number;
    totalAmount: number;
    todayTransactions: number;
    todayAmount: number;
    successRate: number;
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
 * 商户统计查询请求
 */
export interface MerchantStatisticsQueryDTO {
  merchantId?: number;
  timeRange?: 'today' | 'week' | 'month' | 'quarter' | 'year';
  startTime?: string;
  endTime?: string;
  groupBy?: 'hour' | 'day' | 'week' | 'month';
}

/**
 * 商户统计响应 DTO
 */
export interface MerchantStatisticsDTO {
  // 总览统计
  overview: {
    totalMerchants: number;
    activeMerchants: number;
    pendingMerchants: number;
    suspendedMerchants: number;
    todayNewMerchants: number;
    todayActiveMerchants: number;
  };

  // 风险分布
  riskDistribution: Array<{
    riskLevel: string;
    count: number;
    percentage: number;
  }>;

  // 状态分布
  statusDistribution: Array<{
    status: string;
    count: number;
    percentage: number;
  }>;

  // 趋势数据
  trends: Array<{
    date: string;
    newMerchants: number;
    activeMerchants: number;
    totalTransactions: number;
    totalAmount: number;
  }>;
}

/**
 * 商户账户信息 DTO
 */
export interface MerchantAccountDTO {
  merchantId: number;
  merchantNo: string;
  balance: number;
  frozenAmount: number;
  availableAmount: number;
  totalIncome: number;
  totalExpense: number;
  lastTransactionAt?: string;
  createdAt: string;
  updatedAt: string;
}

/**
 * 商户配置 DTO
 */
export interface MerchantConfigDTO {
  merchantId: number;
  merchantNo: string;
  // 业务配置
  businessConfig: {
    autoAcceptOrders: boolean;
    orderTimeoutMinutes: number;
    enableRefund: boolean;
    refundTimeoutDays: number;
  };

  // 通知配置
  notificationConfig: {
    emailEnabled: boolean;
    smsEnabled: boolean;
    webhookEnabled: boolean;
    webhookUrl?: string;
    notificationMethods: NotificationMethod[];
  };

  // 安全配置
  securityConfig: {
    ipWhitelist: string[];
    allowedDomains: string[];
    maxRequestsPerMinute: number;
    enableTwoFactorAuth: boolean;
  };

  // 结算配置
  settlementConfig: {
    settlementCycle: SettlementCycle;
    autoSettlement: boolean;
    settlementAccountInfo?: any;
  };

  updatedAt: string;
}

/**
 * 商户风控档案 DTO
 */
export interface MerchantRiskProfileDTO {
  merchantId: number;
  merchantNo: string;
  riskScore: number;
  riskLevel: MerchantRiskLevel;
  riskFactors: Array<{
    factor: string;
    weight: number;
    score: number;
    description: string;
  }>;
  riskRules: Array<{
    ruleId: string;
    ruleName: string;
    enabled: boolean;
    threshold: number;
    action: string;
  }>;
  lastAssessmentAt: string;
  nextAssessmentAt?: string;
  assessmentHistory: Array<{
    assessmentDate: string;
    riskScore: number;
    riskLevel: string;
    assessorId: string;
  }>;
}

/**
 * 商户结算信息 DTO
 */
export interface MerchantSettlementDTO {
  merchantId: number;
  merchantNo: string;
  settlementCycle: SettlementCycle;
  currentBalance: number;
  pendingAmount: number;
  lastSettlementAt?: string;
  nextSettlementAt?: string;
  settlementHistory: Array<{
    settlementId: string;
    settlementDate: string;
    settlementAmount: number;
    transactionCount: number;
    feeAmount: number;
    status: string;
  }>;
}

/**
 * 商户通知配置 DTO
 */
export interface MerchantNotificationDTO {
  merchantId: number;
  merchantNo: string;
  emailSettings: {
    enabled: boolean;
    recipientEmails: string[];
    templates: Record<string, string>;
  };
  smsSettings: {
    enabled: boolean;
    recipientPhones: string[];
    templates: Record<string, string>;
  };
  webhookSettings: {
    enabled: boolean;
    webhookUrl: string;
    secretKey?: string;
    retryAttempts: number;
    timeoutSeconds: number;
  };
  dingtalkSettings?: {
    enabled: boolean;
    webhookUrl: string;
    secret?: string;
    atUsers?: string[];
  };
  wechatSettings?: {
    enabled: boolean;
    corpId?: string;
    corpSecret?: string;
    agentId?: number;
  };
  updatedAt: string;
}

/**
 * 商户费率配置 DTO
 */
export interface MerchantFeeConfigDTO {
  merchantId: number;
  merchantNo: string;
  defaultFeeRate: number;
  feeConfig: Array<{
    paymentMethod: string;
    channelType: string;
    feeRate: number;
    fixedFee: number;
    minFee: number;
    maxFee: number;
  }>;
  specialRules: Array<{
    ruleName: string;
    condition: string;
    feeRate: number;
    fixedFee: number;
  }>;
  updatedAt: string;
}

/**
 * 商户渠道配置 DTO
 */
export interface MerchantChannelConfigDTO {
  merchantId: number;
  merchantNo: string;
  enabledChannels: Array<{
    channelId: string;
    channelName: string;
    channelType: string;
    priority: number;
    enabled: boolean;
  }>;
  routingRules: Array<{
    ruleName: string;
    priority: number;
    conditions: any;
    actions: any;
  }>;
  channelLimits: Array<{
    channelId: string;
    dailyLimit: number;
    singleLimit: number;
    monthlyLimit?: number;
  }>;
  updatedAt: string;
}

/**
 * 商户报告 DTO
 */
export interface MerchantReportDTO {
  merchantId?: number;
  reportType: ReportType;
  timeRange?: 'today' | 'week' | 'month' | 'quarter' | 'year';
  startTime?: string;
  endTime?: string;
  format?: 'excel' | 'csv' | 'pdf';
  includeDetails?: boolean;
  fields?: string[];
}

/**
 * 商户导出 DTO
 */
export interface MerchantExportDTO {
  merchantId?: number;
  status?: MerchantStatus;
  riskLevel?: MerchantRiskLevel;
  startTime?: string;
  endTime?: string;
  format?: 'excel' | 'csv' | 'pdf';
  includeDetails?: boolean;
  fields?: string[];
}

/**
 * 批量商户操作请求 DTO
 */
export interface BatchMerchantOperationDTO {
  operation: 'ACTIVATE' | 'SUSPEND' | 'DELETE' | 'UPDATE_LIMITS';
  merchantIds: number[];
  parameters?: {
    reason?: string;
    dailyLimit?: number;
    singleLimit?: number;
    feeRate?: number;
  };
}

/**
 * 批量商户操作响应 DTO
 */
export interface BatchMerchantOperationResponse {
  operationId: string;
  operation: string;
  results: Array<{
    merchantId: number;
    success: boolean;
    error?: string;
  }>;
  summary: {
    total: number;
    success: number;
    failed: number;
  };
  operatedAt: string;
}

// ========================================
// 列表响应类型
// ========================================

/**
 * 商户列表响应
 */
export interface MerchantListResponse {
  merchants: Merchant[];
  total: number;
  pageNum: number;
  pageSize: number;
}

/**
 * 商户申请列表响应
 */
export interface MerchantApplicationListResponse {
  applications: MerchantApplication[];
  total: number;
  pageNum: number;
  pageSize: number;
}

// ========================================
// 通用响应类型
// ========================================

/**
 * API 响应
 */
export interface ApiResponse<T = any> {
  code: number;
  message: string;
  data: T;
  requestId?: string;
  timestamp: number;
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
 * 表单验证器类型
 */
export type Validator<T = any> = (value: T) => string | null;

/**
 * 转换器类型
 */
export type Transformer<T = any, R = any> = (value: T) => R;