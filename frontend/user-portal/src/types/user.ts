// 用户基础类型定义
export interface User {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  phone: string;
  avatar?: string;
  dateOfBirth?: string;
  gender?: 'male' | 'female' | 'other';
  status: 'active' | 'inactive' | 'suspended';
  emailVerified: boolean;
  phoneVerified: boolean;
  twoFactorEnabled: boolean;
  createdAt: string;
  updatedAt: string;
  lastLoginAt?: string;
}

// 用户认证信息
export interface UserAuthentication {
  userId: string;
  email: string;
  phone: string;
  passwordHash: string;
  salt: string;
  loginAttempts: number;
  lockedUntil?: string;
  lastLoginAt?: string;
  lastLoginIp?: string;
  lastLoginDevice?: string;
  createdAt: string;
  updatedAt: string;
}

// 用户安全设置
export interface UserSecurity {
  userId: string;
  twoFactorEnabled: boolean;
  twoFactorMethod?: 'sms' | 'email' | 'totp';
  twoFactorSecret?: string;
  smsEnabled: boolean;
  emailEnabled: boolean;
  loginNotifications: boolean;
  ipWhitelist: string[];
  trustedDevices: TrustedDevice[];
  securityQuestions: SecurityQuestion[];
  createdAt: string;
  updatedAt: string;
}

// 信任设备
export interface TrustedDevice {
  id: string;
  userId: string;
  name: string;
  deviceType: string;
  deviceFingerprint: string;
  userAgent: string;
  ipAddress: string;
  trusted: boolean;
  lastUsedAt: string;
  createdAt: string;
}

// 安全问题
export interface SecurityQuestion {
  id: string;
  question: string;
  answer: string;
  createdAt: string;
}

// 用户偏好设置
export interface UserPreferences {
  userId: string;
  language: string;
  timezone: string;
  currency: string;
  dateFormat: string;
  timeFormat: string;
  emailNotifications: boolean;
  smsNotifications: boolean;
  pushNotifications: boolean;
  marketingEmails: boolean;
  theme: 'light' | 'dark' | 'auto';
  createdAt: string;
  updatedAt: string;
}

// API请求和响应类型
export interface RegisterRequest {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  phone: string;
  dateOfBirth?: string;
  gender?: 'male' | 'female' | 'other';
}

export interface LoginRequest {
  email: string;
  password: string;
  rememberMe?: boolean;
}

export interface SMSLoginRequest {
  phone: string;
  code: string;
}

export interface SendSMSCodeRequest {
  phone: string;
}

export interface ForgotPasswordRequest {
  email: string;
}

export interface ResetPasswordRequest {
  token: string;
  newPassword: string;
  confirmPassword: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export interface UpdateProfileRequest {
  firstName?: string;
  lastName?: string;
  phone?: string;
  dateOfBirth?: string;
  gender?: 'male' | 'female' | 'other';
  avatar?: string;
}

export interface UpdateSecuritySettingsRequest {
  twoFactorEnabled?: boolean;
  twoFactorMethod?: 'sms' | 'email' | 'totp';
  smsEnabled?: boolean;
  emailEnabled?: boolean;
  loginNotifications?: boolean;
}

export interface AddTrustedDeviceRequest {
  name: string;
  deviceType: string;
  deviceFingerprint: string;
  userAgent: string;
  ipAddress: string;
}

export interface APIResponse<T = any> {
  success: boolean;
  data?: T;
  message?: string;
  code?: string;
  timestamp: string;
}

export interface AuthResponse {
  user: User;
  token: string;
  refreshToken: string;
  expiresIn: number;
}

export interface LoginResponse extends APIResponse<AuthResponse> {}

export interface RegisterResponse extends APIResponse<AuthResponse> {}

export interface UserResponse extends APIResponse<User> {}

export interface SecuritySettingsResponse extends APIResponse<UserSecurity> {}

// 表单验证类型
export interface FormErrors<T> {
  [K in keyof T]?: string;
}

export interface RegisterFormData {
  email: string;
  password: string;
  confirmPassword: string;
  firstName: string;
  lastName: string;
  phone: string;
  dateOfBirth?: string;
  gender?: 'male' | 'female' | 'other';
  agreeTerms: boolean;
}

export interface LoginFormData {
  email: string;
  password: string;
  rememberMe: boolean;
}

export interface SMSLoginFormData {
  phone: string;
  code: string;
}

export interface ForgotPasswordFormData {
  email: string;
}

export interface ResetPasswordFormData {
  token: string;
  newPassword: string;
  confirmPassword: string;
}

export interface ChangePasswordFormData {
  currentPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export interface UpdateProfileFormData {
  firstName: string;
  lastName: string;
  phone: string;
  dateOfBirth?: string;
  gender?: 'male' | 'female' | 'other';
}

export interface SecuritySettingsFormData {
  twoFactorEnabled: boolean;
  twoFactorMethod: 'sms' | 'email' | 'totp';
  smsEnabled: boolean;
  emailEnabled: boolean;
  loginNotifications: boolean;
}

// 组件Props类型
export interface RegisterFormProps {
  onSuccess?: () => void;
  onError?: (error: string) => void;
}

export interface LoginFormProps {
  onSuccess?: () => void;
  onError?: (error: string) => void;
}

export interface TwoFactorAuthProps {
  onSuccess: (code: string) => void;
  onError: (error: string) => void;
  onResend?: () => void;
  loading?: boolean;
}

export interface SecuritySettingsProps {
  userId: string;
  onSettingsUpdate?: (settings: UserSecurity) => void;
}

// 事件类型
export interface UserEvent {
  type: 'USER_REGISTERED' | 'USER_LOGIN' | 'USER_LOGOUT' | 'USER_UPDATED' | 'USER_SUSPENDED' | 'USER_DELETED';
  userId: string;
  timestamp: string;
  data?: any;
}

export interface AuthEvent {
  type: 'LOGIN_SUCCESS' | 'LOGIN_FAILED' | 'LOGOUT' | 'PASSWORD_CHANGED' | '2FA_ENABLED' | '2FA_DISABLED';
  userId: string;
  timestamp: string;
  ipAddress?: string;
  userAgent?: string;
  data?: any;
}

// 常量类型
export const USER_STATUSES = ['active', 'inactive', 'suspended'] as const;
export const GENDERS = ['male', 'female', 'other'] as const;
export const TWO_FACTOR_METHODS = ['sms', 'email', 'totp'] as const;
export const THEMES = ['light', 'dark', 'auto'] as const;

export type UserStatus = typeof USER_STATUSES[number];
export type Gender = typeof GENDERS[number];
export type TwoFactorMethod = typeof TWO_FACTOR_METHODS[number];
export type Theme = typeof THEMES[number];

// 验证规则
export interface ValidationRule {
  required?: boolean;
  minLength?: number;
  maxLength?: number;
  pattern?: RegExp;
  message?: string;
}

export interface ValidationRules {
  [key: string]: ValidationRule;
}

export const USER_VALIDATION_RULES: ValidationRules = {
  email: {
    required: true,
    pattern: /^[^\s@]+@[^\s@]+\.[^\s@]+$/,
    message: '请输入有效的邮箱地址'
  },
  password: {
    required: true,
    minLength: 8,
    pattern: /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)/,
    message: '密码必须包含大小写字母和数字，至少8位'
  },
  phone: {
    required: true,
    pattern: /^1[3-9]\d{9}$/,
    message: '请输入有效的手机号码'
  },
  firstName: {
    required: true,
    minLength: 1,
    maxLength: 50,
    message: '姓氏长度应在1-50个字符之间'
  },
  lastName: {
    required: true,
    minLength: 1,
    maxLength: 50,
    message: '名字长度应在1-50个字符之间'
  }
};

// 错误类型
export interface UserError {
  code: string;
  message: string;
  field?: string;
  details?: any;
}

export const USER_ERROR_CODES = {
  EMAIL_ALREADY_EXISTS: 'EMAIL_ALREADY_EXISTS',
  PHONE_ALREADY_EXISTS: 'PHONE_ALREADY_EXISTS',
  INVALID_CREDENTIALS: 'INVALID_CREDENTIALS',
  ACCOUNT_LOCKED: 'ACCOUNT_LOCKED',
  ACCOUNT_SUSPENDED: 'ACCOUNT_SUSPENDED',
  EMAIL_NOT_VERIFIED: 'EMAIL_NOT_VERIFIED',
  PHONE_NOT_VERIFIED: 'PHONE_NOT_VERIFIED',
  INVALID_TOKEN: 'INVALID_TOKEN',
  TOKEN_EXPIRED: 'TOKEN_EXPIRED',
  TWO_FACTOR_REQUIRED: 'TWO_FACTOR_REQUIRED',
  INVALID_SMS_CODE: 'INVALID_SMS_CODE',
  SMS_CODE_EXPIRED: 'SMS_CODE_EXPIRED',
  TOO_MANY_ATTEMPTS: 'TOO_MANY_ATTEMPTS',
  NETWORK_ERROR: 'NETWORK_ERROR',
  VALIDATION_ERROR: 'VALIDATION_ERROR'
} as const;

export type UserErrorCode = typeof USER_ERROR_CODES[keyof typeof USER_ERROR_CODES];