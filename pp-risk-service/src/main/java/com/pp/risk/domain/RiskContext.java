package com.pp.risk.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 风险上下文
 *
 * @author PP Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskContext {

    /**
     * 商户ID
     */
    private Long merchantId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 交易ID
     */
    private String transactionId;

    /**
     * 订单ID
     */
    private String orderId;

    /**
     * 交易金额
     */
    private BigDecimal transactionAmount;

    /**
     * 货币类型
     */
    private String currency;

    /**
     * 支付方式
     */
    private String paymentMethod;

    /**
     * 支付渠道
     */
    private String paymentChannel;

    /**
     * 设备ID
     */
    private String deviceId;

    /**
     * 设备类型
     */
    private String deviceType;

    /**
     * 设备信息
     */
    private Map<String, Object> deviceInfo;

    /**
     * IP地址
     */
    private String ipAddress;

    /**
     * 地理位置
     */
    private String location;

    /**
     * 地理坐标
     */
    private GeoLocation geoLocation;

    /**
     * 用户行为
     */
    private String userBehavior;

    /**
     * 交易频率
     */
    private Integer transactionFrequency;

    /**
     * 速度（Velocity指标）
     */
    private Integer velocity;

    /**
     * 黑名单类型
     */
    private String blacklistType;

    /**
     * 风险评估ID
     */
    private String assessmentId;

    /**
     * 会话ID
     */
    private String sessionId;

    /**
     * 用户代理
     */
    private String userAgent;

    /**
     * 引用页面
     */
    private String referer;

    /**
     * 请求时间
     */
    private LocalDateTime requestTime;

    /**
     * 额外属性
     */
    private Map<String, Object> attributes;

    /**
     * 地理坐标
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GeoLocation {
        private Double latitude;
        private Double longitude;
        private Integer accuracy;
    }
}