-- =====================================================
-- PP Payment Platform - Reference Database Schema
-- =====================================================
-- 创建日期: 2025-10-21
-- 描述: 用户、商户、支付渠道等参考数据表结构
-- 数据库: payment_ref

-- 用户相关表
-- =====================================================

-- 用户表
CREATE TABLE IF NOT EXISTS users (
    user_id VARCHAR(64) PRIMARY KEY COMMENT '用户ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    email VARCHAR(100) NOT NULL UNIQUE COMMENT '邮箱',
    phone VARCHAR(20) NOT NULL UNIQUE COMMENT '手机号',
    real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
    id_card VARCHAR(18) NOT NULL COMMENT '身份证号',
    status ENUM('ACTIVE', 'INACTIVE', 'SUSPENDED', 'CLOSED') NOT NULL DEFAULT 'ACTIVE' COMMENT '用户状态',
    verification_status ENUM('UNVERIFIED', 'PENDING', 'VERIFIED', 'FAILED') NOT NULL DEFAULT 'UNVERIFIED' COMMENT '认证状态',
    locked BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否锁定',
    lock_reason VARCHAR(200) COMMENT '锁定原因',
    locked_at TIMESTAMP NULL COMMENT '锁定时间',
    lock_expire_at TIMESTAMP NULL COMMENT '锁定到期时间',
    last_login_at TIMESTAMP NULL COMMENT '最后登录时间',
    last_login_ip VARCHAR(45) COMMENT '最后登录IP',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    version INT NOT NULL DEFAULT 1 COMMENT '版本号',

    INDEX idx_username (username),
    INDEX idx_email (email),
    INDEX idx_phone (phone),
    INDEX idx_status (status),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- 用户认证表
CREATE TABLE IF NOT EXISTS user_authentications (
    authentication_id VARCHAR(64) PRIMARY KEY COMMENT '认证ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    password VARCHAR(255) NOT NULL COMMENT '密码（加密存储）',
    password_salt VARCHAR(64) NOT NULL COMMENT '密码盐值',
    password_updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '密码最后更新时间',
    login_failure_count INT NOT NULL DEFAULT 0 COMMENT '登录失败次数',
    last_login_failure_at TIMESTAMP NULL COMMENT '最后登录失败时间',
    account_locked_until TIMESTAMP NULL COMMENT '账户锁定结束时间',
    force_password_change BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否需要强制修改密码',
    two_factor_enabled BOOLEAN NOT NULL DEFAULT FALSE COMMENT '两步验证是否启用',
    two_factor_secret VARCHAR(64) COMMENT '两步验证密钥',
    recovery_codes TEXT COMMENT '备用恢复码',
    last_login_at TIMESTAMP NULL COMMENT '最后登录时间',
    last_login_ip VARCHAR(45) COMMENT '最后登录IP',
    last_device_info VARCHAR(200) COMMENT '最后登录设备信息',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    UNIQUE KEY uk_user_id (user_id),
    INDEX idx_account_locked_until (account_locked_until)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户认证表';

-- 用户安全表
CREATE TABLE IF NOT EXISTS user_security (
    security_id VARCHAR(64) PRIMARY KEY COMMENT '安全ID',
    user_id VARCHAR(64) NOT NULL UNIQUE COMMENT '用户ID',
    risk_level ENUM('LOW', 'MEDIUM', 'HIGH', 'CRITICAL') NOT NULL DEFAULT 'LOW' COMMENT '风险等级',
    security_score INT NOT NULL DEFAULT 100 COMMENT '安全评分（0-100）',
    biometric_enabled BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否启用了生物识别',
    biometric_type VARCHAR(50) COMMENT '生物识别类型',
    trusted_devices TEXT COMMENT '受信任的设备列表（JSON格式）',
    security_logs TEXT COMMENT '安全日志列表（JSON格式）',
    whitelist_ips TEXT COMMENT '登录白名单IP列表（JSON格式）',
    abnormal_location_detection_enabled BOOLEAN NOT NULL DEFAULT TRUE COMMENT '异地登录检测是否启用',
    abnormal_device_detection_enabled BOOLEAN NOT NULL DEFAULT TRUE COMMENT '异常设备检测是否启用',
    last_security_check_at TIMESTAMP NULL COMMENT '最后安全检查时间',
    last_risk_assessment_at TIMESTAMP NULL COMMENT '最后风险评估时间',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    INDEX idx_user_id (user_id),
    INDEX idx_risk_level (risk_level),
    INDEX idx_security_score (security_score)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户安全表';

-- 领域事件表
CREATE TABLE IF NOT EXISTS domain_events (
    event_id VARCHAR(64) PRIMARY KEY COMMENT '事件ID',
    aggregate_id VARCHAR(64) NOT NULL COMMENT '聚合根ID',
    aggregate_type VARCHAR(50) NOT NULL COMMENT '聚合根类型',
    event_type VARCHAR(100) NOT NULL COMMENT '事件类型',
    event_version INT NOT NULL DEFAULT 1 COMMENT '事件版本',
    event_data TEXT NOT NULL COMMENT '事件数据（JSON格式）',
    event_metadata TEXT COMMENT '事件元数据（JSON格式）',
    causation_id VARCHAR(64) COMMENT '因果事件ID',
    correlation_id VARCHAR(64) COMMENT '关联ID',
    processed BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否已处理',
    processed_at TIMESTAMP NULL COMMENT '处理时间',
    processing_error TEXT COMMENT '处理错误信息',
    retry_count INT NOT NULL DEFAULT 0 COMMENT '重试次数',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    INDEX idx_aggregate_id (aggregate_id),
    INDEX idx_event_type (event_type),
    INDEX idx_created_at (created_at),
    INDEX idx_processed (processed)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='领域事件表';

-- 初始化用户相关数据
-- =====================================================

-- 插入系统管理员用户
INSERT INTO users (
    user_id, username, email, phone, real_name, id_card, status, verification_status,
    locked, created_at, updated_at, version
) VALUES (
    'sys_admin_001', 'admin', 'admin@pp-pay.com', '13800000000', '系统管理员', '110101199001011230',
    'ACTIVE', 'VERIFIED', FALSE, NOW(), NOW(), 1
) ON DUPLICATE KEY UPDATE
    username = VALUES(username),
    email = VALUES(email),
    phone = VALUES(phone);

-- 插入系统管理员认证信息
INSERT INTO user_authentications (
    authentication_id, user_id, password, password_salt,
    password_updated_at, force_password_change, two_factor_enabled,
    created_at, updated_at
) VALUES (
    'auth_admin_001', 'sys_admin_001',
    '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iKVjzieMwkOmANgNOgKQNNBDvAGK',
    'admin_salt_001', NOW(), FALSE, FALSE, NOW(), NOW()
) ON DUPLICATE KEY UPDATE
    password = VALUES(password),
    password_salt = VALUES(password_salt);

-- 插入系统管理员安全配置
INSERT INTO user_security (
    security_id, user_id, risk_level, security_score,
    abnormal_location_detection_enabled, abnormal_device_detection_enabled,
    created_at, updated_at
) VALUES (
    'security_admin_001', 'sys_admin_001', 'LOW', 100, TRUE, TRUE, NOW(), NOW()
) ON DUPLICATE KEY UPDATE
    risk_level = VALUES(risk_level),
    security_score = VALUES(security_score);

-- 商户信息表
CREATE TABLE IF NOT EXISTS `merchant` (
    `merchant_id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '商户ID',
    `merchant_no` VARCHAR(32) NOT NULL UNIQUE COMMENT '商户编号',
    `merchant_name` VARCHAR(128) NOT NULL COMMENT '商户名称',
    `business_license` VARCHAR(64) COMMENT '营业执照号',
    `contact_person` VARCHAR(64) COMMENT '联系人',
    `contact_phone` VARCHAR(20) COMMENT '联系电话',
    `contact_email` VARCHAR(128) COMMENT '联系邮箱',
    `business_address` TEXT COMMENT '经营地址',
    `settlement_account` VARCHAR(64) COMMENT '结算账户',
    `settlement_bank` VARCHAR(128) COMMENT '开户银行',
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '商户状态: PENDING(待审核), ACTIVE(已激活), SUSPENDED(已暂停), REJECTED(已拒绝)',
    `risk_level` VARCHAR(8) DEFAULT 'LOW' COMMENT '风险等级: LOW(低), MEDIUM(中), HIGH(高)',
    `fee_rate` DECIMAL(5,4) DEFAULT 0.0060 COMMENT '手续费率',
    `daily_limit` DECIMAL(15,2) DEFAULT 100000.00 COMMENT '日交易限额',
    `single_limit` DECIMAL(15,2) DEFAULT 10000.00 COMMENT '单笔交易限额',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `activated_at` TIMESTAMP(3) NULL COMMENT '激活时间',
    `created_by` VARCHAR(64) COMMENT '创建人',
    `remark` TEXT COMMENT '备注',
    INDEX `idx_merchant_no` (`merchant_no`),
    INDEX `idx_status` (`status`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户信息表';

-- API密钥表
CREATE TABLE IF NOT EXISTS `api_key` (
    `key_id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '密钥ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
    `api_key` VARCHAR(128) NOT NULL COMMENT 'API密钥',
    `api_secret` VARCHAR(128) NOT NULL COMMENT 'API密钥',
    `key_type` VARCHAR(16) NOT NULL DEFAULT 'PAYMENT' COMMENT '密钥类型: PAYMENT(支付), ADMIN(管理)',
    `status` VARCHAR(8) NOT NULL DEFAULT 'ACTIVE' COMMENT '密钥状态: ACTIVE(活跃), INACTIVE(非活跃), REVOKED(已撤销)',
    `permissions` JSON COMMENT '权限配置',
    `rate_limit` INT DEFAULT 1000 COMMENT '速率限制(每分钟请求数)',
    `ip_whitelist` JSON COMMENT 'IP白名单',
    `expires_at` TIMESTAMP(3) NULL COMMENT '过期时间',
    `last_used_at` TIMESTAMP(3) NULL COMMENT '最后使用时间',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    UNIQUE KEY `uk_api_key` (`api_key`),
    KEY `idx_merchant_id` (`merchant_id`),
    KEY `idx_status` (`status`),
    CONSTRAINT `fk_api_key_merchant` FOREIGN KEY (`merchant_id`) REFERENCES `merchant` (`merchant_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='API密钥表';

-- 支付渠道配置表
CREATE TABLE IF NOT EXISTS `payment_channel` (
    `channel_id` VARCHAR(32) NOT NULL PRIMARY KEY COMMENT '渠道ID',
    `channel_name` VARCHAR(64) NOT NULL COMMENT '渠道名称',
    `channel_type` VARCHAR(16) NOT NULL COMMENT '渠道类型: ALIPAY(支付宝), WECHAT(微信), BANK(银行), UNIONPAY(银联)',
    `status` VARCHAR(8) NOT NULL DEFAULT 'ACTIVE' COMMENT '渠道状态: ACTIVE(活跃), INACTIVE(非活跃), MAINTENANCE(维护)',
    `priority` INT DEFAULT 100 COMMENT '优先级，数字越小优先级越高',
    `supported_methods` JSON COMMENT '支持的支付方式',
    `fee_config` JSON COMMENT '费率配置',
    `config_data` JSON COMMENT '渠道配置数据',
    `routing_rules` JSON COMMENT '路由规则',
    `daily_quota` DECIMAL(15,2) DEFAULT 999999999.99 COMMENT '日交易限额',
    `single_quota` DECIMAL(15,2) DEFAULT 999999999.99 COMMENT '单笔交易限额',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    KEY `idx_channel_type` (`channel_type`),
    KEY `idx_status` (`status`),
    KEY `idx_priority` (`priority`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='支付渠道配置表';

-- 风险规则表
CREATE TABLE IF NOT EXISTS `risk_rule` (
    `rule_id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '规则ID',
    `rule_name` VARCHAR(128) NOT NULL COMMENT '规则名称',
    `rule_type` VARCHAR(32) NOT NULL COMMENT '规则类型: AMOUNT(金额), FREQUENCY(频率), IP(IP地址), DEVICE(设备), TIME(时间)',
    `condition_config` JSON NOT NULL COMMENT '条件配置',
    `action_config` JSON NOT NULL COMMENT '动作配置',
    `status` VARCHAR(8) NOT NULL DEFAULT 'ACTIVE' COMMENT '规则状态: ACTIVE(活跃), INACTIVE(非活跃)',
    `priority` INT DEFAULT 100 COMMENT '优先级',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    KEY `idx_rule_type` (`rule_type`),
    KEY `idx_status` (`status`),
    KEY `idx_priority` (`priority`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='风险规则表';

-- 商户账户表
CREATE TABLE IF NOT EXISTS `merchant_account` (
    `account_id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '账户ID',
    `merchant_id` BIGINT NOT NULL COMMENT '商户ID',
    `available_balance` DECIMAL(15,2) DEFAULT 0.00 COMMENT '可用余额',
    `frozen_balance` DECIMAL(15,2) DEFAULT 0.00 COMMENT '冻结余额',
    `total_income` DECIMAL(15,2) DEFAULT 0.00 COMMENT '总收入',
    `total_payout` DECIMAL(15,2) DEFAULT 0.00 COMMENT '总支出',
    `pending_amount` DECIMAL(15,2) DEFAULT 0.00 COMMENT '待结算金额',
    `last_settlement_at` TIMESTAMP(3) NULL COMMENT '最后结算时间',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    UNIQUE KEY `uk_merchant_id` (`merchant_id`),
    CONSTRAINT `fk_merchant_account_merchant` FOREIGN KEY (`merchant_id`) REFERENCES `merchant` (`merchant_id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户账户表';

-- 商户申请表
CREATE TABLE IF NOT EXISTS `merchant_application` (
    `application_id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '申请ID',
    `application_no` VARCHAR(32) NOT NULL UNIQUE COMMENT '申请编号',
    `merchant_name` VARCHAR(128) NOT NULL COMMENT '商户名称',
    `business_license` VARCHAR(64) COMMENT '营业执照号',
    `contact_person` VARCHAR(64) COMMENT '联系人',
    `contact_phone` VARCHAR(20) COMMENT '联系电话',
    `contact_email` VARCHAR(128) COMMENT '联系邮箱',
    `business_address` TEXT COMMENT '经营地址',
    `status` VARCHAR(16) NOT NULL DEFAULT 'SUBMITTED' COMMENT '申请状态: SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED, CANCELLED',
    `application_data` JSON COMMENT '申请资料',
    `review_comment` TEXT COMMENT '审核意见',
    `reviewer_id` VARCHAR(64) COMMENT '审核人',
    `reviewed_at` TIMESTAMP(3) NULL COMMENT '审核时间',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    INDEX `idx_application_no` (`application_no`),
    INDEX `idx_status` (`status`),
    INDEX `idx_reviewer_id` (`reviewer_id`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户申请表';

-- API密钥表（已在前面定义，这里补充字段）
ALTER TABLE `api_key`
ADD COLUMN IF NOT EXISTS `key_type` VARCHAR(16) NOT NULL DEFAULT 'PAYMENT' COMMENT '密钥类型: PAYMENT, ADMIN, READ_ONLY' AFTER `api_secret`,
ADD COLUMN IF NOT EXISTS `rate_limit` INT DEFAULT 1000 COMMENT '速率限制(每分钟请求数)' AFTER `permissions`,
ADD COLUMN IF NOT EXISTS `ip_whitelist` JSON COMMENT 'IP白名单' AFTER `rate_limit`,
ADD COLUMN IF NOT EXISTS `expires_at` TIMESTAMP(3) NULL COMMENT '过期时间' AFTER `rate_limit`,
ADD COLUMN IF NOT EXISTS `last_used_at` TIMESTAMP(3) NULL COMMENT '最后使用时间' AFTER `expires_at`,
ADD INDEX IF NOT EXISTS `idx_key_type` (`key_type`),
ADD INDEX IF NOT EXISTS `idx_expires_at` (`expires_at`);

-- 领域事件表（已在前面的分片表中定义，这里仅作参考）
CREATE TABLE IF NOT EXISTS `domain_event_merchant` (
    `event_id` VARCHAR(64) PRIMARY KEY COMMENT '事件ID',
    `aggregate_id` VARCHAR(64) NOT NULL COMMENT '聚合根ID',
    `aggregate_type` VARCHAR(32) NOT NULL DEFAULT 'Merchant' COMMENT '聚合根类型',
    `event_type` VARCHAR(64) NOT NULL COMMENT '事件类型',
    `event_version` INT DEFAULT 1 COMMENT '事件版本',
    `event_data` JSON NOT NULL COMMENT '事件数据',
    `metadata` JSON COMMENT '事件元数据',
    `status` VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT '事件状态: PENDING, PUBLISHED, FAILED',
    `retry_count` INT DEFAULT 0 COMMENT '重试次数',
    `max_retry` INT DEFAULT 3 COMMENT '最大重试次数',
    `next_retry_at` TIMESTAMP(3) NULL COMMENT '下次重试时间',
    `created_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `updated_at` TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `published_at` TIMESTAMP(3) NULL COMMENT '发布时间',
    INDEX `idx_aggregate_id` (`aggregate_id`),
    INDEX `idx_event_type` (`event_type`),
    INDEX `idx_status` (`status`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商户领域事件表';

-- Nacos配置表
CREATE DATABASE IF NOT EXISTS `nacos_config` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `nacos_config`;

CREATE TABLE IF NOT EXISTS `config_info` (
    `id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    `data_id` VARCHAR(255) NOT NULL,
    `group_id` VARCHAR(255) DEFAULT NULL,
    `content` LONGTEXT NOT NULL,
    `md5` VARCHAR(32) DEFAULT NULL,
    `gmt_create` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `gmt_modified` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `src_user` TEXT,
    `src_ip` VARCHAR(50) DEFAULT NULL,
    `app_name` VARCHAR(128) DEFAULT NULL,
    `tenant_id` VARCHAR(128) DEFAULT '',
    `c_desc` VARCHAR(256) DEFAULT NULL,
    `c_use` VARCHAR(64) DEFAULT NULL,
    `effect` VARCHAR(64) DEFAULT NULL,
    `type` VARCHAR(64) DEFAULT NULL,
    `c_schema` TEXT,
    `encrypted_data_key` TEXT NOT NULL DEFAULT '',
    UNIQUE KEY `uk_configinfo_datagrouptenant` (`data_id`, `group_id`, `tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;