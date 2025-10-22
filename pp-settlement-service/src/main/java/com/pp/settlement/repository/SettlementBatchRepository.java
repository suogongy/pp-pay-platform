package com.pp.settlement.repository;

import com.pp.settlement.domain.SettlementBatch;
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
 * 结算批次数据访问接口
 *
 * @author PP Team
 * @version 1.0.0
 */
@Repository
public interface SettlementBatchRepository extends JpaRepository<SettlementBatch, String> {

    /**
     * 根据商户ID查询结算批次
     *
     * @param merchantId 商户ID
     * @param pageable 分页参数
     * @return 结算批次列表
     */
    Page<SettlementBatch> findByMerchantId(Long merchantId, Pageable pageable);

    /**
     * 根据状态查询结算批次
     *
     * @param status 状态
     * @param pageable 分页参数
     * @return 结算批次列表
     */
    Page<SettlementBatch> findByStatus(SettlementBatch.BatchStatus status, Pageable pageable);

    /**
     * 根据商户ID和状态查询结算批次
     *
     * @param merchantId 商户ID
     * @param status 状态
     * @param pageable 分页参数
     * @return 结算批次列表
     */
    Page<SettlementBatch> findByMerchantIdAndStatus(Long merchantId,
                                                   SettlementBatch.BatchStatus status,
                                                   Pageable pageable);

    /**
     * 根据结算日期查询结算批次
     *
     * @param settlementDate 结算日期
     * @param pageable 分页参数
     * @return 结算批次列表
     */
    Page<SettlementBatch> findBySettlementDate(LocalDateTime settlementDate, Pageable pageable);

    /**
     * 根据结算日期范围查询结算批次
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param pageable 分页参数
     * @return 结算批次列表
     */
    Page<SettlementBatch> findBySettlementDateBetween(LocalDateTime startDate,
                                                     LocalDateTime endDate,
                                                     Pageable pageable);

    /**
     * 根据商户ID和结算日期范围查询结算批次
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param pageable 分页参数
     * @return 结算批次列表
     */
    Page<SettlementBatch> findByMerchantIdAndSettlementDateBetween(Long merchantId,
                                                                   LocalDateTime startDate,
                                                                   LocalDateTime endDate,
                                                                   Pageable pageable);

    /**
     * 根据结算类型查询结算批次
     *
     * @param settlementType 结算类型
     * @param pageable 分页参数
     * @return 结算批次列表
     */
    Page<SettlementBatch> findBySettlementType(SettlementBatch.SettlementType settlementType,
                                              Pageable pageable);

    /**
     * 查询指定时间范围内的结算批次统计
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 统计结果
     */
    @Query("SELECT new com.pp.settlement.repository.dto.SettlementStatisticsDTO(" +
           "COUNT(s), " +
           "COALESCE(SUM(s.totalAmount), 0), " +
           "COALESCE(SUM(s.settlementAmount), 0), " +
           "COALESCE(SUM(s.totalFee), 0), " +
           "COALESCE(SUM(s.totalTransactionCount), 0), " +
           "COALESCE(SUM(s.successTransactionCount), 0)) " +
           "FROM SettlementBatch s " +
           "WHERE s.merchantId = :merchantId " +
           "AND s.settlementDate BETWEEN :startDate AND :endDate " +
           "AND s.status = 'COMPLETED'")
    Optional<SettlementStatisticsDTO> getSettlementStatistics(@Param("merchantId") Long merchantId,
                                                               @Param("startDate") LocalDateTime startDate,
                                                               @Param("endDate") LocalDateTime endDate);

    /**
     * 查询失败的结算批次
     *
     * @param hours 小时数（查询多少小时内失败的批次）
     * @param limit 限制数量
     * @return 失败的结算批次列表
     */
    @Query("SELECT s FROM SettlementBatch s " +
           "WHERE s.status = 'FAILED' " +
           "AND s.processEndTime >= :since " +
           "ORDER BY s.processEndTime DESC")
    List<SettlementBatch> findFailedSettlements(@Param("since") LocalDateTime since,
                                               Pageable pageable);

    /**
     * 查询待处理的结算批次
     *
     * @param limit 限制数量
     * @return 待处理的结算批次列表
     */
    @Query("SELECT s FROM SettlementBatch s " +
           "WHERE s.status = 'PENDING' " +
           "ORDER BY s.createdAt ASC")
    List<SettlementBatch> findPendingSettlements(Pageable pageable);

    /**
     * 查询处理中的结算批次
     *
     * @param limit 限制数量
     * @return 处理中的结算批次列表
     */
    @Query("SELECT s FROM SettlementBatch s " +
           "WHERE s.status = 'PROCESSING' " +
           "ORDER BY s.processStartTime ASC")
    List<SettlementBatch> findProcessingSettlements(Pageable pageable);

    /**
     * 根据操作员查询结算批次
     *
     * @param operator 操作员
     * @param pageable 分页参数
     * @return 结算批次列表
     */
    Page<SettlementBatch> findByOperator(String operator, Pageable pageable);

    /**
     * 查询指定商户的最新结算批次
     *
     * @param merchantId 商户ID
     * @param limit 限制数量
     * @return 最新结算批次列表
     */
    @Query("SELECT s FROM SettlementBatch s " +
           "WHERE s.merchantId = :merchantId " +
           "ORDER BY s.settlementDate DESC")
    List<SettlementBatch> findLatestSettlementsByMerchant(@Param("merchantId") Long merchantId,
                                                          Pageable pageable);

    /**
     * 检查是否存在指定日期的结算批次
     *
     * @param merchantId 商户ID
     * @param settlementDate 结算日期
     * @param settlementType 结算类型
     * @return 是否存在
     */
    boolean existsByMerchantIdAndSettlementDateAndSettlementType(Long merchantId,
                                                                 LocalDateTime settlementDate,
                                                                 SettlementBatch.SettlementType settlementType);

    /**
     * 查询结算批次数量统计
     *
     * @param merchantId 商户ID（可选）
     * @param startDate 开始日期（可选）
     * @param endDate 结束日期（可选）
     * @return 状态统计
     */
    @Query("SELECT s.status, COUNT(s) " +
           "FROM SettlementBatch s " +
           "WHERE (:merchantId IS NULL OR s.merchantId = :merchantId) " +
           "AND (:startDate IS NULL OR s.settlementDate >= :startDate) " +
           "AND (:endDate IS NULL OR s.settlementDate <= :endDate) " +
           "GROUP BY s.status")
    List<Object[]> getSettlementStatusCount(@Param("merchantId") Long merchantId,
                                            @Param("startDate") LocalDateTime startDate,
                                            @Param("endDate") LocalDateTime endDate);

    /**
     * 查询平均处理时长
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 平均处理时长（毫秒）
     */
    @Query("SELECT AVG(s.processingDuration) " +
           "FROM SettlementBatch s " +
           "WHERE s.status IN ('COMPLETED', 'FAILED') " +
           "AND s.processingDuration IS NOT NULL " +
           "AND s.processEndTime BETWEEN :startDate AND :endDate")
    Long getAverageProcessingDuration(@Param("startDate") LocalDateTime startDate,
                                     @Param("endDate") LocalDateTime endDate);

    /**
     * 查询结算趋势数据
     *
     * @param merchantId 商户ID（可选）
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 每日结算数据
     */
    @Query("SELECT DATE(s.settlementDate), " +
           "COUNT(s), " +
           "COALESCE(SUM(s.totalAmount), 0), " +
           "COALESCE(SUM(s.settlementAmount), 0) " +
           "FROM SettlementBatch s " +
           "WHERE (:merchantId IS NULL OR s.merchantId = :merchantId) " +
           "AND s.settlementDate BETWEEN :startDate AND :endDate " +
           "AND s.status = 'COMPLETED' " +
           "GROUP BY DATE(s.settlementDate) " +
           "ORDER BY DATE(s.settlementDate)")
    List<Object[]> getSettlementTrendData(@Param("merchantId") Long merchantId,
                                         @Param("startDate") LocalDateTime startDate,
                                         @Param("endDate") LocalDateTime endDate);

    /**
     * 根据批次ID列表查询结算批次
     *
     * @param batchIds 批次ID列表
     * @return 结算批次列表
     */
    List<SettlementBatch> findByBatchIdIn(List<String> batchIds);

    /**
     * 查询需要重新处理的失败批次
     *
     * @param hours 小时数（查询多少小时内失败的批次）
     * @param limit 限制数量
     * @return 需要重新处理的批次列表
     */
    @Query("SELECT s FROM SettlementBatch s " +
           "WHERE s.status = 'FAILED' " +
           "AND s.processEndTime >= :since " +
           "AND s.errorMessage IS NOT NULL " +
           "ORDER BY s.processEndTime DESC")
    List<SettlementBatch> findFailedBatchesForRetry(@Param("since") LocalDateTime since,
                                                   Pageable pageable);
}