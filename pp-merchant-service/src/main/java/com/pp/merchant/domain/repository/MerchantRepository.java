package com.pp.merchant.domain.repository;

import com.pp.merchant.domain.Merchant;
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
 * 商户仓储接口
 *
 * @author PP Payment Platform
 */
@Repository
public interface MerchantRepository extends JpaRepository<Merchant, Long> {

    /**
     * 根据商户编号查找商户
     *
     * @param merchantNo 商户编号
     * @return 商户
     */
    Optional<Merchant> findByMerchantNo(String merchantNo);

    /**
     * 根据商户名称查找商户
     *
     * @param merchantName 商户名称
     * @return 商户
     */
    Optional<Merchant> findByMerchantName(String merchantName);

    /**
     * 根据营业执照号查找商户
     *
     * @param businessLicense 营业执照号
     * @return 商户
     */
    Optional<Merchant> findByBusinessLicense(String businessLicense);

    /**
     * 检查商户名称是否存在
     *
     * @param merchantName 商户名称
     * @return 是否存在
     */
    boolean existsByMerchantName(String merchantName);

    /**
     * 检查营业执照号是否存在
     *
     * @param businessLicense 营业执照号
     * @return 是否存在
     */
    boolean existsByBusinessLicense(String businessLicense);

    /**
     * 根据状态查找商户
     *
     * @param status 商户状态
     * @param pageable 分页参数
     * @return 商户列表
     */
    Page<Merchant> findByStatus(Merchant.MerchantStatus status, Pageable pageable);

    /**
     * 根据风险等级查找商户
     *
     * @param riskLevel 风险等级
     * @param pageable 分页参数
     * @return 商户列表
     */
    Page<Merchant> findByRiskLevel(Merchant.RiskLevel riskLevel, Pageable pageable);

    /**
     * 根据联系人邮箱查找商户
     *
     * @param contactEmail 联系人邮箱
     * @return 商户列表
     */
    List<Merchant> findByContactEmail(String contactEmail);

    /**
     * 根据联系人手机号查找商户
     *
     * @param contactPhone 联系人手机号
     * @return 商户列表
     */
    List<Merchant> findByContactPhone(String contactPhone);

    /**
     * 根据创建时间范围查找商户
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param pageable 分页参数
     * @return 商户列表
     */
    Page<Merchant> findByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);

    /**
     * 根据激活时间范围查找商户
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param pageable 分页参数
     * @return 商户列表
     */
    Page<Merchant> findByActivatedAtBetween(LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);

    /**
     * 搜索商户
     *
     * @param keyword 关键词
     * @param pageable 分页参数
     * @return 商户列表
     */
    @Query("SELECT m FROM Merchant m WHERE " +
           "LOWER(m.merchantName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(m.merchantNo) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(m.contactPerson) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "m.contactPhone LIKE CONCAT('%', :keyword, '%') OR " +
           "LOWER(m.contactEmail) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    Page<Merchant> searchMerchants(@Param("keyword") String keyword, Pageable pageable);

    /**
     * 根据条件查询商户
     *
     * @param merchantName 商户名称
     * @param contactEmail 联系邮箱
     * @param status 商户状态
     * @param riskLevel 风险等级
     * @param pageable 分页参数
     * @return 商户列表
     */
    @Query("SELECT m FROM Merchant m WHERE " +
           "(:merchantName IS NULL OR LOWER(m.merchantName) LIKE LOWER(CONCAT('%', :merchantName, '%'))) AND " +
           "(:contactEmail IS NULL OR LOWER(m.contactEmail) LIKE LOWER(CONCAT('%', :contactEmail, '%'))) AND " +
           "(:status IS NULL OR m.status = :status) AND " +
           "(:riskLevel IS NULL OR m.riskLevel = :riskLevel)")
    Page<Merchant> findByConditions(@Param("merchantName") String merchantName,
                                   @Param("contactEmail") String contactEmail,
                                   @Param("status") Merchant.MerchantStatus status,
                                   @Param("riskLevel") Merchant.RiskLevel riskLevel,
                                   Pageable pageable);

    /**
     * 统计不同状态的商户数量
     *
     * @param status 商户状态
     * @return 数量
     */
    long countByStatus(Merchant.MerchantStatus status);

    /**
     * 统计不同风险等级的商户数量
     *
     * @param riskLevel 风险等级
     * @return 数量
     */
    long countByRiskLevel(Merchant.RiskLevel riskLevel);

    /**
     * 统计指定时间范围内创建的商户数量
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 数量
     */
    long countByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 统计指定时间范围内激活的商户数量
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 数量
     */
    long countByActivatedAtBetween(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 查找可以交易的商户
     *
     * @param pageable 分页参数
     * @return 商户列表
     */
    @Query("SELECT m FROM Merchant m WHERE m.status = 'ACTIVE'")
    Page<Merchant> findActiveMerchants(Pageable pageable);

    /**
     * 查找需要处理的商户（例如即将过期的API密钥等）
     *
     * @param limit 限制数量
     * @return 商户列表
     */
    @Query(value = "SELECT m.* FROM merchant m WHERE m.status = 'ACTIVE' " +
                   "ORDER BY m.updated_at ASC LIMIT ?1", nativeQuery = true)
    List<Merchant> findMerchantsToProcess(int limit);

    /**
     * 更新商户状态
     *
     * @param merchantId 商户ID
     * @param status 新状态
     */
    @Query("UPDATE Merchant m SET m.status = :status, m.updatedAt = CURRENT_TIMESTAMP WHERE m.merchantId = :merchantId")
    void updateStatus(@Param("merchantId") Long merchantId, @Param("status") Merchant.MerchantStatus status);

    /**
     * 批量更新商户状态
     *
     * @param merchantIds 商户ID列表
     * @param status 新状态
     */
    @Query("UPDATE Merchant m SET m.status = :status, m.updatedAt = CURRENT_TIMESTAMP WHERE m.merchantId IN :merchantIds")
    void updateStatusBatch(@Param("merchantIds") List<Long> merchantIds, @Param("status") Merchant.MerchantStatus status);

    /**
     * 更新商户风险等级
     *
     * @param merchantId 商户ID
     * @param riskLevel 风险等级
     */
    @Query("UPDATE Merchant m SET m.riskLevel = :riskLevel, m.updatedAt = CURRENT_TIMESTAMP WHERE m.merchantId = :merchantId")
    void updateRiskLevel(@Param("merchantId") Long merchantId, @Param("riskLevel") Merchant.RiskLevel riskLevel);
}