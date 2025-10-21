package com.pp.merchant.domain;

import com.pp.common.data.entity.AggregateRoot;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * API密钥实体
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class ApiKey extends AggregateRoot {

    /**
     * 密钥ID
     */
    private Long keyId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * API密钥
     */
    private String apiKey;

    /**
     * API密钥（加密后）
     */
    private String apiSecret;

    /**
     * 密钥类型
     */
    private KeyType keyType;

    /**
     * 密钥状态
     */
    private KeyStatus status;

    /**
     * 权限配置（JSON格式）
     */
    private String permissions;

    /**
     * 速率限制（每分钟请求数）
     */
    private Integer rateLimit;

    /**
     * IP白名单（JSON格式）
     */
    private String ipWhitelist;

    /**
     * 过期时间
     */
    private LocalDateTime expiresAt;

    /**
     * 最后使用时间
     */
    private LocalDateTime lastUsedAt;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 密钥类型枚举
     */
    public enum KeyType {
        PAYMENT("支付密钥"),
        ADMIN("管理密钥"),
        READ_ONLY("只读密钥");

        private final String description;

        KeyType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 密钥状态枚举
     */
    public enum KeyStatus {
        ACTIVE("活跃"),
        INACTIVE("非活跃"),
        REVOKED("已撤销"),
        EXPIRED("已过期");

        private final String description;

        KeyStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    /**
     * 创建API密钥
     */
    public static ApiKey create(Long merchantId, KeyType keyType, String permissions,
                               Integer rateLimit, String ipWhitelist, LocalDateTime expiresAt) {
        ApiKey apiKey = new ApiKey();
        apiKey.merchantId = merchantId;
        apiKey.apiKey = generateApiKey();
        apiKey.apiSecret = generateApiSecret();
        apiKey.keyType = keyType;
        apiKey.status = KeyStatus.ACTIVE;
        apiKey.permissions = permissions;
        apiKey.rateLimit = rateLimit != null ? rateLimit : 1000; // 默认1000次/分钟
        apiKey.ipWhitelist = ipWhitelist;
        apiKey.expiresAt = expiresAt;
        apiKey.createdAt = LocalDateTime.now();
        apiKey.updatedAt = LocalDateTime.now();

        // 发布API密钥创建事件
        apiKey.addDomainEvent(new ApiKeyCreatedEvent(apiKey.keyId, merchantId, apiKey.apiKey));

        return apiKey;
    }

    /**
     * 激活密钥
     */
    public void activate() {
        if (this.status == KeyStatus.REVOKED) {
            throw new IllegalStateException("已撤销的密钥不能激活");
        }

        if (this.expiresAt != null && this.expiresAt.isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("已过期的密钥不能激活");
        }

        this.status = KeyStatus.ACTIVE;
        this.updatedAt = LocalDateTime.now();

        // 发布密钥激活事件
        addDomainEvent(new ApiKeyActivatedEvent(this.keyId, this.merchantId));
    }

    /**
     * 停用密钥
     */
    public void deactivate() {
        if (this.status == KeyStatus.REVOKED) {
            throw new IllegalStateException("已撤销的密钥不能停用");
        }

        this.status = KeyStatus.INACTIVE;
        this.updatedAt = LocalDateTime.now();

        // 发布密钥停用事件
        addDomainEvent(new ApiKeyDeactivatedEvent(this.keyId, this.merchantId));
    }

    /**
     * 撤销密钥
     */
    public void revoke(String reason) {
        this.status = KeyStatus.REVOKED;
        this.updatedAt = LocalDateTime.now();

        // 发布密钥撤销事件
        addDomainEvent(new ApiKeyRevokedEvent(this.keyId, this.merchantId, reason));
    }

    /**
     * 更新最后使用时间
     */
    public void updateLastUsedTime() {
        this.lastUsedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 检查密钥是否有效
     */
    public boolean isValid() {
        if (this.status != KeyStatus.ACTIVE) {
            return false;
        }

        if (this.expiresAt != null && this.expiresAt.isBefore(LocalDateTime.now())) {
            return false;
        }

        return true;
    }

    /**
     * 检查密钥是否过期
     */
    public boolean isExpired() {
        return this.expiresAt != null && this.expiresAt.isBefore(LocalDateTime.now());
    }

    /**
     * 生成API密钥
     */
    private static String generateApiKey() {
        return "pk_" + UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 生成API密钥（加密）
     */
    private static String generateApiSecret() {
        return "sk_" + UUID.randomUUID().toString().replace("-", "") +
               UUID.randomUUID().toString().replace("-", "");
    }

    @Override
    public String getAggregateId() {
        return keyId != null ? keyId.toString() : null;
    }
}