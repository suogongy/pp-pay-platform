package com.pp.risk.repository;

import com.pp.risk.domain.SecurityPolicy;
import com.pp.risk.domain.RiskContext;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 安全策略仓储
 *
 * @author PP Team
 * @version 1.0.0
 */
@Repository
public interface SecurityPolicyRepository extends MongoRepository<SecurityPolicy, String> {

    /**
     * 根据状态查询
     */
    List<SecurityPolicy> findByStatus(SecurityPolicy.PolicyStatus status);

    /**
     * 根据策略类型查询
     */
    List<SecurityPolicy> findByPolicyType(SecurityPolicy.PolicyType policyType);

    /**
     * 根据策略代码查询
     */
    SecurityPolicy findByPolicyCode(String policyCode);

    /**
     * 查找激活的策略
     */
    @Query("{ 'status' : 'ACTIVE' }")
    List<SecurityPolicy> findActivePolicies();

    /**
     * 查找适用的策略
     */
    @Query("{ $and: [ { 'status' : 'ACTIVE' }, " +
           "{ $or: [ { 'scope.merchantIds' : { $size : 0 } }, " +
           "{ 'scope.merchantIds' : ?0 } ] }, " +
           "{ $or: [ { 'scope.userIds' : { $size : 0 } }, " +
           "{ 'scope.userIds' : ?1 } ] }, " +
           "{ $or: [ { 'scope.regions' : { $size : 0 } }, " +
           "{ 'scope.regions' : ?2 } ] }, " +
           "{ $or: [ { 'scope.paymentChannels' : { $size : 0 } }, " +
           "{ 'scope.paymentChannels' : ?3 } ] } ] }")
    List<SecurityPolicy> findApplicablePolicies(Long merchantId, Long userId, String location, String paymentChannel);

    /**
     * 根据商户范围查询
     */
    @Query("{ 'scope.merchantIds' : ?0 }")
    List<SecurityPolicy> findByMerchantScope(Long merchantId);

    /**
     * 根据用户范围查询
     */
    @Query("{ 'scope.userIds' : ?0 }")
    List<SecurityPolicy> findByUserScope(Long userId);

    /**
     * 根据地域范围查询
     */
    @Query("{ 'scope.regions' : ?0 }")
    List<SecurityPolicy> findByRegionScope(String region);

    /**
     * 根据支付渠道范围查询
     */
    @Query("{ 'scope.paymentChannels' : ?0 }")
    List<SecurityPolicy> findByPaymentChannelScope(String paymentChannel);

    /**
     * 根据创建者查询
     */
    List<SecurityPolicy> findByCreatedBy(String createdBy);

    /**
     * 统计策略数量
     */
    @Query(value = "{ 'status' : ?0 }", count = true)
    Long countByStatus(SecurityPolicy.PolicyStatus status);
}