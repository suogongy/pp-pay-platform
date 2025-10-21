package com.pp.payment.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pp.payment.domain.PaymentTransaction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 支付交易聚合根仓储接口
 *
 * @author PP Team
 * @version 1.0.0
 */
@Mapper
public interface PaymentTransactionRepository extends BaseMapper<PaymentTransaction> {

    /**
     * 根据商户ID和状态查询交易列表
     */
    @Select("SELECT * FROM payment_transaction WHERE merchant_id = #{merchantId} AND status = #{status} " +
            "ORDER BY created_at DESC LIMIT #{limit}")
    List<PaymentTransaction> findByMerchantIdAndStatus(@Param("merchantId") Long merchantId,
                                                      @Param("status") PaymentTransaction.PaymentStatus status,
                                                      @Param("limit") int limit);

    /**
     * 根据订单ID查询交易
     */
    @Select("SELECT * FROM payment_transaction WHERE order_id = #{orderId}")
    PaymentTransaction findByOrderId(@Param("orderId") String orderId);

    /**
     * 根据渠道交易ID查询
     */
    @Select("SELECT * FROM payment_transaction WHERE channel_transaction_id = #{channelTransactionId}")
    PaymentTransaction findByChannelTransactionId(@Param("channelTransactionId") String channelTransactionId);

    /**
     * 查询过期的待处理交易
     */
    @Select("SELECT * FROM payment_transaction WHERE status = 'PENDING' AND expired_at < #{now}")
    List<PaymentTransaction> findExpiredPendingTransactions(@Param("now") LocalDateTime now);

    /**
     * 更新交易状态
     */
    @Update("UPDATE payment_transaction SET status = #{status}, updated_at = NOW() " +
            "WHERE transaction_id = #{transactionId}")
    int updateStatus(@Param("transactionId") String transactionId,
                    @Param("status") PaymentTransaction.PaymentStatus status);

    /**
     * 更新渠道交易信息
     */
    @Update("UPDATE payment_transaction SET channel_transaction_id = #{channelTransactionId}, " +
            "channel_order_id = #{channelOrderId}, actual_amount = #{actualAmount}, " +
            "fee_amount = #{feeAmount}, updated_at = NOW() " +
            "WHERE transaction_id = #{transactionId}")
    int updateChannelInfo(@Param("transactionId") String transactionId,
                         @Param("channelTransactionId") String channelTransactionId,
                         @Param("channelOrderId") String channelOrderId,
                         @Param("actualAmount") java.math.BigDecimal actualAmount,
                         @Param("feeAmount") java.math.BigDecimal feeAmount);

    /**
     * 统计商户交易数量和金额
     */
    @Select("SELECT COUNT(*), COALESCE(SUM(amount), 0) FROM payment_transaction " +
            "WHERE merchant_id = #{merchantId} AND status = #{status} " +
            "AND created_at >= #{startTime} AND created_at < #{endTime}")
    java.util.Map<String, Object> countAndSumByMerchantAndTime(@Param("merchantId") Long merchantId,
                                                              @Param("status") PaymentTransaction.PaymentStatus status,
                                                              @Param("startTime") LocalDateTime startTime,
                                                              @Param("endTime") LocalDateTime endTime);
}