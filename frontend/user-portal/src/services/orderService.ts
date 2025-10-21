/**
 * 订单服务 - 封装订单相关的API调用
 */

import { apiClient } from './apiClient';
import { ApiResponse } from '@/types';

// 订单状态
export type OrderStatus =
  | 'CREATED'      // 已创建
  | 'PENDING'      // 待支付
  | 'PAID'         // 已支付
  | 'CANCELLED'    // 已取消
  | 'EXPIRED'      // 已过期
  | 'REFUNDED'     // 已退款
  | 'COMPLETED';   // 已完成

// 订单信息
export interface Order {
  orderId: string;                  // 订单ID
  merchantId: number;              // 商户ID
  customerId?: string;             // 客户ID
  merchantOrderId: string;         // 商户订单ID
  subject: string;                 // 订单主题
  description?: string;            // 订单描述
  totalAmount: number;             // 订单总金额
  currency: string;                // 货币类型
  status: OrderStatus;             // 订单状态
  paymentStatus?: string;          // 支付状态
  paymentMethod?: string;          // 支付方式
  transactionId?: string;          // 交易ID
  productInfo?: {                 // 商品信息
    productId: string;
    productName: string;
    quantity: number;
    unitPrice: number;
    totalPrice: number;
  }[];
  customerInfo?: {                 // 客户信息
    name: string;
    email: string;
    phone: string;
  };
  notifyUrl?: string;              // 异步通知URL
  returnUrl?: string;             // 同步返回URL
  createdAt: string;               // 创建时间
  updatedAt: string;               // 更新时间
  expiredAt?: string;              // 过期时间
  paidAt?: string;                 // 支付时间
  metadata?: Record<string, any>;  // 扩展元数据
}

// 订单创建请求
export interface CreateOrderRequest {
  merchantId: number;              // 商户ID
  merchantOrderId: string;         // 商户订单ID
  subject: string;                 // 订单主题
  description?: string;            // 订单描述
  totalAmount: number;             // 订单总金额
  currency: string;                // 货币类型
  productInfo?: {                 // 商品信息
    productId: string;
    productName: string;
    quantity: number;
    unitPrice: number;
  }[];
  customerInfo?: {                 // 客户信息
    name: string;
    email: string;
    phone: string;
  };
  notifyUrl?: string;              // 异步通知URL
  returnUrl?: string;             // 同步返回URL
  expireTime?: number;             // 过期时间（分钟）
  metadata?: Record<string, any>;  // 扩展元数据
}

// 订单查询参数
export interface OrderQuery {
  customerId?: string;             // 客户ID
  merchantId?: number;             // 商户ID
  merchantOrderId?: string;        // 商户订单ID
  status?: OrderStatus;            // 订单状态
  paymentStatus?: string;          // 支付状态
  startDate?: string;              // 开始时间
  endDate?: string;                // 结束时间
  minAmount?: number;              // 最小金额
  maxAmount?: number;              // 最大金额
  page?: number;                   // 页码
  size?: number;                   // 每页大小
  sortBy?: string;                 // 排序字段
  sortOrder?: 'asc' | 'desc';     // 排序方向
}

// 订单服务类
class OrderService {
  /**
   * 创建订单
   */
  async createOrder(request: CreateOrderRequest): Promise<ApiResponse<Order>> {
    return apiClient.post('/orders', request);
  }

  /**
   * 获取订单详情
   */
  async getOrder(orderId: string): Promise<ApiResponse<Order>> {
    return apiClient.get(`/orders/${orderId}`);
  }

  /**
   * 根据商户订单ID查询订单
   */
  async getOrderByMerchantOrder(merchantId: number, merchantOrderId: string): Promise<ApiResponse<Order>> {
    return apiClient.get(`/orders/merchant/${merchantId}/order/${merchantOrderId}`);
  }

  /**
   * 查询订单列表
   */
  async queryOrders(query: OrderQuery): Promise<ApiResponse<{ orders: Order[]; total: number }>> {
    const params = new URLSearchParams();

    if (query.customerId) params.append('customerId', query.customerId);
    if (query.merchantId) params.append('merchantId', query.merchantId.toString());
    if (query.merchantOrderId) params.append('merchantOrderId', query.merchantOrderId);
    if (query.status) params.append('status', query.status);
    if (query.paymentStatus) params.append('paymentStatus', query.paymentStatus);
    if (query.startDate) params.append('startDate', query.startDate);
    if (query.endDate) params.append('endDate', query.endDate);
    if (query.minAmount) params.append('minAmount', query.minAmount.toString());
    if (query.maxAmount) params.append('maxAmount', query.maxAmount.toString());
    if (query.page) params.append('page', query.page.toString());
    if (query.size) params.append('size', query.size.toString());
    if (query.sortBy) params.append('sortBy', query.sortBy);
    if (query.sortOrder) params.append('sortOrder', query.sortOrder);

    return apiClient.get(`/orders?${params.toString()}`);
  }

  /**
   * 取消订单
   */
  async cancelOrder(orderId: string, reason: string): Promise<ApiResponse<boolean>> {
    return apiClient.post(`/orders/${orderId}/cancel`, { reason });
  }

  /**
   * 确认订单
   */
  async confirmOrder(orderId: string): Promise<ApiResponse<boolean>> {
    return apiClient.post(`/orders/${orderId}/confirm`);
  }

  /**
   * 更新订单状态
   */
  async updateOrderStatus(orderId: string, status: OrderStatus): Promise<ApiResponse<boolean>> {
    return apiClient.put(`/orders/${orderId}/status`, { status });
  }

  /**
   * 获取订单统计
   */
  async getOrderStatistics(params: {
    merchantId?: number;
    customerId?: string;
    startDate?: string;
    endDate?: string;
    groupBy?: string[];
  }): Promise<ApiResponse<Record<string, any>>> {
    const searchParams = new URLSearchParams();

    if (params.merchantId) searchParams.append('merchantId', params.merchantId.toString());
    if (params.customerId) searchParams.append('customerId', params.customerId);
    if (params.startDate) searchParams.append('startDate', params.startDate);
    if (params.endDate) searchParams.append('endDate', params.endDate);
    if (params.groupBy) searchParams.append('groupBy', params.groupBy.join(','));

    return apiClient.get(`/orders/statistics?${searchParams.toString()}`);
  }

  /**
   * 获取订单支付信息
   */
  async getOrderPaymentInfo(orderId: string): Promise<ApiResponse<{
    transactionId?: string;
    paymentMethod?: string;
    paymentStatus?: string;
    paidAmount?: number;
    paidAt?: string;
  }>> {
    return apiClient.get(`/orders/${orderId}/payment`);
  }

  /**
   * 重新发送订单通知
   */
  async resendOrderNotification(orderId: string): Promise<ApiResponse<boolean>> {
    return apiClient.post(`/orders/${orderId}/notify/resend`);
  }

  /**
   * 获取订单历史记录
   */
  async getOrderHistory(orderId: string): Promise<ApiResponse<Array<{
    action: string;
    status: string;
    operator?: string;
    timestamp: string;
    remark?: string;
  }>>> {
    return apiClient.get(`/orders/${orderId}/history`);
  }

  /**
   * 创建订单快照（用于审计）
   */
  async createOrderSnapshot(orderId: string): Promise<ApiResponse<string>> {
    return apiClient.post(`/orders/${orderId}/snapshot`);
  }

  /**
   * 验证订单
   */
  async validateOrder(orderId: string): Promise<ApiResponse<{
    valid: boolean;
    issues?: string[];
    warnings?: string[];
  }>> {
    return apiClient.post(`/orders/${orderId}/validate`);
  }

  /**
   * 获取订单的可选操作
   */
  async getOrderActions(orderId: string): Promise<ApiResponse<string[]>> {
    return apiClient.get(`/orders/${orderId}/actions`);
  }

  /**
   * 批量查询订单
   */
  async batchQueryOrders(orderIds: string[]): Promise<ApiResponse<Order[]>> {
    return apiClient.post('/orders/batch', { orderIds });
  }

  /**
   * 导出订单数据
   */
  async exportOrders(query: OrderQuery, format: 'csv' | 'excel' | 'pdf' = 'csv'): Promise<Blob> {
    const params = new URLSearchParams();

    if (query.customerId) params.append('customerId', query.customerId);
    if (query.merchantId) params.append('merchantId', query.merchantId.toString());
    if (query.merchantOrderId) params.append('merchantOrderId', query.merchantOrderId);
    if (query.status) params.append('status', query.status);
    if (query.startDate) params.append('startDate', query.startDate);
    if (query.endDate) params.append('endDate', query.endDate);

    return apiClient.get(`/orders/export?${params.toString()}&format=${format}`, {
      responseType: 'blob'
    });
  }

  /**
   * 获取订单模板
   */
  async getOrderTemplate(): Promise<ApiResponse<{
    fields: Array<{
      name: string;
      type: string;
      required: boolean;
      label: string;
      description?: string;
      validation?: {
        min?: number;
        max?: number;
        pattern?: string;
      };
    }>;
  }>> {
    return apiClient.get('/orders/template');
  }

  /**
   * 预创建订单（获取订单信息，但不实际创建）
   */
  async preCreateOrder(request: CreateOrderRequest): Promise<ApiResponse<{
    estimatedAmount: number;
    estimatedFee: number;
    estimatedNetAmount: number;
    availablePaymentMethods: string[];
    orderPreview: Partial<Order>;
  }>> {
    return apiClient.post('/orders/precreate', request);
  }

  /**
   * 锁定订单（防止重复创建）
   */
  async lockOrder(merchantOrderId: string, merchantId: number): Promise<ApiResponse<string>> {
    return apiClient.post('/orders/lock', { merchantOrderId, merchantId });
  }

  /**
   * 解锁订单
   */
  async unlockOrder(lockId: string): Promise<ApiResponse<boolean>> {
    return apiClient.post(`/orders/unlock/${lockId}`);
  }

  /**
   * 同步订单状态（从外部系统同步）
   */
  async syncOrderStatus(orderId: string, externalStatus: string): Promise<ApiResponse<boolean>> {
    return apiClient.post(`/orders/${orderId}/sync`, { externalStatus });
  }
}

// 创建单例实例
const orderService = new OrderService();

export default orderService;

// 导出类型
export { OrderService };