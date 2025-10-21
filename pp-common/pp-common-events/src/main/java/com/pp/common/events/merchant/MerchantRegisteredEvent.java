package com.pp.common.events.merchant;

import com.pp.common.events.DomainEvent;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 商户注册事件
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MerchantRegisteredEvent extends DomainEvent {

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 商户编号
     */
    private String merchantNo;

    /**
     * 商户名称
     */
    private String merchantName;

    /**
     * 联系人
     */
    private String contactPerson;

    /**
     * 联系邮箱
     */
    private String contactEmail;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 事件发生时间
     */
    private LocalDateTime occurredOn;

    public MerchantRegisteredEvent(Long merchantId) {
        this.merchantId = merchantId;
        this.occurredOn = LocalDateTime.now();
    }
}