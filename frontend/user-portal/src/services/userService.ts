import { 
  User,
  UserSecurity,
  RegisterRequest,
  LoginRequest,
  SMSLoginRequest,
  SendSMSCodeRequest,
  ForgotPasswordRequest,
  ResetPasswordRequest,
  ChangePasswordRequest,
  UpdateProfileRequest,
  UpdateSecuritySettingsRequest,
  AuthResponse,
  APIResponse,
  LoginResponse,
  RegisterResponse,
  UserResponse,
  SecuritySettingsResponse,
  UserError,
  USER_ERROR_CODES
} from '@/types/user';

// API基础配置
const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8080';

// HTTP请求工具函数
const http = {
  async request<T>(
    url: string,
    options: RequestInit = {}
  ): Promise<APIResponse<T>> {
    const token = localStorage.getItem('auth_token');
    
    const defaultHeaders: HeadersInit = {
      'Content-Type': 'application/json',
    };

    if (token) {
      defaultHeaders.Authorization = `Bearer ${token}`;
    }

    try {
      const response = await fetch(`${API_BASE_URL}${url}`, {
        ...options,
        headers: {
          ...defaultHeaders,
          ...options.headers,
        },
      });

      const data = await response.json();

      if (!response.ok) {
        throw new Error(data.message || `HTTP error! status: ${response.status}`);
      }

      return data;
    } catch (error) {
      console.error('API request failed:', error);
      throw error;
    }
  },

  async get<T>(url: string): Promise<APIResponse<T>> {
    return this.request<T>(url, { method: 'GET' });
  },

  async post<T>(url: string, data?: any): Promise<APIResponse<T>> {
    return this.request<T>(url, {
      method: 'POST',
      body: data ? JSON.stringify(data) : undefined,
    });
  },

  async put<T>(url: string, data?: any): Promise<APIResponse<T>> {
    return this.request<T>(url, {
      method: 'PUT',
      body: data ? JSON.stringify(data) : undefined,
    });
  },

  async delete<T>(url: string): Promise<APIResponse<T>> {
    return this.request<T>(url, { method: 'DELETE' });
  },
};

// 错误处理工具
const handleApiError = (error: any): UserError => {
  if (error instanceof Error) {
    // 尝试从错误消息中提取错误代码
    const errorCodeMatch = error.message.match(/^([A-Z_]+):/);
    const code = errorCodeMatch ? errorCodeMatch[1] : 'NETWORK_ERROR';
    
    return {
      code: code as keyof typeof USER_ERROR_CODES,
      message: error.message.replace(/^[A-Z_]+:\s*/, ''),
    };
  }
  
  return {
    code: 'NETWORK_ERROR',
    message: '网络错误，请稍后重试',
  };
};

// 用户认证服务
export const authService = {
  // 用户注册
  async register(data: RegisterRequest): Promise<AuthResponse> {
    try {
      const response = await http.post<AuthResponse>('/api/auth/register', data);
      return response.data!;
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 用户登录
  async login(data: LoginRequest): Promise<AuthResponse> {
    try {
      const response = await http.post<AuthResponse>('/api/auth/login', data);
      return response.data!;
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 短信验证码登录
  async smsLogin(data: SMSLoginRequest): Promise<AuthResponse> {
    try {
      const response = await http.post<AuthResponse>('/api/auth/sms-login', data);
      return response.data!;
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 发送短信验证码
  async sendSMSCode(data: SendSMSCodeRequest): Promise<void> {
    try {
      await http.post('/api/auth/send-sms-code', data);
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 忘记密码
  async forgotPassword(data: ForgotPasswordRequest): Promise<void> {
    try {
      await http.post('/api/auth/forgot-password', data);
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 重置密码
  async resetPassword(data: ResetPasswordRequest): Promise<void> {
    try {
      await http.post('/api/auth/reset-password', data);
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 修改密码
  async changePassword(data: ChangePasswordRequest): Promise<void> {
    try {
      await http.post('/api/auth/change-password', data);
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 退出登录
  async logout(): Promise<void> {
    try {
      await http.post('/api/auth/logout');
      // 清除本地存储
      localStorage.removeItem('auth_token');
      localStorage.removeItem('user_info');
    } catch (error) {
      // 即使退出登录请求失败，也要清除本地存储
      localStorage.removeItem('auth_token');
      localStorage.removeItem('user_info');
      throw handleApiError(error);
    }
  },

  // 刷新Token
  async refreshToken(): Promise<AuthResponse> {
    try {
      const refreshToken = localStorage.getItem('refresh_token');
      if (!refreshToken) {
        throw new Error('No refresh token available');
      }
      
      const response = await http.post<AuthResponse>('/api/auth/refresh', {
        refreshToken,
      });
      
      return response.data!;
    } catch (error) {
      // 刷新失败，清除本地存储
      localStorage.removeItem('auth_token');
      localStorage.removeItem('refresh_token');
      localStorage.removeItem('user_info');
      throw handleApiError(error);
    }
  },

  // 验证邮箱唯一性
  async checkEmailUnique(email: string): Promise<boolean> {
    try {
      const response = await http.get<{ exists: boolean }>(`/api/auth/check-email?email=${encodeURIComponent(email)}`);
      return !response.data!.exists;
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 验证手机号唯一性
  async checkPhoneUnique(phone: string): Promise<boolean> {
    try {
      const response = await http.get<{ exists: boolean }>(`/api/auth/check-phone?phone=${encodeURIComponent(phone)}`);
      return !response.data!.exists;
    } catch (error) {
      throw handleApiError(error);
    }
  },
};

// 用户信息服务
export const userService = {
  // 获取当前用户信息
  async getCurrentUser(): Promise<User> {
    try {
      const response = await http.get<User>('/api/user/profile');
      return response.data!;
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 更新用户资料
  async updateProfile(data: UpdateProfileRequest): Promise<User> {
    try {
      const response = await http.put<User>('/api/user/profile', data);
      return response.data!;
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 上传用户头像
  async uploadAvatar(file: File): Promise<string> {
    try {
      const formData = new FormData();
      formData.append('avatar', file);

      const token = localStorage.getItem('auth_token');
      const response = await fetch(`${API_BASE_URL}/api/user/avatar`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${token}`,
        },
        body: formData,
      });

      if (!response.ok) {
        const errorData = await response.json();
        throw new Error(errorData.message || '上传失败');
      }

      const data = await response.json();
      return data.url;
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 获取用户安全设置
  async getSecuritySettings(): Promise<UserSecurity> {
    try {
      const response = await http.get<UserSecurity>('/api/user/security');
      return response.data!;
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 更新安全设置
  async updateSecuritySettings(data: UpdateSecuritySettingsRequest): Promise<UserSecurity> {
    try {
      const response = await http.put<UserSecurity>('/api/user/security', data);
      return response.data!;
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 启用二次验证
  async enableTwoFactor(method: 'sms' | 'email' | 'totp'): Promise<void> {
    try {
      await http.post('/api/user/2fa/enable', { method });
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 禁用二次验证
  async disableTwoFactor(): Promise<void> {
    try {
      await http.post('/api/user/2fa/disable');
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 验证二次验证码
  async verifyTwoFactorCode(code: string): Promise<void> {
    try {
      await http.post('/api/user/2fa/verify', { code });
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 添加信任设备
  async addTrustedDevice(data: { name: string; deviceType: string }): Promise<void> {
    try {
      await http.post('/api/user/trusted-devices', data);
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 移除信任设备
  async removeTrustedDevice(deviceId: string): Promise<void> {
    try {
      await http.delete(`/api/user/trusted-devices/${deviceId}`);
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 添加IP白名单
  async addIPWhitelist(ipAddress: string): Promise<void> {
    try {
      await http.post('/api/user/ip-whitelist', { ipAddress });
    } catch (error) {
      throw handleApiError(error);
    }
  },

  // 移除IP白名单
  async removeIPWhitelist(ipAddress: string): Promise<void> {
    try {
      await http.delete(`/api/user/ip-whitelist/${ipAddress}`);
    } catch (error) {
      throw handleApiError(error);
    }
  },
};

// 认证状态管理
export const authManager = {
  // 检查是否已登录
  isAuthenticated(): boolean {
    const token = localStorage.getItem('auth_token');
    if (!token) return false;
    
    try {
      // 简单的token过期检查
      const payload = JSON.parse(atob(token.split('.')[1]));
      const now = Date.now() / 1000;
      return payload.exp > now;
    } catch {
      return false;
    }
  },

  // 获取当前用户
  getCurrentUser(): User | null {
    const userInfo = localStorage.getItem('user_info');
    return userInfo ? JSON.parse(userInfo) : null;
  },

  // 获取认证Token
  getToken(): string | null {
    return localStorage.getItem('auth_token');
  },

  // 设置认证信息
  setAuth(authResponse: AuthResponse): void {
    localStorage.setItem('auth_token', authResponse.token);
    localStorage.setItem('refresh_token', authResponse.refreshToken);
    localStorage.setItem('user_info', JSON.stringify(authResponse.user));
  },

  // 清除认证信息
  clearAuth(): void {
    localStorage.removeItem('auth_token');
    localStorage.removeItem('refresh_token');
    localStorage.removeItem('user_info');
  },

  // 自动刷新Token
  async autoRefreshToken(): Promise<boolean> {
    try {
      const authResponse = await authService.refreshToken();
      this.setAuth(authResponse);
      return true;
    } catch {
      this.clearAuth();
      return false;
    }
  },
};

// 请求拦截器
export const setupAuthInterceptor = () => {
  // 在每个请求前检查token是否即将过期
  const originalRequest = http.request;
  
  http.request = async <T,>(url: string, options: RequestInit = {}) => {
    const token = localStorage.getItem('auth_token');
    
    if (token) {
      try {
        const payload = JSON.parse(atob(token.split('.')[1]));
        const now = Date.now() / 1000;
        const expiresSoon = payload.exp - now < 300; // 5分钟内过期
        
        if (expiresSoon) {
          const refreshed = await authManager.autoRefreshToken();
          if (!refreshed) {
            throw new Error('Token refresh failed');
          }
        }
      } catch {
        // Token格式错误，清除认证信息
        authManager.clearAuth();
        throw new Error('Invalid token');
      }
    }
    
    return originalRequest<T>(url, options);
  };
};

// 导出默认实例
export default {
  auth: authService,
  user: userService,
  manager: authManager,
  http,
  setupAuthInterceptor,
};