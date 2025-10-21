package com.pp.user.domain.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * JWT令牌管理服务
 *
 * 提供JWT令牌的生成、验证、刷新等功能
 *
 * @author PP Payment Platform
 */
@Slf4j
@Service
public class TokenService {

    private final SecretKey secretKey;
    private final long accessTokenExpiration;
    private final long refreshTokenExpiration;
    private final String issuer;

    public TokenService(
            @Value("${user.jwt.secret:pp-payment-platform-jwt-secret-key-for-development-use-only}") String secret,
            @Value("${user.jwt.access-token-expiration:3600}") long accessTokenExpirationSeconds,
            @Value("${user.jwt.refresh-token-expiration:604800}") long refreshTokenExpirationSeconds,
            @Value("${user.jwt.issuer:pp-payment-platform}") String issuer) {

        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes());
        this.accessTokenExpiration = accessTokenExpirationSeconds;
        this.refreshTokenExpiration = refreshTokenExpirationSeconds;
        this.issuer = issuer;
    }

    /**
     * 生成访问令牌
     *
     * @param userId 用户ID
     * @param username 用户名
     * @return 访问令牌
     */
    public String generateAccessToken(String userId, String username) {
        return generateToken(userId, username, "access", accessTokenExpiration);
    }

    /**
     * 生成刷新令牌
     *
     * @param userId 用户ID
     * @param username 用户名
     * @return 刷新令牌
     */
    public String generateRefreshToken(String userId, String username) {
        return generateToken(userId, username, "refresh", refreshTokenExpiration);
    }

    /**
     * 生成令牌对
     *
     * @param userId 用户ID
     * @param username 用户名
     * @return 令牌对
     */
    public TokenPair generateTokenPair(String userId, String username) {
        String accessToken = generateAccessToken(userId, username);
        String refreshToken = generateRefreshToken(userId, username);

        return TokenPair.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(accessTokenExpiration)
                .build();
    }

    /**
     * 生成JWT令牌
     *
     * @param userId 用户ID
     * @param username 用户名
     * @param tokenType 令牌类型
     * @param expiration 过期时间（秒）
     * @return JWT令牌
     */
    private String generateToken(String userId, String username, String tokenType, long expiration) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiryTime = now.plus(expiration, ChronoUnit.SECONDS);

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("tokenType", tokenType);
        claims.put("jti", UUID.randomUUID().toString()); // JWT ID

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(userId)
                .setIssuer(issuer)
                .setIssuedAt(Date.from(now.atZone(ZoneId.systemDefault()).toInstant()))
                .setExpiration(Date.from(expiryTime.atZone(ZoneId.systemDefault()).toInstant()))
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 验证令牌
     *
     * @param token JWT令牌
     * @return 验证结果
     */
    public TokenValidationResult validateToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return TokenValidationResult.builder()
                    .valid(false)
                    .message("令牌不能为空")
                    .build();
        }

        try {
            // 移除Bearer前缀
            if (token.startsWith("Bearer ")) {
                token = token.substring(7);
            }

            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            // 检查过期时间
            Date expiration = claims.getExpiration();
            if (expiration != null && expiration.before(Date.from(Instant.now()))) {
                return TokenValidationResult.builder()
                        .valid(false)
                        .message("令牌已过期")
                        .build();
            }

            // 检查发行者
            String tokenIssuer = claims.getIssuer();
            if (!issuer.equals(tokenIssuer)) {
                return TokenValidationResult.builder()
                        .valid(false)
                        .message("无效的令牌发行者")
                        .build();
            }

            String userId = claims.getSubject();
            String username = (String) claims.get("username");
            String tokenType = (String) claims.get("tokenType");
            String jti = (String) claims.get("jti");

            return TokenValidationResult.builder()
                    .valid(true)
                    .userId(userId)
                    .username(username)
                    .tokenType(tokenType)
                    .jti(jti)
                    .expiresAt(expiration.toInstant())
                    .message("令牌有效")
                    .build();

        } catch (SecurityException e) {
            log.warn("令牌签名验证失败: {}", e.getMessage());
            return TokenValidationResult.builder()
                    .valid(false)
                    .message("令牌签名无效")
                    .build();
        } catch (MalformedJwtException e) {
            log.warn("令牌格式错误: {}", e.getMessage());
            return TokenValidationResult.builder()
                    .valid(false)
                    .message("令牌格式错误")
                    .build();
        } catch (ExpiredJwtException e) {
            log.debug("令牌已过期: {}", e.getMessage());
            return TokenValidationResult.builder()
                    .valid(false)
                    .message("令牌已过期")
                    .expired(true)
                    .build();
        } catch (UnsupportedJwtException e) {
            log.warn("不支持的令牌类型: {}", e.getMessage());
            return TokenValidationResult.builder()
                    .valid(false)
                    .message("不支持的令牌类型")
                    .build();
        } catch (IllegalArgumentException e) {
            log.warn("令牌参数错误: {}", e.getMessage());
            return TokenValidationResult.builder()
                    .valid(false)
                    .message("令牌参数错误")
                    .build();
        } catch (Exception e) {
            log.error("令牌验证过程中发生未知错误", e);
            return TokenValidationResult.builder()
                    .valid(false)
                    .message("令牌验证失败")
                    .build();
        }
    }

    /**
     * 从令牌中提取用户ID
     *
     * @param token JWT令牌
     * @return 用户ID，提取失败返回null
     */
    public String extractUserId(String token) {
        TokenValidationResult result = validateToken(token);
        return result.isValid() ? result.getUserId() : null;
    }

    /**
     * 从令牌中提取用户名
     *
     * @param token JWT令牌
     * @return 用户名，提取失败返回null
     */
    public String extractUsername(String token) {
        TokenValidationResult result = validateToken(token);
        return result.isValid() ? result.getUsername() : null;
    }

    /**
     * 检查令牌是否即将过期
     *
     * @param token JWT令牌
     * @param thresholdMinutes 阈值（分钟）
     * @return 是否即将过期
     */
    public boolean isTokenExpiringSoon(String token, int thresholdMinutes) {
        TokenValidationResult result = validateToken(token);
        if (!result.isValid() || result.getExpiresAt() == null) {
            return true;
        }

        Instant now = Instant.now();
        Instant threshold = result.getExpiresAt().minus(thresholdMinutes, ChronoUnit.MINUTES);

        return now.isAfter(threshold);
    }

    /**
     * 刷新访问令牌
     *
     * @param refreshToken 刷新令牌
     * @return 新的令牌对，刷新失败返回null
     */
    public TokenPair refreshAccessToken(String refreshToken) {
        TokenValidationResult result = validateToken(refreshToken);

        if (!result.isValid()) {
            log.warn("刷新令牌验证失败: {}", result.getMessage());
            return null;
        }

        if (!"refresh".equals(result.getTokenType())) {
            log.warn("令牌类型不是刷新令牌: {}", result.getTokenType());
            return null;
        }

        // 生成新的令牌对
        return generateTokenPair(result.getUserId(), result.getUsername());
    }

    /**
     * 获取令牌剩余有效时间（秒）
     *
     * @param token JWT令牌
     * @return 剩余有效时间，已过期或无效返回0
     */
    public long getTokenRemainingTime(String token) {
        TokenValidationResult result = validateToken(token);
        if (!result.isValid() || result.getExpiresAt() == null) {
            return 0;
        }

        Instant now = Instant.now();
        if (now.isAfter(result.getExpiresAt())) {
            return 0;
        }

        return ChronoUnit.SECONDS.between(now, result.getExpiresAt());
    }

    /**
     * 令牌对
     */
    @lombok.Builder
    @lombok.Data
    public static class TokenPair {
        private String accessToken;   // 访问令牌
        private String refreshToken;  // 刷新令牌
        private String tokenType;     // 令牌类型
        private long expiresIn;       // 过期时间（秒）
    }

    /**
     * 令牌验证结果
     */
    @lombok.Builder
    @lombok.Data
    public static class TokenValidationResult {
        private boolean valid;        // 是否有效
        private String userId;        // 用户ID
        private String username;      // 用户名
        private String tokenType;     // 令牌类型
        private String jti;           // JWT ID
        private Instant expiresAt;    // 过期时间
        private boolean expired;      // 是否已过期
        private String message;       // 验证消息
    }
}