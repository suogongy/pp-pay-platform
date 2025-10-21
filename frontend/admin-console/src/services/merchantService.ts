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
  MerchantApplicationListResponse
} from '@/types/merchant';

const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8081';

class MerchantService {
  private getHeaders() {
    return {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${localStorage.getItem('token')}`,
    };
  }

  // 商户管理相关API
  async getMerchantById(merchantId: number): Promise<ApiResponse<Merchant>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/${merchantId}`, {
      headers: this.getHeaders(),
    });
    return response.json();
  }

  async getMerchantByNo(merchantNo: string): Promise<ApiResponse<Merchant>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/no/${merchantNo}`, {
      headers: this.getHeaders(),
    });
    return response.json();
  }

  async listMerchants(
    status?: string,
    pageNum: number = 1,
    pageSize: number = 20
  ): Promise<ApiResponse<Merchant[]>> {
    const params = new URLSearchParams({
      pageNum: pageNum.toString(),
      pageSize: pageSize.toString(),
    });

    if (status) {
      params.append('status', status);
    }

    const response = await fetch(`${API_BASE_URL}/api/merchant/list?${params}`, {
      headers: this.getHeaders(),
    });
    return response.json();
  }

  async createMerchant(merchant: CreateMerchantRequest): Promise<ApiResponse<Merchant>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant`, {
      method: 'POST',
      headers: this.getHeaders(),
      body: JSON.stringify(merchant),
    });
    return response.json();
  }

  async updateMerchant(merchantId: number, merchant: UpdateMerchantRequest): Promise<ApiResponse<Merchant>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/${merchantId}`, {
      method: 'PUT',
      headers: this.getHeaders(),
      body: JSON.stringify(merchant),
    });
    return response.json();
  }

  async activateMerchant(merchantId: number): Promise<ApiResponse<boolean>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/${merchantId}/activate`, {
      method: 'POST',
      headers: this.getHeaders(),
    });
    return response.json();
  }

  async suspendMerchant(merchantId: number, reason: string): Promise<ApiResponse<boolean>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/${merchantId}/suspend`, {
      method: 'POST',
      headers: this.getHeaders(),
      body: JSON.stringify({ reason }),
    });
    return response.json();
  }

  async adjustLimits(
    merchantId: number,
    dailyLimit: number,
    singleLimit: number
  ): Promise<ApiResponse<boolean>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/${merchantId}/adjust-limits`, {
      method: 'POST',
      headers: this.getHeaders(),
      body: JSON.stringify({ dailyLimit, singleLimit }),
    });
    return response.json();
  }

  // API密钥管理相关API
  async createApiKey(
    merchantId: number,
    request: CreateApiKeyRequest
  ): Promise<ApiResponse<ApiKeyResponse>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/${merchantId}/api-keys`, {
      method: 'POST',
      headers: this.getHeaders(),
      body: JSON.stringify(request),
    });
    return response.json();
  }

  async getApiKeys(merchantId: number, status?: string): Promise<ApiResponse<ApiKey[]>> {
    const params = new URLSearchParams();
    if (status) {
      params.append('status', status);
    }

    const response = await fetch(
      `${API_BASE_URL}/api/merchant/${merchantId}/api-keys?${params}`,
      {
        headers: this.getHeaders(),
      }
    );
    return response.json();
  }

  async revokeApiKey(apiKey: string, reason: string): Promise<ApiResponse<boolean>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/api-keys/${apiKey}/revoke`, {
      method: 'DELETE',
      headers: this.getHeaders(),
      body: JSON.stringify({ reason }),
    });
    return response.json();
  }

  async activateApiKey(apiKey: string): Promise<ApiResponse<boolean>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/api-keys/${apiKey}/activate`, {
      method: 'POST',
      headers: this.getHeaders(),
    });
    return response.json();
  }

  async deactivateApiKey(apiKey: string): Promise<ApiResponse<boolean>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/api-keys/${apiKey}/deactivate`, {
      method: 'POST',
      headers: this.getHeaders(),
    });
    return response.json();
  }

  // 商户申请相关API
  async createApplication(applicationData: any): Promise<ApiResponse<number>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/applications`, {
      method: 'POST',
      headers: this.getHeaders(),
      body: JSON.stringify(applicationData),
    });
    return response.json();
  }

  async getApplicationById(applicationId: number): Promise<ApiResponse<MerchantApplication>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/applications/${applicationId}`, {
      headers: this.getHeaders(),
    });
    return response.json();
  }

  async listApplications(
    status?: string,
    pageNum: number = 1,
    pageSize: number = 20
  ): Promise<ApiResponse<MerchantApplication[]>> {
    const params = new URLSearchParams({
      pageNum: pageNum.toString(),
      pageSize: pageSize.toString(),
    });

    if (status) {
      params.append('status', status);
    }

    const response = await fetch(`${API_BASE_URL}/api/merchant/applications?${params}`, {
      headers: this.getHeaders(),
    });
    return response.json();
  }

  async approveApplication(applicationId: number, comment?: string): Promise<ApiResponse<boolean>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/applications/${applicationId}/approve`, {
      method: 'POST',
      headers: this.getHeaders(),
      body: JSON.stringify({ comment }),
    });
    return response.json();
  }

  async rejectApplication(applicationId: number, comment: string): Promise<ApiResponse<boolean>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/applications/${applicationId}/reject`, {
      method: 'POST',
      headers: this.getHeaders(),
      body: JSON.stringify({ comment }),
    });
    return response.json();
  }

  async cancelApplication(applicationId: number, reason: string): Promise<ApiResponse<boolean>> {
    const response = await fetch(`${API_BASE_URL}/api/merchant/applications/${applicationId}/cancel`, {
      method: 'POST',
      headers: this.getHeaders(),
      body: JSON.stringify({ reason }),
    });
    return response.json();
  }
}

export const merchantService = new MerchantService();
export default merchantService;