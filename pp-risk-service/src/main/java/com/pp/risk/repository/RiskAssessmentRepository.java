package com.pp.risk.repository;

import com.pp.risk.domain.RiskAssessment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 风险评估仓储
 *
 * @author PP Team
 * @version 1.0.0
 */
@Repository
public interface RiskAssessmentRepository extends MongoRepository<RiskAssessment, String> {

    /**
     * 根据商户ID和时间范围查询
     */
    List<RiskAssessment> findByMerchantIdAndTimeRange(Long merchantId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 根据条件分页查询
     */
    @Query("{ $and: [ " +
           "?{ ?merchantId != null : { 'merchantId' : ?merchantId } }, " +
           "?{ ?userId != null : { 'userId' : ?userId } }, " +
           "?{ ?startTime != null : { 'createdAt' : { $gte : ?startTime } } }, " +
           "?{ ?endTime != null : { 'createdAt' : { $lte : ?endTime } } }, " +
           "?{ ?riskLevel != null : { 'riskLevel' : ?riskLevel } }, " +
           "?{ ?status != null : { 'status' : ?status } } }" +
           " ] }")
    Page<RiskAssessment> findByConditions(Long merchantId, Long userId, LocalDateTime startTime, LocalDateTime endTime,
                                         RiskAssessment.RiskLevel riskLevel, RiskAssessment.AssessmentStatus status,
                                         Pageable pageable);

    /**
     * 根据商户ID和风险等级和时间范围查询
     */
    List<RiskAssessment> findByMerchantIdAndRiskLevelAndTimeRange(Long merchantId,
                                                                 RiskAssessment.RiskLevel riskLevel,
                                                                 LocalDateTime startTime,
                                                                 LocalDateTime endTime);

    /**
     * 根据交易ID查询
     */
    RiskAssessment findByTransactionId(String transactionId);

    /**
     * 根据用户ID和时间范围查询
     */
    List<RiskAssessment> findByUserIdAndTimeRange(Long userId, LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 根据状态查询
     */
    List<RiskAssessment> findByStatus(RiskAssessment.AssessmentStatus status);

    /**
     * 根据风险等级查询
     */
    List<RiskAssessment> findByRiskLevel(RiskAssessment.RiskLevel riskLevel);

    /**
     * 统计指定时间范围内的评估数量
     */
    @Query(value = "{ 'createdAt' : { $gte : ?0, $lte : ?1 } }", count = true)
    Long countByTimeRange(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 查找高风险评估
     */
    @Query("{ $and: [ { 'riskLevel' : 'HIGH' }, { 'createdAt' : { $gte : ?0, $lte : ?1 } } ] }")
    List<RiskAssessment> findHighRiskAssessments(LocalDateTime startTime, LocalDateTime endTime);

    /**
     * 根据决策类型查询
     */
    List<RiskAssessment> findByDecision(RiskAssessment.RiskDecision decision);

    /**
     * 根据风险类型查询
     */
    List<RiskAssessment> findByRiskType(RiskAssessment.RiskType riskType);
}