package com.pp.user.domain.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * 密码加密和验证服务
 *
 * 提供密码加密、验证、强度检查等功能
 *
 * @author PP Payment Platform
 */
@Slf4j
@Service
public class PasswordService {

    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom;

    // 密码强度配置
    @Value("${user.password.min-length:8}")
    private int minPasswordLength;

    @Value("${user.password.max-length:128}")
    private int maxPasswordLength;

    @Value("${user.password.require-uppercase:true}")
    private boolean requireUppercase;

    @Value("${user.password.require-lowercase:true}")
    private boolean requireLowercase;

    @Value("${user.password.require-digits:true}")
    private boolean requireDigits;

    @Value("${user.password.require-special-chars:true}")
    private boolean requireSpecialChars;

    // 密码强度正则表达式
    private static final Pattern UPPERCASE_PATTERN = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE_PATTERN = Pattern.compile("[a-z]");
    private static final Pattern DIGITS_PATTERN = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL_CHARS_PATTERN = Pattern.compile("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]");

    public PasswordService() {
        this.passwordEncoder = new BCryptPasswordEncoder(12, new SecureRandom());
        this.secureRandom = new SecureRandom();
    }

    /**
     * 生成密码盐值
     *
     * @return 盐值字符串
     */
    public String generateSalt() {
        byte[] salt = new byte[32];
        secureRandom.nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt);
    }

    /**
     * 加密密码
     *
     * @param rawPassword 原始密码
     * @return 加密后的密码
     */
    public String encodePassword(String rawPassword) {
        if (rawPassword == null || rawPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("密码不能为空");
        }

        return passwordEncoder.encode(rawPassword);
    }

    /**
     * 验证密码
     *
     * @param rawPassword 原始密码
     * @param encodedPassword 加密后的密码
     * @return 是否匹配
     */
    public boolean matches(String rawPassword, String encodedPassword) {
        if (rawPassword == null || encodedPassword == null) {
            return false;
        }

        try {
            return passwordEncoder.matches(rawPassword, encodedPassword);
        } catch (Exception e) {
            log.warn("密码验证失败: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 检查密码强度
     *
     * @param password 密码
     * @return 密码强度检查结果
     */
    public PasswordStrengthResult checkPasswordStrength(String password) {
        if (password == null) {
            return PasswordStrengthResult.builder()
                    .valid(false)
                    .strength(PasswordStrength.WEAK)
                    .message("密码不能为空")
                    .build();
        }

        // 检查长度
        if (password.length() < minPasswordLength) {
            return PasswordStrengthResult.builder()
                    .valid(false)
                    .strength(PasswordStrength.WEAK)
                    .message(String.format("密码长度不能少于%d位", minPasswordLength))
                    .build();
        }

        if (password.length() > maxPasswordLength) {
            return PasswordStrengthResult.builder()
                    .valid(false)
                    .strength(PasswordStrength.WEAK)
                    .message(String.format("密码长度不能超过%d位", maxPasswordLength))
                    .build();
        }

        // 检查字符要求
        boolean hasUppercase = !requireUppercase || UPPERCASE_PATTERN.matcher(password).find();
        boolean hasLowercase = !requireLowercase || LOWERCASE_PATTERN.matcher(password).find();
        boolean hasDigits = !requireDigits || DIGITS_PATTERN.matcher(password).find();
        boolean hasSpecialChars = !requireSpecialChars || SPECIAL_CHARS_PATTERN.matcher(password).find();

        if (!hasUppercase || !hasLowercase || !hasDigits || !hasSpecialChars) {
            StringBuilder message = new StringBuilder("密码必须包含：");
            if (requireUppercase && !hasUppercase) {
                message.append("大写字母、");
            }
            if (requireLowercase && !hasLowercase) {
                message.append("小写字母、");
            }
            if (requireDigits && !hasDigits) {
                message.append("数字、");
            }
            if (requireSpecialChars && !hasSpecialChars) {
                message.append("特殊字符、");
            }

            return PasswordStrengthResult.builder()
                    .valid(false)
                    .strength(PasswordStrength.WEAK)
                    .message(message.substring(0, message.length() - 1))
                    .build();
        }

        // 计算密码强度
        PasswordStrength strength = calculatePasswordStrength(password);

        return PasswordStrengthResult.builder()
                .valid(true)
                .strength(strength)
                .message(getStrengthMessage(strength))
                .build();
    }

    /**
     * 计算密码强度
     *
     * @param password 密码
     * @return 密码强度
     */
    private PasswordStrength calculatePasswordStrength(String password) {
        int score = 0;

        // 长度得分
        if (password.length() >= 8) score++;
        if (password.length() >= 12) score++;
        if (password.length() >= 16) score++;

        // 字符类型得分
        if (UPPERCASE_PATTERN.matcher(password).find()) score++;
        if (LOWERCASE_PATTERN.matcher(password).find()) score++;
        if (DIGITS_PATTERN.matcher(password).find()) score++;
        if (SPECIAL_CHARS_PATTERN.matcher(password).find()) score++;

        // 复杂度得分
        if (password.length() >= 8 && containsMultipleCharacterTypes(password)) score++;

        // 根据得分确定强度
        if (score >= 7) return PasswordStrength.VERY_STRONG;
        if (score >= 5) return PasswordStrength.STRONG;
        if (score >= 3) return PasswordStrength.MEDIUM;
        return PasswordStrength.WEAK;
    }

    /**
     * 检查是否包含多种字符类型
     *
     * @param password 密码
     * @return 是否包含多种字符类型
     */
    private boolean containsMultipleCharacterTypes(String password) {
        int types = 0;
        if (UPPERCASE_PATTERN.matcher(password).find()) types++;
        if (LOWERCASE_PATTERN.matcher(password).find()) types++;
        if (DIGITS_PATTERN.matcher(password).find()) types++;
        if (SPECIAL_CHARS_PATTERN.matcher(password).find()) types++;
        return types >= 3;
    }

    /**
     * 获取强度描述消息
     *
     * @param strength 密码强度
     * @return 描述消息
     */
    private String getStrengthMessage(PasswordStrength strength) {
        switch (strength) {
            case VERY_STRONG:
                return "密码强度非常高";
            case STRONG:
                return "密码强度高";
            case MEDIUM:
                return "密码强度中等";
            case WEAK:
                return "密码强度较弱";
            default:
                return "密码强度未知";
        }
    }

    /**
     * 生成随机密码
     *
     * @param length 密码长度
     * @return 随机密码
     */
    public String generateRandomPassword(int length) {
        if (length < minPasswordLength) {
            length = minPasswordLength;
        }
        if (length > maxPasswordLength) {
            length = maxPasswordLength;
        }

        String upperChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        String lowerChars = "abcdefghijklmnopqrstuvwxyz";
        String digits = "0123456789";
        String specialChars = "!@#$%^&*()_+-=[]{}|";
        String allChars = upperChars + lowerChars + digits + specialChars;

        StringBuilder password = new StringBuilder();

        // 确保至少包含每种要求的字符类型
        if (requireUppercase) {
            password.append(upperChars.charAt(secureRandom.nextInt(upperChars.length())));
        }
        if (requireLowercase) {
            password.append(lowerChars.charAt(secureRandom.nextInt(lowerChars.length())));
        }
        if (requireDigits) {
            password.append(digits.charAt(secureRandom.nextInt(digits.length())));
        }
        if (requireSpecialChars) {
            password.append(specialChars.charAt(secureRandom.nextInt(specialChars.length())));
        }

        // 填充剩余长度
        for (int i = password.length(); i < length; i++) {
            password.append(allChars.charAt(secureRandom.nextInt(allChars.length())));
        }

        // 打乱字符顺序
        return shuffleString(password.toString());
    }

    /**
     * 打乱字符串顺序
     *
     * @param str 原始字符串
     * @return 打乱后的字符串
     */
    private String shuffleString(String str) {
        char[] chars = str.toCharArray();
        for (int i = chars.length - 1; i > 0; i--) {
            int j = secureRandom.nextInt(i + 1);
            char temp = chars[i];
            chars[i] = chars[j];
            chars[j] = temp;
        }
        return new String(chars);
    }

    /**
     * 密码强度枚举
     */
    public enum PasswordStrength {
        WEAK,          // 弱
        MEDIUM,        // 中等
        STRONG,        // 强
        VERY_STRONG    // 非常强
    }

    /**
     * 密码强度检查结果
     */
    @lombok.Builder
    @lombok.Data
    public static class PasswordStrengthResult {
        private boolean valid;           // 是否有效
        private PasswordStrength strength; // 强度等级
        private String message;          // 描述消息
    }
}