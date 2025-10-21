package com.pp.order.repository;

import com.pp.order.domain.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 订单仓库接口
 *
 * @author PP Team
 * @version 1.0.0
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, String> {

    /**
     * 根据商户ID查找订单
     */
    Page<Order> findByMerchantId(Long merchantId, Pageable pageable);

    /**
     * 根据用户ID查找订单
     */
    Page<Order> findByUserId(String userId, Pageable pageable);

    /**
     * 根据订单状态查找订单
     */
    Page<Order> findByStatus(Order.OrderStatus status, Pageable pageable);

    /**
     * 根据商户ID和订单状态查找订单
     */
    Page<Order> findByMerchantIdAndStatus(Long merchantId, Order.OrderStatus status, Pageable pageable);

    /**
     * 根据用户ID和订单状态查找订单
     */
    Page<Order> findByUserIdAndStatus(String userId, Order.OrderStatus status, Pageable pageable);

    /**
     * 根据商户订单号查找订单
     */
    Optional<Order> findByMerchantIdAndMerchantOrderId(Long merchantId, String merchantOrderId);

    /**
     * 根据支付交易ID查找订单
     */
    Optional<Order> findByPaymentTransactionId(String paymentTransactionId);

    /**
     * 查找指定时间范围内的订单
     */
    @Query("SELECT o FROM Order o WHERE o.createdAt BETWEEN :startTime AND :endTime")
    Page<Order> findByCreatedAtBetween(@Param("startTime") LocalDateTime startTime,
                                        @Param("endTime") LocalDateTime endTime,
                                        Pageable pageable);

    /**
     * 查找指定时间范围内商户的订单
     */
    @Query("SELECT o FROM Order o WHERE o.merchantId = :merchantId AND o.createdAt BETWEEN :startTime AND :endTime")
    Page<Order> findByMerchantIdAndCreatedAtBetween(@Param("merchantId") Long merchantId,
                                                    @Param("startTime") LocalDateTime startTime,
                                                    @Param("endTime") LocalDateTime endTime,
                                                    Pageable pageable);

    /**
     * 查找指定时间范围内用户的订单
     */
    @Query("SELECT o FROM Order o WHERE o.userId = :userId AND o.createdAt BETWEEN :startTime AND :endTime")
    Page<Order> findByUserIdAndCreatedAtBetween(@Param("userId") String userId,
                                              @Param("startTime") LocalDateTime startTime,
                                              @Param("endTime") LocalDateTime endTime,
                                              Pageable pageable);

    /**
     * 查找过期的订单
     */
    @Query("SELECT o FROM Order o WHERE o.expiredAt < :now AND o.status IN :statuses")
    List<Order> findExpiredOrders(@Param("now") LocalDateTime now,
                                  @Param("statuses") List<Order.OrderStatus> statuses);

    /**
     * 查找待支付且即将过期的订单
     */
    @Query("SELECT o FROM Order o WHERE o.expiredAt BETWEEN :startTime AND :endTime AND o.status = :status")
    List<Order> findOrdersExpiringSoon(@Param("startTime") LocalDateTime startTime,
                                      @Param("endTime") LocalDateTime endTime,
                                      @Param("status") Order.OrderStatus status);

    /**
     * 统计商户订单数量
     */
    @Query("SELECT COUNT(o) FROM Order o WHERE o.merchantId = :merchantId")
    long countByMerchantId(@Param("merchantId") Long merchantId);

    /**
     * 统计商户各状态订单数量
     */
    @Query("SELECT o.status, COUNT(o) FROM Order o WHERE o.merchantId = :merchantId GROUP BY o.status")
    List<Object[]> countByMerchantIdGroupByStatus(@Param("merchantId") Long merchantId);

    /**
     * 统计用户订单数量
     */
    @Query("SELECT COUNT(o) FROM Order o WHERE o.userId = :userId")
    long countByUserId(@Param("userId") String userId);

    /**
     * 统计用户各状态订单数量
     */
    @Query("SELECT o.status, COUNT(o) FROM Order o WHERE o.userId = :userId GROUP BY o.status")
    List<Object[]> countByUserIdGroupByStatus(@Param("userId") String userId);

    /**
     * 计算商户总交易金额
     */
    @Query("SELECT COALESCE(SUM(o.orderAmount), 0) FROM Order o WHERE o.merchantId = :merchantId AND o.status = :status")
    BigDecimal sumOrderAmountByMerchantIdAndStatus(@Param("merchantId") Long merchantId,
                                                   @Param("status") Order.OrderStatus status);

    /**
     * 计算用户总交易金额
     */
    @Query("SELECT COALESCE(SUM(o.orderAmount), 0) FROM Order o WHERE o.userId = :userId AND o.status = :status")
    BigDecimal sumOrderAmountByUserIdAndStatus(@Param("userId") String userId,
                                             @Param("status") Order.OrderStatus status);

    /**
     * 计算指定时间范围内的交易金额
     */
    @Query("SELECT COALESCE(SUM(o.orderAmount), 0) FROM Order o WHERE o.createdAt BETWEEN :startTime AND :endTime AND o.status = :status")
    BigDecimal sumOrderAmountByCreatedAtBetweenAndStatus(@Param("startTime") LocalDateTime startTime,
                                                         @Param("endTime") LocalDateTime endTime,
                                                         @Param("status") Order.OrderStatus status);

    /**
     * 查找大额订单
     */
    @Query("SELECT o FROM Order o WHERE o.orderAmount >= :minAmount ORDER BY o.orderAmount DESC")
    Page<Order> findLargeOrders(@Param("minAmount") BigDecimal minAmount, Pageable pageable);

    /**
     * 查找商户大额订单
     */
    @Query("SELECT o FROM Order o WHERE o.merchantId = :merchantId AND o.orderAmount >= :minAmount ORDER BY o.orderAmount DESC")
    Page<Order> findLargeOrdersByMerchantId(@Param("merchantId") Long merchantId,
                                           @Param("minAmount") BigDecimal minAmount,
                                           Pageable pageable);

    /**
     * 根据订单标题模糊查询
     */
    @Query("SELECT o FROM Order o WHERE o.subject LIKE %:keyword% OR o.description LIKE %:keyword%")
    Page<Order> findBySubjectOrDescriptionContaining(@Param("keyword") String keyword, Pageable pageable);

    /**
     * 根据商户ID和订单标题模糊查询
     */
    @Query("SELECT o FROM Order o WHERE o.merchantId = :merchantId AND (o.subject LIKE %:keyword% OR o.description LIKE %:keyword%)")
    Page<Order> findByMerchantIdAndSubjectOrDescriptionContaining(@Param("merchantId") Long merchantId,
                                                                  @Param("keyword") String keyword,
                                                                  Pageable pageable);

    /**
     * 查找最近创建的订单
     */
    @Query("SELECT o FROM Order o ORDER BY o.createdAt DESC")
    Page<Order> findRecentOrders(Pageable pageable);

    /**
     * 查找商户最近创建的订单
     */
    @Query("SELECT o FROM Order o WHERE o.merchantId = :merchantId ORDER BY o.createdAt DESC")
    Page<Order> findRecentOrdersByMerchantId(@Param("merchantId") Long merchantId, Pageable pageable);

    /**
     * 查找用户最近创建的订单
     */
    @Query("SELECT o FROM Order o WHERE o.userId = :userId ORDER BY o.createdAt DESC")
    Page<Order> findRecentOrdersByUserId(@Param("userId") String userId, Pageable pageable);

    /**
     * 批量更新过期订单状态
     */
    @Query("UPDATE Order o SET o.status = :newStatus WHERE o.expiredAt < :now AND o.status = :oldStatus")
    int updateExpiredOrdersStatus(@Param("now") LocalDateTime now,
                                  @Param("oldStatus") Order.OrderStatus oldStatus,
                                  @Param("newStatus") Order.OrderStatus newStatus);

    /**
     * 查找需要同步状态的订单
     */
    @Query("SELECT o FROM Order o WHERE o.status IN :statuses AND o.updatedAt < :threshold")
    List<Order> findOrdersToSyncStatus(@Param("statuses") List<Order.OrderStatus> statuses,
                                       @Param("threshold") LocalDateTime threshold);

    /**
     * 检查商户订单号是否已存在
     */
    boolean existsByMerchantIdAndMerchantOrderId(Long merchantId, String merchantOrderId);

    /**
     * 检查支付交易ID是否已关联订单
     */
    boolean existsByPaymentTransactionId(String paymentTransactionId);

    /**
     * 按商户ID和时间范围统计订单金额
     */
    @Query("SELECT COALESCE(SUM(o.orderAmount), 0) FROM Order o WHERE o.merchantId = :merchantId AND o.createdAt BETWEEN :startTime AND :endTime")
    BigDecimal sumOrderAmountByMerchantIdAndTimeRange(@Param("merchantId") Long merchantId,
                                                         @Param("startTime") LocalDateTime startTime,
                                                         @Param("endTime") LocalDateTime endTime);

    /**
     * 按用户ID和时间范围统计订单金额
     */
    @Query("SELECT COALESCE(SUM(o.orderAmount), 0) FROM Order o WHERE o.userId = :userId AND o.createdAt BETWEEN :startTime AND :endTime")
    BigDecimal sumOrderAmountByUserIdAndTimeRange(@Param("userId") String userId,
                                                      @Param("startTime") LocalDateTime startTime,
                                                      @Param("endTime") LocalDateTime endTime);
}