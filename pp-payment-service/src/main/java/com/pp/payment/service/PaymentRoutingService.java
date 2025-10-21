package com.pp.payment.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 支付路由服务接口
 *
 * 负责根据业务规则选择最优的支付渠道和路由策略
 *
 * @author PP Team
 * @version 1.0.0
 */
public interface PaymentRoutingService {

    /**
     * 路由支付请求到最佳渠道
     *
     * @param merchantId 商户ID
     * @param paymentMethod 支付方式
     * @param amount 支付金额
     * @param currency 货币类型
     * @param customerId 客户ID
     * @param clientIp 客户端IP
     * @return 路由结果
     */
    PaymentRoutingResult routePayment(Long merchantId, String paymentMethod,
                                     BigDecimal amount, String currency,
                                     String customerId, String clientIp);

    /**
     * 获取可用的支付渠道列表
     *
     * @param merchantId 商户ID
     * @param paymentMethod 支付方式
     * @param amount 支付金额
     * @return 可用渠道列表
     */
    List<PaymentChannel> getAvailableChannels(Long merchantId, String paymentMethod, BigDecimal amount);

    /**
     * 验证渠道可用性
     *
     * @param channelId 渠道ID
     * @param merchantId 商户ID
     * @param paymentMethod 支付方式
     * @param amount 支付金额
     * @return 验证结果
     */
    ChannelAvailabilityResult validateChannelAvailability(String channelId, Long merchantId,
                                                          String paymentMethod, BigDecimal amount);

    /**
     * 获取渠道配置信息
     *
     * @param channelId 渠道ID
     * @return 渠道配置
     */
    PaymentChannelConfig getChannelConfig(String channelId);

    /**
     * 更新渠道状态
     *
     * @param channelId 渠道ID
     * @param status 渠道状态
     * @param metadata 元数据
     */
    void updateChannelStatus(String channelId, ChannelStatus status, Map<String, Object> metadata);

    /**
     * 获取商户支付渠道偏好设置
     *
     * @param merchantId 商户ID
     * @return 渠道偏好设置
     */
    MerchantChannelPreference getMerchantChannelPreference(Long merchantId);

    /**
     * 设置商户支付渠道偏好
     *
     * @param merchantId 商户ID
     * @param preference 渠道偏好设置
     */
    void setMerchantChannelPreference(Long merchantId, MerchantChannelPreference preference);

    /**
     * 执行渠道健康检查
     *
     * @param channelId 渠道ID
     * @return 健康检查结果
     */
    ChannelHealthCheckResult performChannelHealthCheck(String channelId);

    /**
     * 获取渠道性能统计
     *
     * @param channelId 渠道ID
     * @param timeRangeMinutes 时间范围（分钟）
     * @return 性能统计
     */
    ChannelPerformanceStats getChannelPerformanceStats(String channelId, int timeRangeMinutes);

    /**
     * 渠道状态枚举
     */
    enum ChannelStatus {
        ACTIVE,     // 激活
        INACTIVE,   // 未激活
        MAINTENANCE,// 维护中
        SUSPENDED,  // 暂停
        ERROR       // 错误
    }

    /**
     * 支付渠道信息
     */
    class PaymentChannel {
        private String channelId;
        private String channelName;
        private String channelType;
        private ChannelStatus status;
        private BigDecimal minAmount;
        private BigDecimal maxAmount;
        private BigDecimal successRate;
        private Long averageResponseTimeMs;
        private Map<String, Object> metadata;

        // Getters and setters
        public String getChannelId() { return channelId; }
        public void setChannelId(String channelId) { this.channelId = channelId; }
        public String getChannelName() { return channelName; }
        public void setChannelName(String channelName) { this.channelName = channelName; }
        public String getChannelType() { return channelType; }
        public void setChannelType(String channelType) { this.channelType = channelType; }
        public ChannelStatus getStatus() { return status; }
        public void setStatus(ChannelStatus status) { this.status = status; }
        public BigDecimal getMinAmount() { return minAmount; }
        public void setMinAmount(BigDecimal minAmount) { this.minAmount = minAmount; }
        public BigDecimal getMaxAmount() { return maxAmount; }
        public void setMaxAmount(BigDecimal maxAmount) { this.maxAmount = maxAmount; }
        public BigDecimal getSuccessRate() { return successRate; }
        public void setSuccessRate(BigDecimal successRate) { this.successRate = successRate; }
        public Long getAverageResponseTimeMs() { return averageResponseTimeMs; }
        public void setAverageResponseTimeMs(Long averageResponseTimeMs) { this.averageResponseTimeMs = averageResponseTimeMs; }
        public Map<String, Object> getMetadata() { return metadata; }
        public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
    }

    /**
     * 支付路由结果
     */
    class PaymentRoutingResult {
        private String selectedChannelId;
        private String selectedChannelName;
        private String routingReason;
        private BigDecimal routingScore;
        private Map<String, Object> routingMetadata;
        private List<String> alternativeChannels;

        // Getters and setters
        public String getSelectedChannelId() { return selectedChannelId; }
        public void setSelectedChannelId(String selectedChannelId) { this.selectedChannelId = selectedChannelId; }
        public String getSelectedChannelName() { return selectedChannelName; }
        public void setSelectedChannelName(String selectedChannelName) { this.selectedChannelName = selectedChannelName; }
        public String getRoutingReason() { return routingReason; }
        public void setRoutingReason(String routingReason) { this.routingReason = routingReason; }
        public BigDecimal getRoutingScore() { return routingScore; }
        public void setRoutingScore(BigDecimal routingScore) { this.routingScore = routingScore; }
        public Map<String, Object> getRoutingMetadata() { return routingMetadata; }
        public void setRoutingMetadata(Map<String, Object> routingMetadata) { this.routingMetadata = routingMetadata; }
        public List<String> getAlternativeChannels() { return alternativeChannels; }
        public void setAlternativeChannels(List<String> alternativeChannels) { this.alternativeChannels = alternativeChannels; }
    }

    /**
     * 渠道可用性结果
     */
    class ChannelAvailabilityResult {
        private boolean available;
        private String reason;
        private Map<String, Object> details;

        // Getters and setters
        public boolean isAvailable() { return available; }
        public void setAvailable(boolean available) { this.available = available; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public Map<String, Object> getDetails() { return details; }
        public void setDetails(Map<String, Object> details) { this.details = details; }
    }

    /**
     * 支付渠道配置
     */
    class PaymentChannelConfig {
        private String channelId;
        private String channelName;
        private Map<String, Object> channelParameters;
        private Map<String, String> supportedMethods;
        private Map<String, Object> routingRules;
        private boolean enabled;

        // Getters and setters
        public String getChannelId() { return channelId; }
        public void setChannelId(String channelId) { this.channelId = channelId; }
        public String getChannelName() { return channelName; }
        public void setChannelName(String channelName) { this.channelName = channelName; }
        public Map<String, Object> getChannelParameters() { return channelParameters; }
        public void setChannelParameters(Map<String, Object> channelParameters) { this.channelParameters = channelParameters; }
        public Map<String, String> getSupportedMethods() { return supportedMethods; }
        public void setSupportedMethods(Map<String, String> supportedMethods) { this.supportedMethods = supportedMethods; }
        public Map<String, Object> getRoutingRules() { return routingRules; }
        public void setRoutingRules(Map<String, Object> routingRules) { this.routingRules = routingRules; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    /**
     * 商户渠道偏好设置
     */
    class MerchantChannelPreference {
        private Long merchantId;
        private Map<String, Integer> channelPriorities;
        private Map<String, Object> routingRules;
        private boolean enableFailover;
        private List<String> preferredChannels;

        // Getters and setters
        public Long getMerchantId() { return merchantId; }
        public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }
        public Map<String, Integer> getChannelPriorities() { return channelPriorities; }
        public void setChannelPriorities(Map<String, Integer> channelPriorities) { this.channelPriorities = channelPriorities; }
        public Map<String, Object> getRoutingRules() { return routingRules; }
        public void setRoutingRules(Map<String, Object> routingRules) { this.routingRules = routingRules; }
        public boolean isEnableFailover() { return enableFailover; }
        public void setEnableFailover(boolean enableFailover) { this.enableFailover = enableFailover; }
        public List<String> getPreferredChannels() { return preferredChannels; }
        public void setPreferredChannels(List<String> preferredChannels) { this.preferredChannels = preferredChannels; }
    }

    /**
     * 渠道健康检查结果
     */
    class ChannelHealthCheckResult {
        private String channelId;
        private boolean healthy;
        private String status;
        private Long responseTimeMs;
        private String errorMessage;
        private java.time.LocalDateTime checkTime;

        // Getters and setters
        public String getChannelId() { return channelId; }
        public void setChannelId(String channelId) { this.channelId = channelId; }
        public boolean isHealthy() { return healthy; }
        public void setHealthy(boolean healthy) { this.healthy = healthy; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Long getResponseTimeMs() { return responseTimeMs; }
        public void setResponseTimeMs(Long responseTimeMs) { this.responseTimeMs = responseTimeMs; }
        public String getErrorMessage() { return errorMessage; }
        public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
        public java.time.LocalDateTime getCheckTime() { return checkTime; }
        public void setCheckTime(java.time.LocalDateTime checkTime) { this.checkTime = checkTime; }
    }

    /**
     * 渠道性能统计
     */
    class ChannelPerformanceStats {
        private String channelId;
        private Long totalTransactions;
        private Long successfulTransactions;
        private BigDecimal successRate;
        private Long averageResponseTimeMs;
        private BigDecimal totalAmount;
        private Long maxResponseTimeMs;
        private Long minResponseTimeMs;
        private java.time.LocalDateTime startTime;
        private java.time.LocalDateTime endTime;

        // Getters and setters
        public String getChannelId() { return channelId; }
        public void setChannelId(String channelId) { this.channelId = channelId; }
        public Long getTotalTransactions() { return totalTransactions; }
        public void setTotalTransactions(Long totalTransactions) { this.totalTransactions = totalTransactions; }
        public Long getSuccessfulTransactions() { return successfulTransactions; }
        public void setSuccessfulTransactions(Long successfulTransactions) { this.successfulTransactions = successfulTransactions; }
        public BigDecimal getSuccessRate() { return successRate; }
        public void setSuccessRate(BigDecimal successRate) { this.successRate = successRate; }
        public Long getAverageResponseTimeMs() { return averageResponseTimeMs; }
        public void setAverageResponseTimeMs(Long averageResponseTimeMs) { this.averageResponseTimeMs = averageResponseTimeMs; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
        public Long getMaxResponseTimeMs() { return maxResponseTimeMs; }
        public void setMaxResponseTimeMs(Long maxResponseTimeMs) { this.maxResponseTimeMs = maxResponseTimeMs; }
        public Long getMinResponseTimeMs() { return minResponseTimeMs; }
        public void setMinResponseTimeMs(Long minResponseTimeMs) { this.minResponseTimeMs = minResponseTimeMs; }
        public java.time.LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(java.time.LocalDateTime startTime) { this.startTime = startTime; }
        public java.time.LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(java.time.LocalDateTime endTime) { this.endTime = endTime; }
    }
}