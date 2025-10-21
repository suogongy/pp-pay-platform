package com.pp.gateway.security;

import com.alibaba.fastjson.JSON;
import com.pp.common.core.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 支付API安全过滤器
 *
 * 负责支付API的签名验证、IP白名单验证、限流等安全功能
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class PaymentSecurityFilter implements GlobalFilter, Ordered {

    private static final String API_KEY_HEADER = "X-API-KEY";
    private static final String SIGNATURE_HEADER = "X-SIGNATURE";
    private static final String TIMESTAMP_HEADER = "X-TIMESTAMP";
    private static final String NONCE_HEADER = "X-NONCE";
    private static final String PAYMENT_API_PREFIX = "/api/v1/payment";

    @Autowired
    private PaymentSecurityService paymentSecurityService;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 跳过非支付API路径
        if (!path.startsWith(PAYMENT_API_PREFIX)) {
            return chain.filter(exchange);
        }

        log.debug("支付API安全检查: path={}, method={}", path, request.getMethod().name());

        try {
            // 1. 验证API密钥
            String apiKey = request.getHeaders().getFirst(API_KEY_HEADER);
            if (!StringUtils.hasText(apiKey)) {
                return handleSecurityError(exchange, "缺少API密钥", "MISSING_API_KEY");
            }

            // 验证API密钥有效性
            if (!paymentSecurityService.validateApiKey(apiKey)) {
                return handleSecurityError(exchange, "无效的API密钥", "INVALID_API_KEY");
            }

            // 2. 验证IP白名单
            String clientIp = getClientIp(request);
            if (!paymentSecurityService.validateIpWhitelist(clientIp)) {
                return handleSecurityError(exchange, "IP地址不在白名单中", "IP_NOT_ALLOWED");
            }

            // 3. 验证请求签名（对写操作）
            if (isWriteOperation(request.getMethod().name(), path)) {
                String signature = request.getHeaders().getFirst(SIGNATURE_HEADER);
                String timestamp = request.getHeaders().getFirst(TIMESTAMP_HEADER);
                String nonce = request.getHeaders().getFirst(NONCE_HEADER);

                if (!StringUtils.hasText(signature) || !StringUtils.hasText(timestamp) || !StringUtils.hasText(nonce)) {
                    return handleSecurityError(exchange, "缺少必要的签名参数", "MISSING_SIGNATURE_PARAMS");
                }

                // 读取请求体进行签名验证
                return exchange.getRequest().getBody()
                        .defaultIfEmpty(DataBuffer.wrap(new byte[0]))
                        .flatMap(body -> {
                            String bodyString = body.toString(StandardCharsets.UTF_8);

                            // 验证签名
                            if (!paymentSecurityService.validateSignature(
                                    signature, timestamp, nonce, bodyString, apiKey)) {
                                return handleSecurityError(exchange, "签名验证失败", "INVALID_SIGNATURE");
                            }

                            // 验证时间戳（防止重放攻击）
                            if (!paymentSecurityService.validateTimestamp(timestamp)) {
                                return handleSecurityError(exchange, "请求时间戳无效", "INVALID_TIMESTAMP");
                            }

                            // 验证随机数（防止重放攻击）
                            if (!paymentSecurityService.validateNonce(nonce)) {
                                return handleSecurityError(exchange, "随机数无效", "INVALID_NONCE");
                            }

                            // 签名验证通过，继续处理请求
                            return chain.filter(exchange);
                        });
            } else {
                // 读操作只需验证API密钥和IP白名单
                return chain.filter(exchange);
            }

        } catch (Exception e) {
            log.error("支付API安全检查异常: path={}", path, e);
            return handleSecurityError(exchange, "安全验证失败", "SECURITY_CHECK_FAILED");
        }
    }

    /**
     * 判断是否为写操作
     */
    private boolean isWriteOperation(String method, String path) {
        // POST, PUT, DELETE 操作需要签名验证
        Set<String> writeMethods = Set.of("POST", "PUT", "DELETE", "PATCH");

        // 查询操作不需要签名验证
        Set<String> readOnlyPaths = Set.of(
                "/status", "/order/", "/refund/", "/statistics/", "/channels",
                "/health", "/config/"
        );

        boolean isWriteMethod = writeMethods.contains(method);
        boolean isReadOnlyPath = readOnlyPaths.stream().anyMatch(path::contains);

        return isWriteMethod && !isReadOnlyPath;
    }

    /**
     * 获取客户端IP
     */
    private String getClientIp(ServerHttpRequest request) {
        // 尝试从各种头部获取真实IP
        String ip = request.getHeaders().getFirst("X-Forwarded-For");
        if (StringUtils.hasText(ip)) {
            // X-Forwarded-For可能包含多个IP，取第一个
            return ip.split(",")[0].trim();
        }

        ip = request.getHeaders().getFirst("X-Real-IP");
        if (StringUtils.hasText(ip)) {
            return ip.trim();
        }

        ip = request.getHeaders().getFirst("Proxy-Client-IP");
        if (StringUtils.hasText(ip)) {
            return ip.trim();
        }

        // 从远程地址获取
        return Objects.requireNonNull(request.getRemoteAddress(), "Remote address is null").getAddress().getHostAddress();
    }

    /**
     * 处理安全错误
     */
    private Mono<Void> handleSecurityError(ServerWebExchange exchange, String message, String errorCode) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("code", errorCode);
        errorResponse.put("message", message);
        errorResponse.put("timestamp", System.currentTimeMillis());

        String errorJson = JSON.toJSONString(errorResponse);
        DataBuffer buffer = response.bufferFactory().wrap(errorJson.getBytes(StandardCharsets.UTF_8));

        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}