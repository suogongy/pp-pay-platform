/**
 * 通知仓储接口
 */

package com.pp.notification.repository;

import com.pp.notification.domain.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 通知仓储接口
 */
@Repository
public interface NotificationRepository extends JpaRepository<Notification, String> {

    /**
     * 根据商户ID和状态查询通知
     */
    @Query("SELECT n FROM Notification n WHERE n.merchantId = :merchantId AND n.status = :status")
    Page<Notification> findByMerchantIdAndStatus(
            @Param("merchantId") Long merchantId,
            @Param("status") Notification.NotificationStatus status,
            Pageable pageable
    );

    /**
     * 根据事件ID查询通知
     */
    List<Notification> findByEventId(String eventId);

    /**
     * 根据状态查询通知（按优先级排序）
     */
    @Query("SELECT n FROM Notification n WHERE n.status = :status ORDER BY n.priority DESC, n.createdAt ASC")
    List<Notification> findByStatusOrderByPriority(@Param("status") Notification.NotificationStatus status);

    /**
     * 查询过期的通知
     */
    @Query("SELECT n FROM Notification n WHERE n.createdAt < :threshold")
    List<Notification> findExpiredNotifications(@Param("threshold") LocalDateTime threshold);

    /**
     * 根据商户ID和创建时间范围查询通知
     */
    @Query("SELECT n FROM Notification n WHERE n.merchantId = :merchantId AND n.createdAt BETWEEN :startTime AND :endTime")
    List<Notification> findByMerchantIdAndCreatedAtBetween(
            @Param("merchantId") Long merchantId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    /**
     * 根据通知类型和状态查询通知
     */
    @Query("SELECT n FROM Notification n WHERE n.notificationType = :notificationType AND n.status = :status")
    List<Notification> findByNotificationTypeAndStatus(
            @Param("notificationType") Notification.NotificationType notificationType,
            @Param("status") Notification.NotificationStatus status
    );

    /**
     * 统计商户通知数量
     */
    @Query("SELECT COUNT(n) FROM Notification n WHERE n.merchantId = :merchantId AND n.status = :status")
    long countByMerchantIdAndStatus(
            @Param("merchantId") Long merchantId,
            @Param("status") Notification.NotificationStatus status
    );
}