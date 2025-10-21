package com.pp.common.data.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付交易聚合根
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = false)
@TableName("payment_transaction")
public class PaymentTransaction implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "transaction_id", type = IdType.ASSIGN_ID)
    private String transactionId;

    @TableField("order_id")
    private String orderId;

    @TableField("merchant_id")
    private Long merchantId;

    @TableField("customer_id")
    private String customerId;

    @TableField("amount")
    private BigDecimal amount;

    @TableField("currency")
    private String currency;

    @TableField("actual_amount")
    private BigDecimal actualAmount;

    @TableField("fee_amount")
    private BigDecimal feeAmount;

    @TableField("payment_method")
    private String paymentMethod;

    @TableField("channel_id")
    private String channelId;

    @TableField("channel_transaction_id")
    private String channelTransactionId;

    @TableField("channel_order_id")
    private String channelOrderId;

    @TableField("status")
    private String status;

    @TableField("sub_status")
    private String subStatus;

    @TableField("failure_reason")
    private String failureReason;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(value = "updated_at", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableField("expired_at")
    private LocalDateTime expiredAt;

    @TableField("completed_at")
    private LocalDateTime completedAt;

    @TableField("metadata")
    private String metadata;

    @TableField("client_ip")
    private String clientIp;

    @TableField("user_agent")
    private String userAgent;

    @TableField("device_info")
    private String deviceInfo;

    @TableField("risk_score")
    private Integer riskScore;

    @TableField("operator_id")
    private String operatorId;

    @TableField("remark")
    private String remark;

    @TableLogic
    @TableField("deleted")
    private Integer deleted;
}