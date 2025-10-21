package com.pp.merchant.domain.repository;

import com.pp.merchant.domain.ApiKey;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * API密钥仓储接口
 *
 * @author PP Payment Platform
 */
@Repository
public interface ApiKeyRepository extends JpaRepository<ApiKey, Long> {

    /**
     * 根据API密钥查找
     *
     * @param apiKey API密钥
     * @return API密钥
     */
    Optional<ApiKey> findByApiKey(String apiKey);

    /**
     * 根据商户ID查找API密钥
     *
     * @param merchantId 商户ID
     * @return API密钥列表
     */
    List<ApiKey> findByMerchantId(Long merchantId);

    /**
     * 根据商户ID和状态查找API密钥
     *
     * @param merchantId 商户ID
     * @param status 密钥状态
     * @return API密钥列表
     */
    List<ApiKey> findByMerchantIdAndStatus(Long merchantId, ApiKey.KeyStatus status);

    /**
     * 根据商户ID和密钥类型查找API密钥
     *
     * @param merchantId 商户ID
     * @param keyType 密钥类型
     * @return API密钥列表
     */
    List<ApiKey> findByMerchantIdAndKeyType(Long merchantId, ApiKey.KeyType keyType);

    /**
     * 根据状态查找API密钥
     *
     * @param status 密钥状态
     * @param pageable 分页参数
     * @return API密钥列表
     */
    Page<ApiKey> findByStatus(ApiKey.KeyStatus status, Pageable pageable);

    /**
     * 根据密钥类型查找API密钥
     *
     * @param keyType 密钥类型
     * @param pageable 分页参数
     * @return API密钥列表
     */
    Page<ApiKey> findByKeyType(ApiKey.KeyType keyType, Pageable pageable);

    /**
     * 根据过期时间查找API密钥
     *
     * @param expiresAt 过期时间
     * @param pageable 分页参数
     * @return API密钥列表
     */
    Page<ApiKey> findByExpiresAtBefore(LocalDateTime expiresAt, Pageable pageable);

    /**
     * 查找即将过期的API密钥
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param pageable 分页参数
     * @return API密钥列表
     */
    Page<ApiKey> findByExpiresAtBetween(LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);

    /**
     * 根据最后使用时间查找API密钥
     *
     * @param lastUsedAt 最后使用时间
     * @param pageable 分页参数
     * @return API密钥列表
     */
    Page<ApiKey> findByLastUsedAtBefore(LocalDateTime lastUsedAt, Pageable pageable);

    /**
     * 根据创建时间范围查找API密钥
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param pageable 分页参数
     * @return API密钥列表
     */
    Page<ApiKey> findByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);

    /**
     * 搜索API密钥
     *
     * @param keyword 关键词
     * @param pageable 分页参数
     * @return API密钥列表
     */
    @Query("SELECT k FROM ApiKey k WHERE " +
           "k.apiKey LIKE CONCAT('%', :keyword, '%') OR " +
           "k.keyType = :keyword OR " +
           "k.status = :keyword")
    Page<ApiKey> searchApiKeys(@Param("keyword") String keyword, Pageable pageable);

    /**
     * 根据条件查询API密钥
     *
     * @param merchantId 商户ID
     * @param keyType 密钥类型
     * @param status 密钥状态
     * @param pageable 分页参数
     * @return API密钥列表
     */
    @Query("SELECT k FROM ApiKey k WHERE " +
           "(:merchantId IS NULL OR k.merchantId = :merchantId) AND " +
           "(:keyType IS NULL OR k.keyType = :keyType) AND " +
           "(:status IS NULL OR k.status = :status)")
    Page<ApiKey> findByConditions(@Param("merchantId") Long merchantId,
                                 @Param("keyType") ApiKey.KeyType keyType,
                                 @Param("status") ApiKey.KeyStatus status,
                                 Pageable pageable);

    /**
     * 统计不同状态的API密钥数量
     *
     * @param status 密钥状态
     * @return 数量
     */
    long countByStatus(ApiKey.KeyStatus status);

    /**
     * 统计不同密钥类型的数量
     *
     * @param keyType 密钥类型
     * @return 数量
     */
    long countByKeyType(ApiKey.KeyType keyType);

    /**
     * 统计商户的API密钥数量
     *
     * @param merchantId 商户ID
     * @return 数量
     */
    long countByMerchantId(Long merchantId);

    /**
     * 统计商户活跃的API密钥数量
     *
     * @param merchantId 商户ID
     * @return 数量
     */
    @Query("SELECT COUNT(k) FROM ApiKey k WHERE k.merchantId = :merchantId AND k.status = 'ACTIVE' " +
           "AND (k.expiresAt IS NULL OR k.expiresAt > CURRENT_TIMESTAMP)")
    long countActiveApiKeysByMerchantId(@Param("merchantId") Long merchantId);

    /**
     * 统计过期的API密钥数量
     *
     * @return 数量
     */
    @Query("SELECT COUNT(k) FROM ApiKey k WHERE k.expiresAt IS NOT NULL AND k.expiresAt < CURRENT_TIMESTAMP")
    long countExpiredApiKeys();

    /**
     * 查找过期的API密钥
     *
     * @return API密钥列表
     */
    @Query("SELECT k FROM ApiKey k WHERE k.expiresAt IS NOT NULL AND k.expiresAt < CURRENT_TIMESTAMP")
    List<ApiKey> findExpiredApiKeys();

    /**
     * 查找长期未使用的API密钥
     *
     * @param cutoffTime 截止时间
     * @return API密钥列表
     */
    @Query("SELECT k FROM ApiKey k WHERE k.lastUsedAt IS NOT NULL AND k.lastUsedAt < :cutoffTime")
    List<ApiKey> findInactiveApiKeys(@Param("cutoffTime") LocalDateTime cutoffTime);

    /**
     * 更新API密钥状态
     *
     * @param keyId 密钥ID
     * @param status 新状态
     */
    @Query("UPDATE ApiKey k SET k.status = :status, k.updatedAt = CURRENT_TIMESTAMP WHERE k.keyId = :keyId")
    void updateStatus(@Param("keyId") Long keyId, @Param("status") ApiKey.KeyStatus status);

    /**
     * 批量更新API密钥状态
     *
     * @param keyIds 密钥ID列表
     * @param status 新状态
     */
    @Query("UPDATE ApiKey k SET k.status = :status, k.updatedAt = CURRENT_TIMESTAMP WHERE k.keyId IN :keyIds")
    void updateStatusBatch(@Param("keyIds") List<Long> keyIds, @Param("status") ApiKey.KeyStatus status);

    /**
     * 更新最后使用时间
     *
     * @param keyId 密钥ID
     */
    @Query("UPDATE ApiKey k SET k.lastUsedAt = CURRENT_TIMESTAMP, k.updatedAt = CURRENT_TIMESTAMP WHERE k.keyId = :keyId")
    void updateLastUsedTime(@Param("keyId") Long keyId);

    /**
     * 批量更新过期的API密钥状态
     */
    @Query("UPDATE ApiKey k SET k.status = 'EXPIRED', k.updatedAt = CURRENT_TIMESTAMP " +
           "WHERE k.expiresAt IS NOT NULL AND k.expiresAt < CURRENT_TIMESTAMP")
    void updateExpiredKeysStatus();

    /**
     * 查找有效的API密钥
     *
     * @param merchantId 商户ID
     * @return API密钥列表
     */
    @Query("SELECT k FROM ApiKey k WHERE k.merchantId = :merchantId AND k.status = 'ACTIVE' " +
           "AND (k.expiresAt IS NULL OR k.expiresAt > CURRENT_TIMESTAMP)")
    List<ApiKey> findValidApiKeysByMerchantId(@Param("merchantId") Long merchantId);

    /**
     * 查找需要处理的API密钥（例如即将过期等）
     *
     * @param limit 限制数量
     * @return API密钥列表
     */
    @Query(value = "SELECT k.* FROM api_key k WHERE k.status = 'ACTIVE' " +
                   "AND (k.expires_at IS NOT NULL AND k.expires_at <= DATE_ADD(NOW(), INTERVAL 7 DAY)) " +
                   "ORDER BY k.expires_at ASC LIMIT ?1", nativeQuery = true)
    List<ApiKey> findApiKeysToProcess(int limit);
}