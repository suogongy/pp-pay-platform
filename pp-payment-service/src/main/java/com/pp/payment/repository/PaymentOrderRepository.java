package com.pp.payment.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pp.payment.domain.PaymentOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 支付订单仓储接口
 *
 * @author PP Team
 * @version 1.0.0
 */
@Mapper
public interface PaymentOrderRepository extends BaseMapper<PaymentOrder> {

    /**
     * 根据商户ID和商户订单ID查询
     */
    @Select("SELECT * FROM payment_order WHERE merchant_id = #{merchantId} AND merchant_order_id = #{merchantOrderId}")
    PaymentOrder findByMerchantIdAndMerchantOrderId(@Param("merchantId") Long merchantId,
                                                  @Param("merchantOrderId") String merchantOrderId);

    /**
     * 根据商户ID查询订单列表
     */
    @Select("SELECT * FROM payment_order WHERE merchant_id = #{merchantId} ORDER BY created_at DESC LIMIT #{limit}")
    List<PaymentOrder> findByMerchantId(@Param("merchantId") Long merchantId,
                                       @Param("limit") int limit);

    /**
     * 根据交易ID查询关联订单
     */
    @Select("SELECT * FROM payment_order WHERE payment_transaction_id = #{transactionId}")
    PaymentOrder findByTransactionId(@Param("transactionId") String transactionId);

    /**
     * 根据状态查询订单
     */
    @Select("SELECT * FROM payment_order WHERE status = #{status} ORDER BY created_at DESC LIMIT #{limit}")
    List<PaymentOrder> findByStatus(@Param("status") PaymentOrder.OrderStatus status,
                                   @Param("limit") int limit);
}