package com.pp.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * API认证过滤器
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class AuthenticationFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();

        String path = request.getURI().getPath();

        // 跳过认证的路径
        if (isSkipAuthPath(path)) {
            return chain.filter(exchange);
        }

        // 验证API密钥
        String apiKey = request.getHeaders().getFirst("X-API-Key");
        String merchantId = request.getHeaders().getFirst("X-Merchant-ID");
        String signature = request.getHeaders().getFirst("X-Signature");
        String timestamp = request.getHeaders().getFirst("X-Timestamp");

        if (!isValidApiRequest(apiKey, merchantId, signature, timestamp)) {
            log.warn("Invalid API request: apiKey={}, merchantId={}, path={}",
                     apiKey, merchantId, path);

            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return response.setComplete();
        }

        // 添加认证信息到请求头
        ServerHttpRequest modifiedRequest = request.mutate()
                .header("X-Authenticated", "true")
                .build();

        return chain.filter(exchange.mutate().request(modifiedRequest).build());
    }

    /**
     * 判断是否跳过认证的路径
     */
    private boolean isSkipAuthPath(String path) {
        return path.startsWith("/actuator") ||
               path.startsWith("/health") ||
               path.startsWith("/info") ||
               path.startsWith("/nacos") ||
               path.startsWith("/internal/");
    }

    /**
     * 验证API请求是否有效
     */
    private boolean isValidApiRequest(String apiKey, String merchantId,
                                    String signature, String timestamp) {
        if (apiKey == null || merchantId == null || signature == null || timestamp == null) {
            return false;
        }

        // TODO: 实现具体的API密钥验证逻辑
        // 1. 验证API密钥是否有效
        // 2. 验证商户ID是否匹配
        // 3. 验证签名是否正确
        // 4. 验证时间戳是否在有效范围内（防止重放攻击）

        return true; // 临时返回true，实际需要实现验证逻辑
    }

    @Override
    public int getOrder() {
        return -100; // 设置高优先级
    }
}