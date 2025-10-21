package com.pp.merchant.domain.repository;

import com.pp.merchant.domain.MerchantApplication;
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
 * 商户申请仓储接口
 *
 * @author PP Payment Platform
 */
@Repository
public interface MerchantApplicationRepository extends JpaRepository<MerchantApplication, Long> {

    /**
     * 根据申请编号查找申请
     *
     * @param applicationNo 申请编号
     * @return 申请
     */
    Optional<MerchantApplication> findByApplicationNo(String applicationNo);

    /**
     * 根据联系人邮箱和状态查找申请
     *
     * @param contactEmail 联系人邮箱
     * @param status 申请状态
     * @return 申请列表
     */
    List<MerchantApplication> findByContactEmailAndStatus(String contactEmail,
                                                           MerchantApplication.ApplicationStatus status);

    /**
     * 根据营业执照号查找申请
     *
     * @param businessLicense 营业执照号
     * @return 申请列表
     */
    List<MerchantApplication> findByBusinessLicense(String businessLicense);

    /**
     * 根据状态查找申请
     *
     * @param status 申请状态
     * @param pageable 分页参数
     * @return 申请列表
     */
    Page<MerchantApplication> findByStatus(MerchantApplication.ApplicationStatus status, Pageable pageable);

    /**
     * 根据审核人查找申请
     *
     * @param reviewerId 审核人ID
     * @param pageable 分页参数
     * @return 申请列表
     */
    Page<MerchantApplication> findByReviewerId(String reviewerId, Pageable pageable);

    /**
     * 根据创建时间范围查找申请
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param pageable 分页参数
     * @return 申请列表
     */
    Page<MerchantApplication> findByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);

    /**
     * 根据审核时间范围查找申请
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @param pageable 分页参数
     * @return 申请列表
     */
    Page<MerchantApplication> findByReviewedAtBetween(LocalDateTime startTime, LocalDateTime endTime, Pageable pageable);

    /**
     * 搜索申请
     *
     * @param keyword 关键词
     * @param pageable 分页参数
     * @return 申请列表
     */
    @Query("SELECT a FROM MerchantApplication a WHERE " +
           "LOWER(a.merchantName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(a.applicationNo) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(a.contactPerson) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "a.contactPhone LIKE CONCAT('%', :keyword, '%') OR " +
           "LOWER(a.contactEmail) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    Page<MerchantApplication> searchApplications(@Param("keyword") String keyword, Pageable pageable);

    /**
     * 根据条件查询申请
     *
     * @param merchantName 商户名称
     * @param contactEmail 联系邮箱
     * @param status 申请状态
     * @param reviewerId 审核人ID
     * @param pageable 分页参数
     * @return 申请列表
     */
    @Query("SELECT a FROM MerchantApplication a WHERE " +
           "(:merchantName IS NULL OR LOWER(a.merchantName) LIKE LOWER(CONCAT('%', :merchantName, '%'))) AND " +
           "(:contactEmail IS NULL OR LOWER(a.contactEmail) LIKE LOWER(CONCAT('%', :contactEmail, '%'))) AND " +
           "(:status IS NULL OR a.status = :status) AND " +
           "(:reviewerId IS NULL OR a.reviewerId = :reviewerId)")
    Page<MerchantApplication> findByConditions(@Param("merchantName") String merchantName,
                                              @Param("contactEmail") String contactEmail,
                                              @Param("status") MerchantApplication.ApplicationStatus status,
                                              @Param("reviewerId") String reviewerId,
                                              Pageable pageable);

    /**
     * 统计不同状态的申请数量
     *
     * @param status 申请状态
     * @return 数量
     */
    long countByStatus(MerchantApplication.ApplicationStatus status);

    /**
     * 统计指定审核人的审核数量
     *
     * @param reviewerId 审核人ID
     * @return 数量
     */
    long countByReviewerId(String reviewerId);

    /**
     * 统计指定时间范围内提交的申请数量
     *
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 数量
     */
    long countByCreatedAtBetween(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 查找待审核的申请
     *
     * @param pageable 分页参数
     * @return 申请列表
     */
    Page<MerchantApplication> findByStatusOrderByCreatedAtAsc(MerchantApplication.ApplicationStatus.SUBMITTED, Pageable pageable);

    /**
     * 查找审核中的申请
     *
     * @param pageable 分页参数
     * @return 申请列表
     */
    Page<MerchantApplication> findByStatusOrderByReviewedAtAsc(MerchantApplication.ApplicationStatus.UNDER_REVIEW, Pageable pageable);

    /**
     * 查找超时的审核申请
     *
     * @param cutoffTime 截止时间
     * @return 申请列表
     */
    @Query("SELECT a FROM MerchantApplication a WHERE a.status = 'UNDER_REVIEW' AND " +
           "a.reviewedAt IS NULL AND a.createdAt < :cutoffTime")
    List<MerchantApplication> findOverdueApplications(@Param("cutoffTime") LocalDateTime cutoffTime);

    /**
     * 更新申请状态
     *
     * @param applicationId 申请ID
     * @param status 新状态
     */
    @Query("UPDATE MerchantApplication a SET a.status = :status, a.updatedAt = CURRENT_TIMESTAMP WHERE a.applicationId = :applicationId")
    void updateStatus(@Param("applicationId") Long applicationId, @Param("status") MerchantApplication.ApplicationStatus status);

    /**
     * 批量更新申请状态
     *
     * @param applicationIds 申请ID列表
     * @param status 新状态
     */
    @Query("UPDATE MerchantApplication a SET a.status = :status, a.updatedAt = CURRENT_TIMESTAMP WHERE a.applicationId IN :applicationIds")
    void updateStatusBatch(@Param("applicationIds") List<Long> applicationIds, @Param("status") MerchantApplication.ApplicationStatus status);

    /**
     * 分配审核人
     *
     * @param applicationId 申请ID
     * @param reviewerId 审核人ID
     */
    @Query("UPDATE MerchantApplication a SET a.reviewerId = :reviewerId, a.status = 'UNDER_REVIEW', " +
           "a.updatedAt = CURRENT_TIMESTAMP WHERE a.applicationId = :applicationId")
    void assignReviewer(@Param("applicationId") Long applicationId, @Param("reviewerId") String reviewerId);

    /**
     * 查找最早提交的待审核申请
     *
     * @param limit 限制数量
     * @return 申请列表
     */
    @Query(value = "SELECT * FROM merchant_application WHERE status = 'SUBMITTED' " +
                   "ORDER BY created_at ASC LIMIT ?1", nativeQuery = true)
    List<MerchantApplication> findEarliestSubmittedApplications(int limit);
}