/*
 * Copyright 2024 PP Payment Platform
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.pp.common.util;

import org.springframework.util.StringUtils;

import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 分片工具类
 *
 * 提供常用的分片计算、路由判断等功能
 *
 * @author PP Payment Platform Team
 * @since 2024-01-01
 */
public final class ShardingUtil {

    private static final int DEFAULT_SHARDING_COUNT = 4;
    private static final String MONTH_PATTERN = "yyyyMM";
    private static final String DAY_PATTERN = "yyyyMMdd";
    private static final SimpleDateFormat MONTH_FORMAT = new SimpleDateFormat(MONTH_PATTERN);
    private static final SimpleDateFormat DAY_FORMAT = new SimpleDateFormat(DAY_PATTERN);
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern(MONTH_PATTERN);
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern(DAY_PATTERN);

    private ShardingUtil() {
        // 工具类，禁止实例化
    }

    /**
     * 根据商户ID计算分片索引（哈希算法）
     *
     * @param merchantId 商户ID
     * @return 分片索引
     */
    public static int calculateShardIndexByMerchantId(Long merchantId) {
        return calculateShardIndexByMerchantId(merchantId, DEFAULT_SHARDING_COUNT);
    }

    /**
     * 根据商户ID计算分片索引（哈希算法）
     *
     * @param merchantId 商户ID
     * @param shardingCount 分片数量
     * @return 分片索引
     */
    public static int calculateShardIndexByMerchantId(Long merchantId, int shardingCount) {
        if (merchantId == null) {
            throw new IllegalArgumentException("merchantId cannot be null");
        }
        return Math.abs(merchantId.hashCode()) % shardingCount;
    }

    /**
     * 根据商户ID计算分片索引（取模算法）
     *
     * @param merchantId 商户ID
     * @return 分片索引
     */
    public static int calculateShardIndexByMerchantIdMod(Long merchantId) {
        return calculateShardIndexByMerchantIdMod(merchantId, DEFAULT_SHARDING_COUNT);
    }

    /**
     * 根据商户ID计算分片索引（取模算法）
     *
     * @param merchantId 商户ID
     * @param shardingCount 分片数量
     * @return 分片索引
     */
    public static int calculateShardIndexByMerchantIdMod(Long merchantId, int shardingCount) {
        if (merchantId == null) {
            throw new IllegalArgumentException("merchantId cannot be null");
        }
        return (int) (Math.abs(merchantId) % shardingCount);
    }

    /**
     * 计算数据库名称
     *
     * @param shardIndex 分片索引
     * @return 数据库名称
     */
    public static String calculateDatabaseName(int shardIndex) {
        return String.format("payment_db_%d", shardIndex);
    }

    /**
     * 计算数据库名称
     *
     * @param merchantId 商户ID
     * @return 数据库名称
     */
    public static String calculateDatabaseNameByMerchantId(Long merchantId) {
        int shardIndex = calculateShardIndexByMerchantId(merchantId);
        return calculateDatabaseName(shardIndex);
    }

    /**
     * 计算数据库名称（取模算法）
     *
     * @param merchantId 商户ID
     * @return 数据库名称
     */
    public static String calculateDatabaseNameByMerchantIdMod(Long merchantId) {
        int shardIndex = calculateShardIndexByMerchantIdMod(merchantId);
        return calculateDatabaseName(shardIndex);
    }

    /**
     * 计算表名后缀（按月）
     *
     * @param date 日期
     * @return 表名后缀
     */
    public static String calculateTableSuffixByMonth(Date date) {
        if (date == null) {
            throw new IllegalArgumentException("date cannot be null");
        }
        return MONTH_FORMAT.format(date);
    }

    /**
     * 计算表名后缀（按月）
     *
     * @param localDateTime 本地日期时间
     * @return 表名后缀
     */
    public static String calculateTableSuffixByMonth(LocalDateTime localDateTime) {
        if (localDateTime == null) {
            throw new IllegalArgumentException("localDateTime cannot be null");
        }
        return localDateTime.format(MONTH_FORMATTER);
    }

    /**
     * 计算表名后缀（按天）
     *
     * @param date 日期
     * @return 表名后缀
     */
    public static String calculateTableSuffixByDay(Date date) {
        if (date == null) {
            throw new IllegalArgumentException("date cannot be null");
        }
        return DAY_FORMAT.format(date);
    }

    /**
     * 计算表名后缀（按天）
     *
     * @param localDateTime 本地日期时间
     * @return 表名后缀
     */
    public static String calculateTableSuffixByDay(LocalDateTime localDateTime) {
        if (localDateTime == null) {
            throw new IllegalArgumentException("localDateTime cannot be null");
        }
        return localDateTime.format(DAY_FORMATTER);
    }

    /**
     * 计算完整表名（按月分表）
     *
     * @param baseTableName 基础表名
     * @param date 日期
     * @return 完整表名
     */
    public static String calculateFullTableNameByMonth(String baseTableName, Date date) {
        if (!StringUtils.hasText(baseTableName)) {
            throw new IllegalArgumentException("baseTableName cannot be null or empty");
        }
        String suffix = calculateTableSuffixByMonth(date);
        return String.format("%s_%s", baseTableName, suffix);
    }

    /**
     * 计算完整表名（按月分表）
     *
     * @param baseTableName 基础表名
     * @param localDateTime 本地日期时间
     * @return 完整表名
     */
    public static String calculateFullTableNameByMonth(String baseTableName, LocalDateTime localDateTime) {
        if (!StringUtils.hasText(baseTableName)) {
            throw new IllegalArgumentException("baseTableName cannot be null or empty");
        }
        String suffix = calculateTableSuffixByMonth(localDateTime);
        return String.format("%s_%s", baseTableName, suffix);
    }

    /**
     * 计算完整表名（按天分表）
     *
     * @param baseTableName 基础表名
     * @param date 日期
     * @return 完整表名
     */
    public static String calculateFullTableNameByDay(String baseTableName, Date date) {
        if (!StringUtils.hasText(baseTableName)) {
            throw new IllegalArgumentException("baseTableName cannot be null or empty");
        }
        String suffix = calculateTableSuffixByDay(date);
        return String.format("%s_%s", baseTableName, suffix);
    }

    /**
     * 计算完整表名（按天分表）
     *
     * @param baseTableName 基础表名
     * @param localDateTime 本地日期时间
     * @return 完整表名
     */
    public static String calculateFullTableNameByDay(String baseTableName, LocalDateTime localDateTime) {
        if (!StringUtils.hasText(baseTableName)) {
            throw new IllegalArgumentException("baseTableName cannot be null or empty");
        }
        String suffix = calculateTableSuffixByDay(localDateTime);
        return String.format("%s_%s", baseTableName, suffix);
    }

    /**
     * 生成所有分片数据库名称
     *
     * @param shardingCount 分片数量
     * @return 数据库名称列表
     */
    public static List<String> generateAllDatabaseNames(int shardingCount) {
        return IntStream.range(0, shardingCount)
            .mapToObj(ShardingUtil::calculateDatabaseName)
            .collect(Collectors.toList());
    }

    /**
     * 生成所有分片数据库名称（默认分片数量）
     *
     * @return 数据库名称列表
     */
    public static List<String> generateAllDatabaseNames() {
        return generateAllDatabaseNames(DEFAULT_SHARDING_COUNT);
    }

    /**
     * 生成月度表名后缀列表
     *
     * @param year 年份
     * @param month 起始月份（1-12）
     * @param count 生成数量
     * @return 表名后缀列表
     */
    public static List<String> generateMonthlyTableSuffixes(int year, int month, int count) {
        LocalDateTime startTime = LocalDateTime.of(year, month, 1, 0, 0);
        return IntStream.range(0, count)
            .mapToObj(i -> startTime.plusMonths(i).format(MONTH_FORMATTER))
            .collect(Collectors.toList());
    }

    /**
     * 生成年度月度表名后缀列表
     *
     * @param year 年份
     * @return 表名后缀列表
     */
    public static List<String> generateMonthlyTableSuffixes(int year) {
        return generateMonthlyTableSuffixes(year, 1, 12);
    }

    /**
     * 生成日度表名后缀列表
     *
     * @param year 年份
     * @param month 月份（1-12）
     * @return 表名后缀列表
     */
    public static List<String> generateDailyTableSuffixes(int year, int month) {
        LocalDateTime startTime = LocalDateTime.of(year, month, 1, 0, 0);
        LocalDateTime endTime = startTime.plusMonths(1);

        List<String> suffixes = new ArrayList<>();
        LocalDateTime current = startTime;
        while (current.isBefore(endTime)) {
            suffixes.add(current.format(DAY_FORMATTER));
            current = current.plusDays(1);
        }
        return suffixes;
    }

    /**
     * 判断是否需要跨分片查询
     *
     * @param merchantIds 商户ID列表
     * @return 是否跨分片
     */
    public static boolean isCrossShardQuery(List<Long> merchantIds) {
        if (merchantIds == null || merchantIds.isEmpty()) {
            return false;
        }

        // 如果只有一个商户ID，肯定不需要跨分片
        if (merchantIds.size() == 1) {
            return false;
        }

        // 计算所有商户ID的分片索引
        Set<Integer> shardIndices = merchantIds.stream()
            .map(ShardingUtil::calculateShardIndexByMerchantId)
            .collect(Collectors.toSet());

        // 如果分片索引数量大于1，则需要跨分片查询
        return shardIndices.size() > 1;
    }

    /**
     * 按分片分组商户ID
     *
     * @param merchantIds 商户ID列表
     * @return 分片索引到商户ID列表的映射
     */
    public static Map<Integer, List<Long>> groupMerchantIdsByShard(List<Long> merchantIds) {
        if (merchantIds == null || merchantIds.isEmpty()) {
            return Collections.emptyMap();
        }

        return merchantIds.stream()
            .collect(Collectors.groupingBy(ShardingUtil::calculateShardIndexByMerchantId));
    }

    /**
     * 生成分片路由信息
     *
     * @param merchantId 商户ID
     * @return 分片路由信息
     */
    public static ShardingRoute generateShardingRoute(Long merchantId) {
        return generateShardingRoute(merchantId, DEFAULT_SHARDING_COUNT);
    }

    /**
     * 生成分片路由信息
     *
     * @param merchantId 商户ID
     * @param shardingCount 分片数量
     * @return 分片路由信息
     */
    public static ShardingRoute generateShardingRoute(Long merchantId, int shardingCount) {
        if (merchantId == null) {
            throw new IllegalArgumentException("merchantId cannot be null");
        }

        int shardIndex = calculateShardIndexByMerchantId(merchantId, shardingCount);
        String databaseName = calculateDatabaseName(shardIndex);

        return ShardingRoute.builder()
            .merchantId(merchantId)
            .shardIndex(shardIndex)
            .databaseName(databaseName)
            .shardingCount(shardingCount)
            .build();
    }

    /**
     * 分片路由信息
     */
    public static class ShardingRoute {
        private Long merchantId;
        private int shardIndex;
        private String databaseName;
        private int shardingCount;

        public static Builder builder() {
            return new Builder();
        }

        // Getters and Setters
        public Long getMerchantId() {
            return merchantId;
        }

        public void setMerchantId(Long merchantId) {
            this.merchantId = merchantId;
        }

        public int getShardIndex() {
            return shardIndex;
        }

        public void setShardIndex(int shardIndex) {
            this.shardIndex = shardIndex;
        }

        public String getDatabaseName() {
            return databaseName;
        }

        public void setDatabaseName(String databaseName) {
            this.databaseName = databaseName;
        }

        public int getShardingCount() {
            return shardingCount;
        }

        public void setShardingCount(int shardingCount) {
            this.shardingCount = shardingCount;
        }

        @Override
        public String toString() {
            return String.format("ShardingRoute{merchantId=%d, shardIndex=%d, databaseName='%s', shardingCount=%d}",
                merchantId, shardIndex, databaseName, shardingCount);
        }

        public static class Builder {
            private final ShardingRoute route = new ShardingRoute();

            public Builder merchantId(Long merchantId) {
                route.merchantId = merchantId;
                return this;
            }

            public Builder shardIndex(int shardIndex) {
                route.shardIndex = shardIndex;
                return this;
            }

            public Builder databaseName(String databaseName) {
                route.databaseName = databaseName;
                return this;
            }

            public Builder shardingCount(int shardingCount) {
                route.shardingCount = shardingCount;
                return this;
            }

            public ShardingRoute build() {
                Objects.requireNonNull(route.merchantId, "merchantId is required");
                Objects.requireNonNull(route.databaseName, "databaseName is required");
                return route;
            }
        }
    }

    /**
     * 获取默认分片数量
     *
     * @return 默认分片数量
     */
    public static int getDefaultShardingCount() {
        return DEFAULT_SHARDING_COUNT;
    }

    /**
     * 获取月度格式化器
     *
     * @return 月度格式化器
     */
    public static SimpleDateFormat getMonthFormat() {
        return (SimpleDateFormat) MONTH_FORMAT.clone();
    }

    /**
     * 获取日度格式化器
     *
     * @return 日度格式化器
     */
    public static SimpleDateFormat getDayFormat() {
        return (SimpleDateFormat) DAY_FORMAT.clone();
    }

    /**
     * 将Date转换为LocalDateTime
     *
     * @param date 日期
     * @return 本地日期时间
     */
    public static LocalDateTime toLocalDateTime(Date date) {
        if (date == null) {
            return null;
        }
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    /**
     * 将LocalDateTime转换为Date
     *
     * @param localDateTime 本地日期时间
     * @return 日期
     */
    public static Date toDate(LocalDateTime localDateTime) {
        if (localDateTime == null) {
            return null;
        }
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }
}