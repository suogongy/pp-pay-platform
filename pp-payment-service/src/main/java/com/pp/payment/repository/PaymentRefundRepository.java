package com.pp.payment.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pp.payment.domain.PaymentRefund;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 支付退款仓储接口
 *
 * @author PP Team
 * @version 1.0.0
 */
@Mapper
public interface PaymentRefundRepository extends BaseMapper<PaymentRefund> {

    /**
     * 根据原交易ID查询退款列表
     */
    @Select("SELECT * FROM payment_refund WHERE original_transaction_id = #{originalTransactionId} ORDER BY created_at DESC")
    List<PaymentRefund> findByOriginalTransactionId(@Param("originalTransactionId") String originalTransactionId);

    /**
     * 根据商户ID查询退款列表
     */
    @Select("SELECT * FROM payment_refund WHERE merchant_id = #{merchantId} ORDER BY created_at DESC LIMIT #{limit}")
    List<PaymentRefund> findByMerchantId(@Param("merchantId") Long merchantId,
                                        @Param("limit") int limit);

    /**
     * 根据渠道退款ID查询
     */
    @Select("SELECT * FROM payment_refund WHERE channel_refund_id = #{channelRefundId}")
    PaymentRefund findByChannelRefundId(@Param("channelRefundId") String channelRefundId);

    /**
     * 根据状态查询退款
     */
    @Select("SELECT * FROM payment_refund WHERE status = #{status} ORDER BY created_at DESC LIMIT #{limit}")
    List<PaymentRefund> findByStatus(@Param("status") PaymentRefund.RefundStatus status,
                                   @Param("limit") int limit);

    /**
     * 统计商户退款金额
     */
    @Select("SELECT COALESCE(SUM(refund_amount), 0) FROM payment_refund " +
            "WHERE merchant_id = #{merchantId} AND status = 'SUCCESS'")
    java.math.BigDecimal sumSuccessfulRefundAmount(@Param("merchantId") Long merchantId);
}