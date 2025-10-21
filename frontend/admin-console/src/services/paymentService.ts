/**
 * 支付服务 API 集成
 *
 * 提供支付相关的所有API调用方法
 */

import {
  PaymentTransaction,
  PaymentRefund,
  PaymentChannel,
  CreatePaymentRequest,
  CreatePaymentResponse,
  PaymentQueryRequest,
  PaymentQueryResponse,
  PaymentDetailDTO,
  RefundRequest,
  RefundResponse,
  RefundQueryRequest,
  RefundQueryResponse,
  PaymentStatisticsQueryDTO,
  PaymentStatisticsDTO,
  AvailableChannelsQueryDTO,
  AvailableChannelsResponseDTO,
  PaymentExportDTO,
  RefundExportDTO,
  BatchPaymentQueryDTO,
  BatchPaymentQueryResponse,
  BatchRefundCreateDTO,
  BatchRefundCreateResponse,
  ApiResponse,
  SuccessResponse,
  ErrorResponse,
} from '@/types/payment';

// API 基础配置
const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8080';
const API_VERSION = '/api/v1';

// 通用 API 配置
const DEFAULT_TIMEOUT = 30000; // 30秒
const DEFAULT_RETRY_ATTEMPTS = 3;
const DEFAULT_RETRY_DELAY = 1000; // 1秒

/**
 * API 客端配置
 */
interface ApiClientConfig {
  baseURL: string;
  timeout: number;
  retryAttempts: number;
  retryDelay: number;
  headers?: Record<string, string>;
}

/**
 * API 错误类
 */
export class ApiError extends Error {
  constructor(
    public code: string,
    public message: string,
    public details?: any,
    public statusCode?: number
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

/**
 * API 客端类
 */
class ApiClient {
  private config: ApiClientConfig;

  constructor(config: Partial<ApiClientConfig> = {}) {
    this.config = {
      baseURL: API_BASE_URL + API_VERSION,
      timeout: DEFAULT_TIMEOUT,
      retryAttempts: DEFAULT_RETRY_ATTEMPTS,
      retryDelay: DEFAULT_RETRY_DELAY,
      ...config,
    };
  }

  /**
   * 获取请求头
   */
  private getHeaders(): Record<string, string> {
    const headers: Record<string, string> = {
      'Content-Type': 'application/json',
      'Accept': 'application/json',
    };

    // 从 localStorage 获取认证 token
    const token = localStorage.getItem('authToken');
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    // 添加自定义头
    if (this.config.headers) {
      Object.assign(headers, this.config.headers);
    }

    return headers;
  }

  /**
   * 处理 API 响应
   */
  private async handleResponse<T>(response: Response): Promise<T> {
    const contentType = response.headers.get('content-type');
    const isJson = contentType?.includes('application/json');

    if (!response.ok) {
      let errorData: any;
      try {
        if (isJson) {
          errorData = await response.json();
        } else {
          errorData = { message: response.statusText };
        }
      } catch {
        errorData = { message: 'Unknown error' };
      }

      throw new ApiError(
        errorData.code || 'API_ERROR',
        errorData.message || 'API request failed',
        errorData.details,
        response.status
      );
    }

    if (isJson) {
      const data = await response.json();
      return data;
    }

    return response.text() as T;
  }

  /**
   * HTTP GET 请求
   */
  async get<T = any>(
    path: string,
    params?: Record<string, any>,
    config?: Partial<RequestInit>
  ): Promise<T> {
    const url = new URL(path, this.config.baseURL);

    if (params) {
      Object.entries(params).forEach(([key, value]) => {
        if (value !== undefined && value !== null) {
          url.searchParams.append(key, String(value));
        }
      });
    }

    return this.request(url.toString(), {
      method: 'GET',
      ...config,
    });
  }

  /**
   * HTTP POST 请求
   */
  async post<T = any>(
    path: string,
    data?: any,
    config?: Partial<RequestInit>
  ): Promise<T> {
    return this.request(path, {
      method: 'POST',
      body: data ? JSON.stringify(data) : undefined,
      ...config,
    });
  }

  /**
   * HTTP PUT 请求
   */
  async put<T = any>(
    path: string,
    data?: any,
    config?: Partial<RequestInit>
  ): Promise<T> {
    return this.request(path, {
      method: 'PUT',
      body: data ? JSON.stringify(data) : undefined,
      ...config,
    });
  }

  /**
   * HTTP DELETE 请求
   */
  async delete<T = any>(
    path: string,
    config?: Partial<RequestInit>
  ): Promise<T> {
    return this.request(path, {
      method: 'DELETE',
      ...config,
    });
  }

  /**
   * 通用请求方法
   */
  private async request<T = any>(
    url: string,
    config: RequestInit = {}
  ): Promise<T> {
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), this.config.timeout);

    try {
      const response = await fetch(url, {
        ...config,
        headers: {
          ...this.getHeaders(),
          ...config.headers,
        },
        signal: controller.signal,
      });

      clearTimeout(timeoutId);
      return await this.handleResponse<T>(response);
    } catch (error) {
      clearTimeout(timeoutId);

      if (error instanceof Error) {
        if (error.name === 'AbortError') {
          throw new ApiError('TIMEOUT', 'Request timeout');
        }
        throw error;
      }

      throw new ApiError('UNKNOWN_ERROR', 'Unknown error occurred');
    }
  }
}

// 创建 API 客端实例
const apiClient = new ApiClient();

/**
 * 支付服务类
 */
export class PaymentService {
  /**
   * 创建支付
   */
  async createPayment(request: CreatePaymentRequest): Promise<SuccessResponse<CreatePaymentResponse>> {
    try {
      return await apiClient.post<SuccessResponse<CreatePaymentResponse>>(
        '/payment/create',
        request
      );
    } catch (error) {
      console.error('Create payment failed:', error);
      throw error;
    }
  }

  /**
   * 查询支付状态
   */
  async queryPaymentStatus(transactionId: string): Promise<SuccessResponse<PaymentDetailDTO>> {
    try {
      return await apiClient.get<SuccessResponse<PaymentDetailDTO>>(
        `/payment/status/${transactionId}`
      );
    } catch (error) {
      console.error('Query payment status failed:', error);
      throw error;
    }
  }

  /**
   * 查询订单支付状态
   */
  async queryOrderPaymentStatus(orderId: string): Promise<SuccessResponse<PaymentDetailDTO>> {
    try {
      return await apiClient.get<SuccessResponse<PaymentDetailDTO>>(
        `/payment/order/${orderId}/status`
      );
    } catch (error) {
      console.error('Query order payment status failed:', error);
      throw error;
    }
  }

  /**
   * 获取支付详情
   */
  async getPaymentDetail(transactionId: string): Promise<SuccessResponse<PaymentDetailDTO>> {
    try {
      return await apiClient.get<SuccessResponse<PaymentDetailDTO>>(
        `/payment/detail/${transactionId}`
      );
    } catch (error) {
      console.error('Get payment detail failed:', error);
      throw error;
    }
  }

  /**
   * 搜索支付交易
   */
  async searchPayments(query: PaymentQueryRequest): Promise<SuccessResponse<PaymentQueryResponse>> {
    try {
      return await apiClient.post<SuccessResponse<PaymentQueryResponse>>(
        '/payment/search',
        query
      );
    } catch (error) {
      console.error('Search payments failed:', error);
      throw error;
    }
  }

  /**
   * 批量查询支付状态
   */
  async batchQueryPaymentStatus(
    transactionIds: string[]
  ): Promise<SuccessResponse<BatchPaymentQueryResponse>> {
    try {
      return await apiClient.post<SuccessResponse<BatchPaymentQueryResponse>>(
        '/payment/batch/status',
        { transactionIds }
      );
    } catch (error) {
      console.error('Batch query payment status failed:', error);
      throw error;
    }
  }

  /**
   * 创建退款
   */
  async createRefund(request: RefundRequest): Promise<SuccessResponse<RefundResponse>> {
    try {
      return await apiClient.post<SuccessResponse<RefundResponse>>(
        '/payment/refund',
        request
      );
    } catch (error) {
      console.error('Create refund failed:', error);
      throw error;
    }
  }

  /**
   * 查询退款状态
   */
  async queryRefundStatus(refundId: string): Promise<SuccessResponse<any>> {
    try {
      return await apiClient.get<SuccessResponse<any>>(
        `/payment/refund/${refundId}/status`
      );
    } catch (error) {
      console.error('Query refund status failed:', error);
      throw error;
    }
  }

  /**
   * 获取退款记录
   */
  async getPaymentRefunds(
    originalTransactionId: string
  ): Promise<SuccessResponse<PaymentRefund[]>> {
    try {
      return await apiClient.get<SuccessResponse<PaymentRefund[]>>(
        `/payment/transaction/${originalTransactionId}/refunds`
      );
    } catch (error) {
      console.error('Get payment refunds failed:', error);
      throw error;
    }
  }

  /**
   * 取消支付
   */
  async cancelPayment(
    transactionId: string,
    reason: string
  ): Promise<SuccessResponse<boolean>> {
    try {
      return await apiClient.post<SuccessResponse<boolean>>(
        `/payment/cancel/${transactionId}`,
        { reason }
      );
    } catch (error) {
      console.error('Cancel payment failed:', error);
      throw error;
    }
  }

  /**
   * 获取支付列表
   */
  async getPayments(query: PaymentQueryRequest): Promise<SuccessResponse<PaymentQueryResponse>> {
    try {
      const params = new URLSearchParams();

      Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null) {
          params.append(key, String(value));
        }
      });

      const queryString = params.toString();
      const url = `/payment/list${queryString ? `?${queryString}` : ''}`;

      return await apiClient.get<SuccessResponse<PaymentQueryResponse>>(url);
    } catch (error) {
      console.error('Get payments failed:', error);
      throw error;
    }
  }

  /**
   * 获取退款列表
   */
  async getRefunds(query: RefundQueryRequest): Promise<SuccessResponse<RefundQueryResponse>> {
    try {
      const params = new URLSearchParams();

      Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null) {
          params.append(key, String(value));
        }
      });

      const queryString = params.toString();
      const url = `/payment/refunds${queryString ? `?${queryString}` : ''}`;

      return await apiClient.get<SuccessResponse<RefundQueryResponse>>(url);
    } catch (error) {
      console.error('Get refunds failed:', error);
      throw error;
    }
  }

  /**
   * 获取支付统计
   */
  async getStatistics(
    query: PaymentStatisticsQueryDTO
  ): Promise<SuccessResponse<PaymentStatisticsDTO>> {
    try {
      return await apiClient.post<SuccessResponse<PaymentStatisticsDTO>>(
        '/payment/statistics',
        query
      );
    } catch (error) {
      console.error('Get statistics failed:', error);
      throw error;
    }
  }

  /**
   * 获取可用支付渠道
   */
  async getAvailableChannels(
    merchantId: number,
    paymentMethod: string,
    amount?: number
  ): Promise<SuccessResponse<AvailableChannelsResponseDTO>> {
    try {
      const query: AvailableChannelsQueryDTO = {
        merchantId,
        paymentMethod,
      };

      if (amount) {
        query.amount = amount;
      }

      return await apiClient.post<SuccessResponse<AvailableChannelsResponseDTO>>(
        '/payment/channels/available',
        query
      );
    } catch (error) {
      console.error('Get available channels failed:', error);
      throw error;
    }
  }

  /**
   * 获取支付配置
   */
  async getPaymentConfig(merchantId: number): Promise<SuccessResponse<any>> {
    try {
      return await apiClient.get<SuccessResponse<any>>(
        `/payment/config/${merchantId}`
      );
    } catch (error) {
      console.error('Get payment config failed:', error);
      throw error;
    }
  }

  /**
   * 验证支付请求
   */
  async validatePaymentRequest(
    request: CreatePaymentRequest
  ): Promise<SuccessResponse<any>> {
    try {
      return await apiClient.post<SuccessResponse<any>>(
        '/payment/validate',
        request
      );
    } catch (error) {
      console.error('Validate payment request failed:', error);
      throw error;
    }
  }

  /**
   * 获取支付路由信息
   */
  async getPaymentRouting(
    merchantId: number,
    paymentMethod: string,
    amount: number
  ): Promise<SuccessResponse<any>> {
    try {
      return await apiClient.get<SuccessResponse<any>>(
        `/payment/routing`,
        {
          merchantId,
          paymentMethod,
          amount,
        }
      );
    } catch (error) {
      console.error('Get payment routing failed:', error);
      throw error;
    }
  }

  /**
   * 处理支付回调
   */
  async processPaymentCallback(
    transactionId: string,
    params: {
      channelTransactionId?: string;
      status?: string;
      actualAmount?: number;
      feeAmount?: number;
      failureReason?: string;
    }
  ): Promise<SuccessResponse<any>> {
    try {
      return await apiClient.post<SuccessResponse<any>>(
        `/payment/callback/${transactionId}`,
        params
      );
    } catch (error) {
      console.error('Process payment callback failed:', error);
      throw error;
    }
  }

  /**
   * 处理退款回调
   */
  async processRefundCallback(
    refundId: string,
    params: {
      channelRefundId?: string;
      status?: string;
      failureReason?: string;
    }
  ): Promise<SuccessResponse<any>> {
    try {
      return await apiClient.post<SuccessResponse<any>>(
        `/payment/refund/callback/${refundId}`,
        params
      );
    } catch (error) {
      console.error('Process refund callback failed:', error);
      throw error;
    }
  }

  /**
   * 支付健康检查
   */
  async healthCheck(): Promise<SuccessResponse<any>> {
    try {
      return await apiClient.get<SuccessResponse<any>>('/payment/health');
    } catch (error) {
      console.error('Health check failed:', error);
      throw error;
    }
  }

  /**
   * 导出支付数据
   */
  async exportPayments(query: PaymentExportDTO): Promise<void> {
    try {
      const response = await apiClient.post<Blob>('/payment/export', query);

      // 创建下载链接
      const blob = response.data;
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;

      // 设置文件名
      const filename = `payments_export_${new Date().toISOString().split('T')[0]}.${query.format || 'xlsx'}`;
      link.download = filename;

      // 触发下载
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);

      // 清理对象 URL
      window.URL.revokeObjectURL(url);
    } catch (error) {
      console.error('Export payments failed:', error);
      throw error;
    }
  }

  /**
   * 导出退款数据
   */
  async exportRefunds(query: RefundExportDTO): Promise<void> {
    try {
      const response = await apiClient.post<Blob>('/payment/refunds/export', query);

      // 创建下载链接
      const blob = response.data;
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;

      // 设置文件名
      const filename = `refunds_export_${new Date().toISOString().split('T')[0]}.${query.format || 'xlsx'}`;
      link.download = filename;

      // 触发下载
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);

      // 清理对象 URL
      window.URL.revokeObjectURL(url);
    } catch (error) {
      console.error('Export refunds failed:', error);
      throw error;
    }
  }

  /**
   * 批量创建退款
   */
  async batchCreateRefunds(
    request: BatchRefundCreateDTO
  ): Promise<SuccessResponse<BatchRefundCreateResponse>> {
    try {
      return await apiClient.post<SuccessResponse<BatchRefundCreateResponse>>(
        '/payment/refunds/batch',
        request
      );
    } catch (error) {
      console.error('Batch create refunds failed:', error);
      throw error;
    }
  }

  /**
   * 批量查询支付状态
   */
  async batchQueryPaymentStatus(
    request: BatchPaymentQueryDTO
  ): Promise<SuccessResponse<BatchPaymentQueryResponse>> {
    try {
      return await apiClient.post<SuccessResponse<BatchPaymentQueryResponse>>(
        '/payment/batch/status',
        request
      );
    } catch (error) {
      console.error('Batch query payment status failed:', error);
      throw error;
    }
  }
}

// 导出服务实例
export const paymentService = new PaymentService();

// 导出类型和服务类
export {
  ApiClient,
  ApiError,
  PaymentService,
};

export default paymentService;