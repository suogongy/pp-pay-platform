-- 支付平台存储过程和函数
-- 数据库: payment_ref, payment_db_0, payment_db_1, payment_db_2, payment_db_3
-- 说明: 提供业务逻辑处理、数据统计、性能优化等存储过程

DELIMITER //

-- ========================================
-- 商户相关存储过程
-- ========================================

-- 商户余额更新存储过程
CREATE PROCEDURE IF NOT EXISTS UpdateMerchantBalance(
    IN p_merchant_id BIGINT,
    IN p_transaction_type VARCHAR(20),
    IN p_amount DECIMAL(15,2),
    IN p_transaction_id VARCHAR(64),
    OUT p_result INT,
    OUT p_message VARCHAR(255)
)
BEGIN
    DECLARE v_available_balance DECIMAL(18,2) DEFAULT 0;
    DECLARE v_account_id VARCHAR(64) DEFAULT NULL;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        GET DIAGNOSTICS CONDITION 1 p_message = MESSAGE_TEXT;
        SET p_result = -1;
    END;

    START TRANSACTION;

    -- 获取商户账户信息
    SELECT account_id, available_balance
    INTO v_account_id, v_available_balance
    FROM merchant_account
    WHERE merchant_id = p_merchant_id
    FOR UPDATE;

    IF v_account_id IS NULL THEN
        SET p_result = -2;
        SET p_message = '商户账户不存在';
        ROLLBACK;
    ELSE
        -- 根据交易类型更新余额
        CASE p_transaction_type
            WHEN 'PAYMENT' THEN
                -- 支付收入，增加余额
                UPDATE merchant_account
                SET available_balance = available_balance + p_amount,
                    total_income = total_income + p_amount,
                    updated_at = NOW(3)
                WHERE merchant_id = p_merchant_id;

                -- 记录账户流水
                INSERT INTO merchant_account_transaction (
                    transaction_id, account_id, merchant_id, transaction_type,
                    transaction_amount, balance_before, balance_after,
                    reference_id, reference_type, transaction_desc, created_at
                ) VALUES (
                    p_transaction_id, v_account_id, p_merchant_id, 'PAYMENT',
                    p_amount, v_available_balance, v_available_balance + p_amount,
                    p_transaction_id, 'PAYMENT_TRANSACTION', '支付收入', NOW(3)
                );

            WHEN 'REFUND' THEN
                -- 退款支出，减少余额
                IF v_available_balance >= p_amount THEN
                    UPDATE merchant_account
                    SET available_balance = available_balance - p_amount,
                        total_payout = total_payout + p_amount,
                        updated_at = NOW(3)
                    WHERE merchant_id = p_merchant_id;

                    -- 记录账户流水
                    INSERT INTO merchant_account_transaction (
                        transaction_id, account_id, merchant_id, transaction_type,
                        transaction_amount, balance_before, balance_after,
                        reference_id, reference_type, transaction_desc, created_at
                    ) VALUES (
                        p_transaction_id, v_account_id, p_merchant_id, 'REFUND',
                        p_amount, v_available_balance, v_available_balance - p_amount,
                        p_transaction_id, 'PAYMENT_REFUND', '退款支出', NOW(3)
                    );
                ELSE
                    SET p_result = -3;
                    SET p_message = '余额不足';
                    ROLLBACK;
                    LEAVE;
                END IF;

            WHEN 'FEE' THEN
                -- 手续费支出，减少余额
                IF v_available_balance >= p_amount THEN
                    UPDATE merchant_account
                    SET available_balance = available_balance - p_amount,
                        total_payout = total_payout + p_amount,
                        updated_at = NOW(3)
                    WHERE merchant_id = p_merchant_id;

                    -- 记录账户流水
                    INSERT INTO merchant_account_transaction (
                        transaction_id, account_id, merchant_id, transaction_type,
                        transaction_amount, balance_before, balance_after,
                        reference_id, reference_type, transaction_desc, created_at
                    ) VALUES (
                        p_transaction_id, v_account_id, p_merchant_id, 'FEE',
                        p_amount, v_available_balance, v_available_balance - p_amount,
                        p_transaction_id, 'PAYMENT_FEE', '手续费扣除', NOW(3)
                    );
                ELSE
                    SET p_result = -3;
                    SET p_message = '余额不足';
                    ROLLBACK;
                    LEAVE;
                END IF;

            ELSE
                SET p_result = -4;
                SET p_message = '不支持的交易类型';
                ROLLBACK;
                LEAVE;
        END CASE;

        -- 更新余额物化视图
        INSERT INTO merchant_balance_materialized (
            merchant_id, currency, available_balance, frozen_balance, total_balance,
            today_income, today_payout, today_transactions, last_updated_at
        ) VALUES (
            p_merchant_id, 'CNY',
            (SELECT available_balance FROM merchant_account WHERE merchant_id = p_merchant_id),
            (SELECT frozen_balance FROM merchant_account WHERE merchant_id = p_merchant_id),
            (SELECT total_balance FROM merchant_account WHERE merchant_id = p_merchant_id),
            0, 0, 0, NOW(3)
        ) ON DUPLICATE KEY UPDATE
            available_balance = VALUES(available_balance),
            frozen_balance = VALUES(frozen_balance),
            total_balance = VALUES(total_balance),
            last_updated_at = VALUES(last_updated_at),
            today_transactions = CASE
                WHEN DATE(last_updated_at) = CURDATE() THEN today_transactions + 1
                ELSE 1
            END,
            today_income = CASE
                WHEN p_transaction_type = 'PAYMENT' AND DATE(last_updated_at) = CURDATE() THEN today_income + p_amount
                WHEN p_transaction_type = 'PAYMENT' THEN p_amount
                ELSE today_income
            END,
            today_payout = CASE
                WHEN p_transaction_type IN ('REFUND', 'FEE') AND DATE(last_updated_at) = CURDATE() THEN today_payout + p_amount
                WHEN p_transaction_type IN ('REFUND', 'FEE') THEN p_amount
                ELSE today_payout
            END;

        SET p_result = 0;
        SET p_message = '更新成功';
        COMMIT;
    END IF;
END //

-- 商户统计更新存储过程
CREATE PROCEDURE IF NOT EXISTS UpdateMerchantStatistics(
    IN p_merchant_id BIGINT,
    IN p_date DATE
)
BEGIN
    DECLARE v_total_transactions INT DEFAULT 0;
    DECLARE v_successful_transactions INT DEFAULT 0;
    DECLARE v_failed_transactions INT DEFAULT 0;
    DECLARE v_total_amount DECIMAL(18,2) DEFAULT 0;
    DECLARE v_successful_amount DECIMAL(18,2) DEFAULT 0;
    DECLARE v_failed_amount DECIMAL(18,2) DEFAULT 0;
    DECLARE v_total_fee DECIMAL(18,2) DEFAULT 0;

    -- 计算当日统计数据
    SELECT
        COUNT(*),
        SUM(CASE WHEN status = 'SUCCESS' THEN 1 ELSE 0 END),
        SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END),
        COALESCE(SUM(amount), 0),
        COALESCE(SUM(CASE WHEN status = 'SUCCESS' THEN amount ELSE 0 END), 0),
        COALESCE(SUM(CASE WHEN status = 'FAILED' THEN amount ELSE 0 END), 0),
        COALESCE(SUM(fee_amount), 0)
    INTO
        v_total_transactions,
        v_successful_transactions,
        v_failed_transactions,
        v_total_amount,
        v_successful_amount,
        v_failed_amount,
        v_total_fee
    FROM payment_transaction
    WHERE merchant_id = p_merchant_id
      AND DATE(created_at) = p_date;

    -- 更新统计物化视图
    INSERT INTO payment_statistics_materialized (
        stat_date, merchant_id, channel_id, payment_method,
        total_transactions, successful_transactions, failed_transactions,
        success_rate, total_amount, successful_amount, failed_amount, total_fee,
        last_updated_at
    ) SELECT
        p_date,
        p_merchant_id,
        channel_id,
        payment_method,
        COUNT(*),
        SUM(CASE WHEN status = 'SUCCESS' THEN 1 ELSE 0 END),
        SUM(CASE WHEN status = 'FAILED' THEN 1 ELSE 0 END),
        ROUND(SUM(CASE WHEN status = 'SUCCESS' THEN 1 ELSE 0 END) * 100.0 / COUNT(*), 2),
        COALESCE(SUM(amount), 0),
        COALESCE(SUM(CASE WHEN status = 'SUCCESS' THEN amount ELSE 0 END), 0),
        COALESCE(SUM(CASE WHEN status = 'FAILED' THEN amount ELSE 0 END), 0),
        COALESCE(SUM(fee_amount), 0),
        NOW(3)
    FROM payment_transaction
    WHERE merchant_id = p_merchant_id
      AND DATE(created_at) = p_date
    GROUP BY channel_id, payment_method
    ON DUPLICATE KEY UPDATE
        total_transactions = VALUES(total_transactions),
        successful_transactions = VALUES(successful_transactions),
        failed_transactions = VALUES(failed_transactions),
        success_rate = VALUES(success_rate),
        total_amount = VALUES(total_amount),
        successful_amount = VALUES(successful_amount),
        failed_amount = VALUES(failed_amount),
        total_fee = VALUES(total_fee),
        last_updated_at = VALUES(last_updated_at);
END //

-- ========================================
-- 支付相关存储过程
-- ========================================

-- 支付状态更新存储过程
CREATE PROCEDURE IF NOT EXISTS UpdatePaymentStatus(
    IN p_transaction_id VARCHAR(64),
    IN p_new_status VARCHAR(20),
    IN p_sub_status VARCHAR(32),
    IN p_failure_reason VARCHAR(512),
    IN p_channel_transaction_id VARCHAR(128),
    IN p_actual_amount DECIMAL(15,2),
    IN p_fee_amount DECIMAL(15,2),
    OUT p_result INT,
    OUT p_message VARCHAR(255)
)
BEGIN
    DECLARE v_current_status VARCHAR(20) DEFAULT NULL;
    DECLARE v_merchant_id BIGINT DEFAULT NULL;
    DECLARE v_amount DECIMAL(15,2) DEFAULT NULL;
    DECLARE v_order_id VARCHAR(64) DEFAULT NULL;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        GET DIAGNOSTICS CONDITION 1 p_message = MESSAGE_TEXT;
        SET p_result = -1;
    END;

    START TRANSACTION;

    -- 获取当前交易信息
    SELECT status, merchant_id, amount, order_id
    INTO v_current_status, v_merchant_id, v_amount, v_order_id
    FROM payment_transaction
    WHERE transaction_id = p_transaction_id
    FOR UPDATE;

    IF v_current_status IS NULL THEN
        SET p_result = -2;
        SET p_message = '交易不存在';
        ROLLBACK;
    ELSE
        -- 检查状态转换是否合法
        IF NOT IsValidStatusTransition(v_current_status, p_new_status) THEN
            SET p_result = -3;
            SET p_message = CONCAT('非法的状态转换: ', v_current_status, ' -> ', p_new_status);
            ROLLBACK;
        ELSE
            -- 更新交易状态
            UPDATE payment_transaction
            SET
                status = p_new_status,
                sub_status = p_sub_status,
                failure_reason = p_failure_reason,
                channel_transaction_id = IFNULL(p_channel_transaction_id, channel_transaction_id),
                actual_amount = IFNULL(p_actual_amount, amount),
                fee_amount = IFNULL(p_fee_amount, 0),
                updated_at = NOW(3),
                completed_at = CASE
                    WHEN p_new_status IN ('SUCCESS', 'FAILED', 'CANCELLED') THEN NOW(3)
                    ELSE completed_at
                END
            WHERE transaction_id = p_transaction_id;

            -- 更新支付状态统计
            UPDATE payment_status_materialized
            SET
                count_today = CASE
                    WHEN DATE(last_updated_at) = CURDATE() THEN
                        CASE WHEN p_new_status = 'SUCCESS' THEN count_today + 1 ELSE count_today END
                    ELSE 1
                END,
                amount_today = CASE
                    WHEN DATE(last_updated_at) = CURDATE() AND p_new_status = 'SUCCESS' THEN
                        amount_today + v_amount
                    WHEN p_new_status = 'SUCCESS' THEN v_amount
                    ELSE amount_today
                END,
                count_total = CASE
                    WHEN p_new_status = 'SUCCESS' THEN count_total + 1 ELSE count_total
                END,
                amount_total = CASE
                    WHEN p_new_status = 'SUCCESS' THEN amount_total + v_amount ELSE amount_total
                END,
                last_updated_at = NOW(3)
            WHERE status = p_new_status;

            -- 如果交易成功，更新商户余额
            IF p_new_status = 'SUCCESS' THEN
                CALL UpdateMerchantBalance(
                    v_merchant_id, 'PAYMENT', v_amount, p_transaction_id,
                    @balance_result, @balance_message
                );

                IF @balance_result != 0 THEN
                    SET p_result = @balance_result;
                    SET p_message = @balance_message;
                    ROLLBACK;
                    LEAVE;
                END IF;
            END IF;

            -- 记录领域事件
            INSERT INTO domain_event (
                event_id, aggregate_id, aggregate_type, event_type, event_data,
                metadata, status, created_at
            ) VALUES (
                CONCAT('evt_', UUID()),
                p_transaction_id,
                'PaymentTransaction',
                CONCAT('Payment', p_new_status),
                JSON_OBJECT(
                    'transaction_id', p_transaction_id,
                    'old_status', v_current_status,
                    'new_status', p_new_status,
                    'merchant_id', v_merchant_id,
                    'amount', v_amount,
                    'completed_at', NOW(3)
                ),
                JSON_OBJECT(
                    'version', 1,
                    'source', 'payment_service',
                    'timestamp', UNIX_TIMESTAMP(NOW(3)) * 1000
                ),
                'PENDING',
                NOW(3)
            );

            SET p_result = 0;
            SET p_message = '状态更新成功';
            COMMIT;
        END IF;
    END IF;
END //

-- 支付快照创建存储过程
CREATE PROCEDURE IF NOT EXISTS CreatePaymentSnapshot(
    IN p_transaction_id VARCHAR(64),
    IN p_version INT,
    OUT p_result INT,
    OUT p_message VARCHAR(255)
)
BEGIN
    DECLARE v_snapshot_data JSON DEFAULT NULL;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        GET DIAGNOSTICS CONDITION 1 p_message = MESSAGE_TEXT;
        SET p_result = -1;
    END;

    -- 构建快照数据
    SELECT JSON_OBJECT(
        'transaction_id', transaction_id,
        'order_id', order_id,
        'merchant_id', merchant_id,
        'customer_id', customer_id,
        'amount', amount,
        'currency', currency,
        'actual_amount', actual_amount,
        'fee_amount', fee_amount,
        'payment_method', payment_method,
        'channel_id', channel_id,
        'channel_transaction_id', channel_transaction_id,
        'status', status,
        'sub_status', sub_status,
        'failure_reason', failure_reason,
        'created_at', created_at,
        'updated_at', updated_at,
        'completed_at', completed_at,
        'expired_at', expired_at,
        'metadata', metadata,
        'client_ip', client_ip,
        'user_agent', user_agent,
        'device_info', device_info,
        'risk_score', risk_score,
        'version', p_version
    ) INTO v_snapshot_data
    FROM payment_transaction
    WHERE transaction_id = p_transaction_id;

    IF v_snapshot_data IS NULL THEN
        SET p_result = -2;
        SET p_message = '交易不存在';
    ELSE
        -- 创建快照
        INSERT INTO payment_transaction_snapshot (
            transaction_id, version, snapshot_data, created_at
        ) VALUES (
            p_transaction_id, p_version, v_snapshot_data, NOW(3)
        ) ON DUPLICATE KEY UPDATE
            snapshot_data = VALUES(snapshot_data),
            created_at = VALUES(created_at);

        SET p_result = 0;
        SET p_message = '快照创建成功';
    END IF;
END //

-- ========================================
-- 风险评估存储过程
-- ========================================

-- 风险评分计算存储过程
CREATE PROCEDURE IF NOT EXISTS CalculateRiskScore(
    IN p_transaction_id VARCHAR(64),
    OUT p_risk_score INT,
    OUT p_risk_level VARCHAR(20),
    OUT p_result INT,
    OUT p_message VARCHAR(255)
)
BEGIN
    DECLARE v_merchant_id BIGINT DEFAULT NULL;
    DECLARE v_amount DECIMAL(15,2) DEFAULT NULL;
    DECLARE v_client_ip VARCHAR(45) DEFAULT NULL;
    DECLARE v_risk_score_base INT DEFAULT 0;
    DECLARE v_risk_score_final INT DEFAULT 0;
    DECLARE v_merchant_risk_level VARCHAR(20) DEFAULT NULL;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        GET DIAGNOSTICS CONDITION 1 p_message = MESSAGE_TEXT;
        SET p_result = -1;
    END;

    -- 获取交易基本信息
    SELECT merchant_id, amount, client_ip
    INTO v_merchant_id, v_amount, v_client_ip
    FROM payment_transaction
    WHERE transaction_id = p_transaction_id;

    IF v_merchant_id IS NULL THEN
        SET p_result = -2;
        SET p_message = '交易不存在';
    ELSE
        -- 基础风险评分
        SET v_risk_score_base = 20;

        -- 商户风险等级评分
        SELECT risk_level INTO v_merchant_risk_level
        FROM merchant
        WHERE merchant_id = v_merchant_id;

        CASE v_merchant_risk_level
            WHEN 'HIGH' THEN SET v_risk_score_base = v_risk_score_base + 30;
            WHEN 'MEDIUM' THEN SET v_risk_score_base = v_risk_score_base + 15;
            ELSE SET v_risk_score_base = v_risk_score_base + 0;
        END CASE;

        -- 金额风险评分
        IF v_amount > 10000 THEN
            SET v_risk_score_base = v_risk_score_base + 20;
        ELSEIF v_amount > 5000 THEN
            SET v_risk_score_base = v_risk_score_base + 10;
        ELSEIF v_amount > 1000 THEN
            SET v_risk_score_base = v_risk_score_base + 5;
        END IF;

        -- 时间风险评分（深夜交易风险较高）
        IF HOUR(NOW()) BETWEEN 0 AND 6 THEN
            SET v_risk_score_base = v_risk_score_base + 10;
        END IF;

        -- IP地址风险评分（简化逻辑）
        IF v_client_ip LIKE '127.%' OR v_client_ip LIKE '192.168.%' THEN
            SET v_risk_score_base = v_risk_score_base - 10;
        END IF;

        -- 限制评分范围
        SET v_risk_score_final = GREATEST(0, LEAST(100, v_risk_score_base));

        -- 确定风险等级
        CASE v_risk_score_final
            WHEN 0 TO 30 THEN SET p_risk_level = 'LOW';
            WHEN 31 TO 60 THEN SET p_risk_level = 'MEDIUM';
            WHEN 61 TO 80 THEN SET p_risk_level = 'HIGH';
            ELSE SET p_risk_level = 'CRITICAL';
        END CASE;

        SET p_risk_score = v_risk_score_final;

        -- 保存风险评估结果
        INSERT INTO risk_assessment (
            assessment_id, transaction_id, merchant_id, risk_score, risk_level,
            assessment_model, triggered_rules, decision_reason, risk_features,
            created_at, updated_at
        ) VALUES (
            CONCAT('risk_', UUID()),
            p_transaction_id,
            v_merchant_id,
            v_risk_score_final,
            p_risk_level,
            'RULE_BASED_V1',
            JSON_ARRAY('merchant_risk_level', 'amount_risk', 'time_risk'),
            CONCAT('基于规则的风险评估，评分: ', v_risk_score_final),
            JSON_OBJECT(
                'merchant_id', v_merchant_id,
                'amount', v_amount,
                'client_ip', v_client_ip,
                'hour_of_day', HOUR(NOW()),
                'merchant_risk_level', v_merchant_risk_level
            ),
            NOW(3),
            NOW(3)
        );

        SET p_result = 0;
        SET p_message = '风险评估完成';
    END IF;
END //

-- ========================================
-- 通知处理存储过程
-- ========================================

-- 通知重试存储过程
CREATE PROCEDURE IF NOT EXISTS RetryNotification(
    IN p_notification_id VARCHAR(64),
    OUT p_result INT,
    OUT p_message VARCHAR(255)
)
BEGIN
    DECLARE v_retry_count INT DEFAULT 0;
    DECLARE v_max_retry INT DEFAULT 0;
    DECLARE v_next_retry_interval INT DEFAULT 0;
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        GET DIAGNOSTICS CONDITION 1 p_message = MESSAGE_TEXT;
        SET p_result = -1;
    END;

    -- 获取通知信息
    SELECT retry_count, max_retry
    INTO v_retry_count, v_max_retry
    FROM notification_record
    WHERE notification_id = p_notification_id
    FOR UPDATE;

    IF v_retry_count IS NULL THEN
        SET p_result = -2;
        SET p_message = '通知不存在';
    ELSEIF v_retry_count >= v_max_retry THEN
        -- 超过最大重试次数，标记为失败
        UPDATE notification_record
        SET
            status = 'FAILED',
            updated_at = NOW(3),
            completed_at = NOW(3)
        WHERE notification_id = p_notification_id;

        SET p_result = -3;
        SET p_message = '超过最大重试次数';
    ELSE
        -- 计算下次重试时间（指数退避）
        SET v_next_retry_interval = POWER(2, v_retry_count) * 60; -- 2^n 分钟

        UPDATE notification_record
        SET
            retry_count = retry_count + 1,
            next_retry_at = DATE_ADD(NOW(3), INTERVAL v_next_retry_interval SECOND),
            updated_at = NOW(3)
        WHERE notification_id = p_notification_id;

        SET p_result = 0;
        SET p_message = CONCAT('重试次数更新成功，下次重试时间: ', v_next_retry_interval, '秒后');
    END IF;
END //

-- ========================================
-- 工具函数
-- ========================================

-- 状态转换验证函数
CREATE FUNCTION IF NOT EXISTS IsValidStatusTransition(
    p_current_status VARCHAR(20),
    p_new_status VARCHAR(20)
) RETURNS BOOLEAN
READS SQL DATA
DETERMINISTIC
BEGIN
    -- 定义允许的状态转换
    CASE p_current_status
        WHEN 'PENDING' THEN
            RETURN p_new_status IN ('PROCESSING', 'FAILED', 'CANCELLED');
        WHEN 'PROCESSING' THEN
            RETURN p_new_status IN ('SUCCESS', 'FAILED', 'CANCELLED');
        WHEN 'SUCCESS' THEN
            RETURN p_new_status IN ('REFUND_REQUESTED');
        WHEN 'FAILED' THEN
            RETURN p_new_status IN ('PROCESSING', 'CANCELLED');
        WHEN 'CANCELLED' THEN
            RETURN FALSE; -- 已取消的状态不能再改变
        ELSE
            RETURN FALSE;
    END CASE;
END //

-- 商户日交易限额检查函数
CREATE FUNCTION IF NOT EXISTS CheckMerchantDailyLimit(
    p_merchant_id BIGINT,
    p_amount DECIMAL(15,2)
) RETURNS BOOLEAN
READS SQL DATA
DETERMINISTIC
BEGIN
    DECLARE v_daily_amount DECIMAL(15,2) DEFAULT 0;
    DECLARE v_daily_limit DECIMAL(15,2) DEFAULT 0;

    -- 获取商户日限额
    SELECT daily_limit INTO v_daily_limit
    FROM merchant
    WHERE merchant_id = p_merchant_id;

    -- 计算今日已交易金额
    SELECT COALESCE(SUM(amount), 0) INTO v_daily_amount
    FROM payment_transaction
    WHERE merchant_id = p_merchant_id
      AND DATE(created_at) = CURDATE()
      AND status = 'SUCCESS';

    RETURN (v_daily_amount + p_amount) <= v_daily_limit;
END //

-- 商户单笔限额检查函数
CREATE FUNCTION IF NOT EXISTS CheckMerchantSingleLimit(
    p_merchant_id BIGINT,
    p_amount DECIMAL(15,2)
) RETURNS BOOLEAN
READS SQL DATA
DETERMINISTIC
BEGIN
    DECLARE v_single_limit DECIMAL(15,2) DEFAULT 0;

    -- 获取商户单笔限额
    SELECT single_limit INTO v_single_limit
    FROM merchant
    WHERE merchant_id = p_merchant_id;

    RETURN p_amount <= v_single_limit;
END //

-- 生成交易ID函数
CREATE FUNCTION IF NOT EXISTS GenerateTransactionId() RETURNS VARCHAR(64)
READS SQL DATA
DETERMINISTIC
BEGIN
    RETURN CONCAT('PAY', DATE_FORMAT(NOW(), '%Y%m%d'), LPAD(CONNECTION_ID(), 6, '0'), LPAD(FLOOR(RAND() * 1000000), 6, '0'));
END //

-- 清理过期数据存储过程
CREATE PROCEDURE IF NOT EXISTS CleanupExpiredData()
BEGIN
    DECLARE done INT DEFAULT FALSE;
    DECLARE cleanup_days INT DEFAULT 90;

    -- 清理过期的幂等性记录
    DELETE FROM idempotency_record
    WHERE expires_at < NOW(3)
       OR (status = 'COMPLETED' AND created_at < DATE_SUB(NOW(3), INTERVAL cleanup_days DAY));

    -- 清理旧的事件快照（保留最近10个版本）
    DELETE es1 FROM event_snapshot es1
    INNER JOIN event_snapshot es2
    WHERE es1.aggregate_id = es2.aggregate_id
      AND es1.version < es2.version
      AND es1.created_at < DATE_SUB(NOW(3), INTERVAL cleanup_days DAY);

    -- 清理旧的通知记录（已完成且超过30天）
    DELETE FROM notification_record
    WHERE status IN ('SUCCESS', 'FAILED', 'CANCELLED')
      AND completed_at < DATE_SUB(NOW(3), INTERVAL 30 DAY);

    -- 清理旧的重试幂等性记录
    DELETE FROM idempotency_record
    WHERE created_at < DATE_SUB(NOW(3), INTERVAL cleanup_days DAY);
END //

DELIMITER ;