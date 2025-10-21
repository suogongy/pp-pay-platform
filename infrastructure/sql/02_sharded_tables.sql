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

-- ==================== 订单管理相关表 ====================

-- 订单聚合根表
CREATE TABLE IF NOT EXISTS `order_main` (
    `order_id` VARCHAR(64) PRIMARY KEY COMMENT '订单ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
    `merchant_order_id` VARCHAR(128) NOT NULL COMMENT '商户订单号',
    `user_id` VARCHAR(64) COMMENT '用户ID',

    -- 订单信息
    `subject` VARCHAR(256) NOT NULL COMMENT '订单标题',
    `description` TEXT COMMENT '订单描述',
    `order_amount` DECIMAL(15,2) NOT NULL COMMENT '订单金额',
    `currency` VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '货币类型',

    -- 状态信息
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '订单状态: PENDING, PAYING, PAID, PAYMENT_FAILED, CANCELLED, REFUNDING, REFUNDED, COMPLETED',
    `payment_transaction_id` VARCHAR(64) COMMENT '支付交易ID',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `expired_at` TIMESTAMP(3) COMMENT '过期时间',
    `completed_at` TIMESTAMP(3) COMMENT '完成时间',
    `cancelled_at` TIMESTAMP(3) COMMENT '取消时间',

    -- 取消信息
    `cancel_reason` VARCHAR(512) COMMENT '取消原因',

    -- 扩展信息
    `metadata` JSON COMMENT '扩展元数据',
    `version` INT NOT NULL DEFAULT 1 COMMENT '版本号',

    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_merchant_order_id` (`merchant_order_id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_payment_transaction_id` (`payment_transaction_id`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_updated_at` (`updated_at`),
    INDEX `idx_expired_at` (`expired_at`),
    INDEX `idx_merchant_status_created` (`merchant_id`, `status`, `created_at`),
    INDEX `idx_user_status_created` (`user_id`, `status`, `created_at`),
    UNIQUE KEY `uk_merchant_order` (`merchant_id`, `merchant_order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单聚合根表';

-- 订单项实体表
CREATE TABLE IF NOT EXISTS `order_item` (
    `order_item_id` VARCHAR(64) PRIMARY KEY COMMENT '订单项ID',
    `order_id` VARCHAR(64) NOT NULL COMMENT '订单ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',

    -- 商品信息
    `product_id` VARCHAR(128) NOT NULL COMMENT '商品ID',
    `product_name` VARCHAR(256) NOT NULL COMMENT '商品名称',
    `product_description` TEXT COMMENT '商品描述',
    `product_image_url` VARCHAR(512) COMMENT '商品图片URL',
    `product_category` VARCHAR(64) COMMENT '商品分类',
    `product_specification` VARCHAR(256) COMMENT '商品规格',
    `product_attributes` JSON COMMENT '商品属性',

    -- 价格信息
    `unit_price` DECIMAL(15,2) NOT NULL COMMENT '单价',
    `quantity` INT NOT NULL COMMENT '数量',
    `total_price` DECIMAL(15,2) NOT NULL COMMENT '总价',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    FOREIGN KEY (`order_id`) REFERENCES `order_main` (`order_id`) ON DELETE CASCADE,
    INDEX `idx_order_id` (`order_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_product_id` (`product_id`),
    INDEX `idx_product_category` (`product_category`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单项实体表';

-- 订单支付实体表
CREATE TABLE IF NOT EXISTS `order_payment` (
    `order_payment_id` VARCHAR(64) PRIMARY KEY COMMENT '订单支付ID',
    `order_id` VARCHAR(64) NOT NULL COMMENT '订单ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
    `payment_transaction_id` VARCHAR(64) NOT NULL COMMENT '支付交易ID',

    -- 金额信息
    `amount` DECIMAL(15,2) NOT NULL COMMENT '支付金额',
    `currency` VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '货币类型',
    `paid_amount` DECIMAL(15,2) DEFAULT 0.00 COMMENT '已支付金额',

    -- 状态信息
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '支付状态: PENDING, SUCCESS, FAILED, CANCELLED',
    `failure_reason` VARCHAR(512) COMMENT '失败原因',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `paid_at` TIMESTAMP(3) COMMENT '支付时间',
    `failed_at` TIMESTAMP(3) COMMENT '失败时间',

    FOREIGN KEY (`order_id`) REFERENCES `order_main` (`order_id`) ON DELETE CASCADE,
    INDEX `idx_order_id` (`order_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_payment_transaction_id` (`payment_transaction_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_paid_at` (`paid_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单支付实体表';

-- 订单快照表（用于事件溯源）
CREATE TABLE IF NOT EXISTS `order_snapshot` (
    `order_id` VARCHAR(64) NOT NULL COMMENT '订单ID',
    `version` INT NOT NULL COMMENT '聚合版本',
    `snapshot_data` JSON NOT NULL COMMENT '快照数据',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',

    PRIMARY KEY (`order_id`, `version`),
    INDEX `idx_order_id` (`order_id`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单快照表';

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

-- ==================== 通知服务相关表 ====================

-- 通知聚合根表
CREATE TABLE IF NOT EXISTS `notification` (
    `notification_id` VARCHAR(64) PRIMARY KEY COMMENT '通知ID',
    `event_id` VARCHAR(64) NOT NULL COMMENT '事件ID',
    `merchant_id` BIGINT COMMENT '商户ID',

    -- 通知信息
    `notification_type` VARCHAR(32) NOT NULL COMMENT '通知类型: PAYMENT_RESULT, REFUND_RESULT, ACCOUNT_CHANGE, etc.',
    `recipient_type` VARCHAR(20) NOT NULL COMMENT '接收者类型: MERCHANT, CUSTOMER, ADMIN, SYSTEM',
    `recipient_address` VARCHAR(256) NOT NULL COMMENT '接收者地址',

    -- 内容信息
    `subject` VARCHAR(256) COMMENT '主题',
    `content` TEXT NOT NULL COMMENT '通知内容',
    `template_id` VARCHAR(64) COMMENT '模板ID',
    `template_data` JSON COMMENT '模板数据',

    -- 状态信息
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '通知状态: PENDING, SENDING, SENT, DELIVERED, FAILED, CANCELLED',
    `priority` VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '优先级: LOW, NORMAL, HIGH, URGENT',

    -- 发送信息
    `send_attempts` INT NOT NULL DEFAULT 0 COMMENT '发送尝试次数',
    `max_attempts` INT NOT NULL DEFAULT 3 COMMENT '最大尝试次数',
    `next_retry_at` TIMESTAMP(3) NULL COMMENT '下次重试时间',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `sent_at` TIMESTAMP(3) NULL COMMENT '发送时间',
    `scheduled_at` TIMESTAMP(3) NULL COMMENT '计划发送时间',

    -- 扩展信息
    `metadata` JSON COMMENT '扩展元数据',

    INDEX `idx_event_status` (`event_id`, `status`),
    INDEX `idx_merchant_status` (`merchant_id`, `status`),
    INDEX `idx_type_priority` (`notification_type`, `priority`),
    INDEX `idx_next_retry` (`next_retry_at`, `status`),
    INDEX `idx_recipient_address` (`recipient_address`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知表';

-- 投递记录表
CREATE TABLE IF NOT EXISTS `delivery_record` (
    `record_id` VARCHAR(64) PRIMARY KEY COMMENT '记录ID',
    `notification_id` VARCHAR(64) NOT NULL COMMENT '通知ID',

    -- 投递信息
    `delivery_channel` VARCHAR(32) NOT NULL COMMENT '投递渠道: EMAIL, SMS, WEBHOOK, DINGTALK, WECHAT, PUSH',
    `recipient_address` VARCHAR(256) NOT NULL COMMENT '投递地址',

    -- 状态信息
    `delivery_status` VARCHAR(20) NOT NULL COMMENT '投递状态: PENDING, ATTEMPTING, SUCCESS, FAILED, TIMEOUT, BOUNCED, REJECTED, CANCELLED',
    `response_code` VARCHAR(32) COMMENT '响应码',
    `response_message` TEXT COMMENT '响应消息',
    `provider_response` TEXT COMMENT '服务商响应',
    `error_details` TEXT COMMENT '错误详情',

    -- 重试信息
    `attempt_count` INT NOT NULL DEFAULT 0 COMMENT '尝试次数',
    `max_attempts` INT NOT NULL DEFAULT 3 COMMENT '最大尝试次数',
    `next_retry_at` TIMESTAMP(3) NULL COMMENT '下次重试时间',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `last_attempt_at` TIMESTAMP(3) NULL COMMENT '最后尝试时间',
    `delivered_at` TIMESTAMP(3) NULL COMMENT '投递成功时间',

    -- 性能统计
    `delivery_duration_millis` BIGINT COMMENT '投递耗时(毫秒)',

    FOREIGN KEY (`notification_id`) REFERENCES `notification`(`notification_id`),
    INDEX `idx_notification_status` (`notification_id`, `delivery_status`),
    INDEX `idx_channel_status` (`delivery_channel`, `delivery_status`),
    INDEX `idx_recipient_address` (`recipient_address`),
    INDEX `idx_next_retry` (`next_retry_at`, `delivery_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='投递记录表';

-- 通知模板表
CREATE TABLE IF NOT EXISTS `notification_template` (
    `template_id` VARCHAR(64) PRIMARY KEY COMMENT '模板ID',
    `template_code` VARCHAR(50) UNIQUE NOT NULL COMMENT '模板代码',
    `template_name` VARCHAR(100) NOT NULL COMMENT '模板名称',
    `template_type` VARCHAR(32) NOT NULL COMMENT '模板类型: EMAIL, SMS, WEBHOOK, DINGTALK, WECHAT, PUSH',
    `category` VARCHAR(32) NOT NULL COMMENT '模板分类: PAYMENT, REFUND, ACCOUNT, SECURITY, MARKETING, SYSTEM, VERIFICATION',

    -- 模板内容
    `subject_template` VARCHAR(200) COMMENT '主题模板',
    `content_template` TEXT NOT NULL COMMENT '内容模板',
    `html_content_template` TEXT COMMENT 'HTML内容模板',

    -- 模板配置
    `variables` JSON COMMENT '模板变量定义',
    `tags` JSON COMMENT '标签列表',

    -- 状态信息
    `status` VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '模板状态: DRAFT, ACTIVE, INACTIVE, ARCHIVED',
    `version` INT NOT NULL DEFAULT 1 COMMENT '版本号',

    -- 使用统计
    `usage_count` BIGINT NOT NULL DEFAULT 0 COMMENT '使用次数',
    `last_used_at` TIMESTAMP(3) NULL COMMENT '最后使用时间',

    -- 生效时间
    `effective_from` TIMESTAMP(3) NULL COMMENT '生效时间',
    `effective_to` TIMESTAMP(3) NULL COMMENT '失效时间',

    -- 创建信息
    `creator_id` VARCHAR(64) COMMENT '创建者ID',
    `creator_name` VARCHAR(64) COMMENT '创建者姓名',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    -- 扩展信息
    `description` TEXT COMMENT '模板描述',

    INDEX `idx_template_code` (`template_code`),
    INDEX `idx_template_type_status` (`template_type`, `status`),
    INDEX `idx_category_status` (`category`, `status`),
    INDEX `idx_usage_count` (`usage_count`, `last_used_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知模板表';

-- 死信队列表
CREATE TABLE IF NOT EXISTS `dead_letter_queue` (
    `id` VARCHAR(64) PRIMARY KEY COMMENT '死信记录ID',
    `original_record_id` VARCHAR(64) NOT NULL COMMENT '原始记录ID',
    `notification_id` VARCHAR(64) NOT NULL COMMENT '通知ID',
    `delivery_channel` VARCHAR(32) NOT NULL COMMENT '投递渠道',
    `recipient_address` VARCHAR(256) NOT NULL COMMENT '接收者地址',

    -- 失败信息
    `attempt_count` INT NOT NULL COMMENT '尝试次数',
    `max_attempts` INT NOT NULL COMMENT '最大尝试次数',
    `response_code` VARCHAR(32) COMMENT '响应码',
    `response_message` TEXT COMMENT '响应消息',
    `error_details` TEXT COMMENT '错误详情',

    -- 处理信息
    `reason` VARCHAR(512) NOT NULL COMMENT '移入死信队列原因',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '处理状态: PENDING, REPROCESSED, IGNORED',
    `retry_count` INT NOT NULL DEFAULT 0 COMMENT '重试次数',
    `reprocessed_at` TIMESTAMP(3) NULL COMMENT '重新处理时间',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',

    INDEX `idx_notification_id` (`notification_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_channel` (`delivery_channel`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='死信队列表';

-- 通知触发事件记录表
CREATE TABLE IF NOT EXISTS `notification_event_log` (
    `event_id` VARCHAR(64) PRIMARY KEY COMMENT '事件ID',
    `notification_id` VARCHAR(64) NOT NULL COMMENT '通知ID',
    `event_type` VARCHAR(64) NOT NULL COMMENT '事件类型',
    `event_data` JSON NOT NULL COMMENT '事件数据',
    `event_status` VARCHAR(20) NOT NULL COMMENT '事件状态',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `processed_at` TIMESTAMP(3) NULL COMMENT '处理时间',

    FOREIGN KEY (`notification_id`) REFERENCES `notification`(`notification_id`),
    INDEX `idx_notification_event` (`notification_id`, `event_type`),
    INDEX `idx_event_status` (`event_status`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知触发事件记录表';

-- ==================== 事件溯源相关表 ====================

-- 支付交易快照表
CREATE TABLE IF NOT EXISTS `payment_transaction_snapshot` (
    `transaction_id` VARCHAR(64) NOT NULL COMMENT '交易ID',
    `version` INT NOT NULL COMMENT '聚合版本',
    `snapshot_data` JSON NOT NULL COMMENT '快照数据',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',

    PRIMARY KEY (`transaction_id`, `version`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_version` (`version`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付交易快照表';