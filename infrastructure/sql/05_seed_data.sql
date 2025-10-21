-- 支付平台种子数据初始化
-- 数据库: payment_ref, payment_db_0, payment_db_1, payment_db_2, payment_db_3
-- 说明: 初始化系统运行所需的基础数据

-- ========================================
-- 参考数据库种子数据 (payment_ref)
-- ========================================

USE payment_ref;

-- 插入测试商户数据
INSERT IGNORE INTO `merchant` (
    `merchant_id`, `merchant_no`, `merchant_name`, `business_license`,
    `contact_person`, `contact_phone`, `contact_email`,
    `business_address`, `settlement_account`, `settlement_bank`,
    `status`, `risk_level`, `fee_rate`, `daily_limit`, `single_limit`,
    `created_at`, `activated_at`
) VALUES
(1001, 'MCH100001', '测试商户1', '91110000000000001X', '张三', '13800138001', 'zhangsan@test.com',
 '北京市朝阳区测试路1号', '6222021234567890123', '中国工商银行',
 'ACTIVE', 'LOW', 0.0060, 100000.00, 10000.00, NOW(3), NOW(3)),
(1002, 'MCH100002', '测试商户2', '91110000000000002X', '李四', '13800138002', 'lisi@test.com',
 '上海市浦东新区测试路2号', '6222021234567890124', '中国建设银行',
 'ACTIVE', 'MEDIUM', 0.0080, 200000.00, 20000.00, NOW(3), NOW(3)),
(1003, 'MCH100003', '测试商户3', '91110000000000003X', '王五', '13800138003', 'wangwu@test.com',
 '广州市天河区测试路3号', '6222021234567890125', '中国农业银行',
 'PENDING', 'LOW', 0.0050, 50000.00, 5000.00, NOW(3), NULL);

-- 插入API密钥数据
INSERT IGNORE INTO `api_key` (
    `key_id`, `merchant_id`, `api_key`, `api_secret`, `key_type`, `status`,
    `permissions`, `rate_limit`, `ip_whitelist`, `created_at`
) VALUES
(1, 1001, 'test_api_key_1001_001', 'test_secret_key_1001_001', 'PAYMENT', 'ACTIVE',
 JSON_ARRAY('payment:create', 'payment:query', 'refund:create', 'refund:query'),
 1000, JSON_ARRAY('127.0.0.1', '192.168.1.0/24'), NOW(3)),
(2, 1001, 'test_api_key_1001_002', 'test_secret_key_1001_002', 'ADMIN', 'ACTIVE',
 JSON_ARRAY('*'), 5000, JSON_ARRAY('*'), NOW(3)),
(3, 1002, 'test_api_key_1002_001', 'test_secret_key_1002_001', 'PAYMENT', 'ACTIVE',
 JSON_ARRAY('payment:create', 'payment:query'), 800, JSON_ARRAY('127.0.0.1'), NOW(3)),
(4, 1003, 'test_api_key_1003_001', 'test_secret_key_1003_001', 'READ_ONLY', 'INACTIVE',
 JSON_ARRAY('payment:query', 'refund:query'), 200, JSON_ARRAY('127.0.0.1'), NOW(3));

-- 插入支付渠道配置
INSERT IGNORE INTO `payment_channel` (
    `channel_id`, `channel_name`, `channel_type`, `status`, `priority`,
    `supported_methods`, `fee_config`, `config_data`, `routing_rules`,
    `daily_quota`, `single_quota`, `created_at`
) VALUES
('alipay_web', '支付宝网页支付', 'ALIPAY', 'ACTIVE', 100,
 JSON_ARRAY('WEB', 'WAP'),
 JSON_OBJECT('rate', 0.0060, 'fixed_fee', 0.00),
 JSON_OBJECT('app_id', '2021000000000000', 'seller_id', '2088000000000000'),
 JSON_OBJECT('rules', JSON_ARRAY('amount_range', 'merchant_whitelist')),
 999999999.99, 999999999.99, NOW(3)),
('alipay_scan', '支付宝扫码支付', 'ALIPAY', 'ACTIVE', 90,
 JSON_ARRAY('SCAN'),
 JSON_OBJECT('rate', 0.0055, 'fixed_fee', 0.00),
 JSON_OBJECT('app_id', '2021000000000001', 'seller_id', '2088000000000001'),
 JSON_OBJECT('rules', JSON_ARRAY('time_based', 'location_based')),
 999999999.99, 999999999.99, NOW(3)),
('wechat_web', '微信网页支付', 'WECHAT', 'ACTIVE', 100,
 JSON_ARRAY('WEB', 'WAP'),
 JSON_OBJECT('rate', 0.0060, 'fixed_fee', 0.00),
 JSON_OBJECT('app_id', 'wx0000000000000000', 'mch_id', '1000000000'),
 JSON_OBJECT('rules', JSON_ARRAY('merchant_level_based')),
 999999999.99, 999999999.99, NOW(3)),
('wechat_scan', '微信扫码支付', 'WECHAT', 'ACTIVE', 90,
 JSON_ARRAY('SCAN'),
 JSON_OBJECT('rate', 0.0055, 'fixed_fee', 0.00),
 JSON_OBJECT('app_id', 'wx0000000000000001', 'mch_id', '1000000001'),
 JSON_OBJECT('rules', JSON_ARRAY('risk_based')),
 999999999.99, 999999999.99, NOW(3)),
('bank_card', '银行卡支付', 'BANK', 'ACTIVE', 80,
 JSON_ARRAY('DEBIT_CARD', 'CREDIT_CARD'),
 JSON_OBJECT('debit_rate', 0.0055, 'credit_rate', 0.0060, 'fixed_fee', 2.00),
 JSON_OBJECT('merchant_id', '1234567890', 'terminal_id', '987654321'),
 JSON_OBJECT('rules', JSON_ARRAY('card_type_based', 'amount_based')),
 999999999.99, 999999999.99, NOW(3)),
('unionpay', '银联支付', 'UNIONPAY', 'MAINTENANCE', 70,
 JSON_ARRAY('DEBIT_CARD', 'CREDIT_CARD', 'QUICK_PASS'),
 JSON_OBJECT('rate', 0.0050, 'fixed_fee', 1.50),
 JSON_OBJECT('merchant_id', '1111111111', 'terminal_id', '2222222222'),
 JSON_OBJECT('rules', JSON_ARRAY('time_based', 'risk_based')),
 500000.00, 50000.00, NOW(3));

-- 插入商户账户
INSERT IGNORE INTO `merchant_account` (
    `account_id`, `merchant_id`, `available_balance`, `frozen_balance`,
    `total_income`, `total_payout`, `pending_amount`, `created_at`
) VALUES
(1, 1001, 10000.00, 0.00, 50000.00, 40000.00, 0.00, NOW(3)),
(2, 1002, 25000.00, 500.00, 80000.00, 55500.00, 1000.00, NOW(3)),
(3, 1003, 5000.00, 0.00, 0.00, 0.00, 0.00, NOW(3));

-- 插入风险规则
INSERT IGNORE INTO `risk_rule` (
    `rule_id`, `rule_name`, `rule_type`, `condition_config`,
    `action_config`, `status`, `priority`, `created_at`
) VALUES
(1, '大额交易监控', 'AMOUNT',
 JSON_OBJECT('operator', '>', 'value', 10000, 'currency', 'CNY'),
 JSON_OBJECT('action', 'REVIEW', 'score', 50, 'reason', '大额交易需要人工审核'),
 'ACTIVE', 100, NOW(3)),
(2, '高频交易监控', 'FREQUENCY',
 JSON_OBJECT('time_window', 300, 'max_count', 10, 'per', 'IP'),
 JSON_OBJECT('action', 'REJECT', 'score', 70, 'reason', '短时间内交易次数过多'),
 'ACTIVE', 90, NOW(3)),
(3, '可疑IP监控', 'IP',
 JSON_OBJECT('type', 'BLACKLIST', 'ips', JSON_ARRAY('192.168.1.100', '10.0.0.50')),
 JSON_OBJECT('action', 'REJECT', 'score', 90, 'reason', '来自可疑IP地址'),
 'ACTIVE', 80, NOW(3)),
(4, '深夜交易监控', 'TIME',
 JSON_OBJECT('start_hour', 0, 'end_hour', 6, 'timezone', 'Asia/Shanghai'),
 JSON_OBJECT('action', 'REVIEW', 'score', 30, 'reason', '深夜交易风险较高'),
 'ACTIVE', 60, NOW(3)),
(5, '新商户监控', 'MERCHANT_LEVEL',
 JSON_OBJECT('merchant_age_days', 7, 'min_transactions', 0),
 JSON_OBJECT('action', 'REVIEW', 'score', 40, 'reason', '新商户交易需要监控'),
 'ACTIVE', 70, NOW(3));

-- 插入商户申请数据
INSERT IGNORE INTO `merchant_application` (
    `application_id`, `application_no`, `merchant_name`, `business_license`,
    `contact_person`, `contact_phone`, `contact_email`,
    `business_address`, `status`, `application_data`,
    `created_at`
) VALUES
(1, 'APP202310001', '新商户测试1', '91110000000000004X', '赵六', '13800138004', 'zhaoliu@test.com',
 '深圳市南山区测试路4号', 'SUBMITTED',
 JSON_OBJECT('business_type', '电商', 'website', 'https://test1.com', 'annual_revenue', 1000000),
 NOW(3)),
(2, 'APP202310002', '新商户测试2', '91110000000000005X', '钱七', '13800138005', 'qianqi@test.com',
 '成都市高新区测试路5号', 'UNDER_REVIEW',
 JSON_OBJECT('business_type', '服务', 'website', 'https://test2.com', 'annual_revenue', 500000),
 NOW(3));

-- ========================================
-- 分片数据库种子数据模板
-- ========================================

-- 注意：以下数据需要在每个分片数据库中执行
-- 可以通过脚本在 payment_db_0, payment_db_1, payment_db_2, payment_db_3 中分别执行

-- 示例支付交易数据（分片0中的商户1001）
INSERT IGNORE INTO `payment_transaction` (
    `transaction_id`, `order_id`, `merchant_id`, `customer_id`,
    `amount`, `currency`, `actual_amount`, `fee_amount`,
    `payment_method`, `channel_id`, `channel_transaction_id`,
    `status`, `sub_status`, `failure_reason`,
    `created_at`, `updated_at`, `completed_at`,
    `metadata`, `client_ip`, `user_agent`, `device_info`, `risk_score`
) VALUES
('PAY202310210001', 'ORD202310210001', 1001, 'CUS001',
 100.00, 'CNY', 100.60, 0.60,
 'WEB', 'alipay_web', 'ALIPAY202310210001',
 'SUCCESS', NULL, NULL,
 '2023-10-21 10:00:00', '2023-10-21 10:00:30', '2023-10-21 10:00:30',
 JSON_OBJECT('product_info', JSON_OBJECT('name', '测试商品1', 'quantity', 1, 'price', 100.00)),
 '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36',
 JSON_OBJECT('device_type', 'PC', 'os', 'Windows 10'), 25),

('PAY202310210002', 'ORD202310210002', 1001, 'CUS002',
 299.00, 'CNY', 300.79, 1.79,
 'SCAN', 'wechat_scan', 'WECHAT202310210001',
 'PROCESSING', 'PENDING_PAYMENT', NULL,
 '2023-10-21 11:00:00', '2023-10-21 11:00:05', NULL,
 JSON_OBJECT('product_info', JSON_OBJECT('name', '测试商品2', 'quantity', 2, 'price', 149.50)),
 '192.168.1.100', 'Mozilla/5.0 (iPhone; CPU iPhone OS 16_0 like Mac OS X)',
 JSON_OBJECT('device_type', 'MOBILE', 'os', 'iOS 16'), 45);

-- 示例支付订单数据
INSERT IGNORE INTO `payment_order` (
    `order_id`, `transaction_id`, `merchant_id`, `merchant_order_id`,
    `subject`, `description`, `product_info`, `total_amount`, `currency`,
    `notify_url`, `return_url`, `notify_count`, `last_notify_at`, `notify_status`,
    `created_at`, `updated_at`, `expired_at`, `extend_params`, `client_info`
) VALUES
('ORD202310210001', 'PAY202310210001', 1001, 'MCH202310210001',
 '测试订单1', '这是一个测试订单',
 JSON_OBJECT('items', JSON_ARRAY(
  JSON_OBJECT('name', '测试商品1', 'quantity', 1, 'price', 100.00)
 )),
 100.00, 'CNY',
 'https://test1.com/notify', 'https://test1.com/return', 1, '2023-10-21 10:01:00', 'SUCCESS',
 '2023-10-21 10:00:00', '2023-10-21 10:01:00', '2023-10-21 12:00:00',
 JSON_OBJECT('custom_param1', 'value1', 'custom_param2', 'value2'),
 JSON_OBJECT('platform', 'WEB', 'browser', 'Chrome')),

('ORD202310210002', 'PAY202310210002', 1001, 'MCH202310210002',
 '测试订单2', '这是另一个测试订单',
 JSON_OBJECT('items', JSON_ARRAY(
  JSON_OBJECT('name', '测试商品2', 'quantity', 2, 'price', 149.50)
 )),
 299.00, 'CNY',
 'https://test1.com/notify', 'https://test1.com/return', 0, NULL, 'PENDING',
 '2023-10-21 11:00:00', '2023-10-21 11:00:00', '2023-10-21 13:00:00',
 JSON_OBJECT('promotion_code', 'PROMO123'),
 JSON_OBJECT('platform', 'MOBILE', 'app_version', '1.0.0'));

-- 示例支付方式数据
INSERT IGNORE INTO `payment_method` (
    `method_id`, `transaction_id`, `merchant_id`, `method_type`, `method_name`, `provider`,
    `payment_details`, `bank_info`, `card_info`, `status`, `auth_code`, `auth_result`,
    `created_at`, `updated_at`, `expired_at`
) VALUES
('PAY202310210001', 'PAY202310210001', 1001, 'WEB', '支付宝网页支付', 'ALIPAY',
 JSON_OBJECT('payment_url', 'https://openapi.alipay.com/gateway.do', 'method', 'alipay.trade.page.pay'),
 NULL, NULL, 'SUCCESS', NULL, JSON_OBJECT('success', true, 'trade_no', 'ALIPAY202310210001'),
 '2023-10-21 10:00:00', '2023-10-21 10:00:30', '2023-10-21 12:00:00'),

('PAY202310210002', 'PAY202310210002', 1001, 'SCAN', '微信扫码支付', 'WECHAT',
 JSON_OBJECT('qr_code', 'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAA...'),
 NULL, NULL, 'PENDING', NULL, NULL,
 '2023-10-21 11:00:00', '2023-10-21 11:00:05', '2023-10-21 13:00:00');

-- 示例通知记录数据
INSERT IGNORE INTO `notification_record` (
    `notification_id`, `business_id`, `business_type`, `merchant_id`,
    `notify_url`, `notify_method`, `content_type`, `notify_data`,
    `status`, `response_code`, `response_body`, `error_message`,
    `retry_count`, `max_retry`, `next_retry_at`,
    `created_at`, `updated_at`, `sent_at`, `completed_at`
) VALUES
('NOTIFY202310210001', 'PAY202310210001', 'PAYMENT', 1001,
 'https://test1.com/notify', 'POST', 'application/json',
 JSON_OBJECT(
  'transaction_id', 'PAY202310210001',
  'order_id', 'ORD202310210001',
  'merchant_order_id', 'MCH202310210001',
  'amount', 100.00,
  'currency', 'CNY',
  'status', 'SUCCESS',
  'paid_at', '2023-10-21 10:00:30',
  'sign', 'abcdef1234567890'
 ),
 'SUCCESS', '200', '{"code":0,"message":"success"}', NULL,
 1, 5, NULL,
 '2023-10-21 10:01:00', '2023-10-21 10:01:05', '2023-10-21 10:01:01', '2023-10-21 10:01:05');

-- 示例审计日志数据
INSERT IGNORE INTO `audit_log` (
    `log_id`, `trace_id`, `operator_type`, `operator_id`, `operator_name`,
    `operation`, `resource_type`, `resource_id`,
    `operation_desc`, `before_data`, `after_data`, `request_params`,
    `client_ip`, `user_agent`, `service_name`, `method_name`,
    `result`, `error_code`, `error_message`,
    `created_at`, `duration_ms`
) VALUES
('AUDIT202310210001', 'TRACE202310210001', 'MERCHANT', '1001', '测试商户1',
 'CREATE', 'PAYMENT_TRANSACTION', 'PAY202310210001',
 '创建支付交易', NULL,
 JSON_OBJECT('status', 'SUCCESS', 'amount', 100.00),
 JSON_OBJECT('merchant_id', 1001, 'amount', 100.00, 'payment_method', 'WEB'),
 '127.0.0.1', 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36',
 'pp-gateway', 'PaymentController.createPayment',
 'SUCCESS', NULL, NULL,
 '2023-10-21 10:00:00', 150);

-- 示例领域事件数据
INSERT IGNORE INTO `domain_event` (
    `event_id`, `aggregate_id`, `aggregate_type`, `event_type`, `event_version`,
    `event_data`, `metadata`, `status`, `retry_count`, `max_retry`,
    `created_at`, `updated_at`, `published_at`
) VALUES
('EVT202310210001', 'PAY202310210001', 'PaymentTransaction', 'PaymentCreated', 1,
 JSON_OBJECT(
  'transaction_id', 'PAY202310210001',
  'order_id', 'ORD202310210001',
  'merchant_id', 1001,
  'amount', 100.00,
  'currency', 'CNY',
  'payment_method', 'WEB',
  'channel_id', 'alipay_web',
  'created_at', '2023-10-21 10:00:00'
 ),
 JSON_OBJECT('version', 1, 'source', 'payment_service', 'timestamp', 1697889600000),
 'PUBLISHED', 0, 3,
 '2023-10-21 10:00:00', '2023-10-21 10:00:01', '2023-10-21 10:00:01'),

('EVT202310210002', 'PAY202310210001', 'PaymentTransaction', 'PaymentCompleted', 1,
 JSON_OBJECT(
  'transaction_id', 'PAY202310210001',
  'old_status', 'PROCESSING',
  'new_status', 'SUCCESS',
  'channel_transaction_id', 'ALIPAY202310210001',
  'completed_at', '2023-10-21 10:00:30'
 ),
 JSON_OBJECT('version', 1, 'source', 'payment_service', 'timestamp', 1697889630000),
 'PUBLISHED', 0, 3,
 '2023-10-21 10:00:30', '2023-10-21 10:00:31', '2023-10-21 10:00:31');

-- ========================================
-- 初始化物化视图数据
-- ========================================

-- 商户余额物化视图
INSERT IGNORE INTO `merchant_balance_materialized` (
    `merchant_id`, `currency`, `available_balance`, `frozen_balance`, `total_balance`,
    `today_income`, `today_payout`, `today_transactions`, `last_updated_at`
) VALUES
(1001, 'CNY', 10000.00, 0.00, 10000.00, 100.00, 0.00, 1, NOW(3)),
(1002, 'CNY', 25000.00, 500.00, 25500.00, 0.00, 0.00, 0, NOW(3)),
(1003, 'CNY', 5000.00, 0.00, 5000.00, 0.00, 0.00, 0, NOW(3));

-- 支付状态统计物化视图
INSERT IGNORE INTO `payment_status_materialized` (
    `status`, `count_today`, `amount_today`, `count_total`, `amount_total`, `last_updated_at`
) VALUES
('PENDING', 1, 299.00, 15, 5999.00, NOW(3)),
('PROCESSING', 0, 0.00, 3, 1200.00, NOW(3)),
('SUCCESS', 1, 100.00, 80, 45000.00, NOW(3)),
('FAILED', 0, 0.00, 2, 300.00, NOW(3)),
('CANCELLED', 0, 0.00, 1, 150.00, NOW(3));

-- ========================================
-- 创建示例数据库用户和权限
-- ========================================

-- 创建应用用户
CREATE USER IF NOT EXISTS 'pp_app'@'%' IDENTIFIED BY 'pp_app_password_2023';
GRANT SELECT, INSERT, UPDATE, DELETE ON payment_ref.* TO 'pp_app'@'%';

-- 为每个分片数据库创建用户
CREATE USER IF NOT EXISTS 'pp_shard_0'@'%' IDENTIFIED BY 'pp_shard_0_password_2023';
CREATE USER IF NOT EXISTS 'pp_shard_1'@'%' IDENTIFIED BY 'pp_shard_1_password_2023';
CREATE USER IF NOT EXISTS 'pp_shard_2'@'%' IDENTIFIED BY 'pp_shard_2_password_2023';
CREATE USER IF NOT EXISTS 'pp_shard_3'@'%' IDENTIFIED BY 'pp_shard_3_password_2023';

-- 创建只读用户（用于报表和分析）
CREATE USER IF NOT EXISTS 'pp_readonly'@'%' IDENTIFIED BY 'pp_readonly_password_2023';
GRANT SELECT ON payment_ref.* TO 'pp_readonly'@'%';

-- 刷新权限
FLUSH PRIVILEGES;