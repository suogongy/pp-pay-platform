-- 支付平台分片数据库架构
-- 数据库: payment_db_0, payment_db_1, payment_db_2, payment_db_3
-- 说明: 存储需要分片的核心交易数据，按merchant_id进行分片

-- 支付交易聚合根表
CREATE TABLE IF NOT EXISTS `payment_transaction` (
    `transaction_id` VARCHAR(64) PRIMARY KEY COMMENT '交易ID',
    `order_id` VARCHAR(64) NOT NULL COMMENT '订单ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
    `customer_id` VARCHAR(64) COMMENT '客户ID',

    -- 金额信息
    `amount` DECIMAL(15,2) NOT NULL COMMENT '交易金额',
    `currency` VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '货币类型',
    `actual_amount` DECIMAL(15,2) COMMENT '实际金额（含手续费）',
    `fee_amount` DECIMAL(15,2) DEFAULT 0.00 COMMENT '手续费金额',

    -- 支付信息
    `payment_method` VARCHAR(32) NOT NULL COMMENT '支付方式: ALIPAY, WECHAT, BANK_CARD, etc.',
    `channel_id` VARCHAR(32) NOT NULL COMMENT '支付渠道ID',
    `channel_transaction_id` VARCHAR(128) COMMENT '渠道交易ID',
    `channel_order_id` VARCHAR(128) COMMENT '渠道订单ID',

    -- 状态信息
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '交易状态: PENDING, PROCESSING, SUCCESS, FAILED, CANCELLED',
    `sub_status` VARCHAR(32) COMMENT '子状态',
    `failure_reason` VARCHAR(512) COMMENT '失败原因',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `expired_at` TIMESTAMP(3) COMMENT '过期时间',
    `completed_at` TIMESTAMP(3) COMMENT '完成时间',

    -- 扩展信息
    `metadata` JSON COMMENT '扩展元数据',
    `client_ip` VARCHAR(45) COMMENT '客户端IP',
    `user_agent` TEXT COMMENT '用户代理',
    `device_info` JSON COMMENT '设备信息',
    `risk_score` INT DEFAULT 0 COMMENT '风险评分',

    -- 审计信息
    `operator_id` VARCHAR(64) COMMENT '操作员ID',
    `remark` TEXT COMMENT '备注',

    INDEX `idx_order_id` (`order_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_customer_id` (`customer_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_channel_id` (`channel_id`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_updated_at` (`updated_at`),
    INDEX `idx_channel_transaction_id` (`channel_transaction_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付交易表';

-- 支付订单实体表
CREATE TABLE IF NOT EXISTS `payment_order` (
    `order_id` VARCHAR(64) PRIMARY KEY COMMENT '订单ID',
    `transaction_id` VARCHAR(64) NOT NULL COMMENT '交易ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
    `merchant_order_id` VARCHAR(128) NOT NULL COMMENT '商户订单ID',

    -- 商品信息
    `subject` VARCHAR(256) NOT NULL COMMENT '订单主题',
    `description` TEXT COMMENT '订单描述',
    `product_info` JSON COMMENT '商品信息',

    -- 金额信息
    `total_amount` DECIMAL(15,2) NOT NULL COMMENT '订单总金额',
    `currency` VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '货币类型',

    -- 通知信息
    `notify_url` VARCHAR(512) COMMENT '异步通知地址',
    `return_url` VARCHAR(512) COMMENT '同步返回地址',
    `notify_count` INT DEFAULT 0 COMMENT '通知次数',
    `last_notify_at` TIMESTAMP(3) NULL COMMENT '最后通知时间',
    `notify_status` VARCHAR(16) DEFAULT 'PENDING' COMMENT '通知状态: PENDING, SUCCESS, FAILED',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `expired_at` TIMESTAMP(3) COMMENT '过期时间',

    -- 扩展信息
    `extend_params` JSON COMMENT '扩展参数',
    `client_info` JSON COMMENT '客户端信息',

    INDEX `idx_transaction_id` (`transaction_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_merchant_order_id` (`merchant_order_id`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_notify_status` (`notify_status`),
    CONSTRAINT `fk_payment_order_transaction` FOREIGN KEY (`transaction_id`) REFERENCES `payment_transaction` (`transaction_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付订单表';

-- 支付方式表
CREATE TABLE IF NOT EXISTS `payment_method` (
    `method_id` VARCHAR(64) PRIMARY KEY COMMENT '支付方式ID',
    `transaction_id` VARCHAR(64) NOT NULL COMMENT '交易ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',

    -- 支付方式信息
    `method_type` VARCHAR(32) NOT NULL COMMENT '支付方式类型',
    `method_name` VARCHAR(64) NOT NULL COMMENT '支付方式名称',
    `provider` VARCHAR(32) NOT NULL COMMENT '支付提供商',

    -- 支付详情
    `payment_details` JSON COMMENT '支付详情',
    `bank_info` JSON COMMENT '银行信息',
    `card_info` JSON COMMENT '卡信息（加密）',

    -- 状态信息
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '状态: PENDING, SUCCESS, FAILED',
    `auth_code` VARCHAR(128) COMMENT '授权码',
    `auth_result` JSON COMMENT '授权结果',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `expired_at` TIMESTAMP(3) COMMENT '过期时间',

    INDEX `idx_transaction_id` (`transaction_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_method_type` (`method_type`),
    INDEX `idx_status` (`status`),
    CONSTRAINT `fk_payment_method_transaction` FOREIGN KEY (`transaction_id`) REFERENCES `payment_transaction` (`transaction_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付方式表';

-- 退款记录表
CREATE TABLE IF NOT EXISTS `payment_refund` (
    `refund_id` VARCHAR(64) PRIMARY KEY COMMENT '退款ID',
    `transaction_id` VARCHAR(64) NOT NULL COMMENT '原交易ID',
    `order_id` VARCHAR(64) NOT NULL COMMENT '订单ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
    `merchant_refund_id` VARCHAR(128) NOT NULL COMMENT '商户退款ID',

    -- 退款信息
    `refund_amount` DECIMAL(15,2) NOT NULL COMMENT '退款金额',
    `refund_reason` VARCHAR(512) COMMENT '退款原因',
    `refund_type` VARCHAR(16) DEFAULT 'PARTIAL' COMMENT '退款类型: FULL(全额), PARTIAL(部分)',

    -- 状态信息
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '退款状态: PENDING, PROCESSING, SUCCESS, FAILED, CANCELLED',
    `channel_refund_id` VARCHAR(128) COMMENT '渠道退款ID',
    `failure_reason` VARCHAR(512) COMMENT '失败原因',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `completed_at` TIMESTAMP(3) COMMENT '完成时间',

    -- 操作信息
    `operator_id` VARCHAR(64) COMMENT '操作员ID',
    `remark` TEXT COMMENT '备注',

    INDEX `idx_transaction_id` (`transaction_id`),
    INDEX `idx_order_id` (`order_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_merchant_refund_id` (`merchant_refund_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_created_at` (`created_at`),
    CONSTRAINT `fk_payment_refund_transaction` FOREIGN KEY (`transaction_id`) REFERENCES `payment_transaction` (`transaction_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='退款记录表';

-- 领域事件表
CREATE TABLE IF NOT EXISTS `domain_event` (
    `event_id` VARCHAR(64) PRIMARY KEY COMMENT '事件ID',
    `aggregate_id` VARCHAR(64) NOT NULL COMMENT '聚合根ID',
    `aggregate_type` VARCHAR(32) NOT NULL COMMENT '聚合根类型',
    `event_type` VARCHAR(64) NOT NULL COMMENT '事件类型',
    `event_version` INT DEFAULT 1 COMMENT '事件版本',

    -- 事件数据
    `event_data` JSON NOT NULL COMMENT '事件数据',
    `metadata` JSON COMMENT '事件元数据',

    -- 状态信息
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '事件状态: PENDING, PUBLISHED, FAILED',
    `retry_count` INT DEFAULT 0 COMMENT '重试次数',
    `max_retry` INT DEFAULT 3 COMMENT '最大重试次数',
    `next_retry_at` TIMESTAMP(3) NULL COMMENT '下次重试时间',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `published_at` TIMESTAMP(3) NULL COMMENT '发布时间',

    INDEX `idx_aggregate_id` (`aggregate_id`),
    INDEX `idx_aggregate_type` (`aggregate_type`),
    INDEX `idx_event_type` (`event_type`),
    INDEX `idx_status` (`status`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_retry` (`next_retry_at`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='领域事件表';

-- 通知记录表
CREATE TABLE IF NOT EXISTS `notification_record` (
    `notification_id` VARCHAR(64) PRIMARY KEY COMMENT '通知ID',
    `business_id` VARCHAR(64) NOT NULL COMMENT '业务ID',
    `business_type` VARCHAR(32) NOT NULL COMMENT '业务类型: PAYMENT, REFUND, SETTLEMENT',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',

    -- 通知信息
    `notify_url` VARCHAR(512) NOT NULL COMMENT '通知地址',
    `notify_method` VARCHAR(8) DEFAULT 'POST' COMMENT '通知方法: GET, POST',
    `content_type` VARCHAR(32) DEFAULT 'application/json' COMMENT '内容类型',
    `notify_data` JSON NOT NULL COMMENT '通知数据',

    -- 状态信息
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '通知状态: PENDING, SUCCESS, FAILED, CANCELLED',
    `response_code` VARCHAR(16) COMMENT '响应码',
    `response_body` TEXT COMMENT '响应内容',
    `error_message` TEXT COMMENT '错误信息',

    -- 统计信息
    `retry_count` INT DEFAULT 0 COMMENT '重试次数',
    `max_retry` INT DEFAULT 5 COMMENT '最大重试次数',
    `next_retry_at` TIMESTAMP(3) NULL COMMENT '下次重试时间',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `sent_at` TIMESTAMP(3) NULL COMMENT '发送时间',
    `completed_at` TIMESTAMP(3) NULL COMMENT '完成时间',

    INDEX `idx_business_id` (`business_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_business_type` (`business_type`),
    INDEX `idx_status` (`status`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_retry` (`next_retry_at`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知记录表';

-- 审计日志表
CREATE TABLE IF NOT EXISTS `audit_log` (
    `log_id` VARCHAR(64) PRIMARY KEY COMMENT '日志ID',
    `trace_id` VARCHAR(64) COMMENT '链路追踪ID',

    -- 操作信息
    `operator_type` VARCHAR(16) NOT NULL COMMENT '操作者类型: USER, SYSTEM, MERCHANT',
    `operator_id` VARCHAR(64) NOT NULL COMMENT '操作者ID',
    `operator_name` VARCHAR(128) COMMENT '操作者名称',
    `operation` VARCHAR(64) NOT NULL COMMENT '操作类型',
    `resource_type` VARCHAR(32) NOT NULL COMMENT '资源类型',
    `resource_id` VARCHAR(64) NOT NULL COMMENT '资源ID',

    -- 操作内容
    `operation_desc` TEXT COMMENT '操作描述',
    `before_data` JSON COMMENT '变更前数据',
    `after_data` JSON COMMENT '变更后数据',
    `request_params` JSON COMMENT '请求参数',

    -- 环境信息
    `client_ip` VARCHAR(45) COMMENT '客户端IP',
    `user_agent` TEXT COMMENT '用户代理',
    `service_name` VARCHAR(64) COMMENT '服务名称',
    `method_name` VARCHAR(128) COMMENT '方法名称',

    -- 结果信息
    `result` VARCHAR(16) NOT NULL COMMENT '操作结果: SUCCESS, FAILED',
    `error_code` VARCHAR(32) COMMENT '错误码',
    `error_message` TEXT COMMENT '错误信息',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `duration_ms` BIGINT COMMENT '执行耗时(毫秒)',

    INDEX `idx_operator_id` (`operator_id`),
    INDEX `idx_operation` (`operation`),
    INDEX `idx_resource_type` (`resource_type`),
    INDEX `idx_resource_id` (`resource_id`),
    INDEX `idx_result` (`result`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_trace_id` (`trace_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='审计日志表';