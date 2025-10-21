package com.pp.merchant.service;

import com.pp.order.domain.Order;
import com.pp.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * 商户订单查询服务
 * 提供商户订单查询、过滤和统计功能
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MerchantOrderQueryService {

    private final OrderRepository orderRepository;

    /**
     * 根据条件查询商户订单
     *
     * @param merchantId 商户ID
     * @param queryParam 查询参数
     * @return 订单分页结果
     */
    public Page<Order> queryOrders(Long merchantId, MerchantOrderQueryParam queryParam) {
        log.info("查询商户订单: merchantId={}, queryParams={}", merchantId, queryParam);

        // 构建时间范围
        LocalDateTime startTime = queryParam.getStartDate() != null ?
                queryParam.getStartDate().atStartOfDay() : null;
        LocalDateTime endTime = queryParam.getEndDate() != null ?
                queryParam.getEndDate().atTime(LocalTime.MAX) : null;

        // 调用订单仓库的复合查询方法
        return orderRepository.findByMerchantIdWithFilters(
                merchantId,
                queryParam.getOrderStatus(),
                queryParam.getPaymentStatus(),
                queryParam.getMinAmount(),
                queryParam.getMaxAmount(),
                queryParam.getKeyword(),
                startTime,
                endTime,
                queryParam.getPageable()
        );
    }

    /**
     * 获取商户订单统计
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 订单统计信息
     */
    public MerchantOrderStatistics getOrderStatistics(Long merchantId, LocalDate startDate, LocalDate endDate) {
        log.info("获取商户订单统计: merchantId={}, startDate={}, endDate={}", merchantId, startDate, endDate);

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        // 总订单数
        long totalOrders = orderRepository.countByMerchantIdAndCreatedAtBetween(
                merchantId, startDateTime, endDateTime);

        // 各状态订单数
        List<Object[]> statusStats = orderRepository.countByMerchantIdGroupByStatusAndCreatedAtBetween(
                merchantId, startDateTime, endDateTime);

        // 总金额
        BigDecimal totalAmount = orderRepository.sumOrderAmountByMerchantIdAndCreatedAtBetween(
                merchantId, startDateTime, endDateTime);

        // 已支付金额
        BigDecimal paidAmount = orderRepository.sumOrderAmountByMerchantIdAndStatusAndCreatedAtBetween(
                merchantId, Order.OrderStatus.PAID, startDateTime, endDateTime);

        return MerchantOrderStatistics.builder()
                .merchantId(merchantId)
                .totalOrders(totalOrders)
                .totalAmount(totalAmount != null ? totalAmount : BigDecimal.ZERO)
                .paidAmount(paidAmount != null ? paidAmount : BigDecimal.ZERO)
                .statisticsPeriod(startDate + " 至 " + endDate)
                .statusDistribution(convertStatusStatistics(statusStats))
                .build();
    }

    /**
     * 获取商户大额订单
     *
     * @param merchantId 商户ID
     * @param minAmount 最小金额阈值
     * @param limit 返回数量限制
     * @return 大额订单列表
     */
    public List<Order> getLargeOrders(Long merchantId, BigDecimal minAmount, int limit) {
        log.info("获取商户大额订单: merchantId={}, minAmount={}, limit={}", merchantId, minAmount, limit);

        Pageable pageable = Pageable.ofSize(limit);
        Page<Order> orderPage = orderRepository.findLargeOrdersByMerchantId(merchantId, minAmount, pageable);

        return orderPage.getContent();
    }

    /**
     * 获取商户异常订单
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 异常订单列表
     */
    public List<Order> getAbnormalOrders(Long merchantId, LocalDate startDate, LocalDate endDate) {
        log.info("获取商户异常订单: merchantId={}, startDate={}, endDate={}", merchantId, startDate, endDate);

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        return orderRepository.findAbnormalOrdersByMerchant(
                merchantId, startDateTime, endDateTime);
    }

    /**
     * 获取商户热销商品
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param limit 返回数量限制
     * @return 热销商品统计
     */
    public List<HotProductStats> getHotProducts(Long merchantId, LocalDate startDate, LocalDate endDate, int limit) {
        log.info("获取商户热销商品: merchantId={}, startDate={}, endDate={}, limit={}",
                merchantId, startDate, endDate, limit);

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        List<Object[]> rawData = orderRepository.findHotProductsByMerchant(
                merchantId, startDateTime, endDateTime, Pageable.ofSize(limit));

        return rawData.stream()
                .map(this::convertToHotProductStats)
                .toList();
    }

    /**
     * 获取商户客户订单统计
     *
     * @param merchantId 商户ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 客户订单统计
     */
    public List<CustomerOrderStats> getCustomerOrderStats(Long merchantId, LocalDate startDate, LocalDate endDate, int limit) {
        log.info("获取商户客户订单统计: merchantId={}, startDate={}, endDate={}, limit={}",
                merchantId, startDate, endDate, limit);

        LocalDateTime startDateTime = startDate.atStartOfDay();
        LocalDateTime endDateTime = endDate.atTime(LocalTime.MAX);

        List<Object[]> rawData = orderRepository.findCustomerOrderStatsByMerchant(
                merchantId, startDateTime, endDateTime, Pageable.ofSize(limit));

        return rawData.stream()
                .map(this::convertToCustomerOrderStats)
                .toList();
    }

    /**
     * 搜索商户订单
     *
     * @param merchantId 商户ID
     * @param keyword 搜索关键词
     * @param pageable 分页参数
     * @return 搜索结果
     */
    public Page<Order> searchOrders(Long merchantId, String keyword, Pageable pageable) {
        log.info("搜索商户订单: merchantId={}, keyword={}", merchantId, keyword);

        return orderRepository.findByMerchantIdAndSubjectOrDescriptionContaining(
                merchantId, keyword, pageable);
    }

    /**
     * 获取商户最近订单
     *
     * @param merchantId 商户ID
     * @param days 最近天数
     * @param limit 返回数量限制
     * @return 最近订单列表
     */
    public List<Order> getRecentOrders(Long merchantId, int days, int limit) {
        log.info("获取商户最近订单: merchantId={}, days={}, limit={}", merchantId, days, limit);

        LocalDateTime cutoffTime = LocalDateTime.now().minusDays(days);
        Pageable pageable = Pageable.ofSize(limit);

        return orderRepository.findRecentOrdersByMerchantIdBeforeTime(
                merchantId, cutoffTime, pageable).getContent();
    }

    /**
     * 导出商户订单数据
     *
     * @param merchantId 商户ID
     * @param queryParam 查询参数
     * @param format 导出格式
     * @return 导出数据
     */
    public List<OrderExportData> exportOrders(Long merchantId, MerchantOrderQueryParam queryParam, String format) {
        log.info("导出商户订单数据: merchantId={}, format={}", merchantId, format);

        // 获取所有符合条件的订单（不分页）
        MerchantOrderQueryParam exportQueryParam = MerchantOrderQueryParam.builder()
                .merchantId(queryParam.getMerchantId())
                .orderStatus(queryParam.getOrderStatus())
                .paymentStatus(queryParam.getPaymentStatus())
                .minAmount(queryParam.getMinAmount())
                .maxAmount(queryParam.getMaxAmount())
                .keyword(queryParam.getKeyword())
                .startDate(queryParam.getStartDate())
                .endDate(queryParam.getEndDate())
                .build();

        // 设置不分页（获取所有数据）
        Pageable unpaged = Pageable.unpaged();
        Page<Order> orders = queryOrders(merchantId, exportQueryParam);

        return orders.stream()
                .map(order -> convertToOrderExportData(order, format))
                .toList();
    }

    // ========== 私有方法 ==========

    /**
     * 转换状态统计数据
     */
    private OrderStatusDistribution convertStatusStatistics(List<Object[]> statusStats) {
        OrderStatusDistribution distribution = new OrderStatusDistribution();

        for (Object[] stat : statusStats) {
            Order.OrderStatus status = (Order.OrderStatus) stat[0];
            Long count = ((Number) stat[1]).longValue();

            switch (status) {
                case PENDING:
                    distribution.setPending(count);
                    break;
                case PAID:
                    distribution.setPaid(count);
                    break;
                case CANCELLED:
                    distribution.setCancelled(count);
                    break;
                case REFUNDED:
                    distribution.setRefunded(count);
                    break;
                default:
                    distribution.setOther(count);
                    break;
            }
        }

        return distribution;
    }

    /**
     * 转换为热销商品统计
     */
    private HotProductStats convertToHotProductStats(Object[] data) {
        return HotProductStats.builder()
                .productId((String) data[0])
                .productName((String) data[1])
                .totalQuantity(((Number) data[2]).longValue())
                .totalAmount((BigDecimal) data[3])
                .orderCount(((Number) data[4]).longValue())
                .averagePrice(((BigDecimal) data[3]).divide(
                        BigDecimal.valueOf(((Number) data[2]).longValue()), 2))
                .build();
    }

    /**
     * 转换为客户订单统计
     */
    private CustomerOrderStats convertToCustomerOrderStats(Object[] data) {
        return CustomerOrderStats.builder()
                .customerId((String) data[0])
                .orderCount(((Number) data[1]).longValue())
                .totalAmount((BigDecimal) data[2])
                .averageAmount(((BigDecimal) data[2]).divide(
                        BigDecimal.valueOf(((Number) data[1]).longValue()), 2))
                .lastOrderTime((LocalDateTime) data[3])
                .build();
    }

    /**
     * 转换为导出数据
     */
    private OrderExportData convertToOrderExportData(Order order, String format) {
        return OrderExportData.builder()
                .orderId(order.getOrderId())
                .merchantOrderId(order.getMerchantOrderId())
                .orderStatus(order.getStatus().name())
                .orderAmount(order.getOrderAmount())
                .currency(order.getCurrency())
                .createdAt(order.getCreatedAt())
                .completedAt(order.getCompletedAt())
                .customerInfo(extractCustomerInfo(order))
                .productInfo(extractProductInfo(order))
                .paymentInfo(extractPaymentInfo(order))
                .build();
    }

    /**
     * 提取客户信息
     */
    private String extractCustomerInfo(Order order) {
        // 从订单元数据或关联用户信息中提取客户信息
        return Optional.ofNullable(order.getMetadata())
                .map(metadata -> {
                    // 解析JSON元数据获取客户信息
                    if (metadata.contains("customerName")) {
                        return metadata;
                    }
                    return "";
                })
                .orElse("");
    }

    /**
     * 提取商品信息
     */
    private String extractProductInfo(Order order) {
        if (order.getOrderItems() == null || order.getOrderItems().isEmpty()) {
            return "";
        }

        return order.getOrderItems().stream()
                .map(item -> item.getProductName() + " x " + item.getQuantity())
                .reduce((a, b) -> a + "; " + b);
    }

    /**
     * 提取支付信息
     */
    private String extractPaymentInfo(Order order) {
        if (order.getOrderPayments() == null || order.getOrderPayments().isEmpty()) {
            return "";
        }

        return order.getOrderPayments().stream()
                .filter(payment -> payment.isPaid())
                .map(payment -> payment.getPaymentMethod() + " (" + payment.getPaidAmount() + ")")
                .findFirst()
                .orElse("");
    }

    // ========== 数据类 ==========

    /**
     * 商户订单查询参数
     */
    @lombok.Data
    @lombok.Builder
    public static class MerchantOrderQueryParam {
        private Long merchantId;
        private Order.OrderStatus orderStatus;
        private String paymentStatus;
        private BigDecimal minAmount;
        private BigDecimal maxAmount;
        private String keyword;
        private LocalDate startDate;
        private LocalDate endDate;
        private Pageable pageable;
    }

    /**
     * 商户订单统计
     */
    @lombok.Data
    @lombok.Builder
    public static class MerchantOrderStatistics {
        private Long merchantId;
        private Long totalOrders;
        private BigDecimal totalAmount;
        private BigDecimal paidAmount;
        private String statisticsPeriod;
        private OrderStatusDistribution statusDistribution;
    }

    /**
     * 订单状态分布
     */
    @lombok.Data
    public static class OrderStatusDistribution {
        private Long pending = 0L;
        private Long paid = 0L;
        private Long cancelled = 0L;
        private Long refunded = 0L;
        private Long other = 0L;
    }

    /**
     * 热销商品统计
     */
    @lombok.Data
    @lombok.Builder
    public static class HotProductStats {
        private String productId;
        private String productName;
        private Long totalQuantity;
        private BigDecimal totalAmount;
        private Long orderCount;
        private BigDecimal averagePrice;
    }

    /**
     * 客户订单统计
     */
    @lombok.Data
    @lombok.Builder
    public static class CustomerOrderStats {
        private String customerId;
        private Long orderCount;
        private BigDecimal totalAmount;
        private BigDecimal averageAmount;
        private LocalDateTime lastOrderTime;
    }

    /**
     * 订单导出数据
     */
    @lombok.Data
    @lombok.Builder
    public static class OrderExportData {
        private String orderId;
        private String merchantOrderId;
        private String orderStatus;
        private BigDecimal orderAmount;
        private String currency;
        private LocalDateTime createdAt;
        private LocalDateTime completedAt;
        private String customerInfo;
        private String productInfo;
        private String paymentInfo;
    }
}