# 集成契约文档

**创建日期**: 2025-10-21
**更新日期**: 2025-10-21
**状态**: 完成
**版本**: 1.0

## 概述

本文档定义了PP支付平台微服务间的Dubbo RPC接口契约，包括服务依赖关系、接口定义、数据传输对象和一致性保证机制。微服务架构基于Spring Cloud Alibaba和Apache Dubbo构建，确保服务间的松耦合通信。

## 服务架构概览

### 1. 微服务清单

| 服务名称 | 端口 | 职责 | 状态 |
|----------|------|------|------|
| pp-gateway | 8080 | API网关，路由和认证 | 核心 |
| pp-user-service | 8081 | 用户管理和认证 | 核心 |
| pp-merchant-service | 8082 | 商户生命周期管理 | 核心 |
| pp-payment-service | 8083 | 支付处理核心 | 核心 |
| pp-order-service | 8084 | 订单管理 | 核心 |
| pp-risk-service | 8085 | 风险控制和安全 | 核心 |
| pp-settlement-service | 8086 | 结算和对账 | 重要 |
| pp-notification-service | 8087 | 通知和消息推送 | 重要 |

### 2. 服务依赖关系

```mermaid
graph TB
    Gateway[pp-gateway] --> UserService[pp-user-service]
    Gateway --> MerchantService[pp-merchant-service]
    Gateway --> PaymentService[pp-payment-service]
    Gateway --> OrderService[pp-order-service]

    PaymentService --> UserService
    PaymentService --> MerchantService
    PaymentService --> RiskService[pp-risk-service]
    PaymentService --> NotificationService[pp-notification-service]

    OrderService --> PaymentService
    OrderService --> UserService
    OrderService --> MerchantService

    RiskService --> UserService
    RiskService --> MerchantService

    SettlementService[pp-settlement-service] --> PaymentService
    SettlementService --> MerchantService
    SettlementService --> NotificationService

    NotificationService --> UserService
    NotificationService --> MerchantService
```

### 3. 服务发现配置

**Nacos配置**:
```yaml
spring:
  cloud:
    nacos:
      discovery:
        server-addr: ${NACOS_SERVER_ADDR:localhost:8848}
        namespace: ${NACOS_NAMESPACE:dev}
        group: ${NACOS_GROUP:DEFAULT_GROUP}
        weight: 1.0
        cluster-name: ${CLUSTER_NAME:default}
        metadata:
          version: ${SERVICE_VERSION:1.0.0}
          region: ${REGION:default}
```

**Dubbo配置**:
```yaml
dubbo:
  application:
    name: ${spring.application.name}
  protocol:
    name: dubbo
    port: ${DUBBO_PORT:20880}
    serialization: hessian2
  registry:
    address: nacos://${spring.cloud.nacos.discovery.server-addr}
    group: ${spring.cloud.nacos.discovery.group}
  consumer:
    timeout: 5000
    retries: 2
    check: false
  provider:
    timeout: 5000
    retries: 0
    threadpool: fixed
    threads: 200
```

## 核心服务接口定义

### 1. 用户服务接口

**UserService接口**:
```java
@DubboService(version = "1.0.0")
public interface UserService {

    /**
     * 用户注册
     */
    @DubboMethod
    UserRegisterResponse registerUser(UserRegisterRequest request);

    /**
     * 用户认证
     */
    @DubboMethod
    UserAuthResponse authenticateUser(UserAuthRequest request);

    /**
     * 获取用户信息
     */
    @DubboMethod
    UserInfoResponse getUserInfo(GetUserInfoRequest request);

    /**
     * 更新用户信息
     */
    @DubboMethod
    UpdateUserResponse updateUserInfo(UpdateUserRequest request);

    /**
     * 验证用户状态
     */
    @DubboMethod
    UserStatusResponse checkUserStatus(CheckUserStatusRequest request);
}
```

**请求响应DTO**:
```java
@Data
@Builder
public class UserRegisterRequest implements Serializable {
    private String username;
    private String email;
    private String phone;
    private String password;
    private String realName;
    private String idCard;
    private String clientIp;
    private Map<String, Object> metadata;
}

@Data
@Builder
public class UserRegisterResponse implements Serializable {
    private String code;
    private String message;
    private String userId;
    private String username;
    private String email;
    private String phone;
    private UserStatus status;
    private VerificationStatus verificationStatus;
    private LocalDateTime createdAt;
}

@Data
@Builder
public class UserAuthRequest implements Serializable {
    private String username;
    private String password;
    private String deviceId;
    private String deviceType;
    private String userAgent;
    private String clientIp;
}

@Data
@Builder
public class UserAuthResponse implements Serializable {
    private String code;
    private String message;
    private String userId;
    private String username;
    private String accessToken;
    private String refreshToken;
    private Integer expiresIn;
    private UserInfo userInfo;
    private LocalDateTime lastLoginAt;
}
```

### 2. 商户服务接口

**MerchantService接口**:
```java
@DubboService(version = "1.0.0")
public interface MerchantService {

    /**
     * 商户注册
     */
    @DubboMethod
    MerchantRegisterResponse registerMerchant(MerchantRegisterRequest request);

    /**
     * 商户审核
     */
    @DubboMethod
    MerchantReviewResponse reviewMerchant(MerchantReviewRequest request);

    /**
     * 获取商户信息
     */
    @DubboMethod
    MerchantInfoResponse getMerchantInfo(GetMerchantInfoRequest request);

    /**
     * 验证商户状态
     */
    @DubboMethod
    MerchantStatusResponse checkMerchantStatus(CheckMerchantStatusRequest request);

    /**
     * 创建API密钥
     */
    @DubboMethod
    ApiKeyResponse createApiKey(CreateApiKeyRequest request);

    /**
     * 验证API密钥
     */
    @DubboMethod
    ApiKeyAuthResponse authenticateApiKey(ApiKeyAuthRequest request);

    /**
     * 更新商户配置
     */
    @DubboMethod
    UpdateMerchantResponse updateMerchantConfig(UpdateMerchantConfigRequest request);
}
```

**请求响应DTO**:
```java
@Data
@Builder
public class MerchantRegisterRequest implements Serializable {
    private String businessName;
    private String businessRegistration;
    private String legalPerson;
    private String businessType;
    private ContactInfo contactInfo;
    private AddressInfo addressInfo;
    private String websiteUrl;
    private String businessDescription;
    private SettlementInfo settlementInfo;
    private Map<String, String> attachments;
}

@Data
@Builder
public class MerchantRegisterResponse implements Serializable {
    private String code;
    private String message;
    private String merchantId;
    private String merchantCode;
    private MerchantStatus status;
    private LocalDateTime createdAt;
}

@Data
@Builder
public class MerchantReviewRequest implements Serializable {
    private String merchantId;
    private ReviewAction action;
    private String reviewComment;
    private String reviewerId;
    private String reviewerName;
    private Boolean generateApiKey;
    private Map<String, Object> reviewDetails;
}

@Data
@Builder
public class MerchantReviewResponse implements Serializable {
    private String code;
    private String message;
    private String merchantId;
    private MerchantStatus status;
    private ActivationStatus activationStatus;
    private ApiKeyInfo apiKeyInfo;
    private LocalDateTime reviewedAt;
}
```

### 3. 支付服务接口

**PaymentService接口**:
```java
@DubboService(version = "1.0.0")
public interface PaymentService {

    /**
     * 创建支付订单
     */
    @DubboMethod
    CreatePaymentResponse createPayment(CreatePaymentRequest request);

    /**
     * 查询支付状态
     */
    @DubboMethod
    PaymentStatusResponse getPaymentStatus(GetPaymentStatusRequest request);

    /**
     * 处理支付结果
     */
    @DubboMethod
    PaymentProcessResponse processPaymentResult(PaymentProcessRequest request);

    /**
     * 申请退款
     */
    @DubboMethod
    CreateRefundResponse createRefund(CreateRefundRequest request);

    /**
     * 查询退款状态
     */
    @DubboMethod
    RefundStatusResponse getRefundStatus(GetRefundStatusRequest request);

    /**
     * 关闭支付订单
     */
    @DubboMethod
    ClosePaymentResponse closePayment(ClosePaymentRequest request);

    /**
     * 路由支付请求
     */
    @DubboMethod
    PaymentRouteResponse routePayment(PaymentRouteRequest request);
}
```

**请求响应DTO**:
```java
@Data
@Builder
public class CreatePaymentRequest implements Serializable {
    private String merchantId;
    private String orderId;
    private BigDecimal amount;
    private String currency;
    private String subject;
    private String description;
    private String paymentMethod;
    private CustomerInfo customerInfo;
    private List<GoodsInfo> goodsInfo;
    private String notifyUrl;
    private String returnUrl;
    private LocalDateTime expireTime;
    private String clientIp;
    private String userAgent;
    private Map<String, Object> metadata;
}

@Data
@Builder
public class CreatePaymentResponse implements Serializable {
    private String code;
    private String message;
    private String transactionId;
    private String orderId;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private String paymentUrl;
    private String qrCode;
    private LocalDateTime expireTime;
    private LocalDateTime createdAt;
}

@Data
@Builder
public class PaymentProcessRequest implements Serializable {
    private String transactionId;
    private String channelCode;
    private String channelTransactionId;
    private PaymentStatus status;
    private BigDecimal amount;
    private String currency;
    private String failureReason;
    private LocalDateTime paidTime;
    private Map<String, Object> channelResponse;
    private String signature;
}

@Data
@Builder
public class PaymentProcessResponse implements Serializable {
    private String code;
    private String message;
    private String transactionId;
    private PaymentStatus status;
    private Boolean needRetry;
    private LocalDateTime nextRetryTime;
    private String errorMessage;
}
```

### 4. 风控服务接口

**RiskService接口**:
```java
@DubboService(version = "1.0.0")
public interface RiskService {

    /**
     * 风险评估
     */
    @DubboMethod
    RiskAssessmentResponse assessRisk(RiskAssessmentRequest request);

    /**
     * 查询风险评估结果
     */
    @DubboMethod
    RiskAssessmentQueryResponse getRiskAssessment(GetRiskAssessmentRequest request);

    /**
     * 创建风控规则
     */
    @DubboMethod
    CreateRiskRuleResponse createRiskRule(CreateRiskRuleRequest request);

    /**
     * 更新风控规则
     */
    @DubboMethod
    UpdateRiskRuleResponse updateRiskRule(UpdateRiskRuleRequest request);

    /**
     * 检查黑白名单
     */
    @DubboMethod
    BlacklistCheckResponse checkBlacklist(BlacklistCheckRequest request);

    /**
     * 创建安全策略
     */
    @DubboMethod
    CreateSecurityPolicyResponse createSecurityPolicy(CreateSecurityPolicyRequest request);
}
```

**请求响应DTO**:
```java
@Data
@Builder
public class RiskAssessmentRequest implements Serializable {
    private String transactionId;
    private String merchantId;
    private String userId;
    private BigDecimal amount;
    private String currency;
    private String paymentMethod;
    private String clientIp;
    private String deviceId;
    private String userAgent;
    private Map<String, Object> transactionContext;
    private Map<String, Object> deviceFingerprint;
    private Map<String, Object> locationInfo;
}

@Data
@Builder
public class RiskAssessmentResponse implements Serializable {
    private String code;
    private String message;
    private String assessmentId;
    private String transactionId;
    private String merchantId;
    private Integer riskScore;
    private RiskLevel riskLevel;
    private String assessmentModel;
    private RiskDecision decision;
    private String decisionReason;
    private List<TriggeredRule> triggeredRules;
    private Map<String, Object> riskFeatures;
    private LocalDateTime assessedAt;
}

@Data
@Builder
public class BlacklistCheckRequest implements Serializable {
    private String targetType;
    private String targetValue;
    private String context;
    private Map<String, Object> additionalInfo;
}

@Data
@Builder
public class BlacklistCheckResponse implements Serializable {
    private String code;
    private String message;
    private Boolean isBlacklisted;
    private String listType;
    private String reason;
    private LocalDateTime expireTime;
}
```

### 5. 结算服务接口

**SettlementService接口**:
```java
@DubboService(version = "1.0.0")
public interface SettlementService {

    /**
     * 创建结算批次
     */
    @DubboMethod
    CreateSettlementBatchResponse createSettlementBatch(CreateSettlementBatchRequest request);

    /**
     * 查询结算批次
     */
    @DubboMethod
    SettlementBatchQueryResponse getSettlementBatch(GetSettlementBatchRequest request);

    /**
     * 执行结算
     */
    @DubboMethod
    ExecuteSettlementResponse executeSettlement(ExecuteSettlementRequest request);

    /**
     * 创建对账报告
     */
    @DubboMethod
    CreateReconciliationResponse createReconciliation(CreateReconciliationRequest request);

    /**
     * 查询账户余额
     */
    @DubboMethod
    AccountBalanceResponse getAccountBalance(GetAccountBalanceRequest request);

    /**
     * 更新账户余额
     */
    @DubboMethod
    UpdateAccountResponse updateAccountBalance(UpdateAccountRequest request);
}
```

**请求响应DTO**:
```java
@Data
@Builder
public class CreateSettlementBatchRequest implements Serializable {
    private String merchantId;
    private LocalDate settlementDate;
    private List<String> transactionIds;
    private SettlementConfig settlementConfig;
    private Map<String, Object> metadata;
}

@Data
@Builder
public class CreateSettlementBatchResponse implements Serializable {
    private String code;
    private String message;
    private String batchId;
    private String merchantId;
    private LocalDate settlementDate;
    private Integer transactionCount;
    private BigDecimal totalAmount;
    private BigDecimal feeAmount;
    private BigDecimal settlementAmount;
    private SettlementStatus status;
    private LocalDateTime createdAt;
}

@Data
@Builder
public class AccountBalanceResponse implements Serializable {
    private String code;
    private String message;
    private String accountId;
    private String merchantId;
    private String accountType;
    private String currency;
    private BigDecimal balance;
    private BigDecimal frozenBalance;
    private BigDecimal availableBalance;
    private AccountStatus status;
    private LocalDateTime lastUpdatedAt;
}
```

### 6. 通知服务接口

**NotificationService接口**:
```java
@DubboService(version = "1.0.0")
public interface NotificationService {

    /**
     * 发送通知
     */
    @DubboMethod
    SendNotificationResponse sendNotification(SendNotificationRequest request);

    /**
     * 批量发送通知
     */
    @DubboMethod
    BatchSendNotificationResponse batchSendNotification(BatchSendNotificationRequest request);

    /**
     * 查询通知状态
     */
    @DubboMethod
    NotificationStatusResponse getNotificationStatus(GetNotificationStatusRequest request);

    /**
     * 创建通知模板
     */
    @DubboMethod
    CreateTemplateResponse createNotificationTemplate(CreateTemplateRequest request);

    /**
     * 重试失败通知
     */
    @DubboMethod
    RetryNotificationResponse retryFailedNotification(RetryNotificationRequest request);
}
```

**请求响应DTO**:
```java
@Data
@Builder
public class SendNotificationRequest implements Serializable {
    private String notificationType;
    private String eventId;
    private String merchantId;
    private String userId;
    private List<Recipient> recipients;
    private String subject;
    private String content;
    private String templateId;
    private Map<String, Object> templateData;
    private NotificationPriority priority;
    private LocalDateTime scheduledTime;
    private Map<String, Object> metadata;
}

@Data
@Builder
public class SendNotificationResponse implements Serializable {
    private String code;
    private String message;
    private String notificationId;
    private NotificationStatus status;
    private Integer totalChannels;
    private LocalDateTime createdAt;
}

@Data
@Builder
public class Recipient implements Serializable {
    private String type;
    private String address;
    private Map<String, Object> recipientInfo;
}
```

## 数据传输对象规范

### 1. 基础DTO

**通用响应DTO**:
```java
@Data
@Builder
public class BaseResponse implements Serializable {
    private String code;
    private String message;
    private String requestId;
    private Long timestamp;
}

@Data
@Builder
public class PageResponse<T> implements Serializable {
    private String code;
    private String message;
    private List<T> data;
    private PageInfo pageInfo;
    private String requestId;
    private Long timestamp;
}

@Data
@Builder
public class PageInfo implements Serializable {
    private Integer page;
    private Integer size;
    private Long total;
    private Integer totalPages;
}
```

**枚举定义**:
```java
public enum PaymentStatus {
    PENDING("PENDING", "待支付"),
    PROCESSING("PROCESSING", "处理中"),
    SUCCESS("SUCCESS", "成功"),
    FAILED("FAILED", "失败"),
    CANCELLED("CANCELLED", "已取消"),
    EXPIRED("EXPIRED", "已过期"),
    CLOSED("CLOSED", "已关闭");

    private final String code;
    private final String description;
}

public enum RiskLevel {
    LOW("LOW", "低风险"),
    MEDIUM("MEDIUM", "中风险"),
    HIGH("HIGH", "高风险"),
    CRITICAL("CRITICAL", "严重风险");

    private final String code;
    private final String description;
}

public enum MerchantStatus {
    PENDING("PENDING", "待审核"),
    APPROVED("APPROVED", "已通过"),
    REJECTED("REJECTED", "已拒绝"),
    SUSPENDED("SUSPENDED", "已暂停"),
    CLOSED("CLOSED", "已关闭");

    private final String code;
    private final String description;
}
```

### 2. 复杂DTO

**金额DTO**:
```java
@Data
@Builder
public class Money implements Serializable {
    private BigDecimal amount;
    private String currency;
    private Integer scale;

    public Money add(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Currency mismatch");
        }
        return Money.builder()
            .amount(this.amount.add(other.amount))
            .currency(this.currency)
            .scale(this.scale)
            .build();
    }

    public Money subtract(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Currency mismatch");
        }
        return Money.builder()
            .amount(this.amount.subtract(other.amount))
            .currency(this.currency)
            .scale(this.scale)
            .build();
    }
}
```

**地址DTO**:
```java
@Data
@Builder
public class AddressInfo implements Serializable {
    private String country;
    private String province;
    private String city;
    private String district;
    private String street;
    private String detail;
    private String postalCode;
    private BigDecimal latitude;
    private BigDecimal longitude;
}
```

**联系信息DTO**:
```java
@Data
@Builder
public class ContactInfo implements Serializable {
    private String contactName;
    private String contactEmail;
    private String contactPhone;
    private String contactTitle;
    private String department;
}
```

## 服务调用示例

### 1. 支付流程调用链

**创建支付流程**:
```java
@Service
public class PaymentOrchestrator {

    @Autowired
    private MerchantService merchantService;

    @Autowired
    private UserService userService;

    @Autowired
    private RiskService riskService;

    @Autowired
    private NotificationService notificationService;

    @GlobalTransactional
    public CreatePaymentResponse createPayment(CreatePaymentRequest request) {
        try {
            // 1. 验证商户状态
            CheckMerchantStatusRequest merchantRequest = CheckMerchantStatusRequest.builder()
                .merchantId(request.getMerchantId())
                .build();
            MerchantStatusResponse merchantResponse = merchantService.checkMerchantStatus(merchantRequest);
            if (!"ACTIVE".equals(merchantResponse.getStatus().getCode())) {
                return CreatePaymentResponse.builder()
                    .code("MERCHANT_INACTIVE")
                    .message("商户状态异常")
                    .build();
            }

            // 2. 验证用户状态
            if (StringUtils.isNotBlank(request.getCustomerInfo().getCustomerId())) {
                CheckUserStatusRequest userRequest = CheckUserStatusRequest.builder()
                    .userId(request.getCustomerInfo().getCustomerId())
                    .build();
                UserStatusResponse userResponse = userService.checkUserStatus(userRequest);
                if (!"ACTIVE".equals(userResponse.getStatus().getCode())) {
                    return CreatePaymentResponse.builder()
                        .code("USER_INACTIVE")
                        .message("用户状态异常")
                        .build();
                }
            }

            // 3. 风险评估
            RiskAssessmentRequest riskRequest = RiskAssessmentRequest.builder()
                .transactionId(UUID.randomUUID().toString())
                .merchantId(request.getMerchantId())
                .userId(request.getCustomerInfo().getCustomerId())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .paymentMethod(request.getPaymentMethod())
                .clientIp(request.getClientIp())
                .build();
            RiskAssessmentResponse riskResponse = riskService.assessRisk(riskRequest);

            // 4. 根据风控结果决定是否继续
            if ("BLOCK".equals(riskResponse.getDecision().getCode())) {
                return CreatePaymentResponse.builder()
                    .code("RISK_BLOCKED")
                    .message("风险拦截")
                    .build();
            }

            // 5. 创建支付订单
            CreatePaymentResponse paymentResponse = createPaymentOrder(request);

            // 6. 发送通知
            if ("SUCCESS".equals(paymentResponse.getCode())) {
                SendNotificationRequest notifyRequest = SendNotificationRequest.builder()
                    .notificationType("PAYMENT_CREATED")
                    .eventId(paymentResponse.getTransactionId())
                    .merchantId(request.getMerchantId())
                    .userId(request.getCustomerInfo().getCustomerId())
                    .subject("支付订单创建成功")
                    .content(buildNotificationContent(paymentResponse))
                    .build();
                notificationService.sendNotification(notifyRequest);
            }

            return paymentResponse;

        } catch (Exception e) {
            log.error("Create payment failed", e);
            throw new TransactionException("支付创建失败", e);
        }
    }
}
```

### 2. 异步事件处理

**事件处理器**:
```java
@Component
public class PaymentEventHandler {

    @Autowired
    private SettlementService settlementService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private MerchantService merchantService;

    @RocketMQMessageListener(
        topic = "PAYMENT_EVENTS",
        selectorExpression = "eventType = 'PaymentCompleted'",
        consumerGroup = "settlement-service"
    )
    public void handlePaymentCompleted(PaymentCompletedEvent event) {
        log.info("Handling PaymentCompleted event: {}", event.getEventId());

        try {
            // 1. 更新商户统计数据
            updateMerchantStatistics(event);

            // 2. 预留结算资金
            reserveSettlementAmount(event);

            // 3. 发送成功通知
            sendSuccessNotification(event);

        } catch (Exception e) {
            log.error("Handle PaymentCompleted event failed", e);
            // 重试或进入死信队列
            throw e;
        }
    }

    private void updateMerchantStatistics(PaymentCompletedEvent event) {
        // 调用商户服务更新统计
    }

    private void reserveSettlementAmount(PaymentCompletedEvent event) {
        UpdateAccountRequest request = UpdateAccountRequest.builder()
            .merchantId(event.getMerchantId())
            .accountType("SETTLEMENT")
            .transactionType("RESERVE")
            .amount(event.getAmount())
            .referenceId(event.getTransactionId())
            .referenceType("PAYMENT")
            .build();
        settlementService.updateAccountBalance(request);
    }

    private void sendSuccessNotification(PaymentCompletedEvent event) {
        SendNotificationRequest request = SendNotificationRequest.builder()
            .notificationType("PAYMENT_SUCCESS")
            .eventId(event.getEventId())
            .merchantId(event.getMerchantId())
            .userId(event.getUserId())
            .subject("支付成功")
            .content("您的订单已支付成功")
            .build();
        notificationService.sendNotification(request);
    }
}
```

## 错误处理和重试机制

### 1. 异常定义

**业务异常**:
```java
public class PaymentException extends RuntimeException {
    private final String errorCode;
    private final String errorMessage;

    public PaymentException(String errorCode, String errorMessage) {
        super(errorMessage);
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }
}

public class MerchantException extends RuntimeException {
    private final String errorCode;
    private final String errorMessage;

    public MerchantException(String errorCode, String errorMessage) {
        super(errorMessage);
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }
}

public class RiskException extends RuntimeException {
    private final String errorCode;
    private final String errorMessage;

    public RiskException(String errorCode, String errorMessage) {
        super(errorMessage);
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }
}
```

### 2. 重试配置

**Dubbo重试配置**:
```yaml
dubbo:
  consumer:
    timeout: 5000
    retries: 2
    check: false
  provider:
    timeout: 5000
    retries: 0
  reference:
    userService:
      timeout: 3000
      retries: 3
    merchantService:
      timeout: 5000
      retries: 2
    riskService:
      timeout: 2000
      retries: 1
```

**自定义重试策略**:
```java
@Component
public class PaymentServiceClient {

    @Autowired
    private PaymentService paymentService;

    @Retryable(
        value = {RpcException.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    public CreatePaymentResponse createPaymentWithRetry(CreatePaymentRequest request) {
        try {
            return paymentService.createPayment(request);
        } catch (RpcException e) {
            log.warn("Payment service call failed, retrying: {}", e.getMessage());
            throw e;
        }
    }

    @Recover
    public CreatePaymentResponse recover(RpcException e, CreatePaymentRequest request) {
        log.error("Payment service call failed after retries", e);
        return CreatePaymentResponse.builder()
            .code("SERVICE_UNAVAILABLE")
            .message("支付服务暂时不可用，请稍后重试")
            .build();
    }
}
```

### 3. 熔断机制

**Sentinel熔断配置**:
```yaml
spring:
  cloud:
    sentinel:
      transport:
        dashboard: localhost:8080
      datasource:
        ds1:
          nacos:
            server-addr: localhost:8848
            data-id: ${spring.application.name}-flow-rules
            group-id: DEFAULT_GROUP
            rule-type: flow
```

**熔断规则**:
```java
@Configuration
public class SentinelConfig {

    @PostConstruct
    public void initFlowRules() {
        List<FlowRule> rules = new ArrayList<>();

        // 支付服务熔断规则
        FlowRule paymentRule = new FlowRule();
        paymentRule.setResource("com.pp.payment.service.PaymentService:createPayment");
        paymentRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        paymentRule.setCount(100);
        paymentRule.setStrategy(RuleConstant.STRATEGY_CHAIN);
        rules.add(paymentRule);

        // 商户服务熔断规则
        FlowRule merchantRule = new FlowRule();
        merchantRule.setResource("com.pp.merchant.service.MerchantService:checkMerchantStatus");
        merchantRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        merchantRule.setCount(200);
        rules.add(merchantRule);

        FlowRuleManager.loadRules(rules);
    }
}
```

## 数据一致性保证

### 1. 分布式事务

**Seata配置**:
```yaml
seata:
  enabled: true
  application-id: ${spring.application.name}
  tx-service-group: ${spring.application.name}-tx-group
  config:
    type: nacos
    nacos:
      server-addr: ${spring.cloud.nacos.discovery.server-addr}
      namespace: ${spring.cloud.nacos.discovery.namespace}
      group: SEATA_GROUP
  registry:
    type: nacos
    nacos:
      server-addr: ${spring.cloud.nacos.discovery.server-addr}
      namespace: ${spring.cloud.nacos.discovery.namespace}
      group: SEATA_GROUP
```

**事务注解**:
```java
@Service
public class PaymentServiceImpl implements PaymentService {

    @GlobalTransactional(rollbackFor = Exception.class)
    @Override
    public CreatePaymentResponse createPayment(CreatePaymentRequest request) {
        // 1. 创建支付订单
        PaymentTransaction payment = createPaymentTransaction(request);

        // 2. 调用风控服务
        riskService.assessRisk(buildRiskRequest(request, payment));

        // 3. 调用商户服务（如果需要）
        merchantService.updateMerchantStatistics(buildMerchantRequest(payment));

        // 4. 调用通知服务
        notificationService.sendNotification(buildNotificationRequest(payment));

        return buildResponse(payment);
    }
}
```

### 2. 补偿事务

**Saga模式实现**:
```java
@Component
public class PaymentSaga {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private RiskService riskService;

    @Autowired
    private MerchantService merchantService;

    public SagaExecution executePaymentSaga(CreatePaymentRequest request) {
        SagaExecution saga = SagaExecution.builder()
            .sagaId(UUID.randomUUID().toString())
            .sagaType("PAYMENT_PROCESSING")
            .request(request)
            .build();

        try {
            // 步骤1：创建支付
            executeStep(saga, "CREATE_PAYMENT",
                () -> paymentService.createPayment(request),
                () -> paymentService.reversePayment(saga.getPaymentId()));

            // 步骤2：风险评估
            executeStep(saga, "RISK_ASSESSMENT",
                () -> riskService.assessRisk(buildRiskRequest(saga)),
                () -> riskService.reverseAssessment(saga.getAssessmentId()));

            // 步骤3：更新商户统计
            executeStep(saga, "UPDATE_MERCHANT_STATS",
                () -> merchantService.updateStatistics(buildMerchantRequest(saga)),
                () -> merchantService.reverseStatistics(saga.getMerchantId()));

            saga.status(SagaStatus.COMPLETED);
            return saga;

        } catch (Exception e) {
            log.error("Payment saga failed, starting compensation", e);
            executeCompensation(saga);
            saga.status(SagaStatus.FAILED);
            throw e;
        }
    }

    private void executeStep(SagaExecution saga, String stepName,
                             Supplier<Object> action, Runnable compensation) {
        try {
            Object result = action.get();
            saga.addStep(SagaStep.builder()
                .stepName(stepName)
                .status(SagaStepStatus.COMPLETED)
                .compensation(compensation)
                .result(result)
                .build());
        } catch (Exception e) {
            saga.addStep(SagaStep.builder()
                .stepName(stepName)
                .status(SagaStepStatus.FAILED)
                .compensation(compensation)
                .error(e)
                .build());
            throw e;
        }
    }

    private void executeCompensation(SagaExecution saga) {
        List<SagaStep> steps = saga.getSteps();
        Collections.reverse(steps);

        for (SagaStep step : steps) {
            if (step.getStatus() == SagaStepStatus.COMPLETED && step.getCompensation() != null) {
                try {
                    step.getCompensation().run();
                    step.setStatus(SagaStepStatus.COMPENSATED);
                } catch (Exception e) {
                    log.error("Compensation failed for step: {}", step.getStepName(), e);
                    // 记录补偿失败，可能需要人工介入
                }
            }
        }
    }
}
```

### 3. 最终一致性

**事件驱动一致性**:
```java
@Component
public class EventConsistencyHandler {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private MerchantService merchantService;

    @Autowired
    private SettlementService settlementService;

    @RocketMQMessageListener(
        topic = "PAYMENT_EVENTS",
        selectorExpression = "eventType = 'PaymentCompleted'",
        consumerGroup = "consistency-handler"
    )
    public void handlePaymentCompleted(PaymentCompletedEvent event) {
        String transactionId = event.getTransactionId();

        // 使用分布式锁确保幂等性
        String lockKey = "consistency:payment:" + transactionId;

        try {
            if (redisLock.tryLock(lockKey, 30, TimeUnit.SECONDS)) {
                // 1. 更新商户统计
                updateMerchantStats(event);

                // 2. 预留结算资金
                reserveSettlement(event);

                // 3. 更新查询模型
                updateQueryModel(event);

                // 4. 记录一致性检查点
                recordConsistencyCheckpoint(event);
            }
        } catch (Exception e) {
            log.error("Handle payment completed event failed", e);
            // 重试或人工处理
        } finally {
            redisLock.unlock(lockKey);
        }
    }

    @Scheduled(fixedDelay = 60000) // 每分钟检查一次
    public void checkConsistency() {
        // 检查未完成的一致性任务
        List<ConsistencyCheckpoint> pendingCheckpoints =
            consistencyRepository.findPendingCheckpoints();

        for (ConsistencyCheckpoint checkpoint : pendingCheckpoints) {
            try {
                verifyConsistency(checkpoint);
            } catch (Exception e) {
                log.error("Consistency check failed for checkpoint: {}", checkpoint.getId(), e);
            }
        }
    }
}
```

## 监控和日志

### 1. 调用链追踪

**Dubbo追踪配置**:
```yaml
dubbo:
  consumer:
    filter: tracing
  provider:
    filter: tracing

spring:
  sleuth:
    zipkin:
      base-url: http://localhost:9411
    sampler:
      probability: 1.0
```

**自定义追踪**:
```java
@Component
public class DubboTraceFilter implements Filter {

    @Autowired
    private Tracer tracer;

    @Override
    public Result invoke(Invoker<?> invoker, Invocation invocation) throws RpcException {
        Span span = tracer.nextSpan()
            .name("dubbo-call")
            .tag("service", invoker.getInterface().getName())
            .tag("method", invocation.getMethodName())
            .tag("dubbo.version", invocation.getAttachment("version"));

        try (Tracer.SpanInScope ws = tracer.withSpanInScope(span.start())) {
            // 传递追踪信息
            invocation.getAttachments().put("traceId", span.context().traceId());
            invocation.getAttachments().put("spanId", span.context().spanId());

            Result result = invoker.invoke(invocation);

            if (result.hasException()) {
                span.tag("error", result.getException().getMessage());
            }

            return result;
        } finally {
            span.end();
        }
    }
}
```

### 2. 性能监控

**Dubbo监控**:
```java
@Component
public class DubboMetrics {

    private final MeterRegistry meterRegistry;

    @EventListener
    public void recordDubboCall(DubboCallEvent event) {
        Timer.Sample sample = Timer.start(meterRegistry);
        sample.stop(Timer.builder("dubbo.call.duration")
            .tag("service", event.getServiceName())
            .tag("method", event.getMethodName())
            .tag("status", event.getStatus())
            .register(meterRegistry));

        Counter.builder("dubbo.call.count")
            .tag("service", event.getServiceName())
            .tag("method", event.getMethodName())
            .tag("status", event.getStatus())
            .register(meterRegistry)
            .increment();
    }
}
```

### 3. 日志规范

**日志格式**:
```yaml
logging:
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss.SSS} [%X{traceId},%X{spanId}] [%thread] %-5level %logger{36} - %msg%n"
    file: "%d{yyyy-MM-dd HH:mm:ss.SSS} [%X{traceId},%X{spanId}] [%thread] %-5level %logger{36} - %msg%n"
  level:
    com.pp: DEBUG
    org.apache.dubbo: INFO
```

**结构化日志**:
```java
@Component
public class DubboLogger {

    public void logServiceCall(String service, String method, Object[] args, Result result, long duration) {
        Map<String, Object> logData = new HashMap<>();
        logData.put("service", service);
        logData.put("method", method);
        logData.put("args", args);
        logData.put("success", !result.hasException());
        logData.put("duration", duration);

        if (result.hasException()) {
            logData.put("error", result.getException().getMessage());
        }

        log.info("Dubbo service call: {}", JsonUtils.toJson(logData));
    }
}
```

## 测试策略

### 1. 单元测试

**服务测试**:
```java
@SpringBootTest
public class PaymentServiceTest {

    @Autowired
    private PaymentService paymentService;

    @MockBean
    private MerchantService merchantService;

    @MockBean
    private RiskService riskService;

    @Test
    public void testCreatePaymentSuccess() {
        // Given
        CreatePaymentRequest request = buildTestRequest();

        when(merchantService.checkMerchantStatus(any()))
            .thenReturn(MerchantStatusResponse.builder()
                .status(MerchantStatus.ACTIVE)
                .build());

        when(riskService.assessRisk(any()))
            .thenReturn(RiskAssessmentResponse.builder()
                .decision(RiskDecision.PASS)
                .build());

        // When
        CreatePaymentResponse response = paymentService.createPayment(request);

        // Then
        assertThat(response.getCode()).isEqualTo("SUCCESS");
        assertThat(response.getTransactionId()).isNotNull();

        verify(merchantService).checkMerchantStatus(any());
        verify(riskService).assessRisk(any());
    }
}
```

### 2. 集成测试

**端到端测试**:
```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {
    "dubbo.registry.address = N/A",
    "dubbo.consumer.check = false"
})
public class PaymentIntegrationTest {

    @Autowired
    private TestDubboConsumer testDubboConsumer;

    @Test
    public void testPaymentFlow() {
        // 1. 创建支付
        CreatePaymentRequest request = buildIntegrationTestRequest();
        CreatePaymentResponse paymentResponse = testDubboConsumer.createPayment(request);
        assertThat(paymentResponse.getCode()).isEqualTo("SUCCESS");

        // 2. 查询支付状态
        GetPaymentStatusRequest statusRequest = GetPaymentStatusRequest.builder()
            .transactionId(paymentResponse.getTransactionId())
            .build();
        PaymentStatusResponse statusResponse = testDubboConsumer.getPaymentStatus(statusRequest);
        assertThat(statusResponse.getStatus()).isEqualTo(PaymentStatus.PENDING);

        // 3. 模拟支付成功
        PaymentProcessRequest processRequest = PaymentProcessRequest.builder()
            .transactionId(paymentResponse.getTransactionId())
            .status(PaymentStatus.SUCCESS)
            .paidTime(LocalDateTime.now())
            .build();
        PaymentProcessResponse processResponse = testDubboConsumer.processPaymentResult(processRequest);
        assertThat(processResponse.getCode()).isEqualTo("SUCCESS");

        // 4. 验证最终状态
        PaymentStatusResponse finalStatus = testDubboConsumer.getPaymentStatus(statusRequest);
        assertThat(finalStatus.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
    }
}
```

## 总结

本集成契约文档定义了PP支付平台微服务间的完整集成规范，包括：

1. **完整的服务接口**: 涵盖所有核心服务的RPC接口定义
2. **标准化的数据传输**: 统一的DTO设计和序列化规范
3. **可靠的通信机制**: 重试、熔断和降级策略
4. **数据一致性保证**: 分布式事务和最终一致性方案
5. **完善的监控体系**: 调用链追踪和性能监控
6. **全面的测试策略**: 单元测试和集成测试覆盖

该集成契约为支付平台的微服务架构提供了坚实的技术基础，确保服务间的可靠通信和数据一致性。