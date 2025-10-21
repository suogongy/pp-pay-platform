/**
 * 商户服务 API 集成
 *
 * 提供商户相关的所有API调用方法
 */

import {
  Merchant,
  MerchantApplication,
  ApiKey,
  CreateMerchantRequest,
  UpdateMerchantRequest,
  CreateApiKeyRequest,
  ApiKeyResponse,
  ApiResponse,
  MerchantListResponse,
  MerchantApplicationListResponse,
  MerchantQueryRequest,
  MerchantQueryResponse,
  MerchantDetailDTO,
  MerchantStatisticsQueryDTO,
  MerchantStatisticsDTO,
  MerchantAccountDTO,
  MerchantConfigDTO,
  MerchantRiskProfileDTO,
  MerchantSettlementDTO,
  MerchantNotificationDTO,
  MerchantFeeConfigDTO,
  MerchantChannelConfigDTO,
  MerchantReportDTO,
  MerchantExportDTO,
  BatchMerchantOperationDTO,
  BatchMerchantOperationResponse,
  SuccessResponse,
  ErrorResponse,
} from '@/types/merchant';

// API 基础配置
const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8081';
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
export class MerchantApiError extends Error {
  constructor(
    public code: string,
    public message: string,
    public details?: any,
    public statusCode?: number
  ) {
    super(message);
    this.name = 'MerchantApiError';
  }
}

/**
 * API 客端类
 */
class MerchantApiClient {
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

      throw new MerchantApiError(
        errorData.code || 'MERCHANT_API_ERROR',
        errorData.message || 'Merchant API request failed',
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
          throw new MerchantApiError('TIMEOUT', 'Request timeout');
        }
        throw error;
      }

      throw new MerchantApiError('UNKNOWN_ERROR', 'Unknown error occurred');
    }
  }
}

// 创建 API 客端实例
const merchantApiClient = new MerchantApiClient();

/**
 * 商户服务类
 */
export class MerchantService {
  /**
   * 获取商户详情
   */
  async getMerchantById(merchantId: number): Promise<SuccessResponse<MerchantDetailDTO>> {
    try {
      return await merchantApiClient.get<SuccessResponse<MerchantDetailDTO>>(
        `/merchant/${merchantId}`
      );
    } catch (error) {
      console.error('Get merchant by ID failed:', error);
      throw error;
    }
  }

  /**
   * 根据商户编号获取商户
   */
  async getMerchantByNo(merchantNo: string): Promise<SuccessResponse<MerchantDetailDTO>> {
    try {
      return await merchantApiClient.get<SuccessResponse<MerchantDetailDTO>>(
        `/merchant/no/${merchantNo}`
      );
    } catch (error) {
      console.error('Get merchant by number failed:', error);
      throw error;
    }
  }

  /**
   * 搜索商户
   */
  async searchMerchants(query: MerchantQueryRequest): Promise<SuccessResponse<MerchantQueryResponse>> {
    try {
      return await merchantApiClient.post<SuccessResponse<MerchantQueryResponse>>(
        '/merchant/search',
        query
      );
    } catch (error) {
      console.error('Search merchants failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户列表
   */
  async getMerchants(query: MerchantQueryRequest): Promise<SuccessResponse<MerchantQueryResponse>> {
    try {
      const params = new URLSearchParams();

      Object.entries(query).forEach(([key, value]) => {
        if (value !== undefined && value !== null) {
          params.append(key, String(value));
        }
      });

      const queryString = params.toString();
      const url = `/merchant/list${queryString ? `?${queryString}` : ''}`;

      return await merchantApiClient.get<SuccessResponse<MerchantQueryResponse>>(url);
    } catch (error) {
      console.error('Get merchants failed:', error);
      throw error;
    }
  }

  /**
   * 创建商户
   */
  async createMerchant(request: CreateMerchantRequest): Promise<SuccessResponse<MerchantDetailDTO>> {
    try {
      return await merchantApiClient.post<SuccessResponse<MerchantDetailDTO>>(
        '/merchant/create',
        request
      );
    } catch (error) {
      console.error('Create merchant failed:', error);
      throw error;
    }
  }

  /**
   * 更新商户
   */
  async updateMerchant(
    merchantId: number,
    request: UpdateMerchantRequest
  ): Promise<SuccessResponse<MerchantDetailDTO>> {
    try {
      return await merchantApiClient.put<SuccessResponse<MerchantDetailDTO>>(
        `/merchant/${merchantId}`,
        request
      );
    } catch (error) {
      console.error('Update merchant failed:', error);
      throw error;
    }
  }

  /**
   * 激活商户
   */
  async activateMerchant(merchantId: number): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.post<SuccessResponse<boolean>>(
        `/merchant/${merchantId}/activate`
      );
    } catch (error) {
      console.error('Activate merchant failed:', error);
      throw error;
    }
  }

  /**
   * 暂停商户
   */
  async suspendMerchant(
    merchantId: number,
    reason: string
  ): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.post<SuccessResponse<boolean>>(
        `/merchant/${merchantId}/suspend`,
        { reason }
      );
    } catch (error) {
      console.error('Suspend merchant failed:', error);
      throw error;
    }
  }

  /**
   * 删除商户
   */
  async deleteMerchant(merchantId: number): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.delete<SuccessResponse<boolean>>(
        `/merchant/${merchantId}`
      );
    } catch (error) {
      console.error('Delete merchant failed:', error);
      throw error;
    }
  }

  /**
   * 调整商户限额
   */
  async adjustLimits(
    merchantId: number,
    dailyLimit: number,
    singleLimit: number
  ): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.post<SuccessResponse<boolean>>(
        `/merchant/${merchantId}/adjust-limits`,
        { dailyLimit, singleLimit }
      );
    } catch (error) {
      console.error('Adjust limits failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户账户信息
   */
  async getMerchantAccount(merchantId: number): Promise<SuccessResponse<MerchantAccountDTO>> {
    try {
      return await merchantApiClient.get<SuccessResponse<MerchantAccountDTO>>(
        `/merchant/${merchantId}/account`
      );
    } catch (error) {
      console.error('Get merchant account failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户配置
   */
  async getMerchantConfig(merchantId: number): Promise<SuccessResponse<MerchantConfigDTO>> {
    try {
      return await merchantApiClient.get<SuccessResponse<MerchantConfigDTO>>(
        `/merchant/${merchantId}/config`
      );
    } catch (error) {
      console.error('Get merchant config failed:', error);
      throw error;
    }
  }

  /**
   * 更新商户配置
   */
  async updateMerchantConfig(
    merchantId: number,
    config: MerchantConfigDTO
  ): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.put<SuccessResponse<boolean>>(
        `/merchant/${merchantId}/config`,
        config
      );
    } catch (error) {
      console.error('Update merchant config failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户风控档案
   */
  async getMerchantRiskProfile(merchantId: number): Promise<SuccessResponse<MerchantRiskProfileDTO>> {
    try {
      return await merchantApiClient.get<SuccessResponse<MerchantRiskProfileDTO>>(
        `/merchant/${merchantId}/risk-profile`
      );
    } catch (error) {
      console.error('Get merchant risk profile failed:', error);
      throw error;
    }
  }

  /**
   * 更新商户风控档案
   */
  async updateMerchantRiskProfile(
    merchantId: number,
    riskProfile: MerchantRiskProfileDTO
  ): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.put<SuccessResponse<boolean>>(
        `/merchant/${merchantId}/risk-profile`,
        riskProfile
      );
    } catch (error) {
      console.error('Update merchant risk profile failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户结算信息
   */
  async getMerchantSettlement(merchantId: number): Promise<SuccessResponse<MerchantSettlementDTO>> {
    try {
      return await merchantApiClient.get<SuccessResponse<MerchantSettlementDTO>>(
        `/merchant/${merchantId}/settlement`
      );
    } catch (error) {
      console.error('Get merchant settlement failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户通知配置
   */
  async getMerchantNotification(merchantId: number): Promise<SuccessResponse<MerchantNotificationDTO>> {
    try {
      return await merchantApiClient.get<SuccessResponse<MerchantNotificationDTO>>(
        `/merchant/${merchantId}/notification`
      );
    } catch (error) {
      console.error('Get merchant notification failed:', error);
      throw error;
    }
  }

  /**
   * 更新商户通知配置
   */
  async updateMerchantNotification(
    merchantId: number,
    notification: MerchantNotificationDTO
  ): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.put<SuccessResponse<boolean>>(
        `/merchant/${merchantId}/notification`,
        notification
      );
    } catch (error) {
      console.error('Update merchant notification failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户费率配置
   */
  async getMerchantFeeConfig(merchantId: number): Promise<SuccessResponse<MerchantFeeConfigDTO>> {
    try {
      return await merchantApiClient.get<SuccessResponse<MerchantFeeConfigDTO>>(
        `/merchant/${merchantId}/fee-config`
      );
    } catch (error) {
      console.error('Get merchant fee config failed:', error);
      throw error;
    }
  }

  /**
   * 更新商户费率配置
   */
  async updateMerchantFeeConfig(
    merchantId: number,
    feeConfig: MerchantFeeConfigDTO
  ): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.put<SuccessResponse<boolean>>(
        `/merchant/${merchantId}/fee-config`,
        feeConfig
      );
    } catch (error) {
      console.error('Update merchant fee config failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户渠道配置
   */
  async getMerchantChannelConfig(merchantId: number): Promise<SuccessResponse<MerchantChannelConfigDTO>> {
    try {
      return await merchantApiClient.get<SuccessResponse<MerchantChannelConfigDTO>>(
        `/merchant/${merchantId}/channel-config`
      );
    } catch (error) {
      console.error('Get merchant channel config failed:', error);
      throw error;
    }
  }

  /**
   * 更新商户渠道配置
   */
  async updateMerchantChannelConfig(
    merchantId: number,
    channelConfig: MerchantChannelConfigDTO
  ): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.put<SuccessResponse<boolean>>(
        `/merchant/${merchantId}/channel-config`,
        channelConfig
      );
    } catch (error) {
      console.error('Update merchant channel config failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户统计信息
   */
  async getMerchantStatistics(
    query: MerchantStatisticsQueryDTO
  ): Promise<SuccessResponse<MerchantStatisticsDTO>> {
    try {
      return await merchantApiClient.post<SuccessResponse<MerchantStatisticsDTO>>(
        '/merchant/statistics',
        query
      );
    } catch (error) {
      console.error('Get merchant statistics failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户报告
   */
  async getMerchantReport(query: MerchantReportDTO): Promise<SuccessResponse<any>> {
    try {
      return await merchantApiClient.post<SuccessResponse<any>>(
        '/merchant/report',
        query
      );
    } catch (error) {
      console.error('Get merchant report failed:', error);
      throw error;
    }
  }

  /**
   * 导出商户数据
   */
  async exportMerchants(query: MerchantExportDTO): Promise<void> {
    try {
      const response = await merchantApiClient.post<Blob>('/merchant/export', query);

      // 创建下载链接
      const blob = response.data;
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;

      // 设置文件名
      const filename = `merchants_export_${new Date().toISOString().split('T')[0]}.${query.format || 'xlsx'}`;
      link.download = filename;

      // 触发下载
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);

      // 清理对象 URL
      window.URL.revokeObjectURL(url);
    } catch (error) {
      console.error('Export merchants failed:', error);
      throw error;
    }
  }

  /**
   * 批量操作商户
   */
  async batchOperation(
    request: BatchMerchantOperationDTO
  ): Promise<SuccessResponse<BatchMerchantOperationResponse>> {
    try {
      return await merchantApiClient.post<SuccessResponse<BatchMerchantOperationResponse>>(
        '/merchant/batch-operation',
        request
      );
    } catch (error) {
      console.error('Batch operation failed:', error);
      throw error;
    }
  }

  // ========================================
  // API密钥管理相关API
  // ========================================

  /**
   * 创建API密钥
   */
  async createApiKey(
    merchantId: number,
    request: CreateApiKeyRequest
  ): Promise<SuccessResponse<ApiKeyResponse>> {
    try {
      return await merchantApiClient.post<SuccessResponse<ApiKeyResponse>>(
        `/merchant/${merchantId}/api-keys`,
        request
      );
    } catch (error) {
      console.error('Create API key failed:', error);
      throw error;
    }
  }

  /**
   * 获取API密钥列表
   */
  async getApiKeys(merchantId: number, status?: string): Promise<SuccessResponse<ApiKey[]>> {
    try {
      const params = new URLSearchParams();
      if (status) {
        params.append('status', status);
      }

      return await merchantApiClient.get<SuccessResponse<ApiKey[]>>(
        `/merchant/${merchantId}/api-keys?${params.toString()}`
      );
    } catch (error) {
      console.error('Get API keys failed:', error);
      throw error;
    }
  }

  /**
   * 撤销API密钥
   */
  async revokeApiKey(apiKey: string, reason: string): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.delete<SuccessResponse<boolean>>(
        `/merchant/api-keys/${apiKey}/revoke`,
        { body: JSON.stringify({ reason }) }
      );
    } catch (error) {
      console.error('Revoke API key failed:', error);
      throw error;
    }
  }

  /**
   * 激活API密钥
   */
  async activateApiKey(apiKey: string): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.post<SuccessResponse<boolean>>(
        `/merchant/api-keys/${apiKey}/activate`
      );
    } catch (error) {
      console.error('Activate API key failed:', error);
      throw error;
    }
  }

  /**
   * 停用API密钥
   */
  async deactivateApiKey(apiKey: string): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.post<SuccessResponse<boolean>>(
        `/merchant/api-keys/${apiKey}/deactivate`
      );
    } catch (error) {
      console.error('Deactivate API key failed:', error);
      throw error;
    }
  }

  /**
   * 获取API密钥详情
   */
  async getApiKeyDetail(apiKey: string): Promise<SuccessResponse<ApiKey>> {
    try {
      return await merchantApiClient.get<SuccessResponse<ApiKey>>(
        `/merchant/api-keys/${apiKey}`
      );
    } catch (error) {
      console.error('Get API key detail failed:', error);
      throw error;
    }
  }

  /**
   * 更新API密钥权限
   */
  async updateApiKeyPermissions(
    apiKey: string,
    permissions: string[]
  ): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.put<SuccessResponse<boolean>>(
        `/merchant/api-keys/${apiKey}/permissions`,
        { permissions }
      );
    } catch (error) {
      console.error('Update API key permissions failed:', error);
      throw error;
    }
  }

  /**
   * 刷新API密钥
   */
  async refreshApiKey(apiKey: string): Promise<SuccessResponse<ApiKeyResponse>> {
    try {
      return await merchantApiClient.post<SuccessResponse<ApiKeyResponse>>(
        `/merchant/api-keys/${apiKey}/refresh`
      );
    } catch (error) {
      console.error('Refresh API key failed:', error);
      throw error;
    }
  }

  // ========================================
  // 商户申请相关API
  // ========================================

  /**
   * 创建商户申请
   */
  async createApplication(applicationData: any): Promise<SuccessResponse<number>> {
    try {
      return await merchantApiClient.post<SuccessResponse<number>>(
        '/merchant/applications',
        applicationData
      );
    } catch (error) {
      console.error('Create application failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户申请详情
   */
  async getApplicationById(applicationId: number): Promise<SuccessResponse<MerchantApplication>> {
    try {
      return await merchantApiClient.get<SuccessResponse<MerchantApplication>>(
        `/merchant/applications/${applicationId}`
      );
    } catch (error) {
      console.error('Get application by ID failed:', error);
      throw error;
    }
  }

  /**
   * 获取商户申请列表
   */
  async listApplications(
    status?: string,
    pageNum: number = 1,
    pageSize: number = 20
  ): Promise<SuccessResponse<MerchantApplicationListResponse>> {
    try {
      const params = new URLSearchParams({
        page: pageNum.toString(),
        size: pageSize.toString(),
      });

      if (status) {
        params.append('status', status);
      }

      return await merchantApiClient.get<SuccessResponse<MerchantApplicationListResponse>>(
        `/merchant/applications?${params.toString()}`
      );
    } catch (error) {
      console.error('List applications failed:', error);
      throw error;
    }
  }

  /**
   * 审批商户申请
   */
  async approveApplication(applicationId: number, comment?: string): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.post<SuccessResponse<boolean>>(
        `/merchant/applications/${applicationId}/approve`,
        { comment }
      );
    } catch (error) {
      console.error('Approve application failed:', error);
      throw error;
    }
  }

  /**
   * 拒绝商户申请
   */
  async rejectApplication(applicationId: number, comment: string): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.post<SuccessResponse<boolean>>(
        `/merchant/applications/${applicationId}/reject`,
        { comment }
      );
    } catch (error) {
      console.error('Reject application failed:', error);
      throw error;
    }
  }

  /**
   * 取消商户申请
   */
  async cancelApplication(applicationId: number, reason: string): Promise<SuccessResponse<boolean>> {
    try {
      return await merchantApiClient.post<SuccessResponse<boolean>>(
        `/merchant/applications/${applicationId}/cancel`,
        { reason }
      );
    } catch (error) {
      console.error('Cancel application failed:', error);
      throw error;
    }
  }

  /**
   * 商户健康检查
   */
  async healthCheck(): Promise<SuccessResponse<any>> {
    try {
      return await merchantApiClient.get<SuccessResponse<any>>('/merchant/health');
    } catch (error) {
      console.error('Health check failed:', error);
      throw error;
    }
  }
}
}

// 导出服务实例
export const merchantService = new MerchantService();

// 导出类型和服务类
export {
  MerchantApiClient,
  MerchantApiError,
  MerchantService,
};

export default merchantService;