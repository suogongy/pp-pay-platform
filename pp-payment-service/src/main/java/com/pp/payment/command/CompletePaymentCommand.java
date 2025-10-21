package com.pp.payment.command;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 完成支付命令
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class CompletePaymentCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 交易ID
     */
    private String transactionId;

    /**
     * 渠道交易ID
     */
    private String channelTransactionId;

    /**
     * 实际金额
     */
    private BigDecimal actualAmount;

    /**
     * 手续费
     */
    private BigDecimal feeAmount;
}