package com.pp.payment.eventsourcing;

import com.pp.payment.domain.PaymentTransaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.Instant;

/**
 * 支付快照服务
 *
 * 负责支付聚合根的快照管理，优化事件重建性能
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Repository
public class PaymentSnapshotService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // 快照保存频率（每N个事件保存一次快照）
    private static final int SNAPSHOT_FREQUENCY = 50;

    // 保存快照
    private static final String SAVE_SNAPSHOT_SQL =
        "INSERT INTO payment_transaction_snapshot (transaction_id, version, snapshot_data, created_at) " +
        "VALUES (?, ?, ?, ?) " +
        "ON DUPLICATE KEY UPDATE snapshot_data = VALUES(snapshot_data), created_at = VALUES(created_at)";

    // 获取最新快照
    private static final String GET_LATEST_SNAPSHOT_SQL =
        "SELECT version, snapshot_data, created_at " +
        "FROM payment_transaction_snapshot " +
        "WHERE transaction_id = ? " +
        "ORDER BY version DESC LIMIT 1";

    // 清理旧快照
    private static final String CLEAN_OLD_SNAPSHOTS_SQL =
        "DELETE FROM payment_transaction_snapshot " +
        "WHERE transaction_id = ? AND version < ?";

    /**
     * 检查是否需要保存快照
     */
    public boolean shouldSaveSnapshot(String aggregateId, int currentVersion) {
        return currentVersion % SNAPSHOT_FREQUENCY == 0;
    }

    /**
     * 保存支付交易快照
     */
    public void saveSnapshot(PaymentTransaction transaction) {
        try {
            log.debug("保存支付交易快照: transactionId={}, version={}",
                transaction.getTransactionId(), transaction.getVersion());

            String snapshotData = serializeSnapshot(transaction);

            jdbcTemplate.update(SAVE_SNAPSHOT_SQL,
                transaction.getTransactionId(),
                transaction.getVersion(),
                snapshotData,
                Instant.now()
            );

            // 清理旧快照，只保留最近的几个
            cleanupOldSnapshots(transaction.getTransactionId(), transaction.getVersion());

            log.debug("支付交易快照保存成功: transactionId={}, version={}",
                transaction.getTransactionId(), transaction.getVersion());
        } catch (Exception e) {
            log.error("保存支付交易快照失败: transactionId={}", transaction.getTransactionId(), e);
            // 快照保存失败不应该影响主流程，只记录日志
        }
    }

    /**
     * 获取支付交易快照
     */
    public PaymentSnapshot getSnapshot(String transactionId) {
        try {
            log.debug("查询支付交易快照: transactionId={}", transactionId);

            return jdbcTemplate.queryForObject(GET_LATEST_SNAPSHOT_SQL,
                (rs, rowNum) -> {
                    PaymentSnapshot snapshot = new PaymentSnapshot();
                    snapshot.setVersion(rs.getInt("version"));
                    snapshot.setSnapshotData(rs.getString("snapshot_data"));
                    snapshot.setCreatedAt(rs.getTimestamp("created_at").toInstant());
                    return snapshot;
                },
                transactionId
            );
        } catch (Exception e) {
            log.debug("查询支付交易快照失败或不存在: transactionId={}", transactionId);
            return null;
        }
    }

    /**
     * 序列化快照数据
     */
    private String serializeSnapshot(PaymentTransaction transaction) {
        try {
            // 使用JSON序列化交易状态
            StringBuilder sb = new StringBuilder();
            sb.append("{");
            sb.append("\"transactionId\":\"").append(transaction.getTransactionId()).append("\",");
            sb.append("\"orderId\":\"").append(transaction.getOrderId()).append("\",");
            sb.append("\"merchantId\":").append(transaction.getMerchantId()).append(",");
            sb.append("\"amount\":").append(transaction.getAmount()).append(",");
            sb.append("\"currency\":\"").append(transaction.getCurrency()).append("\",");
            sb.append("\"status\":\"").append(transaction.getStatus()).append("\",");
            sb.append("\"paymentMethod\":\"").append(transaction.getPaymentMethod()).append("\",");
            sb.append("\"channelId\":\"").append(transaction.getChannelId()).append("\",");
            sb.append("\"createdAt\":\"").append(transaction.getCreatedAt()).append("\"");

            if (transaction.getCompletedAt() != null) {
                sb.append(",\"completedAt\":\"").append(transaction.getCompletedAt()).append("\"");
            }

            sb.append("}");
            return sb.toString();
        } catch (Exception e) {
            log.error("序列化支付交易快照失败: transactionId={}", transaction.getTransactionId(), e);
            throw new RuntimeException("序列化快照失败", e);
        }
    }

    /**
     * 清理旧快照
     */
    private void cleanupOldSnapshots(String transactionId, int currentVersion) {
        try {
            // 保留最近的3个快照
            int keepVersions = 3;
            int minVersionToKeep = Math.max(1, currentVersion - (keepVersions - 1) * SNAPSHOT_FREQUENCY);

            int deleted = jdbcTemplate.update(CLEAN_OLD_SNAPSHOTS_SQL,
                transactionId, minVersionToKeep);

            if (deleted > 0) {
                log.debug("清理旧支付交易快照: transactionId={}, deleted={}", transactionId, deleted);
            }
        } catch (Exception e) {
            log.warn("清理旧支付交易快照失败: transactionId={}", transactionId, e);
        }
    }

    /**
     * 支付快照数据类
     */
    public static class PaymentSnapshot {
        private int version;
        private String snapshotData;
        private Instant createdAt;

        // Getters and Setters
        public int getVersion() {
            return version;
        }

        public void setVersion(int version) {
            this.version = version;
        }

        public String getSnapshotData() {
            return snapshotData;
        }

        public void setSnapshotData(String snapshotData) {
            this.snapshotData = snapshotData;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }

        public void setCreatedAt(Instant createdAt) {
            this.createdAt = createdAt;
        }
    }
}