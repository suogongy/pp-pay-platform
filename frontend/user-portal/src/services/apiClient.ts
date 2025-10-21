/**
 * API客户端 - 通用的HTTP请求客户端
 */

import { ApiResponse, BaseResponse } from '@/types';

// 请求配置接口
export interface RequestConfig {
  timeout?: number;
  retries?: number;
  headers?: Record<string, string>;
  params?: Record<string, string>;
  responseType?: 'json' | 'text' | 'blob';
}

// 响应拦截器
export interface ResponseInterceptor {
  (response: Response): Response | Promise<Response>;
}

// 错误处理函数
export type ErrorHandler = (error: Error) => Error | Promise<Error>;

// API请求选项
export interface ApiRequestOptions extends RequestInit {
  config?: RequestConfig;
  interceptors?: {
    response?: ResponseInterceptor[];
    error?: ErrorHandler[];
  };
}

// API客户端类
class ApiClient {
  private baseURL: string;
  private defaultConfig: RequestConfig;
  private interceptors: {
    response: ResponseInterceptor[];
    error: ErrorHandler[];
  };

  constructor(baseURL: string = '/api', defaultConfig: RequestConfig = {}) {
    this.baseURL = baseURL;
    this.defaultConfig = {
      timeout: 30000, // 30秒
      retries: 3,
      headers: {
        'Content-Type': 'application/json',
        'X-Requested-With': 'XMLHttpRequest'
      },
      ...defaultConfig
    };
    this.interceptors = {
      response: [],
      error: []
    };
  }

  /**
   * 设置默认配置
   */
  setDefaultConfig(config: Partial<RequestConfig>): void {
    this.defaultConfig = { ...this.defaultConfig, ...config };
  }

  /**
   * 添加响应拦截器
   */
  addResponseInterceptor(interceptor: ResponseInterceptor): void {
    this.interceptors.response.push(interceptor);
  }

  /**
   * 添加错误拦截器
   */
  addErrorInterceptor(interceptor: ErrorHandler): void {
    this.interceptors.error.push(interceptor);
  }

  /**
   * 发送HTTP请求
   */
  async request<T = any>(
    url: string,
    options: ApiRequestOptions = {}
  ): Promise<T> {
    const finalConfig = { ...this.defaultConfig, ...options.config };
    const finalInterceptors = {
      response: [...this.interceptors.response, ...(options.interceptors?.response || [])],
      error: [...this.interceptors.error, ...(options.interceptors?.error || [])]
    };

    // 构建完整URL
    const fullURL = this.buildURL(url, finalConfig.params);

    // 构建请求头
    const headers = {
      ...finalConfig.headers,
      ...options.headers,
    };

    // 添加认证Token
    const token = this.getAuthToken();
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    // 添加CSRF Token
    const csrfToken = this.getCSRFToken();
    if (csrfToken) {
      headers['X-CSRF-Token'] = csrfToken;
    }

    // 添加请求ID
    headers['X-Request-ID'] = this.generateRequestId();

    // 创建AbortController
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), finalConfig.timeout);

    try {
      // 发送请求
      let response = await fetch(fullURL, {
        ...options,
        headers,
        signal: controller.signal,
      });

      // 清除超时
      clearTimeout(timeoutId);

      // 应用响应拦截器
      for (const interceptor of finalInterceptors.response) {
        response = await interceptor(response);
      }

      // 检查HTTP状态
      if (!response.ok) {
        throw new Error(`HTTP ${response.status}: ${response.statusText}`);
      }

      // 解析响应数据
      let data: T;
      if (finalConfig.responseType === 'json') {
        data = await response.json();
      } else if (finalConfig.responseType === 'text') {
        data = (await response.text()) as T;
      } else if (finalConfig.responseType === 'blob') {
        data = (await response.blob()) as T;
      } else {
        data = await response.json();
      }

      // 检查业务状态
      if (this.isApiResponse(data)) {
        if (!data.success) {
          throw new Error(data.message || '请求失败');
        }
        return data.data || data;
      }

      return data;
    } catch (error) {
      // 清除超时
      clearTimeout(timeoutId);

      // 应用错误拦截器
      let processedError = error as Error;
      for (const interceptor of finalInterceptors.error) {
        processedError = await interceptor(processedError);
      }

      // 带重试的逻辑
      if (this.shouldRetry(processedError, options.config?.retries)) {
        const retryConfig = { ...finalConfig, retries: (finalConfig.retries || 3) - 1 };
        await this.delay(Math.pow(2, 3 - retryConfig.retries) * 1000);
        return this.request<T>(url, { ...options, config: retryConfig });
      }

      throw processedError;
    }
  }

  /**
   * GET请求
   */
  async get<T = any>(url: string, config?: RequestConfig): Promise<T> {
    return this.request<T>(url, { method: 'GET', config });
  }

  /**
   * POST请求
   */
  async post<T = any>(url: string, data?: any, config?: RequestConfig): Promise<T> {
    return this.request<T>(url, {
      method: 'POST',
      body: data ? JSON.stringify(data) : undefined,
      config
    });
  }

  /**
   * PUT请求
   */
  async put<T = any>(url: string, data?: any, config?: RequestConfig): Promise<T> {
    return this.request<T>(url, {
      method: 'PUT',
      body: data ? JSON.stringify(data) : undefined,
      config
    });
  }

  /**
   * PATCH请求
   */
  async patch<T = any>(url: string, data?: any, config?: RequestConfig): Promise<T> {
    return this.request<T>(url, {
      method: 'PATCH',
      body: data ? JSON.stringify(data) : undefined,
      config
    });
  }

  /**
   * DELETE请求
   */
  async delete<T = any>(url: string, config?: RequestConfig): Promise<T> {
    return this.request<T>(url, { method: 'DELETE', config });
  }

  /**
   * 构建URL
   */
  private buildURL(url: string, params?: Record<string, string>): string {
    let fullURL = url.startsWith('http') ? url : `${this.baseURL}${url}`;

    if (params) {
      const searchParams = new URLSearchParams(params);
      const separator = fullURL.includes('?') ? '&' : '?';
      fullURL = `${fullURL}${separator}${searchParams.toString()}`;
    }

    return fullURL;
  }

  /**
   * 判断是否应该重试
   */
  private shouldRetry(error: Error, maxRetries?: number): boolean {
    if (maxRetries !== undefined && maxRetries <= 0) {
      return false;
    }

    // 不应该重试的错误
    const nonRetryableErrors = [
      'HTTP 400',
      'HTTP 401',
      'HTTP 403',
      'HTTP 404',
      'HTTP 422',
      'HTTP 429',
      '请求被中止',
      '请求失败'
    ];

    return !nonRetryableErrors.some(nonRetryableError =>
      error.message.includes(nonRetryableError)
    );
  }

  /**
   * 延迟函数
   */
  private delay(ms: number): Promise<void> {
    return new Promise(resolve => setTimeout(resolve, ms));
  }

  /**
   * 获取认证Token
   */
  private getAuthToken(): string | null {
    if (typeof localStorage !== 'undefined') {
      return localStorage.getItem('auth_token') ||
             sessionStorage.getItem('auth_token');
    }
    return null;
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
   * 生成请求ID
   */
  private generateRequestId(): string {
    return `${Date.now()}-${Math.random().toString(36).substr(2, 9)}`;
  }

  /**
   * 判断是否为API响应格式
   */
  private isApiResponse(data: any): data is BaseResponse {
    return data && typeof data === 'object' && 'success' in data;
  }
}

// 创建默认的API客户端实例
export const apiClient = new ApiClient();

// 添加默认的响应拦截器
apiClient.addResponseInterceptor(async (response: Response) => {
  // 记录响应时间
  const responseTime = response.headers.get('X-Response-Time');
  if (responseTime) {
    console.log(`Response time: ${responseTime}ms`);
  }
  return response;
});

// 添加默认的错误拦截器
apiClient.addErrorInterceptor((error: Error) => {
  // 记录错误
  console.error('API Error:', error);

  // 如果是认证错误，清除本地存储的Token
  if (error.message.includes('HTTP 401')) {
    if (typeof localStorage !== 'undefined') {
      localStorage.removeItem('auth_token');
      sessionStorage.removeItem('auth_token');
    }

    // 可以在这里触发重新登录逻辑
    // 例如：window.location.href = '/login';
  }

  return error;
});

export default apiClient;