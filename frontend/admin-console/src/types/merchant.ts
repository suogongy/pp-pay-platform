// 商户相关类型定义

export interface Merchant {
  merchantId: number;
  merchantNo: string;
  merchantName: string;
  businessLicense: string;
  contactPerson: string;
  contactPhone: string;
  contactEmail: string;
  businessAddress: string;
  status: 'PENDING' | 'ACTIVE' | 'SUSPENDED' | 'REJECTED';
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH';
  feeRate: number;
  dailyLimit: number;
  singleLimit: number;
  createdAt: string;
  updatedAt: string;
  activatedAt?: string;
  remark?: string;
}

export interface MerchantApplication {
  applicationId: number;
  applicationNo: string;
  merchantName: string;
  businessLicense: string;
  contactPerson: string;
  contactPhone: string;
  contactEmail: string;
  businessAddress: string;
  status: 'SUBMITTED' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED' | 'CANCELLED';
  applicationData: string;
  reviewComment?: string;
  reviewerId?: string;
  reviewedAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ApiKey {
  keyId: number;
  merchantId: number;
  apiKey: string;
  keyType: 'PAYMENT' | 'ADMIN' | 'READ_ONLY';
  status: 'ACTIVE' | 'INACTIVE' | 'REVOKED' | 'EXPIRED';
  permissions: string;
  rateLimit: number;
  ipWhitelist: string;
  expiresAt?: string;
  lastUsedAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateMerchantRequest {
  merchantName: string;
  businessLicense: string;
  contactPerson: string;
  contactPhone: string;
  contactEmail: string;
  businessAddress: string;
}

export interface UpdateMerchantRequest {
  merchantName: string;
  contactPerson: string;
  contactPhone: string;
  contactEmail: string;
  businessAddress: string;
}

export interface CreateApiKeyRequest {
  keyType: 'PAYMENT' | 'ADMIN' | 'READ_ONLY';
  permissions: string;
  rateLimit: number;
  ipWhitelist: string;
  expiresAt?: string;
}

export interface ApiKeyResponse {
  keyId: number;
  apiKey: string;
  apiSecret: string;
  keyType: 'PAYMENT' | 'ADMIN' | 'READ_ONLY';
  expiresAt?: string;
}

export interface MerchantListResponse {
  merchants: Merchant[];
  total: number;
  pageNum: number;
  pageSize: number;
}

export interface MerchantApplicationListResponse {
  applications: MerchantApplication[];
  total: number;
  pageNum: number;
  pageSize: number;
}

export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
  requestId?: string;
  timestamp: number;
}