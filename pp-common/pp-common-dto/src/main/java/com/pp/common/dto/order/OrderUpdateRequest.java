package com.pp.common.dto.order;

import lombok.Data;

import javax.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * 订单更新请求DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class OrderUpdateRequest {

    /**
     * 订单标题
     */
    @Size(max = 256, message = "订单标题长度不能超过256位")
    private String subject;

    /**
     * 订单描述
     */
    @Size(max = 1024, message = "订单描述长度不能超过1024位")
    private String description;

    /**
     * 订单金额
     */
    private BigDecimal orderAmount;

    /**
     * 通知URL
     */
    @Size(max = 512, message = "通知URL长度不能超过512位")
    private String notifyUrl;

    /**
     * 返回URL
     */
    @Size(max = 512, message = "返回URL长度不能超过512位")
    private String returnUrl;

    /**
     * 扩展参数
     */
    @Size(max = 2048, message = "扩展参数长度不能超过2048位")
    private String extraParams;

    /**
     * 版本号（用于乐观锁）
     */
    private Long version;
}