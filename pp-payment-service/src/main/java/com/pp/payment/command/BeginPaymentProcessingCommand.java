package com.pp.payment.command;

import lombok.Data;

import java.io.Serializable;

/**
 * 开始支付处理命令
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class BeginPaymentProcessingCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 交易ID
     */
    private String transactionId;
}