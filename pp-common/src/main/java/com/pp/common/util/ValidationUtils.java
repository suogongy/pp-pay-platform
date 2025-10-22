package com.pp.common.util;

import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 验证工具类
 * 提供常用的数据验证方法
 *
 * @author PP Team
 * @version 1.0.0
 */
@Slf4j
public class ValidationUtils {

    // 正则表达式模式
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$"
    );
    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "^[1][3-9]\\d{9}$"
    );
    private static final Pattern ID_CARD_PATTERN = Pattern.compile(
            "^[1-9]\\d{5}(18|19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[0-9Xx]$"
    );
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)[a-zA-Z\\d@$!%*?&]{8,}$"
    );

    /**
     * 检查字符串是否为空或null
     */
    public static boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }

    /**
     * 检查字符串是否不为空
     */
    public static boolean isNotEmpty(String str) {
        return !isEmpty(str);
    }

    /**
     * 检查数组是否为空或null
     */
    public static boolean isEmpty(Object[] array) {
        return array == null || array.length == 0;
    }

    /**
     * 检查数组是否不为空
     */
    public static boolean isNotEmpty(Object[] array) {
        return !isEmpty(array);
    }

    /**
     * 检查集合是否为空或null
     */
    public static boolean isEmpty(Collection<?> collection) {
        return collection == null || collection.isEmpty();
    }

    /**
     * 检查集合是否不为空
     */
    public static boolean isNotEmpty(Collection<?> collection) {
        return !isEmpty(collection);
    }

    /**
     * 检查Map是否为空或null
     */
    public static boolean isEmpty(Map<?, ?> map) {
        return map == null || map.isEmpty();
    }

    /**
     * 检查Map是否不为空
     */
    public static boolean isNotEmpty(Map<?, ?> map) {
        return !isEmpty(map);
    }

    /**
     * 验证邮箱格式
     */
    public static boolean isValidEmail(String email) {
        return isNotEmpty(email) && EMAIL_PATTERN.matcher(email).matches();
    }

    /**
     * 验证手机号格式
     */
    public static boolean isValidPhone(String phone) {
        return isNotEmpty(phone) && PHONE_PATTERN.matcher(phone).matches();
    }

    /**
     * 验证身份证号格式
     */
    public static boolean isValidIdCard(String idCard) {
        return isNotEmpty(idCard) && ID_CARD_PATTERN.matcher(idCard).matches();
    }

    /**
     * 验证密码格式（至少8位，包含大小写字母和数字）
     */
    public static boolean isValidPassword(String password) {
        return isNotEmpty(password) && PASSWORD_PATTERN.matcher(password).matches();
    }

    /**
     * 验证金额是否为正数
     */
    public static boolean isPositiveAmount(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * 验证金额是否为非负数
     */
    public static boolean isNonNegativeAmount(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) >= 0;
    }

    /**
     * 验证年龄是否在有效范围内
     */
    public static boolean isValidAge(Integer age) {
        return age != null && age >= 0 && age <= 150;
    }

    /**
     * 验证用户名格式（字母数字下划线，4-20位）
     */
    public static boolean isValidUsername(String username) {
        if (isEmpty(username)) {
            return false;
        }
        return username.matches("^[a-zA-Z0-9_]{4,20}$");
    }

    /**
     * 验证URL格式
     */
    public static boolean isValidUrl(String url) {
        if (isEmpty(url)) {
            return false;
        }
        return url.matches("^(https?|ftp)://[^\\s/$.?#].[^\\s]*$");
    }

    /**
     * 验证IP地址格式
     */
    public static boolean isValidIpAddress(String ip) {
        if (isEmpty(ip)) {
            return false;
        }
        return ip.matches("^((25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$");
    }

    /**
     * 验证银行卡号格式（简单验证）
     */
    public static boolean isValidBankCard(String cardNo) {
        if (isEmpty(cardNo) || !cardNo.matches("^\\d+$")) {
            return false;
        }
        return cardNo.length() >= 13 && cardNo.length() <= 19;
    }

    /**
     * 验证字符串长度
     */
    public static boolean isValidLength(String str, int minLength, int maxLength) {
        if (isEmpty(str)) {
            return minLength == 0;
        }
        int length = str.length();
        return length >= minLength && length <= maxLength;
    }

    /**
     * 验证数字是否在指定范围内
     */
    public static boolean isInRange(Number number, double min, double max) {
        if (number == null) {
            return false;
        }
        double value = number.doubleValue();
        return value >= min && value <= max;
    }

    /**
     * 验证Long数字是否在指定范围内
     */
    public static boolean isInRange(Long number, long min, long max) {
        if (number == null) {
            return false;
        }
        return number >= min && number <= max;
    }

    /**
     * 验证Integer数字是否在指定范围内
     */
    public static boolean isInRange(Integer number, int min, int max) {
        if (number == null) {
            return false;
        }
        return number >= min && number <= max;
    }

    /**
     * 验证字符串是否只包含数字
     */
    public static boolean isNumeric(String str) {
        return isNotEmpty(str) && str.matches("^\\d+$");
    }

    /**
     * 验证字符串是否只包含字母
     */
    public static boolean isAlphabetic(String str) {
        return isNotEmpty(str) && str.matches("^[a-zA-Z]+$");
    }

    /**
     * 验证字符串是否只包含字母和数字
     */
    public static boolean isAlphanumeric(String str) {
        return isNotEmpty(str) && str.matches("^[a-zA-Z0-9]+$");
    }

    /**
     * 验证字符串是否为中文字符
     */
    public static boolean isChinese(String str) {
        return isNotEmpty(str) && str.matches("^[\\u4e00-\\u9fa5]+$");
    }

    /**
     * 验证时间戳是否合理（不能是未来时间，不能太旧）
     */
    public static boolean isValidTimestamp(long timestamp, long maxPastMillis) {
        long now = System.currentTimeMillis();
        return timestamp <= now && (now - timestamp) <= maxPastMillis;
    }
}