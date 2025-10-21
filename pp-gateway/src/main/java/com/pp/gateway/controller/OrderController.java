package com.pp.gateway.controller;

import com.pp.common.dto.ApiResponse;
import com.pp.common.dto.PageResponse;
import com.pp.common.dto.order.*;
import com.pp.order.api.OrderDubboService;
import com.pp.order.domain.Order;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 订单管理控制器
 * 提供订单查询、创建、状态管理等API
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Validated
@Tag(name = "订单管理", description = "订单创建、查询、状态管理相关API")
public class OrderController {

    private final OrderDubboService orderDubboService;

    /**
     * 创建订单
     */
    @PostMapping
    @Operation(summary = "创建订单", description = "创建新的支付订单")
    @PreAuthorize("hasRole('MERCHANT') or hasRole('USER')")
    public ResponseEntity<ApiResponse<OrderDTO>> createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.info("创建订单请求: merchantId={}, userId={}, amount={}",
                request.getMerchantId(), request.getUserId(), request.getOrderAmount());

        try {
            // 设置用户ID（如果未设置）
            if (request.getUserId() == null || request.getUserId().isEmpty()) {
                request.setUserId(userDetails.getUsername());
            }

            Order order = orderDubboService.createOrder(request);
            OrderDTO orderDTO = convertToOrderDTO(order);

            return ResponseEntity.ok(ApiResponse.success(orderDTO, "订单创建成功"));

        } catch (Exception e) {
            log.error("创建订单失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("订单创建失败: " + e.getMessage()));
        }
    }

    /**
     * 获取订单详情
     */
    @GetMapping("/{orderId}")
    @Operation(summary = "获取订单详情", description = "根据订单ID获取订单详细信息")
    public ResponseEntity<ApiResponse<OrderDTO>> getOrder(
            @Parameter(description = "订单ID", required = true)
            @PathVariable @NotBlank String orderId) {

        log.info("查询订单详情: orderId={}", orderId);

        try {
            Order order = orderDubboService.getOrder(orderId);
            OrderDTO orderDTO = convertToOrderDTO(order);

            return ResponseEntity.ok(ApiResponse.success(orderDTO, "查询成功"));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            log.error("查询订单详情失败: orderId={}", orderId, e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("查询订单详情失败: " + e.getMessage()));
        }
    }

    /**
     * 根据商户订单号查询订单
     */
    @GetMapping("/merchant/{merchantId}/order/{merchantOrderId}")
    @Operation(summary = "根据商户订单号查询", description = "根据商户ID和商户订单号查询订单")
    @PreAuthorize("hasRole('MERCHANT') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<OrderDTO>> getOrderByMerchantOrderId(
            @Parameter(description = "商户ID", required = true)
            @PathVariable @NotNull Long merchantId,
            @Parameter(description = "商户订单号", required = true)
            @PathVariable @NotBlank String merchantOrderId) {

        log.info("根据商户订单号查询订单: merchantId={}, merchantOrderId={}", merchantId, merchantOrderId);

        try {
            Optional<Order> orderOpt = orderDubboService.getOrderByMerchantOrderId(merchantId, merchantOrderId);

            if (orderOpt.isPresent()) {
                OrderDTO orderDTO = convertToOrderDTO(orderOpt.get());
                return ResponseEntity.ok(ApiResponse.success(orderDTO, "查询成功"));
            } else {
                return ResponseEntity.notFound().build();
            }

        } catch (Exception e) {
            log.error("根据商户订单号查询订单失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("查询订单失败: " + e.getMessage()));
        }
    }

    /**
     * 分页查询商户订单
     */
    @GetMapping("/merchant/{merchantId}")
    @Operation(summary = "查询商户订单", description = "分页查询指定商户的订单列表")
    @PreAuthorize("hasRole('MERCHANT') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<OrderDTO>>> getOrdersByMerchantId(
            @Parameter(description = "商户ID", required = true)
            @PathVariable @NotNull Long merchantId,
            @Parameter(description = "页码，从0开始")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页大小")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "排序字段")
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "排序方向")
            @RequestParam(defaultValue = "desc") String sortDir,
            @Parameter(description = "订单状态筛选")
            @RequestParam(required = false) String status) {

        log.info("查询商户订单: merchantId={}, page={}, size={}, status={}",
                merchantId, page, size, status);

        try {
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortBy);
            Pageable pageable = PageRequest.of(page, size, sort);

            Page<Order> orderPage;
            if (status != null && !status.isEmpty()) {
                Order.OrderStatus orderStatus = Order.OrderStatus.valueOf(status.toUpperCase());
                orderPage = orderDubboService.getOrdersByMerchantIdAndStatus(merchantId, orderStatus, pageable);
            } else {
                orderPage = orderDubboService.getOrdersByMerchantId(merchantId, pageable);
            }

            PageResponse<OrderDTO> response = PageResponse.<OrderDTO>builder()
                    .content(orderPage.getContent().stream().map(this::convertToOrderDTO).toList())
                    .page(page)
                    .size(size)
                    .totalElements(orderPage.getTotalElements())
                    .totalPages(orderPage.getTotalPages())
                    .first(orderPage.isFirst())
                    .last(orderPage.isLast())
                    .build();

            return ResponseEntity.ok(ApiResponse.success(response, "查询成功"));

        } catch (Exception e) {
            log.error("查询商户订单失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("查询订单失败: " + e.getMessage()));
        }
    }

    /**
     * 分页查询用户订单
     */
    @GetMapping("/user/{userId}")
    @Operation(summary = "查询用户订单", description = "分页查询指定用户的订单列表")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<OrderDTO>>> getOrdersByUserId(
            @Parameter(description = "用户ID", required = true)
            @PathVariable @NotBlank String userId,
            @Parameter(description = "页码，从0开始")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页大小")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "排序字段")
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "排序方向")
            @RequestParam(defaultValue = "desc") String sortDir,
            @Parameter(description = "订单状态筛选")
            @RequestParam(required = false) String status) {

        log.info("查询用户订单: userId={}, page={}, size={}, status={}",
                userId, page, size, status);

        try {
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortBy);
            Pageable pageable = PageRequest.of(page, size, sort);

            Page<Order> orderPage;
            if (status != null && !status.isEmpty()) {
                Order.OrderStatus orderStatus = Order.OrderStatus.valueOf(status.toUpperCase());
                orderPage = orderDubboService.getOrdersByUserIdAndStatus(userId, orderStatus, pageable);
            } else {
                orderPage = orderDubboService.getOrdersByUserId(userId, pageable);
            }

            PageResponse<OrderDTO> response = PageResponse.<OrderDTO>builder()
                    .content(orderPage.getContent().stream().map(this::convertToOrderDTO).toList())
                    .page(page)
                    .size(size)
                    .totalElements(orderPage.getTotalElements())
                    .totalPages(orderPage.getTotalPages())
                    .first(orderPage.isFirst())
                    .last(orderPage.isLast())
                    .build();

            return ResponseEntity.ok(ApiResponse.success(response, "查询成功"));

        } catch (Exception e) {
            log.error("查询用户订单失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("查询订单失败: " + e.getMessage()));
        }
    }

    /**
     * 查询时间范围内的订单
     */
    @GetMapping("/time-range")
    @Operation(summary = "查询时间范围内订单", description = "查询指定时间范围内的订单")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<OrderDTO>>> getOrdersByTimeRange(
            @Parameter(description = "开始时间", required = true)
            @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @Parameter(description = "结束时间", required = true)
            @RequestParam @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime,
            @Parameter(description = "页码，从0开始")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "每页大小")
            @RequestParam(defaultValue = "20") int size) {

        log.info("查询时间范围内订单: startTime={}, endTime={}", startTime, endTime);

        try {
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
            Page<Order> orderPage = orderDubboService.getOrdersByTimeRange(startTime, endTime, pageable);

            PageResponse<OrderDTO> response = PageResponse.<OrderDTO>builder()
                    .content(orderPage.getContent().stream().map(this::convertToOrderDTO).toList())
                    .page(page)
                    .size(size)
                    .totalElements(orderPage.getTotalElements())
                    .totalPages(orderPage.getTotalPages())
                    .first(orderPage.isFirst())
                    .last(orderPage.isLast())
                    .build();

            return ResponseEntity.ok(ApiResponse.success(response, "查询成功"));

        } catch (Exception e) {
            log.error("查询时间范围内订单失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("查询订单失败: " + e.getMessage()));
        }
    }

    /**
     * 取消订单
     */
    @PostMapping("/{orderId}/cancel")
    @Operation(summary = "取消订单", description = "取消指定的订单")
    @PreAuthorize("hasRole('MERCHANT') or hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<OrderDTO>> cancelOrder(
            @Parameter(description = "订单ID", required = true)
            @PathVariable @NotBlank String orderId,
            @Valid @RequestBody CancelOrderRequest request) {

        log.info("取消订单: orderId={}, reason={}", orderId, request.getCancelReason());

        try {
            Order order = orderDubboService.cancelOrder(orderId, request.getCancelReason());
            OrderDTO orderDTO = convertToOrderDTO(order);

            return ResponseEntity.ok(ApiResponse.success(orderDTO, "订单取消成功"));

        } catch (Exception e) {
            log.error("取消订单失败: orderId={}", orderId, e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("取消订单失败: " + e.getMessage()));
        }
    }

    /**
     * 申请退款
     */
    @PostMapping("/{orderId}/refund")
    @Operation(summary = "申请退款", description = "为已支付的订单申请退款")
    @PreAuthorize("hasRole('MERCHANT') or hasRole('USER')")
    public ResponseEntity<ApiResponse<OrderDTO>> requestRefund(
            @Parameter(description = "订单ID", required = true)
            @PathVariable @NotBlank String orderId,
            @Valid @RequestBody RefundRequest request) {

        log.info("申请退款: orderId={}, refundId={}, amount={}",
                orderId, request.getRefundId(), request.getRefundAmount());

        try {
            Order order = orderDubboService.requestRefund(
                orderId, request.getRefundId(), request.getRefundAmount(), request.getRefundReason());
            OrderDTO orderDTO = convertToOrderDTO(order);

            return ResponseEntity.ok(ApiResponse.success(orderDTO, "退款申请成功"));

        } catch (Exception e) {
            log.error("申请退款失败: orderId={}", orderId, e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("申请退款失败: " + e.getMessage()));
        }
    }

    /**
     * 获取订单统计信息
     */
    @GetMapping("/statistics")
    @Operation(summary = "获取订单统计", description = "获取订单统计数据")
    @PreAuthorize("hasRole('MERCHANT') or hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<OrderStatisticsDTO>> getOrderStatistics(
            @Parameter(description = "商户ID")
            @RequestParam(required = false) Long merchantId,
            @Parameter(description = "用户ID")
            @RequestParam(required = false) String userId,
            @Parameter(description = "开始时间")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
            @Parameter(description = "结束时间")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTime) {

        log.info("获取订单统计: merchantId={}, userId={}, startTime={}, endTime={}",
                merchantId, userId, startTime, endTime);

        try {
            OrderStatistics statistics = orderDubboService.getOrderStatistics(merchantId, userId, startTime, endTime);
            OrderStatisticsDTO statisticsDTO = convertToOrderStatisticsDTO(statistics);

            return ResponseEntity.ok(ApiResponse.success(statisticsDTO, "查询成功"));

        } catch (Exception e) {
            log.error("获取订单统计失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("获取订单统计失败: " + e.getMessage()));
        }
    }

    /**
     * 同步订单状态
     */
    @PostMapping("/{orderId}/sync")
    @Operation(summary = "同步订单状态", description = "主动同步订单状态")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<String>> syncOrderStatus(
            @Parameter(description = "订单ID", required = true)
            @PathVariable @NotBlank String orderId) {

        log.info("同步订单状态: orderId={}", orderId);

        try {
            orderDubboService.syncOrderStatus(orderId);
            return ResponseEntity.ok(ApiResponse.success("状态同步成功", "订单状态已同步"));

        } catch (Exception e) {
            log.error("同步订单状态失败: orderId={}", orderId, e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("状态同步失败: " + e.getMessage()));
        }
    }

    /**
     * 转换订单对象为DTO
     */
    private OrderDTO convertToOrderDTO(Order order) {
        return OrderDTO.builder()
                .orderId(order.getOrderId())
                .merchantId(order.getMerchantId())
                .merchantOrderId(order.getMerchantOrderId())
                .userId(order.getUserId())
                .subject(order.getSubject())
                .description(order.getDescription())
                .orderAmount(order.getOrderAmount())
                .currency(order.getCurrency())
                .status(order.getStatus().name())
                .statusDescription(order.getStatus().getDescription())
                .paymentTransactionId(order.getPaymentTransactionId())
                .expiredAt(order.getExpiredAt())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .completedAt(order.getCompletedAt())
                .cancelledAt(order.getCancelledAt())
                .cancelReason(order.getCancelReason())
                .metadata(order.getMetadata())
                .orderItems(order.getOrderItems().stream()
                        .map(this::convertToOrderItemDTO)
                        .toList())
                .orderPayments(order.getOrderPayments().stream()
                        .map(this::convertToOrderPaymentDTO)
                        .toList())
                .build();
    }

    /**
     * 转换订单项为DTO
     */
    private OrderItemDTO convertToOrderItemDTO(com.pp.order.domain.OrderItem item) {
        return OrderItemDTO.builder()
                .orderItemId(item.getOrderItemId())
                .orderId(item.getOrderId())
                .productId(item.getProductId())
                .productName(item.getProductName())
                .productDescription(item.getProductDescription())
                .productImageUrl(item.getProductImageUrl())
                .unitPrice(item.getUnitPrice())
                .quantity(item.getQuantity())
                .totalPrice(item.getTotalPrice())
                .productCategory(item.getProductCategory())
                .productSpecification(item.getProductSpecification())
                .productAttributes(item.getProductAttributes())
                .createdAt(item.getCreatedAt())
                .updatedAt(item.getUpdatedAt())
                .build();
    }

    /**
     * 转换订单支付为DTO
     */
    private OrderPaymentDTO convertToOrderPaymentDTO(com.pp.order.domain.OrderPayment payment) {
        return OrderPaymentDTO.builder()
                .orderPaymentId(payment.getOrderPaymentId())
                .orderId(payment.getOrderId())
                .paymentTransactionId(payment.getPaymentTransactionId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus().name())
                .statusDescription(payment.getStatus().getDescription())
                .paidAmount(payment.getPaidAmount())
                .paidAt(payment.getPaidAt())
                .failedAt(payment.getFailedAt())
                .failureReason(payment.getFailureReason())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }

    /**
     * 转换统计信息为DTO
     */
    private OrderStatisticsDTO convertToOrderStatisticsDTO(OrderStatistics statistics) {
        return OrderStatisticsDTO.builder()
                .totalOrders(statistics.getTotalOrders())
                .paidAmount(statistics.getPaidAmount())
                .pendingAmount(statistics.getPendingAmount())
                .recentPaidAmount(statistics.getRecentPaidAmount())
                .userTotalOrders(statistics.getUserTotalOrders())
                .userPaidAmount(statistics.getUserPaidAmount())
                .userRecentPaidAmount(statistics.getUserRecentPaidAmount())
                .build();
    }
}