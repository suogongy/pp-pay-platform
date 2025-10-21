package com.pp.payment.aggregate;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付交易快照
 *
 * 用于事件溯源中的性能优化，定期保存聚合根的完整状态
 * 避免从事件开始重建整个聚合根，提高查询性能
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
public class PaymentTransactionSnapshot {

    /**
     * 交易ID
     */
    private String transactionId;

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 客户ID
     */
    private String customerId;

    /**
     * 交易金额
     */
    private BigDecimal amount;

    /**
     * 货币类型
     */
    private String currency;

    /**
     * 实际金额（含手续费）
     */
    private BigDecimal actualAmount;

    /**
     * 手续费金额
     */
    private BigDecimal feeAmount;

    /**
     * 支付方式
     */
    private String paymentMethod;

    /**
     * 渠道ID
     */
    private String channelId;

    /**
     * 渠道交易ID
     */
    private String channelTransactionId;

    /**
     * 渠道订单ID
     */
    private String channelOrderId;

    /**
     * 交易状态
     */
    private String status;

    /**
     * 子状态
     */
    private String subStatus;

    /**
     * 失败原因
     */
    private String failureReason;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 过期时间
     */
    private LocalDateTime expiredAt;

    /**
     * 完成时间
     */
    private LocalDateTime completedAt;

    /**
     * 扩展元数据
     */
    private String metadata;

    /**
     * 客户端IP
     */
    private String clientIp;

    /**
     * 用户代理
     */
    private String userAgent;

    /**
     * 设备信息
     */
    private String deviceInfo;

    /**
     * 风险评分
     */
    private Integer riskScore;

    /**
     * 聚合版本号
     */
    private Long version;

    /**
     * 快照创建时间
     */
    private LocalDateTime snapshotCreatedAt;

    /**
     * 检查快照是否过期
     */
    public boolean isExpired(int maxSnapshotAgeHours) {
        if (snapshotCreatedAt == null) {
            return true;
        }
        return snapshotCreatedAt.isBefore(LocalDateTime.now().minusHours(maxSnapshotAgeHours));
    }

    /**
     * 检查快照是否为最新版本
     */
    public boolean isLatestVersion(long currentVersion) {
        return version != null && version == currentVersion;
    }
}