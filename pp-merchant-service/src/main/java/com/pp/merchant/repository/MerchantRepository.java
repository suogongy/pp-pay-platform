package com.pp.merchant.repository;

import com.pp.merchant.domain.Merchant;
import com.pp.merchant.domain.Merchant.MerchantStatus;

import java.util.List;
import java.util.Optional;

/**
 * 商户仓储接口
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface MerchantRepository {

    /**
     * 保存商户
     *
     * @param merchant 商户实体
     * @return 保存后的商户
     */
    Merchant save(Merchant merchant);

    /**
     * 根据ID查找商户
     *
     * @param merchantId 商户ID
     * @return 商户实体
     */
    Optional<Merchant> findById(Long merchantId);

    /**
     * 根据商户编号查找商户
     *
     * @param merchantNo 商户编号
     * @return 商户实体
     */
    Optional<Merchant> findByMerchantNo(String merchantNo);

    /**
     * 根据状态查找商户列表
     *
     * @param status 商户状态
     * @param pageNum 页码
     * @param pageSize 页大小
     * @return 商户列表
     */
    List<Merchant> findByStatus(MerchantStatus status, int pageNum, int pageSize);

    /**
     * 根据联系人邮箱查找商户
     *
     * @param email 邮箱
     * @return 商户实体
     */
    Optional<Merchant> findByContactEmail(String email);

    /**
     * 根据营业执照号查找商户
     *
     * @param businessLicense 营业执照号
     * @return 商户实体
     */
    Optional<Merchant> findByBusinessLicense(String businessLicense);

    /**
     * 分页查询商户列表
     *
     * @param pageNum 页码
     * @param pageSize 页大小
     * @return 商户列表
     */
    List<Merchant> findAll(int pageNum, int pageSize);

    /**
     * 根据商户名称模糊查询
     *
     * @param merchantName 商户名称
     * @param pageNum 页码
     * @param pageSize 页大小
     * @return 商户列表
     */
    List<Merchant> findByMerchantNameContaining(String merchantName, int pageNum, int pageSize);

    /**
     * 统计商户总数
     *
     * @return 商户总数
     */
    long count();

    /**
     * 根据状态统计商户数量
     *
     * @param status 商户状态
     * @return 商户数量
     */
    long countByStatus(MerchantStatus status);

    /**
     * 检查商户编号是否存在
     *
     * @param merchantNo 商户编号
     * @return 是否存在
     */
    boolean existsByMerchantNo(String merchantNo);

    /**
     * 检查营业执照号是否存在
     *
     * @param businessLicense 营业执照号
     * @return 是否存在
     */
    boolean existsByBusinessLicense(String businessLicense);

    /**
     * 删除商户
     *
     * @param merchantId 商户ID
     */
    void deleteById(Long merchantId);
}