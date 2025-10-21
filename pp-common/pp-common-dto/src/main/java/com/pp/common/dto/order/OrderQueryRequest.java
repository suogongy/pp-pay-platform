package com.pp.common.dto.order;

import lombok.Data;

import javax.validation.constraints.Min;
import java.time.LocalDateTime;

/**
 * 订单查询请求DTO
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
public class OrderQueryRequest {

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 商户订单号
     */
    private String merchantOrderId;

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 订单状态
     */
    private String status;

    /**
     * 支付交易ID
     */
    private String paymentTransactionId;

    /**
     * 最小订单金额
     */
    private java.math.BigDecimal minAmount;

    /**
     * 最大订单金额
     */
    private java.math.BigDecimal maxAmount;

    /**
     * 币种
     */
    private String currency;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 关键词搜索（标题、描述）
     */
    private String keyword;

    /**
     * 排序字段
     */
    private String sortBy = "createdAt";

    /**
     * 排序方向（ASC/DESC）
     */
    private String sortDirection = "DESC";

    /**
     * 页码
     */
    @Min(value = 0, message = "页码不能小于0")
    private Integer page = 0;

    /**
     * 每页大小
     */
    @Min(value = 1, message = "每页大小不能小于1")
    @Min(value = 100, message = "每页大小不能超过100")
    private Integer size = 20;
}