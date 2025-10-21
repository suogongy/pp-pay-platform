// 订单状态枚举
export type OrderStatus =
  | 'PENDING'
  | 'PAYING'
  | 'PAID'
  | 'PAYMENT_FAILED'
  | 'CANCELLED'
  | 'REFUNDING'
  | 'REFUNDED'
  | 'COMPLETED';

// 支付状态枚举
export type PaymentStatus =
  | 'PENDING'
  | 'SUCCESS'
  | 'FAILED'
  | 'CANCELLED';

// 订单项接口
export interface OrderItemDTO {
  orderItemId: string;
  orderId: string;
  productId: string;
  productName: string;
  productDescription?: string;
  productImageUrl?: string;
  productCategory?: string;
  productSpecification?: string;
  productAttributes?: string;
  unitPrice: number;
  quantity: number;
  totalPrice: number;
  createdAt: string;
  updatedAt: string;
}

// 订单支付接口
export interface OrderPaymentDTO {
  orderPaymentId: string;
  orderId: string;
  paymentTransactionId: string;
  amount: number;
  currency: string;
  status: PaymentStatus;
  statusDescription?: string;
  paidAmount?: number;
  paidAt?: string;
  failedAt?: string;
  failureReason?: string;
  createdAt: string;
  updatedAt: string;
}

// 订单DTO接口
export interface OrderDTO {
  orderId: string;
  merchantId: number;
  merchantOrderId: string;
  userId?: string;
  subject: string;
  description?: string;
  orderAmount: number;
  currency: string;
  status: OrderStatus;
  statusDescription?: string;
  paymentTransactionId?: string;
  expiredAt?: string;
  createdAt: string;
  updatedAt: string;
  completedAt?: string;
  cancelledAt?: string;
  cancelReason?: string;
  metadata?: string;
  orderItems?: OrderItemDTO[];
  orderPayments?: OrderPaymentDTO[];
}

// 创建订单项请求
export interface CreateOrderItemRequest {
  productId: string;
  productName: string;
  unitPrice: number;
  quantity: number;
  totalPrice: number;
  productDescription?: string;
  productImageUrl?: string;
  productCategory?: string;
  productSpecification?: string;
  productAttributes?: string;
}

// 创建订单请求
export interface CreateOrderRequest {
  merchantId: number;
  merchantOrderId: string;
  userId?: string;
  subject: string;
  description?: string;
  orderAmount: number;
  currency: string;
  expiredAt?: string;
  metadata?: string;
  orderItems?: CreateOrderItemRequest[];
}

// 取消订单请求
export interface CancelOrderRequest {
  cancelReason: string;
}

// 退款请求
export interface RefundRequest {
  refundId: string;
  refundAmount: number;
  refundReason: string;
}

// 订单统计信息
export interface OrderStatistics {
  totalOrders: number;
  paidAmount: number;
  pendingAmount: number;
  recentPaidAmount: number;
  userTotalOrders: number;
  userPaidAmount: number;
  userRecentPaidAmount: number;
}

// 订单统计DTO
export interface OrderStatisticsDTO {
  totalOrders: number;
  paidAmount: number;
  pendingAmount: number;
  recentPaidAmount: number;
  userTotalOrders: number;
  userPaidAmount: number;
  userRecentPaidAmount: number;
}

// 分页响应
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

// API响应基础接口
export interface ApiResponse<T> {
  success: boolean;
  data?: T;
  message?: string;
  code?: number;
  error?: {
    type: string;
    details: Array<{
      field: string;
      message: string;
    }>;
  };
  timestamp?: number;
  requestId?: string;
}

// 订单查询参数
export interface OrderQueryParams {
  merchantId?: number;
  userId?: string;
  status?: OrderStatus;
  startTime?: string;
  endTime?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

// 订单事件类型
export type OrderEventType =
  | 'ORDER_CREATED'
  | 'ORDER_PAID'
  | 'ORDER_CANCELLED'
  | 'ORDER_PAYMENT_STARTED'
  | 'ORDER_PAYMENT_FAILED'
  | 'ORDER_ITEM_ADDED'
  | 'ORDER_REFUND_REQUESTED'
  | 'ORDER_REFUND_COMPLETED'
  | 'ORDER_EXPIRED'
  | 'ORDER_COMPLETED';

// 订单事件数据
export interface OrderEvent {
  eventId: string;
  eventType: OrderEventType;
  aggregateId: string;
  aggregateType: string;
  eventData: any;
  metadata?: any;
  occurredAt: string;
  version: number;
}

// 订单表单验证规则
export interface OrderValidationRules {
  subject: {
    required: boolean;
    minLength: number;
    maxLength: number;
  };
  description: {
    required: boolean;
    maxLength: number;
  };
  orderAmount: {
    required: boolean;
    min: number;
    max: number;
  };
  currency: {
    required: boolean;
    allowed: string[];
  };
  merchantOrderId: {
    required: boolean;
    minLength: number;
    maxLength: number;
    pattern: string;
  };
}

// 订单表单错误
export interface OrderFormErrors {
  subject?: string;
  description?: string;
  orderAmount?: string;
  currency?: string;
  merchantOrderId?: string;
  orderItems?: {
    [key: number]: {
      productName?: string;
      unitPrice?: string;
      quantity?: string;
    };
  };
}

// 订单创建表单数据
export interface OrderFormData {
  merchantId: number;
  merchantOrderId: string;
  subject: string;
  description: string;
  orderAmount: number;
  currency: string;
  expiredAt?: string;
  metadata?: string;
  orderItems: CreateOrderItemRequest[];
}

// 订单筛选器
export interface OrderFilter {
  status?: OrderStatus;
  dateRange?: {
    start: string;
    end: string;
  };
  amountRange?: {
    min: number;
    max: number;
  };
  merchantId?: number;
  userId?: string;
  keyword?: string;
}

// 导出订单配置
export interface OrderExportConfig {
  format: 'excel' | 'csv' | 'pdf';
  fields: string[];
  filters?: OrderFilter;
  dateRange?: {
    start: string;
    end: string;
  };
}

// 订单操作日志
export interface OrderOperationLog {
  logId: string;
  orderId: string;
  operation: string;
  operatorId: string;
  operatorName: string;
  operationTime: string;
  description: string;
  beforeData?: any;
  afterData?: any;
}

// 订单汇总信息
export interface OrderSummary {
  totalOrders: number;
  totalAmount: number;
  paidOrders: number;
  paidAmount: number;
  pendingOrders: number;
  pendingAmount: number;
  cancelledOrders: number;
  cancelledAmount: number;
  refundedOrders: number;
  refundedAmount: number;
}

// 订单时间线事件
export interface OrderTimelineEvent {
  id: string;
  type: OrderEventType;
  title: string;
  description: string;
  timestamp: string;
  operator?: string;
  metadata?: any;
}

// 默认导出
export default {
  OrderStatus,
  PaymentStatus,
  OrderDTO,
  CreateOrderRequest,
  OrderFormData,
  OrderFilter,
  OrderStatistics
};