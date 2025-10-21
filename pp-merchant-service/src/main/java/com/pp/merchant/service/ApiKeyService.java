package com.pp.merchant.service;

import com.pp.common.core.result.Result;
import com.pp.merchant.domain.ApiKey;
import com.pp.merchant.domain.ApiKey.KeyStatus;
import com.pp.merchant.domain.ApiKey.KeyType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * API密钥管理服务
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiKeyService {

    private final ApiKeyRepository apiKeyRepository;

    /**
     * 创建API密钥
     */
    @Transactional
    public Result<ApiKeyInfo> createApiKey(Long merchantId, KeyType keyType, String permissions,
                                          Integer rateLimit, String ipWhitelist, LocalDateTime expiresAt) {
        try {
            // 验证商户是否存在
            // TODO: 验证商户状态

            ApiKey apiKey = ApiKey.create(merchantId, keyType, permissions, rateLimit, ipWhitelist, expiresAt);
            ApiKey savedApiKey = apiKeyRepository.save(apiKey);

            ApiKeyInfo apiKeyInfo = new ApiKeyInfo();
            apiKeyInfo.setKeyId(savedApiKey.getKeyId());
            apiKeyInfo.setApiKey(savedApiKey.getApiKey());
            apiKeyInfo.setApiSecret(savedApiKey.getApiSecret());
            apiKeyInfo.setKeyType(savedApiKey.getKeyType());
            apiKeyInfo.setExpiresAt(savedApiKey.getExpiresAt());

            log.info("API密钥创建成功, keyId: {}, merchantId: {}", savedApiKey.getKeyId(), merchantId);
            return Result.success(apiKeyInfo);
        } catch (Exception e) {
            log.error("创建API密钥失败, merchantId: {}", merchantId, e);
            return Result.failed("创建API密钥失败");
        }
    }

    /**
     * 根据API密钥查询
     */
    @Cacheable(value = "apiKey", key = "#apiKey")
    @Transactional(readOnly = true)
    public Result<ApiKey> getApiKey(String apiKey) {
        try {
            Optional<ApiKey> apiKeyOpt = apiKeyRepository.findByApiKey(apiKey);
            if (apiKeyOpt.isEmpty()) {
                return Result.failed("API密钥不存在");
            }

            ApiKey key = apiKeyOpt.get();

            // 检查密钥是否有效
            if (!key.isValid()) {
                return Result.failed("API密钥已失效");
            }

            // 更新最后使用时间
            key.updateLastUsedTime();
            apiKeyRepository.save(key);

            return Result.success(key);
        } catch (Exception e) {
            log.error("查询API密钥失败, apiKey: {}", apiKey, e);
            return Result.failed("查询API密钥失败");
        }
    }

    /**
     * 激活API密钥
     */
    @CacheEvict(value = "apiKey", key = "#apiKey")
    @Transactional
    public Result<Boolean> activateApiKey(String apiKey) {
        try {
            Optional<ApiKey> apiKeyOpt = apiKeyRepository.findByApiKey(apiKey);
            if (apiKeyOpt.isEmpty()) {
                return Result.failed("API密钥不存在");
            }

            ApiKey key = apiKeyOpt.get();
            key.activate();
            apiKeyRepository.save(key);

            log.info("API密钥激活成功, keyId: {}", key.getKeyId());
            return Result.success(true);
        } catch (Exception e) {
            log.error("激活API密钥失败, apiKey: {}", apiKey, e);
            return Result.failed("激活API密钥失败");
        }
    }

    /**
     * 停用API密钥
     */
    @CacheEvict(value = "apiKey", key = "#apiKey")
    @Transactional
    public Result<Boolean> deactivateApiKey(String apiKey) {
        try {
            Optional<ApiKey> apiKeyOpt = apiKeyRepository.findByApiKey(apiKey);
            if (apiKeyOpt.isEmpty()) {
                return Result.failed("API密钥不存在");
            }

            ApiKey key = apiKeyOpt.get();
            key.deactivate();
            apiKeyRepository.save(key);

            log.info("API密钥停用成功, keyId: {}", key.getKeyId());
            return Result.success(true);
        } catch (Exception e) {
            log.error("停用API密钥失败, apiKey: {}", apiKey, e);
            return Result.failed("停用API密钥失败");
        }
    }

    /**
     * 撤销API密钥
     */
    @CacheEvict(value = "apiKey", key = "#apiKey")
    @Transactional
    public Result<Boolean> revokeApiKey(String apiKey, String reason) {
        try {
            Optional<ApiKey> apiKeyOpt = apiKeyRepository.findByApiKey(apiKey);
            if (apiKeyOpt.isEmpty()) {
                return Result.failed("API密钥不存在");
            }

            ApiKey key = apiKeyOpt.get();
            key.revoke(reason);
            apiKeyRepository.save(key);

            log.info("API密钥撤销成功, keyId: {}, reason: {}", key.getKeyId(), reason);
            return Result.success(true);
        } catch (Exception e) {
            log.error("撤销API密钥失败, apiKey: {}, reason: {}", apiKey, reason, e);
            return Result.failed("撤销API密钥失败");
        }
    }

    /**
     * 查询商户的API密钥列表
     */
    @Transactional(readOnly = true)
    public Result<List<ApiKey>> getMerchantApiKeys(Long merchantId, KeyStatus status) {
        try {
            List<ApiKey> apiKeys;
            if (status != null) {
                apiKeys = apiKeyRepository.findByMerchantIdAndStatus(merchantId, status);
            } else {
                apiKeys = apiKeyRepository.findByMerchantId(merchantId);
            }
            return Result.success(apiKeys);
        } catch (Exception e) {
            log.error("查询商户API密钥列表失败, merchantId: {}", merchantId, e);
            return Result.failed("查询商户API密钥列表失败");
        }
    }

    /**
     * 验证API密钥权限
     */
    public Result<Boolean> validateApiKeyPermission(String apiKey, String requiredPermission) {
        Result<ApiKey> apiKeyResult = getApiKey(apiKey);
        if (!apiKeyResult.isSuccess()) {
            return apiKeyResult;
        }

        ApiKey key = apiKeyResult.getData();

        // TODO: 实现具体的权限验证逻辑
        // 检查permissions字段是否包含requiredPermission

        return Result.success(true);
    }

    /**
     * API密钥信息DTO
     */
    @lombok.Data
    public static class ApiKeyInfo {
        private Long keyId;
        private String apiKey;
        private String apiSecret;
        private KeyType keyType;
        private LocalDateTime expiresAt;
    }

    /**
     * API密钥仓储接口（需要实现）
     */
    public interface ApiKeyRepository {
        ApiKey save(ApiKey apiKey);
        Optional<ApiKey> findByApiKey(String apiKey);
        List<ApiKey> findByMerchantId(Long merchantId);
        List<ApiKey> findByMerchantIdAndStatus(Long merchantId, KeyStatus status);
        void deleteById(Long keyId);
    }
}