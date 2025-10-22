package com.pp.common.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicLong;

/**
 * ID生成器
 * 生成各种业务ID
 *
 * @author PP Team
 * @version 1.0.0
 */
public class IdGenerator {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final AtomicLong SEQUENCE = new AtomicLong(0);

    /**
     * 生成交易ID
     */
    public static String generateTransactionId() {
        return generateId("TXN");
    }

    /**
     * 生成订单ID
     */
    public static String generateOrderId() {
        return generateId("ORD");
    }

    /**
     * 生成用户ID
     */
    public static String generateUserId() {
        return generateId("USR");
    }

    /**
     * 生成商户ID
     */
    public static String generateMerchantId() {
        return generateId("MCH");
    }

    /**
     * 生成支付ID
     */
    public static String generatePaymentId() {
        return generateId("PAY");
    }

    /**
     * 生成退款ID
     */
    public static String generateRefundId() {
        return generateId("REF");
    }

    /**
     * 生成结算ID
     */
    public static String generateSettlementId() {
        return generateId("STL");
    }

    /**
     * 生成风险评估ID
     */
    public static String generateRiskAssessmentId() {
        return generateId("RISK");
    }

    /**
     * 生成通知ID
     */
    public static String generateNotificationId() {
        return generateId("NOTIFY");
    }

    /**
     * 生成会话ID
     */
    public static String generateSessionId() {
        return generateId("SESSION");
    }

    /**
     * 生成批次ID
     */
    public static String generateBatchId() {
        return generateId("BATCH");
    }

    /**
     * 生成通用ID
     */
    public static String generateId(String prefix) {
        String timestamp = LocalDateTime.now().format(DATE_FORMATTER);
        long sequence = SEQUENCE.getAndIncrement() % 10000;
        return String.format("%s-%s-%04d", prefix, timestamp, sequence);
    }

    /**
     * 生成UUID
     */
    public static String generateUUID() {
        return java.util.UUID.randomUUID().toString().replace("-", "").toUpperCase();
    }

    /**
     * 生成短UUID（8位）
     */
    public static String generateShortUUID() {
        return java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    /**
     * 生成雪花ID
     */
    public static synchronized long generateSnowflakeId() {
        // 简化的雪花ID实现
        long timestamp = System.currentTimeMillis();
        long sequence = SEQUENCE.getAndIncrement() % 4096;

        // 时间戳左移22位 + 机器ID（0）左移10位 + 序列号
        return (timestamp << 22) | (0L << 10) | sequence;
    }
}