# API契约文档

**创建日期**: 2025-10-21
**更新日期**: 2025-10-21
**状态**: 完成
**版本**: 1.0

## 概述

本文档定义了PP支付平台的RESTful API接口契约，包括支付处理、商户管理、用户服务、风控安全、结算财务和通知服务等核心业务领域的API规范。所有API遵循RESTful设计原则，使用JSON格式进行数据交换。

## 通用规范

### 请求格式

```http
POST /api/v1/payments
Content-Type: application/json
Authorization: Bearer {api_key}
X-Merchant-ID: {merchant_id}
X-Request-ID: {request_id}
X-Timestamp: {unix_timestamp}
X-Signature: {signature}
```

### 响应格式

```json
{
  "code": 200,
  "message": "success",
  "data": {
    // 业务数据
  },
  "request_id": "req_123456789",
  "timestamp": 1697894400
}
```

### 错误响应格式

```json
{
  "code": 400,
  "message": "Invalid request parameters",
  "error": {
    "type": "INVALID_PARAMETER",
    "details": [
      {
        "field": "amount",
        "message": "Amount must be greater than 0"
      }
    ]
  },
  "request_id": "req_123456789",
  "timestamp": 1697894400
}
```

### 状态码规范

- `200 OK`: 请求成功
- `201 Created`: 资源创建成功
- `400 Bad Request`: 请求参数错误
- `401 Unauthorized`: 认证失败
- `403 Forbidden`: 权限不足
- `404 Not Found`: 资源不存在
- `409 Conflict`: 资源冲突
- `422 Unprocessable Entity`: 业务逻辑错误
- `429 Too Many Requests`: 请求频率超限
- `500 Internal Server Error`: 服务器内部错误
- `503 Service Unavailable`: 服务不可用

## 商户API (Merchant API)

### 支付相关API

#### 1. 创建支付订单

```http
POST /api/v1/payments
```

**请求参数**:
```json
{
  "merchant_order_id": "ORDER_20241021_001",
  "amount": 100.50,
  "currency": "CNY",
  "subject": "商品购买",
  "description": "购买商品详情",
  "customer_id": "CUST_001",
  "payment_method": "ALIPAY",
  "notify_url": "https://merchant.example.com/notify",
  "return_url": "https://merchant.example.com/return",
  "expire_time": 1697898000,
  "metadata": {
    "product_id": "PROD_001",
    "quantity": 2
  }
}
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "payment_id": "PAY_123456789",
    "payment_url": "https://pay.example.com/pay/PAY_123456789",
    "qr_code": "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAA...",
    "expire_time": 1697898000
  }
}
```

#### 2. 查询支付状态

```http
GET /api/v1/payments/{payment_id}
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "payment_id": "PAY_123456789",
    "merchant_order_id": "ORDER_20241021_001",
    "amount": 100.50,
    "currency": "CNY",
    "status": "COMPLETED",
    "payment_method": "ALIPAY",
    "channel_transaction_id": "CHNL_987654321",
    "paid_time": 1697895000,
    "created_time": 1697894400
  }
}
```

#### 3. 申请退款

```http
POST /api/v1/payments/{payment_id}/refunds
```

**请求参数**:
```json
{
  "refund_amount": 50.25,
  "refund_reason": "商品质量问题",
  "external_refund_id": "REF_001"
}
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "refund_id": "REF_123456789",
    "payment_id": "PAY_123456789",
    "refund_amount": 50.25,
    "currency": "CNY",
    "status": "PROCESSING",
    "created_time": 1697895600
  }
}
```

#### 4. 查询退款状态

```http
GET /api/v1/refunds/{refund_id}
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "refund_id": "REF_123456789",
    "payment_id": "PAY_123456789",
    "refund_amount": 50.25,
    "currency": "CNY",
    "status": "COMPLETED",
    "refund_time": 1697896200,
    "created_time": 1697895600
  }
}
```

### 账户相关API

#### 1. 查询账户余额

```http
GET /api/v1/account/balance
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "available_balance": 10000.00,
    "frozen_balance": 500.00,
    "total_balance": 10500.00,
    "currency": "CNY",
    "updated_time": 1697895000
  }
}
```

#### 2. 查询账户流水

```http
GET /api/v1/account/transactions?page=1&size=20&start_date=1697712000&end_date=1697884800
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 150,
    "page": 1,
    "size": 20,
    "transactions": [
      {
        "transaction_id": "TXN_123456789",
        "transaction_type": "SETTLEMENT",
        "amount": 1000.00,
        "balance_before": 9000.00,
        "balance_after": 10000.00,
        "transaction_desc": "每日结算",
        "created_time": 1697894400
      }
    ]
  }
}
```

### 结算相关API

#### 1. 查询结算记录

```http
GET /api/v1/settlements?start_date=2024-10-01&end_date=2024-10-31&page=1&size=20
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 31,
    "page": 1,
    "size": 20,
    "settlements": [
      {
        "batch_id": "BATCH_20241021",
        "batch_date": "2024-10-21",
        "transaction_count": 150,
        "total_amount": 15000.00,
        "fee_amount": 450.00,
        "settlement_amount": 14550.00,
        "currency": "CNY",
        "status": "COMPLETED",
        "created_time": 1697894400
      }
    ]
  }
}
```

#### 2. 查询结算明细

```http
GET /api/v1/settlements/{batch_id}/details?page=1&size=20
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 150,
    "page": 1,
    "size": 20,
    "details": [
      {
        "transaction_id": "PAY_123456789",
        "merchant_order_id": "ORDER_001",
        "transaction_amount": 100.00,
        "fee_amount": 3.00,
        "settlement_amount": 97.00,
        "transaction_time": 1697894400
      }
    ]
  }
}
```

## 管理API (Admin API)

### 商户管理API

#### 1. 创建商户

```http
POST /admin/api/v1/merchants
```

**请求参数**:
```json
{
  "business_name": "测试商户有限公司",
  "business_registration": "91310000MA1FL1234B",
  "legal_person": "张三",
  "business_type": "E_COMMERCE",
  "contact_name": "李四",
  "contact_email": "contact@example.com",
  "contact_phone": "13800138000",
  "business_address": {
    "province": "上海市",
    "city": "上海市",
    "district": "浦东新区",
    "street": "张江高科技园区",
    "detail": "祖冲之路887号"
  },
  "website_url": "https://example.com",
  "business_description": "电子商务平台",
  "settlement_currency": "CNY",
  "settlement_cycle": "DAILY",
  "fee_structure": {
    "payment": {
      "type": "percentage",
      "rate": 0.006,
      "fixed": 0.30
    }
  }
}
```

**响应数据**:
```json
{
  "code": 201,
  "message": "success",
  "data": {
    "merchant_id": 1001,
    "merchant_code": "MCH_20241021_001",
    "status": "PENDING",
    "created_time": 1697894400
  }
}
```

#### 2. 审核商户

```http
POST /admin/api/v1/merchants/{merchant_id}/review
```

**请求参数**:
```json
{
  "action": "APPROVE",
  "review_comment": "商户资料审核通过",
  "generate_api_key": true
}
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "merchant_id": 1001,
    "status": "ACTIVE",
    "activation_status": "ACTIVE",
    "api_key": {
      "api_key": "ak_1234567890abcdef",
      "api_secret": "sk_1234567890abcdef1234567890abcdef",
      "expires_at": 1697980800
    },
    "review_time": 1697895000
  }
}
```

#### 3. 查询商户列表

```http
GET /admin/api/v1/merchants?status=ACTIVE&page=1&size=20&business_type=E_COMMERCE
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 500,
    "page": 1,
    "size": 20,
    "merchants": [
      {
        "merchant_id": 1001,
        "merchant_code": "MCH_20241021_001",
        "business_name": "测试商户有限公司",
        "business_type": "E_COMMERCE",
        "status": "ACTIVE",
        "activation_status": "ACTIVE",
        "contact_email": "contact@example.com",
        "created_time": 1697894400,
        "activated_time": 1697895000
      }
    ]
  }
}
```

### 风控管理API

#### 1. 创建风控规则

```http
POST /admin/api/v1/risk/rules
```

**请求参数**:
```json
{
  "rule_name": "单笔交易金额限制",
  "rule_code": "SINGLE_AMOUNT_LIMIT",
  "rule_type": "AMOUNT_LIMIT",
  "rule_expression": "transaction.amount > 10000",
  "rule_config": {
    "max_amount": 10000.00,
    "currency": "CNY"
  },
  "risk_score": 50,
  "action": "BLOCK",
  "description": "限制单笔交易金额超过10000元"
}
```

**响应数据**:
```json
{
  "code": 201,
  "message": "success",
  "data": {
    "rule_id": "RULE_123456789",
    "rule_name": "单笔交易金额限制",
    "rule_code": "SINGLE_AMOUNT_LIMIT",
    "status": "ACTIVE",
    "created_time": 1697894400
  }
}
```

#### 2. 查询风控评估

```http
GET /admin/api/v1/risk/assessments?merchant_id=1001&risk_level=HIGH&page=1&size=20
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 50,
    "page": 1,
    "size": 20,
    "assessments": [
      {
        "assessment_id": "RISK_123456789",
        "transaction_id": "PAY_123456789",
        "merchant_id": 1001,
        "risk_score": 85,
        "risk_level": "HIGH",
        "decision": "BLOCK",
        "decision_reason": "交易金额超过限制",
        "triggered_rules": ["SINGLE_AMOUNT_LIMIT"],
        "created_time": 1697894400
      }
    ]
  }
}
```

### 对账管理API

#### 1. 触发对账

```http
POST /admin/api/v1/reconciliation/trigger
```

**请求参数**:
```json
{
  "reconciliation_date": "2024-10-21",
  "channel_ids": ["ALIPAY_CN", "WECHAT_CN"]
}
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "report_id": "RECONC_123456789",
    "status": "PROCESSING",
    "started_at": 1697894400,
    "estimated_completion": 1697898000
  }
}
```

#### 2. 查询对账报告

```http
GET /admin/api/v1/reconciliation/reports/{report_id}
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "report_id": "RECONC_123456789",
    "reconciliation_date": "2024-10-21",
    "channel_id": "ALIPAY_CN",
    "status": "COMPLETED",
    "total_transactions": 1000,
    "matched_transactions": 995,
    "mismatched_transactions": 5,
    "total_amount": 100000.00,
    "matched_amount": 99500.00,
    "mismatched_amount": 500.00,
    "started_at": 1697894400,
    "completed_at": 1697898000,
    "discrepancies": [
      {
        "discrepancy_id": "DISC_123456789",
        "transaction_id": "PAY_123456789",
        "discrepancy_type": "AMOUNT_MISMATCH",
        "platform_amount": 100.00,
        "channel_amount": 99.50,
        "amount_difference": 0.50,
        "status": "OPEN"
      }
    ]
  }
}
```

## 内部服务API (Internal Service API)

### 支付服务API

#### 1. 创建支付命令

```http
POST /internal/api/v1/payments/commands/create
```

**请求参数**:
```json
{
  "command_id": "CMD_123456789",
  "merchant_id": 1001,
  "order_id": "ORDER_20241021_001",
  "amount": 100.50,
  "currency": "CNY",
  "payment_method": "ALIPAY",
  "customer_id": "CUST_001",
  "metadata": {}
}
```

**响应数据**:
```json
{
  "code": 202,
  "message": "Command accepted",
  "data": {
    "command_id": "CMD_123456789",
    "payment_id": "PAY_123456789",
    "status": "PROCESSING"
  }
}
```

#### 2. 查询支付状态

```http
GET /internal/api/v1/payments/{payment_id}/status
```

**响应数据**:
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "payment_id": "PAY_123456789",
    "status": "COMPLETED",
    "sub_status": "SUCCESS",
    "amount": 100.50,
    "currency": "CNY",
    "channel_transaction_id": "CHNL_987654321",
    "created_at": 1697894400,
    "updated_at": 1697895000,
    "completed_at": 1697895000
  }
}
```

### 事件订阅API

#### 1. 订阅领域事件

```http
POST /internal/api/v1/events/subscribe
```

**请求参数**:
```json
{
  "subscriber_id": "settlement-service",
  "event_types": [
    "PaymentCompleted",
    "PaymentFailed",
    "RefundCompleted"
  ],
  "callback_url": "https://settlement.example.com/events",
  "retry_config": {
    "max_retries": 3,
    "retry_interval": 60
  }
}
```

**响应数据**:
```json
{
  "code": 201,
  "message": "Subscription created",
  "data": {
    "subscription_id": "SUB_123456789",
    "status": "ACTIVE",
    "created_at": 1697894400
  }
}
```

#### 2. 发布领域事件

```http
POST /internal/api/v1/events/publish
```

**请求参数**:
```json
{
  "event_id": "EVENT_123456789",
  "event_type": "PaymentCompleted",
  "aggregate_id": "PAY_123456789",
  "aggregate_type": "PaymentTransaction",
  "event_data": {
    "payment_id": "PAY_123456789",
    "merchant_id": 1001,
    "amount": 100.50,
    "currency": "CNY",
    "payment_method": "ALIPAY",
    "completed_at": 1697895000
  },
  "metadata": {
    "source": "payment-service",
    "version": "1.0"
  },
  "occurred_at": 1697895000
}
```

**响应数据**:
```json
{
  "code": 202,
  "message": "Event published",
  "data": {
    "event_id": "EVENT_123456789",
    "status": "PUBLISHED"
  }
}
```

## 异步通知API

### 商户通知格式

#### 支付成功通知

```http
POST {notify_url}
Content-Type: application/json
X-Signature: {signature}
```

**通知数据**:
```json
{
  "event_type": "PAYMENT.SUCCEEDED",
  "event_id": "EVENT_123456789",
  "resource": {
    "payment_id": "PAY_123456789",
    "merchant_order_id": "ORDER_20241021_001",
    "amount": 100.50,
    "currency": "CNY",
    "payment_method": "ALIPAY",
    "channel_transaction_id": "CHNL_987654321",
    "paid_time": 1697895000,
    "metadata": {}
  },
  "created_time": 1697895000
}
```

#### 退款成功通知

```json
{
  "event_type": "REFUND.SUCCEEDED",
  "event_id": "EVENT_987654321",
  "resource": {
    "refund_id": "REF_123456789",
    "payment_id": "PAY_123456789",
    "refund_amount": 50.25,
    "currency": "CNY",
    "refund_reason": "商品质量问题",
    "refunded_time": 1697896200
  },
  "created_time": 1697896200
}
```

### 通知响应规范

商户需要返回正确的HTTP状态码和响应体：

**成功响应**:
```json
{
  "code": 200,
  "message": "success"
}
```

**失败响应**:
```json
{
  "code": 500,
  "message": "Internal server error"
}
```

## 签名验证

### 签名算法

1. **获取所有待签名参数**：除 `signature` 外的所有请求参数
2. **参数排序**：按照参数名ASCII码从小到大排序
3. **拼接字符串**：使用 `key=value&` 格式拼接
4. **添加密钥**：在字符串末尾加上 `&key={api_secret}`
5. **计算签名**：使用 MD5 或 SHA256 算法计算哈希值

### 签名示例

```java
public String generateSignature(Map<String, String> params, String apiKey, String apiSecret) {
    // 1. 过滤空值参数
    Map<String, String> filteredParams = params.entrySet().stream()
        .filter(entry -> entry.getValue() != null && !entry.getValue().isEmpty())
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

    // 2. 参数排序
    List<String> sortedKeys = new ArrayList<>(filteredParams.keySet());
    Collections.sort(sortedKeys);

    // 3. 拼接字符串
    StringBuilder sb = new StringBuilder();
    for (String key : sortedKeys) {
        if (sb.length() > 0) {
            sb.append("&");
        }
        sb.append(key).append("=").append(filteredParams.get(key));
    }
    sb.append("&key=").append(apiSecret);

    // 4. 计算签名
    return DigestUtils.md5Hex(sb.toString()).toUpperCase();
}
```

## 限流规范

### 限流策略

- **商户级限流**：根据商户配置的每日限额进行限制
- **API级限流**：每个API接口有独立的限流规则
- **IP级限流**：防止恶意攻击和异常流量

### 限流响应

当请求超过限流阈值时，返回 `429 Too Many Requests`：

```json
{
  "code": 429,
  "message": "Too many requests",
  "error": {
    "type": "RATE_LIMIT_EXCEEDED",
    "details": {
      "limit": 1000,
      "remaining": 0,
      "reset_time": 1697898000
    }
  },
  "request_id": "req_123456789",
  "timestamp": 1697894400
}
```

## 版本控制

### API版本策略

- **URL版本控制**：`/api/v1/`, `/api/v2/`
- **向后兼容**：新版本保持对旧版本的兼容性
- **废弃通知**：提前通知API废弃计划

### 版本升级指南

1. **新增字段**：在响应中添加新字段，不影响现有客户端
2. **字段修改**：创建新版本，保持旧版本兼容性
3. **接口废弃**：设置废弃时间，提供迁移指导

## 安全规范

### 认证机制

- **API Key认证**：用于商户API认证
- **JWT Token认证**：用于管理API认证
- **内部服务认证**：使用服务间认证机制

### 数据加密

- **传输加密**：HTTPS/TLS 1.2+
- **敏感数据加密**：卡号、密码等敏感信息加密存储
- **签名验证**：所有API请求需要签名验证

### 安全最佳实践

1. **最小权限原则**：API密钥只授予必要的权限
2. **定期轮换**：定期更换API密钥和证书
3. **审计日志**：记录所有API访问日志
4. **异常监控**：监控异常访问模式

## 总结

本API合约文档定义了支付平台完整的API规范，涵盖了商户API、管理API和内部服务API。通过标准化的接口设计、完善的错误处理、严格的安全机制和灵活的版本控制策略，为支付平台的稳定运行和持续发展提供了坚实的技术基础。

主要特点：
1. **RESTful设计**：遵循REST架构原则
2. **标准化响应**：统一的响应格式和错误处理
3. **安全可靠**：完善的认证、授权和加密机制
4. **性能优化**：合理的限流和缓存策略
5. **易于集成**：清晰的文档和示例代码

该API合约为支付平台的开发、测试和部署提供了完整的规范指导。