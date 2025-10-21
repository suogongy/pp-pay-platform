/**
 * 支付服务 - 封装支付相关的API调用
 */

import {
  PaymentRequest,
  PaymentResponse,
  PaymentRecord,
  PaymentQuery,
  PaymentQueryResult,
  RefundRequest,
  RefundRecord,
  PaymentStatistics,
  ApiResponse,
  PaymentStatus,
  PaymentMethod,
  BaseResponse,
  PageResponseDTO
} from '@/types';

// API基础URL
const API_BASE_URL = '/api/payment';

// 请求配置
interface RequestConfig {
  timeout?: number;
  retries?: number;
  headers?: Record<string, string>;
}

// 支付服务类
class PaymentService {
  private defaultConfig: RequestConfig = {
    timeout: 30000, // 30秒
    retries: 3,
    headers: {
      'Content-Type': 'application/json',
      'X-Requested-With': 'XMLHttpRequest'
    }
  };

  /**
   * 发送HTTP请求的通用方法
   */
  private async request<T>(
    url: string,
    options: RequestInit = {},
    config: RequestConfig = {}
  ): Promise<T> {
    const finalConfig = { ...this.defaultConfig, ...config };
    const finalUrl = url.startsWith('http') ? url : `${API_BASE_URL}${url}`;

    // 构建请求头
    const headers = {
      ...finalConfig.headers,
      ...options.headers,
    };

    // 添加CSRF Token（如果存在）
    const csrfToken = this.getCSRFToken();
    if (csrfToken) {
      headers['X-CSRF-Token'] = csrfToken;
    }

    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), finalConfig.timeout);

    try {
      const response = await fetch(finalUrl, {
        ...options,
        headers,
        signal: controller.signal,
      });

      clearTimeout(timeoutId);

      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`);
      }

      const data = await response.json();

      // 检查业务状态
      if (!data.success) {
        throw new Error(data.message || '请求失败');
      }

      return data;
    } catch (error) {
      clearTimeout(timeoutId);

      if (error instanceof Error) {
        if (error.name === 'AbortError') {
          throw new Error('请求超时，请稍后重试');
        }
        throw error;
      }

      throw new Error('网络错误，请检查网络连接');
    }
  }

  /**
   * 带重试的请求方法
   */
  private async requestWithRetry<T>(
    url: string,
    options: RequestInit = {},
    config: RequestConfig = {}
  ): Promise<T> {
    const finalConfig = { ...this.defaultConfig, ...config };
    const maxRetries = finalConfig.retries || 3;
    let lastError: Error;

    for (let i = 0; i <= maxRetries; i++) {
      try {
        return await this.request<T>(url, options, { ...finalConfig, retries: 0 });
      } catch (error) {
        lastError = error as Error;

        // 如果是最后一次尝试，或者错误不应该重试，直接抛出
        if (i === maxRetries || !this.shouldRetry(error as Error)) {
          throw error;
        }

        // 等待一段时间后重试
        await this.delay(Math.pow(2, i) * 1000); // 指数退避
      }
    }

    throw lastError!;
  }

  /**
   * 判断是否应该重试
   */
  private shouldRetry(error: Error): boolean {
    const retryableErrors = [
      '请求超时',
      '网络错误',
      '请求失败',
      '502 Bad Gateway',
      '503 Service Unavailable',
      '504 Gateway Timeout'
    ];

    return retryableErrors.some(retryableError =>
      error.message.includes(retryableError)
    );
  }

  /**
   * 延迟函数
   */
  private delay(ms: number): Promise<void> {
    return new Promise(resolve => setTimeout(resolve, ms));
  }

  /**
   * 获取CSRF Token
   */
  private getCSRFToken(): string | null {
    if (typeof document !== 'undefined') {
      const metaTag = document.querySelector('meta[name="csrf-token"]');
      return metaTag?.getAttribute('content') || null;
    }
    return null;
  }

  /**
   * 创建支付订单
   */
  async createPayment(request: PaymentRequest): Promise<ApiResponse<PaymentResponse>> {
    return this.requestWithRetry('/create', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  /**
   * 查询支付状态
   */
  async queryPaymentStatus(transactionId: string): Promise<ApiResponse<PaymentResponse>> {
    return this.request(`/status/${transactionId}`);
  }

  /**
   * 根据订单查询支付状态
   */
  async queryOrderPaymentStatus(orderId: string): Promise<ApiResponse<PaymentResponse>> {
    return this.request(`/order/${orderId}/status`);
  }

  /**
   * 申请退款
   */
  async createRefund(request: RefundRequest): Promise<ApiResponse<any>> {
    return this.requestWithRetry('/refund', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  /**
   * 查询退款状态
   */
  async queryRefundStatus(refundId: string): Promise<ApiResponse<any>> {
    return this.request(`/refund/${refundId}/status`);
  }

  /**
   * 取消支付
   */
  async cancelPayment(transactionId: string, reason: string): Promise<ApiResponse<boolean>> {
    return this.requestWithRetry(`/cancel/${transactionId}`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    });
  }

  /**
   * 搜索支付记录
   */
  async searchPayments(query: PaymentQuery): Promise<ApiResponse<PaymentQueryResult>> {
    const params = new URLSearchParams();

    if (query.customerId) params.append('customerId', query.customerId);
    if (query.merchantId) params.append('merchantId', query.merchantId.toString());
    if (query.orderId) params.append('orderId', query.orderId);
    if (query.transactionId) params.append('transactionId', query.transactionId);
    if (query.status) params.append('status', query.status);
    if (query.paymentMethod) params.append('paymentMethod', query.paymentMethod);
    if (query.startDate) params.append('startDate', query.startDate);
    if (query.endDate) params.append('endDate', query.endDate);
    if (query.minAmount) params.append('minAmount', query.minAmount.toString());
    if (query.maxAmount) params.append('maxAmount', query.maxAmount.toString());
    if (query.page) params.append('page', query.page.toString());
    if (query.size) params.append('size', query.size.toString());
    if (query.sortBy) params.append('sortBy', query.sortBy);
    if (query.sortOrder) params.append('sortOrder', query.sortOrder);

    return this.request(`/search?${params.toString()}`, {
      method: 'POST',
    });
  }

  /**
   * 获取支付历史
   */
  async getPaymentHistory(params: {
    page?: number;
    size?: number;
    startDate?: string;
    endDate?: string;
    status?: PaymentStatus;
    paymentMethod?: string;
  } = {}): Promise<PageResponseDTO<PaymentRecord>> {
    const searchParams = new URLSearchParams();

    if (params.page) searchParams.append('page', params.page.toString());
    if (params.size) searchParams.append('size', params.size.toString());
    if (params.startDate) searchParams.append('startDate', params.startDate);
    if (params.endDate) searchParams.append('endDate', params.endDate);
    if (params.status) searchParams.append('status', params.status);
    if (params.paymentMethod) searchParams.append('paymentMethod', params.paymentMethod);

    return this.request(`/history?${searchParams.toString()}`);
  }

  /**
   * 批量查询支付状态
   */
  async batchQueryPaymentStatus(transactionIds: string[]): Promise<ApiResponse<PaymentResponse[]>> {
    return this.requestWithRetry('/batch/status', {
      method: 'POST',
      body: JSON.stringify(transactionIds),
    });
  }

  /**
   * 获取支付统计
   */
  async getMerchantPaymentStatistics(merchantId: number, days: number): Promise<ApiResponse<Record<string, any>>> {
    return this.request(`/statistics/merchant/${merchantId}?days=${days}`);
  }

  /**
   * 获取可用支付渠道
   */
  async getAvailableChannels(merchantId: number, paymentMethod: string): Promise<ApiResponse<PaymentMethod[]>> {
    return this.request(`/channels?merchantId=${merchantId}&paymentMethod=${paymentMethod}`);
  }

  /**
   * 验证支付请求
   */
  async validatePaymentRequest(request: PaymentRequest): Promise<ApiResponse<Record<string, any>>> {
    return this.request('/validate', {
      method: 'POST',
      body: JSON.stringify(request),
    });
  }

  /**
   * 获取支付路由信息
   */
  async getPaymentRouting(merchantId: number, paymentMethod: string, amount: number): Promise<ApiResponse<Record<string, any>>> {
    const params = new URLSearchParams({
      merchantId: merchantId.toString(),
      paymentMethod,
      amount: amount.toString(),
    });

    return this.request(`/routing?${params.toString()}`);
  }

  /**
   * 健康检查
   */
  async healthCheck(): Promise<ApiResponse<Record<string, any>>> {
    return this.request('/health');
  }

  /**
   * 获取支付配置
   */
  async getPaymentConfig(merchantId: number): Promise<ApiResponse<Record<string, any>>> {
    return this.request(`/config/${merchantId}`);
  }

  /**
   * 处理支付回调
   */
  async processPaymentCallback(
    transactionId: string,
    params: {
      channelTransactionId: string;
      status: string;
      actualAmount?: number;
      feeAmount?: number;
      failureReason?: string;
    }
  ): Promise<ApiResponse<Record<string, any>>> {
    const searchParams = new URLSearchParams({
      channelTransactionId: params.channelTransactionId,
      status: params.status,
    });

    if (params.actualAmount) searchParams.append('actualAmount', params.actualAmount.toString());
    if (params.feeAmount) searchParams.append('feeAmount', params.feeAmount.toString());
    if (params.failureReason) searchParams.append('failureReason', params.failureReason);

    return this.request(`/callback/${transactionId}?${searchParams.toString()}`, {
      method: 'POST',
    });
  }

  /**
   * 处理退款回调
   */
  async processRefundCallback(
    refundId: string,
    params: {
      channelRefundId: string;
      status: string;
      failureReason?: string;
    }
  ): Promise<ApiResponse<Record<string, any>>> {
    const searchParams = new URLSearchParams({
      channelRefundId: params.channelRefundId,
      status: params.status,
    });

    if (params.failureReason) searchParams.append('failureReason', params.failureReason);

    return this.request(`/refund/callback/${refundId}?${searchParams.toString()}`, {
      method: 'POST',
    });
  }

  /**
   * 根据订单查找支付记录
   */
  async findPaymentByOrder(orderId: string): Promise<ApiResponse<PaymentRecord>> {
    return this.request(`/by-order/${orderId}`);
  }

  /**
   * 生成支付二维码
   */
  async generatePaymentQR(transactionId: string): Promise<ApiResponse<{ qrCode: string; paymentUrl: string }>> {
    return this.request(`/qr/${transactionId}`);
  }

  /**
   * 获取支付详情
   */
  async getPaymentDetails(transactionId: string): Promise<ApiResponse<PaymentRecord>> {
    return this.request(`/details/${transactionId}`);
  }

  /**
   * 模拟支付状态更新（仅用于测试）
   */
  async simulatePaymentUpdate(transactionId: string, status: PaymentStatus): Promise<ApiResponse<PaymentResponse>> {
    return this.request(`/simulate/${transactionId}/status`, {
      method: 'POST',
      body: JSON.stringify({ status }),
    });
  }

  /**
   * 获取支持的支付方式
   */
  async getSupportedPaymentMethods(): Promise<ApiResponse<PaymentMethod[]>> {
    return this.request('/methods');
  }

  /**
   * 计算支付手续费
   */
  async calculatePaymentFee(amount: number, paymentMethod: string): Promise<ApiResponse<{ feeAmount: number; netAmount: number }>> {
    return this.request(`/fee/calculate?amount=${amount}&method=${paymentMethod}`);
  }

  /**
   * 获取支付限额信息
   */
  async getPaymentLimits(paymentMethod: string): Promise<ApiResponse<{ minAmount: number; maxAmount: number; dailyLimit: number }>> {
    return this.request(`/limits/${paymentMethod}`);
  }
}

// 创建单例实例
const paymentService = new PaymentService();

export default paymentService;

// 导出类型
export { PaymentService };