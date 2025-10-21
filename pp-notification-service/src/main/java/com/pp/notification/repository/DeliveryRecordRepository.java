/**
 * 投递记录仓储接口
 */

package com.pp.notification.repository;

import com.pp.notification.domain.DeliveryRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 投递记录仓储接口
 */
@Repository
public interface DeliveryRecordRepository extends JpaRepository<DeliveryRecord, String> {

    /**
     * 根据通知ID查询投递记录
     */
    List<DeliveryRecord> findByNotificationId(String notificationId);

    /**
     * 根据通知ID和投递渠道查询投递记录
     */
    @Query("SELECT dr FROM DeliveryRecord dr WHERE dr.notificationId = :notificationId AND dr.deliveryChannel = :deliveryChannel")
    DeliveryRecord findByNotificationIdAndDeliveryChannel(
            @Param("notificationId") String notificationId,
            @Param("deliveryChannel") DeliveryRecord.DeliveryChannel deliveryChannel
    );

    /**
     * 根据通知ID和状态查询投递记录
     */
    @Query("SELECT dr FROM DeliveryRecord dr WHERE dr.notificationId = :notificationId AND dr.deliveryStatus = :status")
    List<DeliveryRecord> findByNotificationIdAndStatus(
            @Param("notificationId") String notificationId,
            @Param("status") DeliveryRecord.DeliveryStatus status
    );

    /**
     * 根据投递状态查询记录
     */
    List<DeliveryRecord> findByDeliveryStatus(DeliveryRecord.DeliveryStatus status);

    /**
     * 根据投递渠道查询记录
     */
    List<DeliveryRecord> findByDeliveryChannel(DeliveryRecord.DeliveryChannel deliveryChannel);

    /**
     * 查询可以重试的投递记录
     */
    @Query("SELECT dr FROM DeliveryRecord dr WHERE dr.deliveryStatus IN ('FAILED', 'TIMEOUT') AND dr.attemptCount < dr.maxAttempts AND dr.nextRetryAt <= CURRENT_TIMESTAMP")
    List<DeliveryRecord> findRetryableRecords();

    /**
     * 查询最终失败的投递记录
     */
    @Query("SELECT dr FROM DeliveryRecord dr WHERE dr.deliveryStatus IN ('FAILED', 'TIMEOUT', 'BOUNCED', 'REJECTED') AND dr.attemptCount >= dr.maxAttempts")
    List<DeliveryRecord> findFinallyFailedRecords();

    /**
     * 根据商户ID查询投递记录
     */
    @Query("SELECT dr FROM DeliveryRecord dr JOIN Notification n ON dr.notificationId = n.notificationId WHERE n.merchantId = :merchantId")
    List<DeliveryRecord> findByMerchantId(@Param("merchantId") Long merchantId);

    /**
     * 统计投递记录数量
     */
    @Query("SELECT COUNT(dr) FROM DeliveryRecord dr WHERE dr.notificationId = :notificationId")
    long countByNotificationId(@Param("notificationId") String notificationId);

    /**
     * 根据时间范围查询投递记录
     */
    @Query("SELECT dr FROM DeliveryRecord dr WHERE dr.createdAt BETWEEN :startTime AND :endTime")
    List<DeliveryRecord> findByCreatedAtBetween(
            @Param("startTime") java.time.LocalDateTime startTime,
            @Param("endTime") java.time.LocalDateTime endTime
    );

    /**
     * 根据投递渠道和状态查询记录
     */
    @Query("SELECT dr FROM DeliveryRecord dr WHERE dr.deliveryChannel = :channel AND dr.deliveryStatus = :status")
    List<DeliveryRecord> findByDeliveryChannelAndStatus(
            @Param("channel") DeliveryRecord.DeliveryChannel channel,
            @Param("status") DeliveryRecord.DeliveryStatus status
    );
}