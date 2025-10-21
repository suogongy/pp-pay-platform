# 数据模型设计文档

**创建日期**: 2025-10-21
**更新日期**: 2025-10-21
**状态**: 完成
**版本**: 1.0

## 概述

本文档描述了PP支付平台基于DDD（领域驱动设计）、EDA（事件驱动架构）和CQRS（命令查询责任分离）的完整数据模型设计。数据模型采用分库分表策略，支持高并发、高可用的支付场景，同时保证数据的完整性和一致性。

## 边界上下文数据模型

### 1. 支付核心上下文 (Payment Core Context)

#### 聚合根：PaymentTransaction（支付交易）

```sql
-- 支付交易聚合根
CREATE TABLE payment_transaction (
    transaction_id VARCHAR(64) PRIMARY KEY COMMENT '交易ID',
    order_id VARCHAR(64) NOT NULL COMMENT '订单ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',
    customer_id VARCHAR(64) COMMENT '客户ID',

    -- 金额信息
    amount DECIMAL(15,2) NOT NULL COMMENT '交易金额',
    currency VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '货币类型',
    actual_amount DECIMAL(15,2) COMMENT '实际金额（含手续费）',

    -- 支付信息
    payment_method VARCHAR(32) NOT NULL COMMENT '支付方式',
    channel_id VARCHAR(32) NOT NULL COMMENT '支付渠道ID',
    channel_transaction_id VARCHAR(128) COMMENT '渠道交易ID',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '交易状态',
    sub_status VARCHAR(32) COMMENT '子状态',
    failure_reason VARCHAR(512) COMMENT '失败原因',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    expired_at TIMESTAMP(3) COMMENT '过期时间',
    completed_at TIMESTAMP(3) COMMENT '完成时间',

    -- 扩展信息
    metadata JSON COMMENT '扩展元数据',
    client_ip VARCHAR(45) COMMENT '客户端IP',
    user_agent TEXT COMMENT '用户代理',

    -- 版本控制
    version INT NOT NULL DEFAULT 1 COMMENT '版本号',

    -- 索引
    INDEX idx_merchant_status (merchant_id, status),
    INDEX idx_order_id (order_id),
    INDEX idx_channel_transaction (channel_id, channel_transaction_id),
    INDEX idx_created_status (created_at, status),
    INDEX idx_customer_id (customer_id)
) COMMENT '支付交易表';

-- 支付交易快照表（用于事件溯源）
CREATE TABLE payment_transaction_snapshot (
    transaction_id VARCHAR(64) NOT NULL,
    version INT NOT NULL,
    snapshot_data JSON NOT NULL,
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (transaction_id, version),
    INDEX idx_created_at (created_at)
) COMMENT '支付交易快照表';
```

#### 实体：PaymentOrder（支付订单）

```sql
CREATE TABLE payment_order (
    order_id VARCHAR(64) PRIMARY KEY COMMENT '订单ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',
    merchant_order_id VARCHAR(128) NOT NULL COMMENT '商户订单ID',

    -- 订单信息
    subject VARCHAR(256) NOT NULL COMMENT '订单标题',
    description TEXT COMMENT '订单描述',
    order_amount DECIMAL(15,2) NOT NULL COMMENT '订单金额',
    currency VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '货币类型',

    -- 商品信息
    product_info JSON COMMENT '商品信息',
    quantity INT DEFAULT 1 COMMENT '商品数量',

    -- 回调信息
    notify_url VARCHAR(512) COMMENT '异步通知URL',
    return_url VARCHAR(512) COMMENT '同步返回URL',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'UNPAID' COMMENT '订单状态',
    payment_transaction_id VARCHAR(64) COMMENT '关联支付交易ID',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    expired_at TIMESTAMP(3) COMMENT '过期时间',

    -- 扩展信息
    metadata JSON COMMENT '扩展元数据',

    INDEX idx_merchant_order (merchant_id, merchant_order_id),
    INDEX idx_transaction_id (payment_transaction_id),
    INDEX idx_status_created (status, created_at)
) COMMENT '支付订单表';
```

#### 实体：PaymentMethod（支付方式）

```sql
CREATE TABLE payment_method (
    id VARCHAR(64) PRIMARY KEY COMMENT '支付方式ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',
    customer_id VARCHAR(64) COMMENT '客户ID',

    -- 支付方式信息
    method_type VARCHAR(32) NOT NULL COMMENT '支付方式类型',
    method_name VARCHAR(128) NOT NULL COMMENT '支付方式名称',
    provider VARCHAR(32) NOT NULL COMMENT '支付提供商',

    -- 卡信息（脱敏存储）
    card_number_last4 VARCHAR(4) COMMENT '卡号后4位',
    card_brand VARCHAR(32) COMMENT '卡品牌',
    card_expiry_month INT COMMENT '卡有效期月份',
    card_expiry_year INT COMMENT '卡有效期年份',

    -- 第三方支付信息
    third_party_user_id VARCHAR(128) COMMENT '第三方用户ID',
    third_party_account_id VARCHAR(128) COMMENT '第三方账户ID',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态',
    is_default BOOLEAN DEFAULT FALSE COMMENT '是否默认',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    last_used_at TIMESTAMP(3) COMMENT '最后使用时间',

    INDEX idx_merchant_customer (merchant_id, customer_id),
    INDEX idx_status (status),
    INDEX idx_provider_type (provider, method_type)
) COMMENT '支付方式表';
```

#### 实体：PaymentRefund（支付退款）

```sql
CREATE TABLE payment_refund (
    refund_id VARCHAR(64) PRIMARY KEY COMMENT '退款ID',
    original_transaction_id VARCHAR(64) NOT NULL COMMENT '原交易ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',

    -- 退款信息
    refund_amount DECIMAL(15,2) NOT NULL COMMENT '退款金额',
    refund_reason VARCHAR(512) COMMENT '退款原因',
    refund_currency VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '退款货币',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '退款状态',
    failure_reason VARCHAR(512) COMMENT '失败原因',

    -- 渠道信息
    channel_refund_id VARCHAR(128) COMMENT '渠道退款ID',
    channel_status VARCHAR(32) COMMENT '渠道状态',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    completed_at TIMESTAMP(3) COMMENT '完成时间',

    -- 操作信息
    operator_id VARCHAR(64) COMMENT '操作员ID',
    operator_type VARCHAR(20) COMMENT '操作员类型',

    -- 扩展信息
    metadata JSON COMMENT '扩展元数据',

    INDEX idx_original_transaction (original_transaction_id),
    INDEX idx_merchant_status (merchant_id, status),
    INDEX idx_created_status (created_at, status)
) COMMENT '支付退款表';
```

### 2. 商户服务上下文 (Merchant Service Context)

#### 聚合根：Merchant（商户）

```sql
-- 商户基本信息表
CREATE TABLE merchant (
    merchant_id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '商户ID',
    merchant_code VARCHAR(32) UNIQUE NOT NULL COMMENT '商户编码',

    -- 基本信息
    business_name VARCHAR(256) NOT NULL COMMENT '企业名称',
    business_registration VARCHAR(128) COMMENT '工商注册号',
    legal_person VARCHAR(64) COMMENT '法人代表',
    business_type VARCHAR(32) NOT NULL COMMENT '业务类型',

    -- 联系信息
    contact_name VARCHAR(64) NOT NULL COMMENT '联系人姓名',
    contact_email VARCHAR(128) NOT NULL COMMENT '联系邮箱',
    contact_phone VARCHAR(20) NOT NULL COMMENT '联系电话',

    -- 地址信息
    business_address JSON NOT NULL COMMENT '企业地址',
    business_province VARCHAR(32) COMMENT '省份',
    business_city VARCHAR(32) COMMENT '城市',

    -- 财务信息
    settlement_currency VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '结算货币',
    settlement_cycle VARCHAR(20) NOT NULL DEFAULT 'DAILY' COMMENT '结算周期',
    fee_structure JSON NOT NULL COMMENT '费率结构',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '商户状态',
    activation_status VARCHAR(20) DEFAULT 'INACTIVE' COMMENT '激活状态',

    -- 系统信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    activated_at TIMESTAMP(3) COMMENT '激活时间',

    -- 扩展信息
    website_url VARCHAR(512) COMMENT '官网地址',
    business_description TEXT COMMENT '业务描述',
    metadata JSON COMMENT '扩展元数据',

    INDEX idx_status (status),
    INDEX idx_activation_status (activation_status),
    INDEX idx_business_type (business_type),
    INDEX idx_created_status (created_at, status)
) COMMENT '商户表';

-- 商户API密钥表
CREATE TABLE merchant_api_key (
    api_key_id VARCHAR(64) PRIMARY KEY COMMENT 'API密钥ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',

    -- 密钥信息
    api_key VARCHAR(128) NOT NULL COMMENT 'API密钥',
    api_secret VARCHAR(128) NOT NULL COMMENT 'API密钥',
    key_name VARCHAR(64) NOT NULL COMMENT '密钥名称',

    -- 权限信息
    permissions JSON NOT NULL COMMENT '权限列表',
    allowed_ips JSON COMMENT '允许的IP地址',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '密钥状态',

    -- 使用统计
    daily_quota INT DEFAULT 10000 COMMENT '每日限额',
    daily_used INT DEFAULT 0 COMMENT '已使用次数',
    quota_reset_date DATE COMMENT '配额重置日期',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    last_used_at TIMESTAMP(3) COMMENT '最后使用时间',
    expires_at TIMESTAMP(3) COMMENT '过期时间',

    FOREIGN KEY (merchant_id) REFERENCES merchant(merchant_id),
    INDEX idx_merchant_status (merchant_id, status),
    INDEX idx_api_key (api_key),
    UNIQUE KEY uk_merchant_key_name (merchant_id, key_name)
) COMMENT '商户API密钥表';
```

#### 实体：MerchantApplication（商户申请）

```sql
CREATE TABLE merchant_application (
    application_id VARCHAR(64) PRIMARY KEY COMMENT '申请ID',
    merchant_id BIGINT COMMENT '关联商户ID',

    -- 申请信息
    business_name VARCHAR(256) NOT NULL COMMENT '企业名称',
    business_registration VARCHAR(128) NOT NULL COMMENT '工商注册号',
    business_type VARCHAR(32) NOT NULL COMMENT '业务类型',

    -- 联系信息
    contact_name VARCHAR(64) NOT NULL COMMENT '联系人姓名',
    contact_email VARCHAR(128) NOT NULL COMMENT '联系邮箱',
    contact_phone VARCHAR(20) NOT NULL COMMENT '联系电话',

    -- 审核信息
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '审核状态',
    reviewer_id VARCHAR(64) COMMENT '审核员ID',
    review_time TIMESTAMP(3) COMMENT '审核时间',
    review_comment TEXT COMMENT '审核意见',

    -- 申请材料
    business_license_url VARCHAR(512) COMMENT '营业执照URL',
    id_card_url VARCHAR(512) COMMENT '身份证URL',
    bank_account_info JSON COMMENT '银行账户信息',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    FOREIGN KEY (merchant_id) REFERENCES merchant(merchant_id),
    INDEX idx_status (status),
    INDEX idx_reviewer (reviewer_id),
    INDEX idx_created_status (created_at, status)
) COMMENT '商户申请表';
```

### 3. 风控安全上下文 (Risk & Security Context)

#### 聚合根：RiskAssessment（风险评估）

```sql
CREATE TABLE risk_assessment (
    assessment_id VARCHAR(64) PRIMARY KEY COMMENT '评估ID',
    transaction_id VARCHAR(64) NOT NULL COMMENT '交易ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',

    -- 评估信息
    risk_score INT NOT NULL COMMENT '风险评分',
    risk_level VARCHAR(20) NOT NULL COMMENT '风险等级',
    assessment_model VARCHAR(32) NOT NULL COMMENT '评估模型',

    -- 规则匹配
    triggered_rules JSON NOT NULL COMMENT '触发的规则',
    rule_explanations JSON COMMENT '规则解释',

    -- 决策信息
    decision VARCHAR(20) NOT NULL COMMENT '决策结果',
    decision_reason VARCHAR(512) COMMENT '决策原因',

    -- 特征数据
    risk_features JSON NOT NULL COMMENT '风险特征',
    device_fingerprint VARCHAR(128) COMMENT '设备指纹',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    INDEX idx_transaction (transaction_id),
    INDEX idx_merchant_risk (merchant_id, risk_level),
    INDEX idx_risk_score (risk_score),
    INDEX idx_created_level (created_at, risk_level)
) COMMENT '风险评估表';
```

#### 实体：RiskRule（风控规则）

```sql
CREATE TABLE risk_rule (
    rule_id VARCHAR(64) PRIMARY KEY COMMENT '规则ID',
    rule_name VARCHAR(128) NOT NULL COMMENT '规则名称',
    rule_code VARCHAR(64) UNIQUE NOT NULL COMMENT '规则编码',

    -- 规则配置
    rule_type VARCHAR(32) NOT NULL COMMENT '规则类型',
    rule_expression TEXT NOT NULL COMMENT '规则表达式',
    rule_config JSON NOT NULL COMMENT '规则配置',

    -- 风险配置
    risk_score INT NOT NULL DEFAULT 0 COMMENT '风险分数',
    action VARCHAR(20) NOT NULL DEFAULT 'MONITOR' COMMENT '处理动作',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '规则状态',
    priority INT NOT NULL DEFAULT 100 COMMENT '优先级',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    -- 扩展信息
    description TEXT COMMENT '规则描述',
    version INT NOT NULL DEFAULT 1 COMMENT '版本号',

    INDEX idx_status_priority (status, priority),
    INDEX idx_rule_type (rule_type),
    INDEX idx_risk_score (risk_score)
) COMMENT '风控规则表';
```

#### 实体：SecurityPolicy（安全策略）

```sql
CREATE TABLE security_policy (
    policy_id VARCHAR(64) PRIMARY KEY COMMENT '策略ID',
    policy_name VARCHAR(128) NOT NULL COMMENT '策略名称',
    policy_type VARCHAR(32) NOT NULL COMMENT '策略类型',

    -- 策略配置
    policy_config JSON NOT NULL COMMENT '策略配置',
    target_type VARCHAR(20) NOT NULL COMMENT '应用目标类型',
    target_id VARCHAR(64) NOT NULL COMMENT '应用目标ID',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '策略状态',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    effective_from TIMESTAMP(3) COMMENT '生效时间',
    effective_to TIMESTAMP(3) COMMENT '失效时间',

    INDEX idx_target (target_type, target_id),
    INDEX idx_policy_type (policy_type),
    INDEX idx_status_effective (status, effective_from, effective_to)
) COMMENT '安全策略表';
```

### 4. 结算财务上下文 (Settlement & Finance Context)

#### 聚合根：SettlementBatch（结算批次）

```sql
CREATE TABLE settlement_batch (
    batch_id VARCHAR(64) PRIMARY KEY COMMENT '批次ID',
    batch_date DATE NOT NULL COMMENT '结算日期',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',

    -- 批次信息
    batch_name VARCHAR(128) NOT NULL COMMENT '批次名称',
    transaction_count INT NOT NULL DEFAULT 0 COMMENT '交易笔数',

    -- 金额信息
    total_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '总金额',
    fee_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '手续费总额',
    settlement_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '结算金额',
    currency VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '货币类型',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '结算状态',

    -- 处理信息
    processed_at TIMESTAMP(3) COMMENT '处理时间',
    processor_id VARCHAR(64) COMMENT '处理员ID',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    -- 扩展信息
    settlement_details JSON COMMENT '结算详情',
    notes TEXT COMMENT '备注',

    INDEX idx_merchant_date (merchant_id, batch_date),
    INDEX idx_status_date (status, batch_date),
    INDEX idx_created_status (created_at, status)
) COMMENT '结算批次表';

-- 结算明细表
CREATE TABLE settlement_detail (
    detail_id VARCHAR(64) PRIMARY KEY COMMENT '明细ID',
    batch_id VARCHAR(64) NOT NULL COMMENT '批次ID',
    transaction_id VARCHAR(64) NOT NULL COMMENT '交易ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',

    -- 金额信息
    transaction_amount DECIMAL(15,2) NOT NULL COMMENT '交易金额',
    fee_amount DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT '手续费',
    settlement_amount DECIMAL(15,2) NOT NULL COMMENT '结算金额',

    -- 时间信息
    transaction_time TIMESTAMP(3) NOT NULL COMMENT '交易时间',
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',

    FOREIGN KEY (batch_id) REFERENCES settlement_batch(batch_id),
    INDEX idx_batch_transaction (batch_id, transaction_id),
    INDEX idx_merchant_transaction (merchant_id, transaction_id)
) COMMENT '结算明细表';
```

#### 实体：ReconciliationReport（对账报告）

```sql
CREATE TABLE reconciliation_report (
    report_id VARCHAR(64) PRIMARY KEY COMMENT '报告ID',
    report_date DATE NOT NULL COMMENT '对账日期',
    channel_id VARCHAR(32) NOT NULL COMMENT '渠道ID',

    -- 统计信息
    total_transactions INT NOT NULL DEFAULT 0 COMMENT '总交易数',
    matched_transactions INT NOT NULL DEFAULT 0 COMMENT '匹配交易数',
    mismatched_transactions INT NOT NULL DEFAULT 0 COMMENT '不匹配交易数',

    -- 金额信息
    total_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '总金额',
    matched_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '匹配金额',
    mismatched_amount DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '不匹配金额',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'PROCESSING' COMMENT '对账状态',

    -- 时间信息
    started_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '开始时间',
    completed_at TIMESTAMP(3) COMMENT '完成时间',

    -- 文件信息
    platform_file_url VARCHAR(512) COMMENT '平台文件URL',
    channel_file_url VARCHAR(512) COMMENT '渠道文件URL',

    INDEX idx_channel_date (channel_id, report_date),
    INDEX idx_status_date (status, report_date),
    INDEX idx_started_at (started_at)
) COMMENT '对账报告表';

-- 对账差异表
CREATE TABLE reconciliation_discrepancy (
    discrepancy_id VARCHAR(64) PRIMARY KEY COMMENT '差异ID',
    report_id VARCHAR(64) NOT NULL COMMENT '报告ID',
    transaction_id VARCHAR(64) COMMENT '交易ID',
    channel_transaction_id VARCHAR(128) COMMENT '渠道交易ID',

    -- 差异信息
    discrepancy_type VARCHAR(32) NOT NULL COMMENT '差异类型',
    platform_amount DECIMAL(15,2) COMMENT '平台金额',
    channel_amount DECIMAL(15,2) COMMENT '渠道金额',
    amount_difference DECIMAL(15,2) COMMENT '金额差异',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN' COMMENT '处理状态',
    resolution VARCHAR(512) COMMENT '解决方案',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    resolved_at TIMESTAMP(3) COMMENT '解决时间',

    FOREIGN KEY (report_id) REFERENCES reconciliation_report(report_id),
    INDEX idx_report_status (report_id, status),
    INDEX idx_type_status (discrepancy_type, status)
) COMMENT '对账差异表';
```

#### 实体：MerchantAccount（商户账户）

```sql
CREATE TABLE merchant_account (
    account_id VARCHAR(64) PRIMARY KEY COMMENT '账户ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',

    -- 账户信息
    account_type VARCHAR(20) NOT NULL COMMENT '账户类型',
    account_name VARCHAR(128) NOT NULL COMMENT '账户名称',
    currency VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '货币类型',

    -- 余额信息
    available_balance DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '可用余额',
    frozen_balance DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '冻结余额',
    total_balance DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '总余额',

    -- 统计信息
    total_income DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '总收入',
    total_expense DECIMAL(18,2) NOT NULL DEFAULT 0 COMMENT '总支出',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '账户状态',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    -- 扩展信息
    bank_account_info JSON COMMENT '银行账户信息',

    FOREIGN KEY (merchant_id) REFERENCES merchant(merchant_id),
    INDEX idx_merchant_currency (merchant_id, currency),
    INDEX idx_account_type (account_type),
    INDEX idx_status (status)
) COMMENT '商户账户表';

-- 账户流水表
CREATE TABLE merchant_account_transaction (
    transaction_id VARCHAR(64) PRIMARY KEY COMMENT '流水ID',
    account_id VARCHAR(64) NOT NULL COMMENT '账户ID',
    merchant_id BIGINT NOT NULL COMMENT '商户ID',

    -- 交易信息
    transaction_type VARCHAR(20) NOT NULL COMMENT '交易类型',
    transaction_amount DECIMAL(15,2) NOT NULL COMMENT '交易金额',
    balance_before DECIMAL(18,2) NOT NULL COMMENT '交易前余额',
    balance_after DECIMAL(18,2) NOT NULL COMMENT '交易后余额',

    -- 关联信息
    reference_id VARCHAR(64) COMMENT '关联业务ID',
    reference_type VARCHAR(32) COMMENT '关联业务类型',

    -- 描述信息
    transaction_desc VARCHAR(512) COMMENT '交易描述',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',

    FOREIGN KEY (account_id) REFERENCES merchant_account(account_id),
    INDEX idx_account_created (account_id, created_at),
    INDEX idx_merchant_type (merchant_id, transaction_type),
    INDEX idx_reference (reference_type, reference_id)
) COMMENT '商户账户流水表';
```

### 5. 通知服务上下文 (Notification Service Context)

#### 聚合根：Notification（通知）

```sql
CREATE TABLE notification (
    notification_id VARCHAR(64) PRIMARY KEY COMMENT '通知ID',
    event_id VARCHAR(64) NOT NULL COMMENT '事件ID',
    merchant_id BIGINT COMMENT '商户ID',

    -- 通知信息
    notification_type VARCHAR(32) NOT NULL COMMENT '通知类型',
    recipient_type VARCHAR(20) NOT NULL COMMENT '接收者类型',
    recipient_address VARCHAR(256) NOT NULL COMMENT '接收者地址',

    -- 内容信息
    subject VARCHAR(256) COMMENT '主题',
    content TEXT NOT NULL COMMENT '通知内容',
    template_id VARCHAR(64) COMMENT '模板ID',
    template_data JSON COMMENT '模板数据',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '通知状态',
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '优先级',

    -- 发送信息
    send_attempts INT NOT NULL DEFAULT 0 COMMENT '发送尝试次数',
    max_attempts INT NOT NULL DEFAULT 3 COMMENT '最大尝试次数',
    next_retry_at TIMESTAMP(3) COMMENT '下次重试时间',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    sent_at TIMESTAMP(3) COMMENT '发送时间',

    -- 扩展信息
    metadata JSON COMMENT '扩展元数据',

    INDEX idx_event_status (event_id, status),
    INDEX idx_merchant_status (merchant_id, status),
    INDEX idx_type_priority (notification_type, priority),
    INDEX idx_next_retry (next_retry_at, status)
) COMMENT '通知表';
```

#### 实体：NotificationTemplate（通知模板）

```sql
CREATE TABLE notification_template (
    template_id VARCHAR(64) PRIMARY KEY COMMENT '模板ID',
    template_name VARCHAR(128) NOT NULL COMMENT '模板名称',
    template_type VARCHAR(32) NOT NULL COMMENT '模板类型',

    -- 模板内容
    subject_template VARCHAR(256) COMMENT '主题模板',
    content_template TEXT NOT NULL COMMENT '内容模板',

    -- 模板配置
    variable_definitions JSON COMMENT '变量定义',
    default_locale VARCHAR(10) DEFAULT 'zh_CN' COMMENT '默认语言',

    -- 状态信息
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '模板状态',
    version INT NOT NULL DEFAULT 1 COMMENT '版本号',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    -- 扩展信息
    description TEXT COMMENT '模板描述',

    INDEX idx_type_status (template_type, status),
    INDEX idx_template_name (template_name)
) COMMENT '通知模板表';
```

#### 实体：DeliveryRecord（投递记录）

```sql
CREATE TABLE delivery_record (
    record_id VARCHAR(64) PRIMARY KEY COMMENT '记录ID',
    notification_id VARCHAR(64) NOT NULL COMMENT '通知ID',

    -- 投递信息
    delivery_channel VARCHAR(32) NOT NULL COMMENT '投递渠道',
    delivery_address VARCHAR(256) NOT NULL COMMENT '投递地址',

    -- 结果信息
    delivery_status VARCHAR(20) NOT NULL COMMENT '投递状态',
    response_code VARCHAR(32) COMMENT '响应码',
    response_message TEXT COMMENT '响应消息',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    delivered_at TIMESTAMP(3) COMMENT '投递时间',

    -- 扩展信息
    delivery_metadata JSON COMMENT '投递元数据',

    FOREIGN KEY (notification_id) REFERENCES notification(notification_id),
    INDEX idx_notification_status (notification_id, delivery_status),
    INDEX idx_channel_status (delivery_channel, delivery_status),
    INDEX idx_delivered_at (delivered_at)
) COMMENT '投递记录表';
```

## 事件存储模型

### 领域事件表

```sql
-- 领域事件存储表
CREATE TABLE domain_event (
    event_id VARCHAR(64) PRIMARY KEY COMMENT '事件ID',
    aggregate_id VARCHAR(64) NOT NULL COMMENT '聚合ID',
    aggregate_type VARCHAR(32) NOT NULL COMMENT '聚合类型',

    -- 事件信息
    event_type VARCHAR(64) NOT NULL COMMENT '事件类型',
    event_version INT NOT NULL DEFAULT 1 COMMENT '事件版本',
    event_data JSON NOT NULL COMMENT '事件数据',

    -- 元数据
    metadata JSON COMMENT '事件元数据',
    causation_id VARCHAR(64) COMMENT '因果事件ID',
    correlation_id VARCHAR(64) COMMENT '关联ID',

    -- 时间信息
    occurred_at TIMESTAMP(3) NOT NULL COMMENT '事件发生时间',
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',

    -- 处理信息
    processed_at TIMESTAMP(3) COMMENT '处理时间',
    processing_status VARCHAR(20) DEFAULT 'PENDING' COMMENT '处理状态',

    INDEX idx_aggregate_time (aggregate_id, occurred_at),
    INDEX idx_event_type (event_type),
    INDEX idx_correlation (correlation_id),
    INDEX idx_processing_status (processing_status),
    INDEX idx_occurred_at (occurred_at)
) COMMENT '领域事件表';

-- 事件快照表
CREATE TABLE event_snapshot (
    snapshot_id VARCHAR(64) PRIMARY KEY COMMENT '快照ID',
    aggregate_id VARCHAR(64) NOT NULL COMMENT '聚合ID',
    aggregate_type VARCHAR(32) NOT NULL COMMENT '聚合类型',

    -- 快照信息
    version INT NOT NULL COMMENT '聚合版本',
    snapshot_data JSON NOT NULL COMMENT '快照数据',

    -- 时间信息
    created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',

    UNIQUE KEY uk_aggregate_version (aggregate_id, version),
    INDEX idx_aggregate_type (aggregate_type),
    INDEX idx_created_at (created_at)
) COMMENT '事件快照表';
```

## CQRS查询模型

### 支付查询模型

```sql
-- 支付交易查询视图
CREATE VIEW payment_transaction_query AS
SELECT
    pt.transaction_id,
    pt.order_id,
    pt.merchant_id,
    m.business_name as merchant_name,
    pt.customer_id,
    pt.amount,
    pt.currency,
    pt.payment_method,
    pt.channel_id,
    pc.channel_name,
    pt.status,
    pt.sub_status,
    pt.failure_reason,
    pt.created_at,
    pt.updated_at,
    pt.completed_at,
    po.subject as order_subject,
    po.description as order_description
FROM payment_transaction pt
LEFT JOIN merchant m ON pt.merchant_id = m.merchant_id
LEFT JOIN payment_channel pc ON pt.channel_id = pc.channel_id
LEFT JOIN payment_order po ON pt.order_id = po.order_id;

-- 商户统计查询视图
CREATE VIEW merchant_statistics_query AS
SELECT
    m.merchant_id,
    m.business_name,
    m.status as merchant_status,
    COUNT(pt.transaction_id) as total_transactions,
    COUNT(CASE WHEN pt.status = 'COMPLETED' THEN 1 END) as successful_transactions,
    COALESCE(SUM(CASE WHEN pt.status = 'COMPLETED' THEN pt.amount ELSE 0 END), 0) as total_amount,
    COALESCE(SUM(CASE WHEN pt.status = 'COMPLETED' THEN pt.actual_amount ELSE 0 END), 0) as total_settlement_amount,
    DATE(pt.created_at) as transaction_date
FROM merchant m
LEFT JOIN payment_transaction pt ON m.merchant_id = pt.merchant_id
WHERE pt.created_at >= DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY)
GROUP BY m.merchant_id, m.business_name, m.status, DATE(pt.created_at);

-- 支付渠道统计查询视图
CREATE VIEW channel_statistics_query AS
SELECT
    pc.channel_id,
    pc.channel_name,
    pc.channel_type,
    COUNT(pt.transaction_id) as total_transactions,
    COUNT(CASE WHEN pt.status = 'COMPLETED' THEN 1 END) as successful_transactions,
    COALESCE(SUM(CASE WHEN pt.status = 'COMPLETED' THEN pt.amount ELSE 0 END), 0) as total_amount,
    AVG(CASE WHEN pt.status = 'COMPLETED'
        THEN TIMESTAMPDIFF(MICROSECOND, pt.created_at, pt.completed_at) / 1000
        ELSE NULL END) as avg_processing_time_ms,
    DATE(pt.created_at) as transaction_date
FROM payment_channel pc
LEFT JOIN payment_transaction pt ON pc.channel_id = pt.channel_id
WHERE pt.created_at >= DATE_SUB(CURRENT_DATE, INTERVAL 30 DAY)
GROUP BY pc.channel_id, pc.channel_name, pc.channel_type, DATE(pt.created_at);
```

### 实时物化视图

```sql
-- 商户实时余额物化视图
CREATE TABLE merchant_balance_materialized (
    merchant_id BIGINT PRIMARY KEY,
    currency VARCHAR(3),
    available_balance DECIMAL(18,2) NOT NULL DEFAULT 0,
    frozen_balance DECIMAL(18,2) NOT NULL DEFAULT 0,
    total_balance DECIMAL(18,2) NOT NULL DEFAULT 0,
    last_updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),

    INDEX idx_last_updated (last_updated_at)
) COMMENT '商户余额物化视图';

-- 支付状态实时统计物化视图
CREATE TABLE payment_status_materialized (
    status VARCHAR(20) PRIMARY KEY,
    count_today INT NOT NULL DEFAULT 0,
    amount_today DECIMAL(18,2) NOT NULL DEFAULT 0,
    count_total INT NOT NULL DEFAULT 0,
    amount_total DECIMAL(18,2) NOT NULL DEFAULT 0,
    last_updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),

    INDEX idx_last_updated (last_updated_at)
) COMMENT '支付状态统计物化视图';
```

## 数据分片策略

### 分库分表配置

```sql
-- 分库策略：按merchant_id哈希分片
-- database_0: merchant_id % 4 = 0
-- database_1: merchant_id % 4 = 1
-- database_2: merchant_id % 4 = 2
-- database_3: merchant_id % 4 = 3

-- 分表策略：按创建时间月度分表
-- payment_transaction_202501, payment_transaction_202502, ...

-- 广播表：不需要分片，所有库都有相同数据
-- merchant, payment_channel, system_config
```

### 索引优化策略

```sql
-- 核心业务查询索引
CREATE INDEX idx_payment_hot_query ON payment_transaction
(merchant_id, status, created_at DESC, amount);

CREATE INDEX idx_order_payment_lookup ON payment_transaction
(order_id, merchant_id);

CREATE INDEX idx_channel_daily_stats ON payment_transaction
(channel_id, DATE(created_at), status);

-- 风控查询索引
CREATE INDEX idx_risk_hot_query ON risk_assessment
(risk_level, created_at DESC, merchant_id);

-- 结算查询索引
CREATE INDEX idx_settlement_hot_query ON settlement_batch
(merchant_id, batch_date, status);

-- 通知查询索引
CREATE INDEX idx_notification_hot_query ON notification
(status, next_retry_at, priority DESC);
```

## 数据一致性保证

### 事务边界定义

```sql
-- 支付事务边界
-- 1. payment_transaction (主表)
-- 2. payment_order (关联表)
-- 3. merchant_account_transaction (账户流水)
-- 4. domain_event (事件记录)

-- 商户事务边界
-- 1. merchant (主表)
-- 2. merchant_api_key (关联表)
-- 3. merchant_account (账户表)
-- 4. domain_event (事件记录)

-- 结算事务边界
-- 1. settlement_batch (主表)
-- 2. settlement_detail (明细表)
-- 3. merchant_account (账户更新)
-- 4. domain_event (事件记录)
```

### 数据同步策略

```sql
-- 实时同步：关键业务数据
-- 交易状态变更 -> 查询模型 (100ms内)
-- 账户余额变更 -> 查询模型 (100ms内)

-- 准实时同步：统计数据
-- 商户统计 -> 物化视图 (1分钟内)
-- 渠道统计 -> 物化视图 (5分钟内)

-- 批量同步：历史数据
-- 历史交易 -> 数据仓库 (每日)
-- 审计日志 -> 归档存储 (每月)
```

## 总结

本数据模型设计基于DDD边界上下文划分，完整覆盖了支付平台的核心业务领域。通过事件驱动架构和CQRS模式，实现了读写分离和最终一致性保证。数据分片和索引优化策略确保了系统的高性能和可扩展性。

主要特点：
1. **边界清晰**：按业务能力划分上下文，数据模型高度内聚
2. **事件驱动**：完整的事件存储和快照机制
3. **读写分离**：命令模型和查询模型分离
4. **性能优化**：合理的分片和索引策略
5. **一致性保证**：明确的事务边界和同步策略

该数据模型为支付平台的实现提供了坚实的基础，能够满足高并发、高可用的业务需求。