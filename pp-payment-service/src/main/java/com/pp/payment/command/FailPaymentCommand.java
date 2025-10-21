package com.pp.payment.command;

import lombok.Data;

import java.io.Serializable;

/**
 * 支付失败命令
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class FailPaymentCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 交易ID
     */
    private String transactionId;

    /**
     * 失败原因
     */
    private String failureReason;
}