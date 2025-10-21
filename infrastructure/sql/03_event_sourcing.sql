-- 支付平台事件溯源数据库架构
-- 数据库: payment_db_0, payment_db_1, payment_db_2, payment_db_3
-- 说明: 基于DDD和CQRS架构的事件存储，支持事件溯源和快照机制

-- 支付交易快照表（用于事件溯源性能优化）
CREATE TABLE IF NOT EXISTS `payment_transaction_snapshot` (
    `transaction_id` VARCHAR(64) NOT NULL COMMENT '交易ID',
    `version` INT NOT NULL COMMENT '聚合版本号',
    `snapshot_data` JSON NOT NULL COMMENT '快照数据',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',

    PRIMARY KEY (`transaction_id`, `version`),
    INDEX `idx_created_at` (`created_at`),
    INDEX `idx_transaction_id` (`transaction_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付交易快照表';

-- 事件快照表（通用快照存储）
CREATE TABLE IF NOT EXISTS `event_snapshot` (
    `snapshot_id` VARCHAR(64) PRIMARY KEY COMMENT '快照ID',
    `aggregate_id` VARCHAR(64) NOT NULL COMMENT '聚合ID',
    `aggregate_type` VARCHAR(32) NOT NULL COMMENT '聚合类型',
    `version` INT NOT NULL COMMENT '聚合版本',
    `snapshot_data` JSON NOT NULL COMMENT '快照数据',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',

    UNIQUE KEY `uk_aggregate_version` (`aggregate_id`, `version`),
    INDEX `idx_aggregate_type` (`aggregate_type`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='事件快照表';

-- 支付命令表（CQRS命令存储）
CREATE TABLE IF NOT EXISTS `payment_command` (
    `command_id` VARCHAR(64) PRIMARY KEY COMMENT '命令ID',
    `command_type` VARCHAR(64) NOT NULL COMMENT '命令类型',
    `aggregate_id` VARCHAR(64) NOT NULL COMMENT '聚合ID',
    `aggregate_type` VARCHAR(32) NOT NULL COMMENT '聚合类型',

    -- 命令数据
    `command_data` JSON NOT NULL COMMENT '命令数据',
    `metadata` JSON COMMENT '命令元数据',

    -- 关联信息
    `correlation_id` VARCHAR(64) COMMENT '关联ID',
    `causation_id` VARCHAR(64) COMMENT '因果命令ID',

    -- 状态信息
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '命令状态: PENDING, PROCESSED, FAILED',
    `processing_started_at` TIMESTAMP(3) NULL COMMENT '开始处理时间',
    `processing_completed_at` TIMESTAMP(3) NULL COMMENT '处理完成时间',
    `error_message` TEXT COMMENT '错误信息',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    INDEX `idx_aggregate_id` (`aggregate_id`),
    INDEX `idx_command_type` (`command_type`),
    INDEX `idx_status` (`status`),
    INDEX `idx_correlation_id` (`correlation_id`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付命令表';

-- 风险评估表
CREATE TABLE IF NOT EXISTS `risk_assessment` (
    `assessment_id` VARCHAR(64) PRIMARY KEY COMMENT '评估ID',
    `transaction_id` VARCHAR(64) NOT NULL COMMENT '交易ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',

    -- 评估信息
    `risk_score` INT NOT NULL COMMENT '风险评分(0-100)',
    `risk_level` VARCHAR(20) NOT NULL COMMENT '风险等级: LOW, MEDIUM, HIGH, CRITICAL',
    `assessment_model` VARCHAR(32) NOT NULL COMMENT '评估模型',

    -- 规则匹配
    `triggered_rules` JSON NOT NULL COMMENT '触发的规则列表',
    `rule_explanations` JSON COMMENT '规则解释',

    -- 决策信息
    `decision` VARCHAR(20) NOT NULL COMMENT '决策结果: APPROVE, REJECT, MANUAL_REVIEW',
    `decision_reason` VARCHAR(512) COMMENT '决策原因',

    -- 特征数据
    `risk_features` JSON NOT NULL COMMENT '风险特征数据',
    `device_fingerprint` VARCHAR(128) COMMENT '设备指纹',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    INDEX `idx_transaction_id` (`transaction_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_risk_level` (`risk_level`),
    INDEX `idx_risk_score` (`risk_score`),
    INDEX `idx_created_level` (`created_at`, `risk_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='风险评估表';

-- 支付路由记录表
CREATE TABLE IF NOT EXISTS `payment_routing` (
    `routing_id` VARCHAR(64) PRIMARY KEY COMMENT '路由ID',
    `transaction_id` VARCHAR(64) NOT NULL COMMENT '交易ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',

    -- 路由信息
    `payment_method` VARCHAR(32) NOT NULL COMMENT '支付方式',
    `amount` DECIMAL(15,2) NOT NULL COMMENT '支付金额',
    `currency` VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '货币类型',

    -- 路由决策
    `selected_channel_id` VARCHAR(32) NOT NULL COMMENT '选择的渠道ID',
    `routing_strategy` VARCHAR(32) NOT NULL COMMENT '路由策略',
    `routing_score` DECIMAL(5,2) COMMENT '路由评分',

    -- 候选渠道
    `candidate_channels` JSON COMMENT '候选渠道列表',
    `routing_rules` JSON COMMENT '应用的路由规则',

    -- 执行结果
    `execution_status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '执行状态: PENDING, SUCCESS, FAILED',
    `execution_result` JSON COMMENT '执行结果',
    `failure_reason` VARCHAR(512) COMMENT '失败原因',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    INDEX `idx_transaction_id` (`transaction_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_selected_channel` (`selected_channel_id`),
    INDEX `idx_payment_method` (`payment_method`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付路由记录表';

-- 商户账户流水表
CREATE TABLE IF NOT EXISTS `merchant_account_transaction` (
    `transaction_id` VARCHAR(64) PRIMARY KEY COMMENT '流水ID',
    `account_id` VARCHAR(64) NOT NULL COMMENT '账户ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',

    -- 交易信息
    `transaction_type` VARCHAR(20) NOT NULL COMMENT '交易类型: PAYMENT, REFUND, FEE, SETTLEMENT',
    `transaction_amount` DECIMAL(15,2) NOT NULL COMMENT '交易金额',
    `balance_before` DECIMAL(18,2) NOT NULL COMMENT '交易前余额',
    `balance_after` DECIMAL(18,2) NOT NULL COMMENT '交易后余额',

    -- 关联信息
    `reference_id` VARCHAR(64) COMMENT '关联业务ID',
    `reference_type` VARCHAR(32) COMMENT '关联业务类型',
    `payment_transaction_id` VARCHAR(64) COMMENT '支付交易ID',

    -- 描述信息
    `transaction_desc` VARCHAR(512) COMMENT '交易描述',
    `transaction_metadata` JSON COMMENT '交易元数据',

    -- 时间信息
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',

    INDEX `idx_account_id` (`account_id`),
    INDEX `idx_merchant_id` (`merchant_id`),
    INDEX `idx_transaction_type` (`transaction_type`),
    INDEX `idx_reference` (`reference_type`, `reference_id`),
    INDEX `idx_payment_transaction` (`payment_transaction_id`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户账户流水表';

-- 支付统计物化视图
CREATE TABLE IF NOT EXISTS `payment_statistics_materialized` (
    `stat_date` DATE NOT NULL COMMENT '统计日期',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
    `channel_id` VARCHAR(32) NOT NULL COMMENT '渠道ID',
    `payment_method` VARCHAR(32) NOT NULL COMMENT '支付方式',

    -- 交易统计
    `total_transactions` INT NOT NULL DEFAULT 0 COMMENT '总交易数',
    `successful_transactions` INT NOT NULL DEFAULT 0 COMMENT '成功交易数',
    `failed_transactions` INT NOT NULL DEFAULT 0 COMMENT '失败交易数',
    `success_rate` DECIMAL(5,2) DEFAULT 0.00 COMMENT '成功率',

    -- 金额统计
    `total_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '总交易金额',
    `successful_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '成功交易金额',
    `failed_amount` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '失败交易金额',
    `total_fee` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '总手续费',

    -- 性能统计
    `avg_processing_time_ms` BIGINT DEFAULT 0 COMMENT '平均处理时间(毫秒)',
    `max_processing_time_ms` BIGINT DEFAULT 0 COMMENT '最大处理时间(毫秒)',
    `min_processing_time_ms` BIGINT DEFAULT 0 COMMENT '最小处理时间(毫秒)',

    -- 时间信息
    `last_updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',

    PRIMARY KEY (`stat_date`, `merchant_id`, `channel_id`, `payment_method`),
    INDEX `idx_merchant_date` (`merchant_id`, `stat_date`),
    INDEX `idx_channel_date` (`channel_id`, `stat_date`),
    INDEX `idx_method_date` (`payment_method`, `stat_date`),
    INDEX `idx_last_updated` (`last_updated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付统计物化视图';

-- 商户实时余额物化视图
CREATE TABLE IF NOT EXISTS `merchant_balance_materialized` (
    `merchant_id` BIGINT PRIMARY KEY COMMENT '商户ID',
    `currency` VARCHAR(3) NOT NULL DEFAULT 'CNY' COMMENT '货币类型',

    -- 余额信息
    `available_balance` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '可用余额',
    `frozen_balance` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '冻结余额',
    `total_balance` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '总余额',

    -- 今日统计
    `today_income` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '今日收入',
    `today_payout` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '今日支出',
    `today_transactions` INT NOT NULL DEFAULT 0 COMMENT '今日交易数',

    -- 时间信息
    `last_updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',

    INDEX `idx_last_updated` (`last_updated_at`),
    INDEX `idx_currency` (`currency`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户余额物化视图';

-- 支付状态实时统计物化视图
CREATE TABLE IF NOT EXISTS `payment_status_materialized` (
    `status` VARCHAR(20) PRIMARY KEY COMMENT '支付状态',

    -- 今日统计
    `count_today` INT NOT NULL DEFAULT 0 COMMENT '今日数量',
    `amount_today` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '今日金额',

    -- 总计统计
    `count_total` INT NOT NULL DEFAULT 0 COMMENT '总数量',
    `amount_total` DECIMAL(18,2) NOT NULL DEFAULT 0.00 COMMENT '总金额',

    -- 时间信息
    `last_updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后更新时间',

    INDEX `idx_last_updated` (`last_updated_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付状态统计物化视图';

-- 事件处理状态表
CREATE TABLE IF NOT EXISTS `event_processing_status` (
    `processor_name` VARCHAR(64) PRIMARY KEY COMMENT '处理器名称',
    `last_processed_event_id` VARCHAR(64) COMMENT '最后处理的事件ID',
    `last_processed_event_time` TIMESTAMP(3) COMMENT '最后处理的事件时间',
    `processing_status` VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '处理状态: ACTIVE, INACTIVE, ERROR',
    `error_message` TEXT COMMENT '错误信息',
    `retry_count` INT DEFAULT 0 COMMENT '重试次数',
    `last_heartbeat_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后心跳时间',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    INDEX `idx_last_heartbeat` (`last_heartbeat_at`),
    INDEX `idx_processing_status` (`processing_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='事件处理状态表';

-- 幂等性检查表
CREATE TABLE IF NOT EXISTS `idempotency_record` (
    `idempotency_key` VARCHAR(128) PRIMARY KEY COMMENT '幂等性键',
    `request_hash` VARCHAR(64) COMMENT '请求哈希',
    `response_data` JSON COMMENT '响应数据',
    `status` VARCHAR(16) NOT NULL DEFAULT 'PROCESSING' COMMENT '状态: PROCESSING, COMPLETED, FAILED',
    `expires_at` TIMESTAMP(3) COMMENT '过期时间',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    INDEX `idx_expires_at` (`expires_at`),
    INDEX `idx_status` (`status`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='幂等性检查表';

-- 分片信息表（用于分片路由和监控）
CREATE TABLE IF NOT EXISTS `shard_info` (
    `shard_id` INT PRIMARY KEY COMMENT '分片ID',
    `shard_name` VARCHAR(32) NOT NULL COMMENT '分片名称',
    `merchant_id_range` VARCHAR(32) NOT NULL COMMENT '商户ID范围',
    `db_name` VARCHAR(64) NOT NULL COMMENT '数据库名称',
    `status` VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT '状态: ACTIVE, INACTIVE, MIGRATING',
    `weight` INT DEFAULT 1 COMMENT '权重',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',

    INDEX `idx_status` (`status`),
    INDEX `idx_db_name` (`db_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分片信息表';

-- 初始化分片信息
INSERT IGNORE INTO `shard_info` (`shard_id`, `shard_name`, `merchant_id_range`, `db_name`) VALUES
(0, 'shard_0', '0,4,8,12,...', 'payment_db_0'),
(1, 'shard_1', '1,5,9,13,...', 'payment_db_1'),
(2, 'shard_2', '2,6,10,14,...', 'payment_db_2'),
(3, 'shard_3', '3,7,11,15,...', 'payment_db_3');

-- 初始化支付状态统计
INSERT IGNORE INTO `payment_status_materialized` (`status`, `count_today`, `amount_today`, `count_total`, `amount_total`) VALUES
('PENDING', 0, 0.00, 0, 0.00),
('PROCESSING', 0, 0.00, 0, 0.00),
('SUCCESS', 0, 0.00, 0, 0.00),
('FAILED', 0, 0.00, 0, 0.00),
('CANCELLED', 0, 0.00, 0, 0.00);

-- 创建外键约束
ALTER TABLE `payment_transaction_snapshot`
ADD CONSTRAINT `fk_snapshot_transaction`
FOREIGN KEY (`transaction_id`) REFERENCES `payment_transaction` (`transaction_id`) ON DELETE CASCADE;

ALTER TABLE `risk_assessment`
ADD CONSTRAINT `fk_risk_transaction`
FOREIGN KEY (`transaction_id`) REFERENCES `payment_transaction` (`transaction_id`) ON DELETE CASCADE;

ALTER TABLE `payment_routing`
ADD CONSTRAINT `fk_routing_transaction`
FOREIGN KEY (`transaction_id`) REFERENCES `payment_transaction` (`transaction_id`) ON DELETE CASCADE;