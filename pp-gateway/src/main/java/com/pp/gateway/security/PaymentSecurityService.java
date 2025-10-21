package com.pp.gateway.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 支付安全服务
 *
 * 负责API密钥管理、签名验证、IP白名单、防重放攻击等安全功能
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
@Service
public class PaymentSecurityService {

    private static final String REDIS_KEY_PREFIX = "payment:security:";
    private static final long TIMESTAMP_TOLERANCE_SECONDS = 300; // 5分钟
    private static final long NONCE_EXPIRE_SECONDS = 300; // 5分钟
    private static final long API_KEY_CACHE_SECONDS = 3600; // 1小时

    @Value("${payment.api.secret-key:payment-platform-secret-key-2023}")
    private String secretKey;

    @Value("${payment.security.ip-whitelist:127.0.0.1,::1}")
    private List<String> ipWhitelist;

    @Value("${payment.security.enabled:true}")
    private boolean securityEnabled;

    @Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 验证API密钥
     */
    public boolean validateApiKey(String apiKey) {
        if (!securityEnabled) {
            log.debug("安全验证已禁用，API密钥验证通过");
            return true;
        }

        try {
            // TODO: 从数据库查询API密钥信息
            // 这里应该调用商户服务验证API密钥的有效性
            // 临时实现：检查密钥格式和长度

            if (!StringUtils.hasText(apiKey)) {
                log.warn("API密钥为空");
                return false;
            }

            // 检查密钥长度（假设密钥长度为32）
            if (apiKey.length() != 32) {
                log.warn("API密钥长度无效: {}", apiKey.length());
                return false;
            }

            // 检查密钥格式（只允许字母数字）
            if (!apiKey.matches("^[a-zA-Z0-9]+$")) {
                log.warn("API密钥格式无效: {}", apiKey);
                return false;
            }

            // TODO: 实际实现应该：
            // 1. 调用商户服务验证API密钥
            // 2. 检查密钥是否已激活
            // 3. 检查密钥是否过期
            // 4. 检查密钥权限

            log.debug("API密钥验证通过: apiKey={}", apiKey.substring(0, 8) + "****");
            return true;
        } catch (Exception e) {
            log.error("API密钥验证失败", e);
            return false;
        }
    }

    /**
     * 验证IP白名单
     */
    public boolean validateIpWhitelist(String clientIp) {
        if (!securityEnabled) {
            log.debug("安全验证已禁用，IP白名单验证通过");
            return true;
        }

        try {
            if (ipWhitelist.isEmpty()) {
                // 如果没有配置白名单，则允许所有IP
                log.debug("IP白名单为空，允许所有IP: clientIp={}", clientIp);
                return true;
            }

            boolean isAllowed = ipWhitelist.stream().anyMatch(ip -> {
                // 支持 CIDR格式
                if (ip.contains("/")) {
                    return isIpInCidr(clientIp, ip);
                }
                // 支持精确匹配和通配符
                if (ip.equals("*") || ip.equals(clientIp)) {
                    return true;
                }
                return false;
            });

            if (!isAllowed) {
                log.warn("IP不在白名单中: clientIp={}", clientIp);
            }

            return isAllowed;
        } catch (Exception e) {
            log.error("IP白名单验证失败: clientIp={}", clientIp, e);
            return false;
        }
    }

    /**
     * 验证签名
     */
    public boolean validateSignature(String signature, String timestamp, String nonce, String body, String apiKey) {
        if (!securityEnabled) {
            log.debug("安全验证已禁用，签名验证通过");
            return true;
        }

        try {
            // 构建待签名字符串
            String signString = buildSignString(timestamp, nonce, body);

            // 生成预期签名
            String expectedSignature = generateSignature(signString, apiKey);

            // 比较签名（使用时间安全的比较方法）
            boolean isValid = MessageDigest.isEqual(
                    expectedSignature.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8)
            );

            if (!isValid) {
                log.warn("签名验证失败: expected={}, provided={}", expectedSignature, signature);
            }

            return isValid;
        } catch (Exception e) {
            log.error("签名验证失败", e);
            return false;
        }
    }

    /**
     * 验证时间戳
     */
    public boolean validateTimestamp(String timestamp) {
        if (!securityEnabled) {
            log.debug("安全验证已禁用，时间戳验证通过");
            return true;
        }

        try {
            long requestTime = Long.parseLong(timestamp);
            long currentTime = Instant.now().getEpochSecond();
            long timeDiff = Math.abs(currentTime - requestTime);

            boolean isValid = timeDiff <= TIMESTAMP_TOLERANCE_SECONDS;

            if (!isValid) {
                log.warn("时间戳验证失败: requestTime={}, currentTime={}, diff={}s",
                        requestTime, currentTime, timeDiff);
            }

            return isValid;
        } catch (Exception e) {
            log.error("时间戳验证失败: timestamp={}", timestamp, e);
            return false;
        }
    }

    /**
     * 验证随机数
     */
    public boolean validateNonce(String nonce) {
        if (!securityEnabled) {
            log.debug("安全验证已禁用，随机数验证通过");
            return true;
        }

        try {
            if (redisTemplate == null) {
                log.warn("Redis未配置，跳过随机数验证");
                return true;
            }

            String redisKey = REDIS_KEY_PREFIX + "nonce:" + nonce;

            // 检查随机数是否已存在
            Boolean exists = redisTemplate.hasKey(redisKey);

            if (exists) {
                log.warn("随机数已存在，可能存在重放攻击: nonce={}", nonce);
                return false;
            }

            // 设置随机数过期时间
            redisTemplate.opsForValue().set(redisKey, "used", NONCE_EXPIRE_SECONDS, TimeUnit.SECONDS);

            log.debug("随机数验证通过: nonce={}", nonce);
            return true;
        } catch (Exception e) {
            log.error("随机数验证失败: nonce={}", nonce, e);
            return false;
        }
    }

    /**
     * 生成签名
     */
    private String generateSignature(String data, String apiKey) {
        try {
            // 使用HMAC-SHA256算法生成签名
            String secret = secretKey + apiKey;
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(secretKeySpec);

            byte[] signBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return bytesToHex(signBytes);
        } catch (Exception e) {
            log.error("生成签名失败", e);
            throw new RuntimeException("生成签名失败", e);
        }
    }

    /**
     * 构建签名字符串
     */
    private String buildSignString(String timestamp, String nonce, String body) {
        // 按照特定顺序拼接签名字符串
        return String.format("%s|%s|%s", timestamp, nonce, body);
    }

    /**
     * 检查IP是否在CIDR范围内
     */
    private boolean isIpInCidr(String ip, String cidr) {
        try {
            // TODO: 实现CIDR匹配逻辑
            // 这里可以使用第三方库如 org.apache.commons.net.util.SubnetUtils
            // 简化实现：只支持/24, /16, /8等常见格式
            String[] parts = cidr.split("/");
            if (parts.length != 2) {
                return false;
            }

            String networkIp = parts[0];
            int prefixLength = Integer.parseInt(parts[1]);

            // 简化实现：仅支持IPv4 /24网段
            if (prefixLength == 24 && networkIp.endsWith(".0")) {
                String networkPrefix = networkIp.substring(0, networkIp.lastIndexOf('.'));
                return ip.startsWith(networkPrefix);
            }

            return false;
        } catch (Exception e) {
            log.error("CIDR匹配失败: ip={}, cidr={}", ip, cidr, e);
            return false;
        }
    }

    /**
     * 字节数组转十六进制字符串
     */
    private static String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }

    /**
     * 生成随机数
     */
    public String generateNonce() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 获取当前时间戳
     */
    public String getCurrentTimestamp() {
        return String.valueOf(Instant.now().getEpochSecond());
    }

    /**
     * 设置API密钥缓存
     */
    public void cacheApiKeyInfo(String apiKey, Map<String, Object> info) {
        if (redisTemplate != null) {
            String redisKey = REDIS_PREFIX + "apikey:" + apiKey;
            redisTemplate.opsForValue().set(redisKey, info, API_KEY_CACHE_SECONDS, TimeUnit.SECONDS);
        }
    }

    /**
     * 获取API密钥缓存
     */
    @SuppressWarnings("unchecked")
    public Map<String, Object> getCachedApiKeyInfo(String apiKey) {
        if (redisTemplate != null) {
            String redisKey = REDIS_PREFIX + "apikey:" + apiKey;
            return (Map<String, Object>) redisTemplate.opsForValue().get(redisKey);
        }
        return null;
    }

    /**
     * 清除API密钥缓存
     */
    public void clearApiKeyCache(String apiKey) {
        if (redisTemplate != null) {
            String redisKey = REDIS_PREFIX + "apikey:" + apiKey;
            redisTemplate.delete(redisKey);
        }
    }
}