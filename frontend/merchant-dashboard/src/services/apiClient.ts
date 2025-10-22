/**
 * API客户端配置
 * 提供HTTP请求的基础配置和拦截器
 */

import axios, { AxiosInstance, AxiosRequestConfig, AxiosResponse, AxiosError } from 'axios';

// API基础配置
const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8080';
const API_TIMEOUT = 30000; // 30秒超时
const API_VERSION = 'v1';

// 创建axios实例
const apiClient: AxiosInstance = axios.create({
  baseURL: `${API_BASE_URL}/api/${API_VERSION}`,
  timeout: API_TIMEOUT,
  headers: {
    'Content-Type': 'application/json',
    'Accept': 'application/json',
  },
});

// 请求拦截器
apiClient.interceptors.request.use(
  (config: AxiosRequestConfig) => {
    // 添加认证token
    const token = getAuthToken();
    if (token) {
      config.headers = {
        ...config.headers,
        'Authorization': `Bearer ${token}`,
      };
    }

    // 添加商户ID
    const merchantId = getMerchantId();
    if (merchantId) {
      config.headers = {
        ...config.headers,
        'X-Merchant-ID': merchantId.toString(),
      };
    }

    // 添加请求ID用于追踪
    config.headers = {
      ...config.headers,
      'X-Request-ID': generateRequestId(),
      'X-Timestamp': Date.now().toString(),
    };

    console.log(`[API Request] ${config.method?.toUpperCase()} ${config.url}`, config.data);
    return config;
  },
  (error: AxiosError) => {
    console.error('[API Request Error]', error);
    return Promise.reject(error);
  }
);

// 响应拦截器
apiClient.interceptors.response.use(
  (response: AxiosResponse) => {
    console.log(`[API Response] ${response.config.method?.toUpperCase()} ${response.config.url}`, response.data);
    return response;
  },
  (error: AxiosError) => {
    console.error('[API Response Error]', error);

    // 统一错误处理
    if (error.response) {
      const { status, data } = error.response;

      switch (status) {
        case 401:
          // 未授权，跳转到登录页
          handleUnauthorized();
          break;
        case 403:
          // 权限不足
          handleForbidden();
          break;
        case 404:
          // 资源不存在
          handleNotFound();
          break;
        case 429:
          // 请求频率超限
          handleRateLimit();
          break;
        case 500:
          // 服务器内部错误
          handleServerError();
          break;
        default:
          // 其他错误
          handleGenericError(data);
      }
    } else if (error.request) {
      // 网络错误
      handleNetworkError();
    } else {
      // 其他错误
      handleUnknownError(error);
    }

    return Promise.reject(error);
  }
);

// 辅助函数

/**
 * 获取认证token
 */
function getAuthToken(): string | null {
  if (typeof window !== 'undefined') {
    return localStorage.getItem('auth_token') || sessionStorage.getItem('auth_token');
  }
  return null;
}

/**
 * 获取商户ID
 */
function getMerchantId(): number | null {
  if (typeof window !== 'undefined') {
    const merchantId = localStorage.getItem('merchant_id') || sessionStorage.getItem('merchant_id');
    return merchantId ? parseInt(merchantId, 10) : null;
  }
  return null;
}

/**
 * 生成请求ID
 */
function generateRequestId(): string {
  return `${Date.now()}-${Math.random().toString(36).substr(2, 9)}`;
}

/**
 * 处理未授权错误
 */
function handleUnauthorized(): void {
  // 清除认证信息
  if (typeof window !== 'undefined') {
    localStorage.removeItem('auth_token');
    sessionStorage.removeItem('auth_token');
    localStorage.removeItem('merchant_id');
    sessionStorage.removeItem('merchant_id');

    // 跳转到登录页
    window.location.href = '/login?reason=unauthorized';
  }
}

/**
 * 处理权限不足错误
 */
function handleForbidden(): void {
  // 可以显示权限不足的提示
  console.error('Access forbidden: insufficient permissions');
  if (typeof window !== 'undefined') {
    // 显示错误提示或跳转到无权限页面
    window.location.href = '/403';
  }
}

/**
 * 处理资源不存在错误
 */
function handleNotFound(): void {
  console.error('Resource not found');
  // 可以显示404页面
}

/**
 * 处理请求频率超限错误
 */
function handleRateLimit(): void {
  console.error('Rate limit exceeded');
  // 可以显示请求过于频繁的提示
}

/**
 * 处理服务器错误
 */
function handleServerError(): void {
  console.error('Server error occurred');
  // 可以显示服务器错误提示
}

/**
 * 处理网络错误
 */
function handleNetworkError(): void {
  console.error('Network error occurred');
  // 可以显示网络连接问题提示
}

/**
 * 处理通用错误
 */
function handleGenericError(data: any): void {
  console.error('API Error:', data);
  // 可以根据错误信息显示相应的提示
}

/**
 * 处理未知错误
 */
function handleUnknownError(error: AxiosError): void {
  console.error('Unknown error occurred:', error);
}

// 扩展axios类型以支持我们的响应格式
declare module 'axios' {
  interface AxiosResponse<T = any> {
    data: {
      code: number;
      message: string;
      data?: T;
      requestId?: string;
      timestamp?: number;
    };
  }
}

/**
 * 封装常用的API方法
 */
export const api = {
  /**
   * GET请求
   */
  get<T = any>(url: string, config?: AxiosRequestConfig): Promise<AxiosResponse<T>> {
    return apiClient.get(url, config);
  },

  /**
   * POST请求
   */
  post<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<AxiosResponse<T>> {
    return apiClient.post(url, data, config);
  },

  /**
   * PUT请求
   */
  put<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<AxiosResponse<T>> {
    return apiClient.put(url, data, config);
  },

  /**
   * PATCH请求
   */
  patch<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<AxiosResponse<T>> {
    return apiClient.patch(url, data, config);
  },

  /**
   * DELETE请求
   */
  delete<T = any>(url: string, config?: AxiosRequestConfig): Promise<AxiosResponse<T>> {
    return apiClient.delete(url, config);
  },

  /**
   * 上传文件
   */
  upload<T = any>(url: string, file: File, config?: AxiosRequestConfig): Promise<AxiosResponse<T>> {
    const formData = new FormData();
    formData.append('file', file);

    return apiClient.post(url, formData, {
      ...config,
      headers: {
        ...config?.headers,
        'Content-Type': 'multipart/form-data',
      },
    });
  },

  /**
   * 下载文件
   */
  download(url: string, config?: AxiosRequestConfig): Promise<AxiosResponse<Blob>> {
    return apiClient.get(url, {
      ...config,
      responseType: 'blob',
    });
  },
};

export { apiClient };
export default api;