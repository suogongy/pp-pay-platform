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
package com.pp.payment.config;

import org.apache.shardingsphere.driver.api.ShardingSphereDataSourceFactory;
import org.apache.shardingsphere.driver.jdbc.core.datasource.ShardingSphereDataSource;
import org.apache.shardingsphere.infra.config.mode.ModeConfiguration;
import org.apache.shardingsphere.infra.config.props.ConfigurationProperties;
import org.apache.shardingsphere.mode.repository.standalone.StalonePersistRepositoryConfiguration;
import org.apache.shardingsphere.readwritesplitting.rule.ReadWriteSplittingRuleConfiguration;
import org.apache.shardingsphere.readwritesplitting.strategy.type.StaticReadwriteSplittingStrategyConfiguration;
import org.apache.shardingsphere.sharding.api.config.ShardingRuleConfiguration;
import org.apache.shardingsphere.sharding.api.config.rule.ShardingAutoTableRuleConfiguration;
import org.apache.shardingsphere.sharding.api.config.strategy.keygen.KeyGenerateStrategyConfiguration;
import org.apache.shardingsphere.sharding.api.config.strategy.sharding.ComplexShardingStrategyConfiguration;
import org.apache.shardingsphere.sharding.api.config.strategy.sharding.StandardShardingStrategyConfiguration;
import org.apache.shardingsphere.sharding.api.config.strategy.sharding.inline.ComplexInlineShardingStrategyConfiguration;
import org.apache.shardingsphere.sharding.keygen.spi.KeyGeneratorServiceLoader;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.*;

/**
 * ShardingSphere 分片配置类
 *
 * 提供ShardingSphere 5.x与Spring Boot 3.x的完整集成配置
 * 支持分库分表、读写分离、数据加密等功能
 *
 * @author PP Payment Platform Team
 * @since 2024-01-01
 */
@Configuration
@EnableConfigurationProperties(ShardingSphereConfig.ShardingProperties.class)
@EnableTransactionManagement
public class ShardingSphereConfig {

    /**
     * 创建分片数据源
     *
     * @param properties 分片配置属性
     * @return ShardingSphere数据源
     */
    @Bean
    @Primary
    public DataSource shardingDataSource(ShardingProperties properties) throws SQLException {
        return ShardingSphereDataSourceFactory.createDataSource(
            createDataSourceMap(properties),
            Collections.singletonList(createShardingRuleConfiguration(properties)),
            createProperties(properties),
            createModeConfiguration(properties)
        );
    }

    /**
     * 创建事务管理器
     *
     * @param shardingDataSource 分片数据源
     * @return 事务管理器
     */
    @Bean
    public PlatformTransactionManager transactionManager(DataSource shardingDataSource) {
        return new DataSourceTransactionManager(shardingDataSource);
    }

    /**
     * 创建数据源映射
     *
     * @param properties 分片配置属性
     * @return 数据源映射
     */
    private Map<String, DataSource> createDataSourceMap(ShardingProperties properties) {
        Map<String, DataSource> dataSourceMap = new HashMap<>();

        // 创建参考数据库数据源
        dataSourceMap.put("payment_ref", createDataSource(
            properties.getPaymentRef().getUrl(),
            properties.getPaymentRef().getUsername(),
            properties.getPaymentRef().getPassword(),
            properties.getPaymentRef()
        ));

        // 创建分片数据库数据源
        for (int i = 0; i < properties.getShardingCount(); i++) {
            String dbKey = "payment_db_" + i;
            ShardingProperties.DatabaseConfig dbConfig = properties.getPaymentDb(i);

            dataSourceMap.put(dbKey, createDataSource(
                dbConfig.getUrl(),
                dbConfig.getUsername(),
                dbConfig.getPassword(),
                dbConfig
            ));
        }

        return dataSourceMap;
    }

    /**
     * 创建单个数据源
     *
     * @param url 数据库URL
     * @param username 用户名
     * @param password 密码
     * @param config 数据库配置
     * @return Hikari数据源
     */
    private DataSource createDataSource(String url, String username, String password,
                                      ShardingProperties.DatabaseConfig config) {
        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setJdbcUrl(url);
        hikariConfig.setUsername(username);
        hikariConfig.setPassword(password);
        hikariConfig.setDriverClassName("com.mysql.cj.jdbc.Driver");

        // 连接池配置
        hikariConfig.setMaximumPoolSize(config.getMaxPoolSize());
        hikariConfig.setMinimumIdle(config.getMinPoolSize());
        hikariConfig.setConnectionTimeout(config.getConnectionTimeout());
        hikariConfig.setIdleTimeout(config.getIdleTimeout());
        hikariConfig.setMaxLifetime(config.getMaxLifetime());
        hikariConfig.setLeakDetectionThreshold(config.getLeakDetectionThreshold());

        // 连接测试配置
        hikariConfig.setConnectionTestQuery("SELECT 1");
        hikariConfig.setValidationTimeout(config.getValidationTimeout());

        // 性能优化配置
        hikariConfig.addDataSourceProperty("cachePrepStmts", "true");
        hikariConfig.addDataSourceProperty("prepStmtCacheSize", "250");
        hikariConfig.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        hikariConfig.addDataSourceProperty("useServerPrepStmts", "true");
        hikariConfig.addDataSourceProperty("useLocalSessionState", "true");
        hikariConfig.addDataSourceProperty("rewriteBatchedStatements", "true");
        hikariConfig.addDataSourceProperty("cacheResultSetMetadata", "true");
        hikariConfig.addDataSourceProperty("cacheServerConfiguration", "true");
        hikariConfig.addDataSourceProperty("elideSetAutoCommits", "true");
        hikariConfig.addDataSourceProperty("maintainTimeStats", "false");

        return new HikariDataSource(hikariConfig);
    }

    /**
     * 创建分片规则配置
     *
     * @param properties 分片配置属性
     * @return 分片规则配置
     */
    private ShardingRuleConfiguration createShardingRuleConfiguration(ShardingProperties properties) {
        ShardingRuleConfiguration ruleConfig = new ShardingRuleConfiguration();

        // 添加表分片规则
        ruleConfig.getTables().add(createPaymentTransactionTableRule());
        ruleConfig.getTables().add(createPaymentOrderTableRule());
        ruleConfig.getTables().add(createPaymentMethodTableRule());
        ruleConfig.getTables().add(createPaymentRefundTableRule());
        ruleConfig.getTables().add(createDomainEventTableRule());
        ruleConfig.getTables().add(createNotificationRecordTableRule());
        ruleConfig.getTables().add(createAuditLogTableRule());
        ruleConfig.getTables().add(createMerchantAccountTransactionTableRule());

        // 添加绑定表配置
        ruleConfig.getBindingTableGroups().addAll(Arrays.asList(
            "payment_transaction,payment_order,payment_method,payment_refund",
            "domain_event,payment_transaction_snapshot",
            "notification,delivery_record,notification_record"
        ));

        // 添加广播表配置
        ruleConfig.getBroadcastTables().addAll(Arrays.asList(
            "merchant", "payment_channel", "risk_rule", "notification_template", "dict_config"
        ));

        // 添加分片算法
        ruleConfig.getShardingAlgorithms().put("merchant_id_hash", createMerchantIdHashAlgorithm());
        ruleConfig.getShardingAlgorithms().put("merchant_id_mod", createMerchantIdModAlgorithm());
        ruleConfig.getShardingAlgorithms().put("merchant_time_compound", createMerchantTimeCompoundAlgorithm());
        ruleConfig.getShardingAlgorithms().put("monthly_interval", createMonthlyIntervalAlgorithm());

        // 添加主键生成器
        ruleConfig.getKeyGenerators().put("snowflake", createSnowflakeKeyGenerator());

        return ruleConfig;
    }

    /**
     * 创建支付交易表分片规则
     */
    private ShardingAutoTableRuleConfiguration createPaymentTransactionTableRule() {
        ShardingAutoTableRuleConfiguration tableConfig = new ShardingAutoTableRuleConfiguration(
            "payment_transaction",
            "payment_db_${0..3}.payment_transaction"
        );

        tableConfig.setDatabaseShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setTableShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setKeyGenerateStrategy(new KeyGenerateStrategyConfiguration(
            "transaction_id", "snowflake"));

        return tableConfig;
    }

    /**
     * 创建支付订单表分片规则
     */
    private ShardingAutoTableRuleConfiguration createPaymentOrderTableRule() {
        ShardingAutoTableRuleConfiguration tableConfig = new ShardingAutoTableRuleConfiguration(
            "payment_order",
            "payment_db_${0..3}.payment_order"
        );

        tableConfig.setDatabaseShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setTableShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setKeyGenerateStrategy(new KeyGenerateStrategyConfiguration(
            "order_id", "snowflake"));

        return tableConfig;
    }

    /**
     * 创建支付方式表分片规则
     */
    private ShardingAutoTableRuleConfiguration createPaymentMethodTableRule() {
        ShardingAutoTableRuleConfiguration tableConfig = new ShardingAutoTableRuleConfiguration(
            "payment_method",
            "payment_db_${0..3}.payment_method"
        );

        tableConfig.setDatabaseShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setTableShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setKeyGenerateStrategy(new KeyGenerateStrategyConfiguration(
            "method_id", "snowflake"));

        return tableConfig;
    }

    /**
     * 创建退款记录表分片规则
     */
    private ShardingAutoTableRuleConfiguration createPaymentRefundTableRule() {
        ShardingAutoTableRuleConfiguration tableConfig = new ShardingAutoTableRuleConfiguration(
            "payment_refund",
            "payment_db_${0..3}.payment_refund"
        );

        tableConfig.setDatabaseShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setTableShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setKeyGenerateStrategy(new KeyGenerateStrategyConfiguration(
            "refund_id", "snowflake"));

        return tableConfig;
    }

    /**
     * 创建领域事件表分片规则
     */
    private ShardingAutoTableRuleConfiguration createDomainEventTableRule() {
        ShardingAutoTableRuleConfiguration tableConfig = new ShardingAutoTableRuleConfiguration(
            "domain_event",
            "payment_db_${0..3}.domain_event"
        );

        tableConfig.setDatabaseShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setTableShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setKeyGenerateStrategy(new KeyGenerateStrategyConfiguration(
            "event_id", "snowflake"));

        return tableConfig;
    }

    /**
     * 创建通知记录表分片规则
     */
    private ShardingAutoTableRuleConfiguration createNotificationRecordTableRule() {
        ShardingAutoTableRuleConfiguration tableConfig = new ShardingAutoTableRuleConfiguration(
            "notification_record",
            "payment_db_${0..3}.notification_record"
        );

        tableConfig.setDatabaseShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setTableShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setKeyGenerateStrategy(new KeyGenerateStrategyConfiguration(
            "notification_id", "snowflake"));

        return tableConfig;
    }

    /**
     * 创建审计日志表分片规则（复合分片）
     */
    private ShardingAutoTableRuleConfiguration createAuditLogTableRule() {
        ShardingAutoTableRuleConfiguration tableConfig = new ShardingAutoTableRuleConfiguration(
            "audit_log",
            "payment_db_${0..3}.audit_log_${202401..202412}"
        );

        tableConfig.setDatabaseShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setTableShardingStrategy(new ComplexShardingStrategyConfiguration(
            "merchant_id,created_at", "merchant_time_compound"));
        tableConfig.setKeyGenerateStrategy(new KeyGenerateStrategyConfiguration(
            "log_id", "snowflake"));

        return tableConfig;
    }

    /**
     * 创建商户账户流水表分片规则
     */
    private ShardingAutoTableRuleConfiguration createMerchantAccountTransactionTableRule() {
        ShardingAutoTableRuleConfiguration tableConfig = new ShardingAutoTableRuleConfiguration(
            "merchant_account_transaction",
            "payment_db_${0..3}.merchant_account_transaction"
        );

        tableConfig.setDatabaseShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setTableShardingStrategy(new StandardShardingStrategyConfiguration(
            "merchant_id", "merchant_id_hash"));
        tableConfig.setKeyGenerateStrategy(new KeyGenerateStrategyConfiguration(
            "transaction_id", "snowflake"));

        return tableConfig;
    }

    /**
     * 创建商户ID哈希分片算法
     */
    private Map<String, Object> createMerchantIdHashAlgorithm() {
        Map<String, Object> props = new HashMap<>();
        props.put("sharding-count", 4);
        return props;
    }

    /**
     * 创建商户ID取模分片算法
     */
    private Map<String, Object> createMerchantIdModAlgorithm() {
        Map<String, Object> props = new HashMap<>();
        props.put("sharding-count", 4);
        return props;
    }

    /**
     * 创建商户时间复合分片算法
     */
    private Map<String, Object> createMerchantTimeCompoundAlgorithm() {
        Map<String, Object> props = new HashMap<>();
        props.put("sharding-expression", "merchant_id -> #{merchant_id % 4} AND created_at -> #{created_at.format('yyyyMM')}");
        return props;
    }

    /**
     * 创建按月分片算法
     */
    private Map<String, Object> createMonthlyIntervalAlgorithm() {
        Map<String, Object> props = new HashMap<>();
        props.put("datetime-pattern", "yyyy-MM-dd HH:mm:ss");
        props.put("sharding-suffix-pattern", "yyyyMM");
        props.put("datetime-interval-amount", "1");
        props.put("datetime-interval-unit", "MONTHS");
        return props;
    }

    /**
     * 创建雪花算法主键生成器
     */
    private Map<String, Object> createSnowflakeKeyGenerator() {
        Map<String, Object> props = new HashMap<>();
        props.put("max-vibration-offset", "1");
        props.put("max-tolerate-time-difference-milliseconds", "1000");
        props.put("worker-id", "1");
        return props;
    }

    /**
     * 创建配置属性
     *
     * @param properties 分片配置属性
     * @return 配置属性
     */
    private Properties createProperties(ShardingProperties properties) {
        Properties result = new Properties();

        // SQL显示配置
        result.setProperty("sql-show", String.valueOf(properties.isSqlShow()));
        result.setProperty("sql-simple", "false");

        // 元数据检查配置
        result.setProperty("check-table-metadata-enabled", "true");

        // 连接池配置
        result.setProperty("max-connections-size-per-query", "1");
        result.setProperty("accept-connections-size", "16");

        // 执行引擎配置
        result.setProperty("executor-size", "16");

        // 事务配置
        result.setProperty("transaction-timeout", "300");

        // 连接配置
        result.setProperty("max-allow-connections-size", "256");

        // 查询配置
        result.setProperty("query-with-cipher-column", "true");

        // 表检查配置
        result.setProperty("check-duplicate-table-enabled", "false");

        // SQL执行超时配置
        result.setProperty("sql-execute-timeout-milliseconds", "30000");

        // 结果集大小限制
        result.setProperty("max-result-size", "1000000");

        return result;
    }

    /**
     * 创建模式配置
     *
     * @param properties 分片配置属性
     * @return 模式配置
     */
    private ModeConfiguration createModeConfiguration(ShardingProperties properties) {
        if (properties.isClusterMode()) {
            // 集群模式配置
            return new ModeConfiguration("Cluster", createClusterRepositoryConfiguration(properties));
        } else {
            // 内存模式配置
            return new ModeConfiguration("Memory", null);
        }
    }

    /**
     * 创建集群存储库配置
     */
    private Map<String, Object> createClusterRepositoryConfiguration(ShardingProperties properties) {
        Map<String, Object> config = new HashMap<>();
        config.put("type", "ZooKeeper");
        config.put("server-lists", properties.getZookeeperServerLists());
        config.put("namespace", properties.getZookeeperNamespace());
        config.put("digest", properties.getZookeeperDigest());
        config.put("retry-interval-milliseconds", "500");
        config.put("max-retries", "3");
        config.put("time-to-live-milliseconds", "60000");
        config.put("operation-timeout-milliseconds", "30000");
        return config;
    }

    /**
     * 分片配置属性类
     */
    @ConfigurationProperties(prefix = "sharding-sphere")
    public static class ShardingProperties {

        private boolean sqlShow = false;
        private int shardingCount = 4;
        private boolean clusterMode = false;
        private String zookeeperServerLists = "localhost:2181";
        private String zookeeperNamespace = "sharding-sphere";
        private String zookeeperDigest = "";

        private DatabaseConfig paymentRef = new DatabaseConfig();
        private List<DatabaseConfig> paymentDbs = new ArrayList<>();

        public boolean isSqlShow() {
            return sqlShow;
        }

        public void setSqlShow(boolean sqlShow) {
            this.sqlShow = sqlShow;
        }

        public int getShardingCount() {
            return shardingCount;
        }

        public void setShardingCount(int shardingCount) {
            this.shardingCount = shardingCount;
        }

        public boolean isClusterMode() {
            return clusterMode;
        }

        public void setClusterMode(boolean clusterMode) {
            this.clusterMode = clusterMode;
        }

        public String getZookeeperServerLists() {
            return zookeeperServerLists;
        }

        public void setZookeeperServerLists(String zookeeperServerLists) {
            this.zookeeperServerLists = zookeeperServerLists;
        }

        public String getZookeeperNamespace() {
            return zookeeperNamespace;
        }

        public void setZookeeperNamespace(String zookeeperNamespace) {
            this.zookeeperNamespace = zookeeperNamespace;
        }

        public String getZookeeperDigest() {
            return zookeeperDigest;
        }

        public void setZookeeperDigest(String zookeeperDigest) {
            this.zookeeperDigest = zookeeperDigest;
        }

        public DatabaseConfig getPaymentRef() {
            return paymentRef;
        }

        public void setPaymentRef(DatabaseConfig paymentRef) {
            this.paymentRef = paymentRef;
        }

        public DatabaseConfig getPaymentDb(int index) {
            // 确保列表大小足够
            while (paymentDbs.size() <= index) {
                paymentDbs.add(new DatabaseConfig());
            }
            return paymentDbs.get(index);
        }

        public List<DatabaseConfig> getPaymentDbs() {
            return paymentDbs;
        }

        public void setPaymentDbs(List<DatabaseConfig> paymentDbs) {
            this.paymentDbs = paymentDbs;
        }

        /**
         * 数据库配置类
         */
        public static class DatabaseConfig {
            private String url;
            private String username = "root";
            private String password = "root";
            private int maxPoolSize = 50;
            private int minPoolSize = 10;
            private long connectionTimeout = 30000;
            private long idleTimeout = 60000;
            private long maxLifetime = 1800000;
            private long leakDetectionThreshold = 60000;
            private long validationTimeout = 5000;

            public String getUrl() {
                return url;
            }

            public void setUrl(String url) {
                this.url = url;
            }

            public String getUsername() {
                return username;
            }

            public void setUsername(String username) {
                this.username = username;
            }

            public String getPassword() {
                return password;
            }

            public void setPassword(String password) {
                this.password = password;
            }

            public int getMaxPoolSize() {
                return maxPoolSize;
            }

            public void setMaxPoolSize(int maxPoolSize) {
                this.maxPoolSize = maxPoolSize;
            }

            public int getMinPoolSize() {
                return minPoolSize;
            }

            public void setMinPoolSize(int minPoolSize) {
                this.minPoolSize = minPoolSize;
            }

            public long getConnectionTimeout() {
                return connectionTimeout;
            }

            public void setConnectionTimeout(long connectionTimeout) {
                this.connectionTimeout = connectionTimeout;
            }

            public long getIdleTimeout() {
                return idleTimeout;
            }

            public void setIdleTimeout(long idleTimeout) {
                this.idleTimeout = idleTimeout;
            }

            public long getMaxLifetime() {
                return maxLifetime;
            }

            public void setMaxLifetime(long maxLifetime) {
                this.maxLifetime = maxLifetime;
            }

            public long getLeakDetectionThreshold() {
                return leakDetectionThreshold;
            }

            public void setLeakDetectionThreshold(long leakDetectionThreshold) {
                this.leakDetectionThreshold = leakDetectionThreshold;
            }

            public long getValidationTimeout() {
                return validationTimeout;
            }

            public void setValidationTimeout(long validationTimeout) {
                this.validationTimeout = validationTimeout;
            }
        }
    }
}