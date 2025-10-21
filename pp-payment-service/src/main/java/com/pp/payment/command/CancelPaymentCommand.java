package com.pp.payment.command;

import lombok.Data;

import java.io.Serializable;

/**
 * 取消支付命令
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class CancelPaymentCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 交易ID
     */
    private String transactionId;

    /**
     * 取消原因
     */
    private String reason;
}