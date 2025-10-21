# 事件契约文档

**创建日期**: 2025-10-21
**更新日期**: 2025-10-21
**状态**: 完成
**版本**: 1.0

## 概述

本文档定义了PP支付平台的领域事件契约，包括事件格式定义、事件版本兼容性策略、事件发布和订阅契约。事件驱动架构是系统解耦和最终一致性的核心机制，确保各边界上下文之间的松耦合通信。

## 事件架构设计

### 1. 事件元模型

**基础事件结构**:
```json
{
  "eventId": "string",
  "eventType": "string",
  "eventVersion": "integer",
  "aggregateId": "string",
  "aggregateType": "string",
  "occurredAt": "datetime",
  "causationId": "string",
  "correlationId": "string",
  "eventData": "object",
  "metadata": {
    "source": "string",
    "version": "string",
    "traceId": "string",
    "userId": "string",
    "merchantId": "string"
  }
}
```

**字段说明**:
- `eventId`: 事件唯一标识符（UUID格式）
- `eventType`: 事件类型名称
- `eventVersion`: 事件版本号，用于兼容性管理
- `aggregateId`: 聚合根ID
- `aggregateType`: 聚合根类型
- `occurredAt`: 事件发生时间（ISO 8601格式）
- `causationId`: 因果事件ID，用于事件链追踪
- `correlationId`: 关联ID，用于业务流程追踪
- `eventData`: 事件业务数据
- `metadata`: 事件元数据

### 2. 事件命名规范

**事件命名模式**:
- **过去时态**: 表示已经发生的事实
- **聚合根前缀**: 明确事件来源
- **业务意图**: 体现业务含义

**命名格式**: `{AggregateRoot}{Action}PastTense`

**示例**:
- `PaymentCreated` - 支付已创建
- `PaymentCompleted` - 支付已完成
- `PaymentFailed` - 支付已失败
- `MerchantActivated` - 商户已激活

## 支付核心上下文事件

### 1. PaymentCreated（支付已创建）

**事件类型**: `PaymentCreated`
**事件版本**: `1`
**聚合根**: `PaymentTransaction`

**事件数据**:
```json
{
  "transactionId": "TXN202501210001",
  "merchantId": "MCH202501210001",
  "orderId": "ORD202501001",
  "amount": 100.00,
  "currency": "CNY",
  "paymentMethod": "ALIPAY",
  "subject": "商品购买",
  "description": "订单描述",
  "customerInfo": {
    "customerId": "CUST001",
    "customerName": "张三",
    "customerEmail": "zhangsan@example.com"
  },
  "notifyUrl": "https://merchant.example.com/notify",
  "returnUrl": "https://merchant.example.com/return",
  "expireTime": "2025-10-21T12:00:00Z",
  "clientIp": "192.168.1.100"
}
```

**触发条件**:
- 商户发起支付请求
- 系统验证通过并创建支付订单

**订阅者**:
- 风控服务（进行风险评估）
- 通知服务（准备发送通知）
- 订单服务（更新订单状态）

### 2. PaymentCompleted（支付已完成）

**事件类型**: `PaymentCompleted`
**事件版本**: `1`
**聚合根**: `PaymentTransaction`

**事件数据**:
```json
{
  "transactionId": "TXN202501210001",
  "merchantId": "MCH202501210001",
  "orderId": "ORD202501001",
  "amount": 100.00,
  "currency": "CNY",
  "actualAmount": 99.70,
  "feeAmount": 0.30,
  "paymentMethod": "ALIPAY",
  "channelCode": "ALIPAY_WEB",
  "channelTransactionId": "2025102122001234567890123456",
  "paidTime": "2025-10-21T10:35:00Z",
  "customerInfo": {
    "customerId": "CUST001",
    "customerName": "张三"
  }
}
```

**触发条件**:
- 支付渠道返回成功结果
- 系统确认支付状态

**订阅者**:
- 结算服务（更新结算数据）
- 通知服务（发送成功通知）
- 商户服务（更新商户统计）
- 订单服务（确认订单支付）

### 3. PaymentFailed（支付已失败）

**事件类型**: `PaymentFailed`
**事件版本**: `1`
**聚合根**: `PaymentTransaction`

**事件数据**:
```json
{
  "transactionId": "TXN202501210001",
  "merchantId": "MCH202501210001",
  "orderId": "ORD202501001",
  "amount": 100.00,
  "currency": "CNY",
  "paymentMethod": "ALIPAY",
  "failureReason": "INSUFFICIENT_BALANCE",
  "failureDescription": "用户余额不足",
  "channelCode": "ALIPAY_WEB",
  "channelTransactionId": "2025102122001234567890123456",
  "failedTime": "2025-10-21T10:35:00Z",
  "retryable": false
}
```

**触发条件**:
- 支付渠道返回失败结果
- 支付超时
- 系统异常导致支付失败

**订阅者**:
- 通知服务（发送失败通知）
- 订单服务（更新订单状态）
- 风控服务（记录失败模式）

### 4. PaymentExpired（支付已过期）

**事件类型**: `PaymentExpired`
**事件版本**: `1`
**聚合根**: `PaymentTransaction`

**事件数据**:
```json
{
  "transactionId": "TXN202501210001",
  "merchantId": "MCH202501210001",
  "orderId": "ORD202501001",
  "amount": 100.00,
  "currency": "CNY",
  "paymentMethod": "ALIPAY",
  "expireTime": "2025-10-21T12:00:00Z",
  "expiredTime": "2025-10-21T12:00:01Z"
}
```

**触发条件**:
- 支付订单超过有效期未支付
- 定时任务检测到过期订单

**订阅者**:
- 订单服务（更新订单状态）
- 通知服务（发送过期通知）

### 5. RefundCreated（退款已创建）

**事件类型**: `RefundCreated`
**事件版本**: `1`
**聚合根**: `PaymentRefund`

**事件数据**:
```json
{
  "refundId": "REF202501210001",
  "originalTransactionId": "TXN202501210001",
  "merchantId": "MCH202501210001",
  "refundAmount": 50.00,
  "refundCurrency": "CNY",
  "refundReason": "商品质量问题",
  "operatorInfo": {
    "operatorId": "OP001",
    "operatorName": "客服小王",
    "operatorType": "MERCHANT_STAFF"
  },
  "createdTime": "2025-10-21T11:00:00Z"
}
```

**触发条件**:
- 商户或系统发起退款请求
- 退款验证通过

**订阅者**:
- 支付服务（处理退款流程）
- 通知服务（准备退款通知）
- 结算服务（预留退款金额）

### 6. RefundCompleted（退款已完成）

**事件类型**: `RefundCompleted`
**事件版本**: `1`
**聚合根**: `PaymentRefund`

**事件数据**:
```json
{
  "refundId": "REF202501210001",
  "originalTransactionId": "TXN202501210001",
  "merchantId": "MCH202501210001",
  "refundAmount": 50.00,
  "refundCurrency": "CNY",
  "channelRefundId": "2025102121123456789012345678",
  "refundedTime": "2025-10-21T11:05:00Z",
  "actualRefundAmount": 49.85,
  "refundFeeAmount": 0.15
}
```

**触发条件**:
- 退款渠道确认退款成功
- 系统更新退款状态

**订阅者**:
- 结算服务（更新结算数据）
- 通知服务（发送退款成功通知）
- 商户服务（更新商户统计）

## 商户服务上下文事件

### 1. MerchantRegistered（商户已注册）

**事件类型**: `MerchantRegistered`
**事件版本**: `1`
**聚合根**: `Merchant`

**事件数据**:
```json
{
  "merchantId": "MCH202501210001",
  "merchantCode": "MCH001",
  "businessInfo": {
    "businessName": "示例商户",
    "businessRegistration": "91110000123456789X",
    "legalPerson": "李四",
    "businessType": "E_COMMERCE"
  },
  "contactInfo": {
    "contactName": "王五",
    "contactEmail": "wangwu@example.com",
    "contactPhone": "13900139000"
  },
  "registeredTime": "2025-10-21T08:00:00Z"
}
```

**触发条件**:
- 商户提交注册申请
- 系统创建商户记录

**订阅者**:
- 通知服务（发送注册确认邮件）
- 风控服务（初始风险评级）
- 运营服务（待审核提醒）

### 2. MerchantActivated（商户已激活）

**事件类型**: `MerchantActivated`
**事件版本**: `1`
**聚合根**: `Merchant`

**事件数据**:
```json
{
  "merchantId": "MCH202501210001",
  "merchantCode": "MCH001",
  "businessName": "示例商户",
  "activationTime": "2025-10-21T09:30:00Z",
  "reviewedBy": "admin001",
  "apiKeyInfo": {
    "keyId": "KEY202501210001",
    "keyName": "生产环境密钥",
    "permissions": [
      "payment:create",
      "payment:query"
    ]
  },
  "feeStructure": {
    "paymentFeeRate": 0.006,
    "settlementFee": 2.00
  }
}
```

**触发条件**:
- 管理员审核通过商户申请
- 系统激活商户账户

**订阅者**:
- 通知服务（发送激活通知）
- 支付服务（启用支付权限）
- 结算服务（创建结算账户）

### 3. MerchantSuspended（商户已暂停）

**事件类型**: `MerchantSuspended`
**事件版本**: `1`
**聚合根**: `Merchant`

**事件数据**:
```json
{
  "merchantId": "MCH202501210001",
  "merchantCode": "MCH001",
  "suspensionReason": "风险控制",
  "suspensionType": "TEMPORARY",
  "suspendedBy": "risk_system",
  "suspendedTime": "2025-10-21T14:00:00Z",
  "expectedResumeTime": "2025-10-22T14:00:00Z"
}
```

**触发条件**:
- 检测到高风险行为
- 管理员手动暂停
- 合规检查失败

**订阅者**:
- 支付服务（暂停支付权限）
- 通知服务（发送暂停通知）
- 风控服务（记录风险事件）

## 风控安全上下文事件

### 1. RiskAssessed（风控已评估）

**事件类型**: `RiskAssessed`
**事件版本**: `1`
**聚合根**: `RiskAssessment`

**事件数据**:
```json
{
  "assessmentId": "RISK202501210001",
  "transactionId": "TXN202501210001",
  "merchantId": "MCH202501210001",
  "riskScore": 75,
  "riskLevel": "HIGH",
  "assessmentModel": "MACHINE_LEARNING_V1",
  "decision": "REVIEW",
  "decisionReason": "交易金额超过阈值",
  "triggeredRules": [
    {
      "ruleId": "RULE202501210001",
      "ruleName": "大额交易监控",
      "riskScore": 50
    }
  ],
  "riskFeatures": {
    "amount": 15000.00,
    "frequencyScore": 30,
    "deviceRiskScore": 20,
    "locationRiskScore": 10
  },
  "assessedTime": "2025-10-21T10:00:00Z"
}
```

**触发条件**:
- 支付交易触发风控评估
- 风控引擎完成风险评估

**订阅者**:
- 支付服务（根据风控决策处理）
- 运营服务（高风险交易提醒）
- 商户服务（更新商户风险等级）

### 2. SecurityAlertTriggered（安全警报已触发）

**事件类型**: `SecurityAlertTriggered`
**事件版本**: `1`
**聚合根**: `SecurityPolicy`

**事件数据**:
```json
{
  "alertId": "ALERT202501210001",
  "policyId": "POLICY202501210001",
  "policyName": "API异常访问监控",
  "alertType": "ABNORMAL_API_ACCESS",
  "severity": "HIGH",
  "targetType": "MERCHANT",
  "targetId": "MCH202501210001",
  "triggerCondition": {
    "ipAddress": "192.168.1.100",
    "requestCount": 1000,
    "timeWindow": "1分钟"
  },
  "alertMessage": "检测到异常高频API访问",
  "triggeredTime": "2025-10-21T15:30:00Z",
  "requiredActions": [
    "TEMPORARY_SUSPEND",
    "MANUAL_REVIEW"
  ]
}
```

**触发条件**:
- 触发安全策略规则
- 检测到异常行为模式

**订阅者**:
- 商户服务（执行安全措施）
- 运营服务（发送告警通知）
- 审计服务（记录安全事件）

## 结算财务上下文事件

### 1. SettlementBatchCreated（结算批次已创建）

**事件类型**: `SettlementBatchCreated`
**事件版本**: `1`
**聚合根**: `SettlementBatch`

**事件数据**:
```json
{
  "batchId": "BATCH202501210001",
  "batchDate": "2025-10-21",
  "merchantId": "MCH202501210001",
  "transactionCount": 150,
  "totalAmount": 50000.00,
  "feeAmount": 300.00,
  "settlementAmount": 49700.00,
  "currency": "CNY",
  "estimatedSettlementTime": "2025-10-22T09:00:00Z",
  "createdTime": "2025-10-21T23:59:59Z"
}
```

**触发条件**:
- 定时任务启动结算流程
- 系统生成结算批次

**订阅者**:
- 支付服务（锁定结算资金）
- 通知服务（准备结算通知）
- 商户服务（更新商户余额）

### 2. SettlementCompleted（结算已完成）

**事件类型**: `SettlementCompleted`
**事件版本**: `1`
**聚合根**: `SettlementBatch`

**事件数据**:
```json
{
  "batchId": "BATCH202501210001",
  "batchDate": "2025-10-21",
  "merchantId": "MCH202501210001",
  "settlementAmount": 49700.00,
  "bankAccountInfo": {
    "bankName": "中国工商银行",
    "accountNumber": "6222021234567890123",
    "accountName": "示例商户"
  },
  "settlementTime": "2025-10-22T09:30:00Z",
  "bankReference": "BANK20250122001"
}
```

**触发条件**:
- 银行确认转账成功
- 系统更新结算状态

**订阅者**:
- 通知服务（发送结算完成通知）
- 商户服务（更新账户余额）
- 财务服务（更新财务报表）

### 3. ReconciliationCompleted（对账已完成）

**事件类型**: `ReconciliationCompleted`
**事件版本**: `1`
**聚合根**: `ReconciliationReport`

**事件数据**:
```json
{
  "reportId": "RECONC202501210001",
  "reconciliationDate": "2025-10-21",
  "channelCode": "ALIPAY",
  "totalTransactions": 200,
  "matchedTransactions": 198,
  "mismatchedTransactions": 2,
  "totalAmount": 65000.00,
  "matchedAmount": 64800.00,
  "mismatchedAmount": 200.00,
  "completedTime": "2025-10-22T08:30:00Z",
  "discrepanciesFound": true,
  "autoAdjustmentAmount": 50.00
}
```

**触发条件**:
- 对账流程完成
- 系统生成对账报告

**订阅者**:
- 运营服务（差异处理提醒）
- 财务服务（更新对账记录）
- 商户服务（通知对账结果）

## 通知服务上下文事件

### 1. NotificationCreated（通知已创建）

**事件类型**: `NotificationCreated`
**事件版本**: `1`
**聚合根**: `Notification`

**事件数据**:
```json
{
  "notificationId": "NOTIFY202501210001",
  "eventId": "EVT202501210001",
  "notificationType": "PAYMENT_SUCCESS",
  "recipients": [
    {
      "type": "EMAIL",
      "address": "user@example.com",
      "status": "PENDING"
    },
    {
      "type": "SMS",
      "address": "13800138000",
      "status": "PENDING"
    }
  ],
  "subject": "支付成功通知",
  "templateId": "TPL_PAYMENT_SUCCESS",
  "templateData": {
    "orderId": "ORD202501001",
    "amount": "100.00",
    "currency": "CNY"
  },
  "priority": "NORMAL",
  "scheduledTime": "2025-10-21T10:36:00Z",
  "createdTime": "2025-10-21T10:35:00Z"
}
```

**触发条件**:
- 业务事件需要通知
- 系统创建通知记录

**订阅者**:
- 通知处理器（发送通知）
- 监控服务（通知状态监控）

### 2. NotificationDelivered（通知已投递）

**事件类型**: `NotificationDelivered`
**事件版本**: `1`
**聚合根**: `Notification`

**事件数据**:
```json
{
  "notificationId": "NOTIFY202501210001",
  "deliveryRecords": [
    {
      "recordId": "DELIVERY202501210001",
      "deliveryChannel": "EMAIL",
      "deliveryAddress": "user@example.com",
      "deliveryStatus": "DELIVERED",
      "deliveredTime": "2025-10-21T10:36:30Z",
      "responseCode": "200",
      "responseMessage": "OK"
    },
    {
      "recordId": "DELIVERY202501210002",
      "deliveryChannel": "SMS",
      "deliveryAddress": "13800138000",
      "deliveryStatus": "DELIVERED",
      "deliveredTime": "2025-10-21T10:37:00Z",
      "responseCode": "0",
      "responseMessage": "DELIVERED"
    }
  ],
  "overallStatus": "COMPLETED",
  "completedTime": "2025-10-21T10:37:00Z"
}
```

**触发条件**:
- 所有通知渠道投递完成
- 系统更新通知状态

**订阅者**:
- 监控服务（通知投递统计）
- 业务服务（通知完成回调）

## 事件版本兼容性

### 1. 版本策略

**语义化版本**:
- `MAJOR.MINOR.PATCH`
- `MAJOR`: 不兼容的API变更
- `MINOR`: 向后兼容的功能性新增
- `PATCH`: 向后兼容的问题修正

**版本兼容性矩阵**:
| 消费者版本 | 生产者版本 | 兼容性 |
|------------|------------|--------|
| 1.0 | 1.0 | ✅ 完全兼容 |
| 1.0 | 1.1 | ✅ 向后兼容 |
| 1.0 | 2.0 | ❌ 不兼容 |
| 1.1 | 1.0 | ⚠️ 功能缺失 |

### 2. 演进策略

**字段变更规则**:
- **新增字段**: 可选字段，不影响现有消费者
- **删除字段**: 需要新的主版本
- **修改字段类型**: 需要新的主版本
- **修改字段语义**: 需要新的主版本

**示例演进**:
```json
// v1.0
{
  "transactionId": "TXN001",
  "amount": 100.00,
  "currency": "CNY"
}

// v1.1 - 向后兼容
{
  "transactionId": "TXN001",
  "amount": 100.00,
  "currency": "CNY",
  "actualAmount": 99.70,  // 新增字段
  "feeAmount": 0.30       // 新增字段
}

// v2.0 - 不兼容变更
{
  "transactionId": "TXN001",
  "payment": {             // 结构变更
    "amount": 100.00,
    "currency": "CNY"
  }
}
```

### 3. 兼容性处理

**生产端兼容性**:
```java
@Component
public class EventVersioningManager {

    public String serializeEvent(DomainEvent event, String targetVersion) {
        switch (targetVersion) {
            case "1.0":
                return convertToV1(event);
            case "1.1":
                return convertToV11(event);
            default:
                return convertToLatest(event);
        }
    }

    private String convertToV1(DomainEvent event) {
        // 移除v1.1+的字段
        // 保持v1.0的格式
    }
}
```

**消费端兼容性**:
```java
@Component
public class EventVersionHandler {

    @EventListener
    public void handlePaymentEvent(PaymentEventV1 event) {
        // 处理v1.0格式事件
    }

    @EventListener
    public void handlePaymentEvent(PaymentEventV11 event) {
        // 处理v1.1格式事件
    }

    @EventListener
    public void handlePaymentEvent(PaymentEventV2 event) {
        // 处理v2.0格式事件
    }
}
```

## 事件发布契约

### 1. 发布机制

**事务性发件箱模式**:
```java
@Transactional
public class PaymentService {

    public PaymentResult createPayment(CreatePaymentCommand command) {
        // 1. 业务逻辑处理
        PaymentTransaction payment = processPayment(command);

        // 2. 保存聚合根状态
        paymentRepository.save(payment);

        // 3. 保存事件到发件箱
        List<DomainEvent> events = payment.getUncommittedEvents();
        eventOutbox.save(events);

        // 4. 事务提交后发布事件
        TransactionSynchronizationManager.registerSynchronization(
            new EventPublishSynchronization(events)
        );

        return payment;
    }
}
```

**发布器配置**:
```java
@Component
public class EventPublisher {

    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    public void publishEvent(DomainEvent event) {
        String topic = getTopicForEvent(event.getEventType());
        String tag = getTagForEvent(event.getEventType());

        rocketMQTemplate.asyncSend(
            topic + ":" + tag,
            MessageBuilder.withPayload(event)
                .setHeader("eventId", event.getEventId())
                .setHeader("eventType", event.getEventType())
                .setHeader("eventVersion", event.getEventVersion())
                .setHeader("aggregateId", event.getAggregateId())
                .build(),
            new SendCallback() {
                @Override
                public void onSuccess(SendResult result) {
                    log.info("Event published successfully: {}", event.getEventId());
                }

                @Override
                public void onException(Throwable e) {
                    log.error("Event publish failed: {}", event.getEventId(), e);
                    // 重试或进入死信队列
                }
            }
        );
    }
}
```

### 2. 重试策略

**指数退避重试**:
```java
@Component
public class EventRetryHandler {

    @Retryable(
        value = {Exception.class},
        maxAttempts = 3,
        backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    public void publishEventWithRetry(DomainEvent event) {
        try {
            eventPublisher.publishEvent(event);
        } catch (Exception e) {
            log.warn("Event publish failed, retrying: {}", event.getEventId(), e);
            throw e;
        }
    }

    @Recover
    public void recover(Exception e, DomainEvent event) {
        // 最终失败处理
        deadLetterQueueService.save(event, e);
        monitoringService.alertEventPublishFailure(event, e);
    }
}
```

### 3. 死信队列处理

**死信队列配置**:
```properties
# RocketMQ死信队列配置
rocketmq.consumer.deadLetterTopic=DLQ_EVENTS
rocketmq.consumer.deadLetterTag=FAILED_EVENTS
rocketmq.consumer.maxReconsumeTimes=3
```

**死信处理器**:
```java
@Component
@RocketMQMessageListener(
    topic = "DLQ_EVENTS",
    consumerGroup = "dead-letter-consumer"
)
public class DeadLetterHandler implements RocketMQListener<DomainEvent> {

    @Override
    public void onMessage(DomainEvent event) {
        log.error("Event in dead letter queue: {}", event.getEventId());

        // 1. 记录失败事件
        failedEventRepository.save(event);

        // 2. 发送告警
        alertService.sendEventFailureAlert(event);

        // 3. 人工处理标记
        manualProcessRepository.createProcessTask(event);
    }
}
```

## 事件订阅契约

### 1. 订阅配置

**订阅注解**:
```java
@Component
public class PaymentEventHandler {

    @RocketMQMessageListener(
        topic = "PAYMENT_EVENTS",
        selectorExpression = "eventType IN ('PaymentCreated', 'PaymentCompleted', 'PaymentFailed')",
        consumerGroup = "settlement-service",
        consumeMode = ConsumeMode.ORDERLY,
        consumeThreadMax = 4
    )
    public void handlePaymentEvents(DomainEvent event) {
        switch (event.getEventType()) {
            case "PaymentCreated":
                handlePaymentCreated(event);
                break;
            case "PaymentCompleted":
                handlePaymentCompleted(event);
                break;
            case "PaymentFailed":
                handlePaymentFailed(event);
                break;
        }
    }
}
```

**订阅管理器**:
```java
@Component
public class EventSubscriptionManager {

    public void subscribe(String eventType, String consumerGroup, String callbackUrl) {
        EventSubscription subscription = EventSubscription.builder()
            .eventType(eventType)
            .consumerGroup(consumerGroup)
            .callbackUrl(callbackUrl)
            .status("ACTIVE")
            .build();

        subscriptionRepository.save(subscription);
        updateRocketMQSubscription(subscription);
    }

    public void unsubscribe(String subscriptionId) {
        EventSubscription subscription = subscriptionRepository.findById(subscriptionId);
        subscription.setStatus("INACTIVE");
        subscriptionRepository.save(subscription);
        updateRocketMQSubscription(subscription);
    }
}
```

### 2. 幂等性处理

**幂等性处理器**:
```java
@Component
public class IdempotentEventHandler {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    public boolean isEventProcessed(String eventId) {
        String key = "processed_event:" + eventId;
        return redisTemplate.hasKey(key);
    }

    public void markEventProcessed(String eventId, long ttl) {
        String key = "processed_event:" + eventId;
        redisTemplate.opsForValue().set(key, "processed", ttl, TimeUnit.SECONDS);
    }

    @EventListener
    public void handleEventWithIdempotency(DomainEvent event) {
        if (isEventProcessed(event.getEventId())) {
            log.debug("Event already processed: {}", event.getEventId());
            return;
        }

        try {
            // 处理事件
            processEvent(event);

            // 标记已处理（30天过期）
            markEventProcessed(event.getEventId(), 30 * 24 * 60 * 60);

        } catch (Exception e) {
            log.error("Event processing failed: {}", event.getEventId(), e);
            throw e;
        }
    }
}
```

### 3. 事件处理器模式

**处理器接口**:
```java
public interface EventHandler<T extends DomainEvent> {

    boolean canHandle(String eventType);

    void handle(T event);

    String getHandlerName();
}
```

**处理器实现**:
```java
@Component
public class PaymentCreatedHandler implements EventHandler<PaymentCreatedEvent> {

    @Override
    public boolean canHandle(String eventType) {
        return "PaymentCreated".equals(eventType);
    }

    @Override
    @Async("eventExecutor")
    public void handle(PaymentCreatedEvent event) {
        log.info("Handling PaymentCreated event: {}", event.getEventId());

        // 业务逻辑处理
        settlementService.prepareSettlement(event);
        notificationService.prepareNotification(event);
        riskService.assessRisk(event);
    }

    @Override
    public String getHandlerName() {
        return "PaymentCreatedHandler";
    }
}
```

## 事件监控和治理

### 1. 监控指标

**事件处理监控**:
```java
@Component
public class EventMetrics {

    private final MeterRegistry meterRegistry;

    @EventListener
    public void recordEventPublished(DomainEvent event) {
        Counter.builder("event.published")
            .tag("eventType", event.getEventType())
            .tag("source", event.getMetadata().getSource())
            .register(meterRegistry)
            .increment();
    }

    @EventListener
    public void recordEventProcessed(DomainEvent event) {
        Timer.Sample sample = Timer.start(meterRegistry);
        sample.stop(Timer.builder("event.processing.time")
            .tag("eventType", event.getEventType())
            .tag("handler", getHandlerName(event))
            .register(meterRegistry));
    }

    @EventListener
    public void recordEventProcessingFailed(DomainEvent event, Exception e) {
        Counter.builder("event.processing.failed")
            .tag("eventType", event.getEventType())
            .tag("errorType", e.getClass().getSimpleName())
            .register(meterRegistry)
            .increment();
    }
}
```

### 2. 告警策略

**告警规则**:
```yaml
event_alerts:
  - name: "事件发布失败率过高"
    condition: "event.publish.failed.rate > 0.01"
    duration: "5m"
    severity: "HIGH"

  - name: "事件处理延迟过高"
    condition: "event.processing.time.p95 > 5000ms"
    duration: "10m"
    severity: "MEDIUM"

  - name: "死信队列积压"
    condition: "dead_letter_queue.size > 100"
    duration: "2m"
    severity: "CRITICAL"
```

### 3. 事件追踪

**链路追踪**:
```java
@Component
public class EventTracingHandler {

    @EventListener
    public void traceEvent(DomainEvent event) {
        Span span = tracer.nextSpan()
            .name("event-" + event.getEventType())
            .tag("eventId", event.getEventId())
            .tag("aggregateId", event.getAggregateId())
            .tag("eventType", event.getEventType());

        try (Tracer.SpanInScope ws = tracer.withSpanInScope(span.start())) {
            // 记录事件信息
            span.log(Map.of(
                "eventData", event.getEventData().toString(),
                "occurredAt", event.getOccurredAt().toString()
            ));
        } finally {
            span.end();
        }
    }
}
```

## 事件存储策略

### 1. 存储格式

**关系型存储**:
```sql
CREATE TABLE domain_event (
    event_id VARCHAR(64) PRIMARY KEY,
    aggregate_id VARCHAR(64) NOT NULL,
    aggregate_type VARCHAR(32) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    event_version INT NOT NULL DEFAULT 1,
    event_data JSON NOT NULL,
    event_metadata JSON,
    causation_id VARCHAR(64),
    correlation_id VARCHAR(64),
    sequence_number BIGINT NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    INDEX idx_aggregate_time (aggregate_id, created_at),
    INDEX idx_event_type (event_type),
    INDEX idx_correlation (correlation_id),
    INDEX idx_created_at (created_at)
);
```

### 2. 快照策略

**快照生成**:
```java
@Component
public class EventSnapshotManager {

    @Value("${event.snapshot.interval:100}")
    private int snapshotInterval;

    public void createSnapshotIfNeeded(AggregateRoot aggregate) {
        long eventCount = eventStore.getEventCount(aggregate.getId());

        if (eventCount % snapshotInterval == 0) {
            EventSnapshot snapshot = EventSnapshot.builder()
                .aggregateId(aggregate.getId())
                .aggregateType(aggregate.getClass().getSimpleName())
                .version(aggregate.getVersion())
                .snapshotData(serializeAggregate(aggregate))
                .createdAt(Instant.now())
                .build();

            snapshotRepository.save(snapshot);
        }
    }
}
```

### 3. 事件清理

**清理策略**:
```java
@Component
public class EventCleanupManager {

    @Scheduled(cron = "0 0 2 * * ?") // 每天凌晨2点执行
    public void cleanupOldEvents() {
        LocalDateTime cutoffTime = LocalDateTime.now().minusMonths(24);

        // 保留快照事件
        eventRepository.deleteEventsOlderThan(cutoffTime, false);

        // 清理过期快照
        snapshotRepository.deleteSnapshotsOlderThan(cutoffTime.minusMonths(1));
    }
}
```

## 测试策略

### 1. 事件测试

**单元测试**:
```java
@Test
public void testPaymentCreatedEvent() {
    // Given
    CreatePaymentCommand command = CreatePaymentCommand.builder()
        .merchantId("MCH001")
        .amount(100.00)
        .build();

    // When
    PaymentTransaction payment = paymentService.createPayment(command);

    // Then
    List<DomainEvent> events = payment.getUncommittedEvents();
    assertThat(events).hasSize(1);

    DomainEvent event = events.get(0);
    assertThat(event.getEventType()).isEqualTo("PaymentCreated");
    assertThat(event.getAggregateId()).isEqualTo(payment.getId());

    PaymentCreatedEvent paymentEvent = (PaymentCreatedEvent) event;
    assertThat(paymentEvent.getAmount()).isEqualTo(100.00);
    assertThat(paymentEvent.getMerchantId()).isEqualTo("MCH001");
}
```

### 2. 集成测试

**端到端测试**:
```java
@SpringBootTest
@TestPropertySource(properties = {
    "spring.cloud.stream.bindings.payment-events.destination=test-payment-events"
})
public class EventPublishingTest {

    @Autowired
    private TestRocketMQ rocketMQ;

    @Test
    public void testEventPublishing() throws Exception {
        // Given
        CreatePaymentCommand command = createTestCommand();

        // When
        paymentService.createPayment(command);

        // Then
        Message<DomainEvent> receivedMessage = rocketMQ.receive("test-payment-events");
        assertThat(receivedMessage).isNotNull();

        DomainEvent event = receivedMessage.getPayload();
        assertThat(event.getEventType()).isEqualTo("PaymentCreated");
    }
}
```

## 总结

本事件契约文档定义了PP支付平台完整的事件驱动架构规范，包括：

1. **完整的事件定义**: 涵盖所有业务领域的领域事件
2. **标准化的事件格式**: 统一的事件结构和命名规范
3. **版本兼容性策略**: 保证事件演进的向后兼容性
4. **可靠的发布机制**: 事务性发件箱和重试策略
5. **幂等性处理**: 确保事件处理的幂等性
6. **监控和治理**: 完整的事件监控和告警机制

该事件契约为支付平台的事件驱动架构提供了坚实的技术基础，确保系统的高可靠性、高性能和可维护性。