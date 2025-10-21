package com.pp.merchant.repository;

import com.pp.merchant.domain.MerchantApplication;
import com.pp.merchant.domain.MerchantApplication.ApplicationStatus;

import java.util.List;
import java.util.Optional;

/**
 * 商户申请仓储接口
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface MerchantApplicationRepository {

    /**
     * 保存商户申请
     *
     * @param application 商户申请实体
     * @return 保存后的申请
     */
    MerchantApplication save(MerchantApplication application);

    /**
     * 根据ID查找商户申请
     *
     * @param applicationId 申请ID
     * @return 商户申请实体
     */
    Optional<MerchantApplication> findById(Long applicationId);

    /**
     * 根据申请编号查找商户申请
     *
     * @param applicationNo 申请编号
     * @return 商户申请实体
     */
    Optional<MerchantApplication> findByApplicationNo(String applicationNo);

    /**
     * 根据状态查找商户申请列表
     *
     * @param status 申请状态
     * @param pageNum 页码
     * @param pageSize 页大小
     * @return 商户申请列表
     */
    List<MerchantApplication> findByStatus(ApplicationStatus status, int pageNum, int pageSize);

    /**
     * 根据审核人查找商户申请列表
     *
     * @param reviewerId 审核人ID
     * @param pageNum 页码
     * @param pageSize 页大小
     * @return 商户申请列表
     */
    List<MerchantApplication> findByReviewerId(String reviewerId, int pageNum, int pageSize);

    /**
     * 分页查询商户申请列表
     *
     * @param pageNum 页码
     * @param pageSize 页大小
     * @return 商户申请列表
     */
    List<MerchantApplication> findAll(int pageNum, int pageSize);

    /**
     * 根据商户名称模糊查询申请
     *
     * @param merchantName 商户名称
     * @param pageNum 页码
     * @param pageSize 页大小
     * @return 商户申请列表
     */
    List<MerchantApplication> findByMerchantNameContaining(String merchantName, int pageNum, int pageSize);

    /**
     * 统计申请总数
     *
     * @return 申请总数
     */
    long count();

    /**
     * 根据状态统计申请数量
     *
     * @param status 申请状态
     * @return 申请数量
     */
    long countByStatus(ApplicationStatus status);

    /**
     * 检查申请编号是否存在
     *
     * @param applicationNo 申请编号
     * @return 是否存在
     */
    boolean existsByApplicationNo(String applicationNo);

    /**
     * 删除商户申请
     *
     * @param applicationId 申请ID
     */
    void deleteById(Long applicationId);
}