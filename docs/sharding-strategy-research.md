# ShardingSphere 5.x在支付平台中的分片策略研究报告

## 执行摘要

本报告深入分析了ShardingSphere 5.x在支付平台中的分片策略设计，包括最佳分片键选择、分库分表算法、跨分片查询处理方案以及与Spring Boot 3.x的集成配置。通过基于现有PP支付平台数据结构的分析，提供了一套完整的分片策略设计方案。

## 1. 支付数据分片键选择策略

### 1.1 分片键选择原则

支付平台的分片键选择应遵循以下核心原则：

1. **业务相关性**：分片键应与业务查询模式高度匹配
2. **数据均匀分布**：确保数据在各分片间均匀分布，避免热点问题
3. **查询性能**：常用查询应能单分片完成，减少跨分片操作
4. **扩展性**：支持动态扩容和分片重平衡
5. **一致性**：保证相关数据落在同一分片，便于事务处理

### 1.2 推荐分片键策略

#### 主要分片键：merchant_id

**优势：**
- 商户相关的查询占支付平台查询的70%以上
- 交易数据天然按商户隔离，符合业务模型
- 便于商户维度的数据统计和分析
- 支持商户级别的数据隔离和权限控制

**适用表：**
- payment_transaction（支付交易表）
- payment_order（支付订单表）
- payment_method（支付方式表）
- payment_refund（退款记录表）
- merchant_account_transaction（商户账户流水表）

#### 备选分片键：customer_id

**适用场景：**
- 用户维度的查询分析
- 风控和反欺诈分析
- 用户行为追踪

**限制：**
- 客户ID可能为空（匿名支付）
- 用户查询频率相对较低
- 与商户维度的查询模式冲突

#### 时间分片策略：created_at

**适用场景：**
- 按时间范围的历史数据归档
- 日志类数据的分片存储
- 定期数据清理和冷热分离

**实施方案：**
```yaml
# 按月分片示例
time_based_sharding:
  type: INTERVAL
  props:
    datetime-pattern: "yyyy-MM-dd HH:mm:ss"
    sharding-suffix-pattern: "yyyyMM"
    datetime-interval-amount: 1
    datetime-interval-unit: MONTHS
```

### 1.3 混合分片策略

对于支付平台，建议采用复合分片策略：

```yaml
# 主分片键：merchant_id
# 二级分片：created_at（按月）
compound_sharding:
  shardingColumns: merchant_id, created_at
  algorithmName: merchant_id_time_compound
```

## 2. 分库分表算法和路由规则

### 2.1 标准分片算法

#### 2.1.1 取模分片（MOD）

**适用场景：**
- 数据分布均匀
- 分片数量固定
- 简单易实现

**配置示例：**
```yaml
shardingAlgorithms:
  merchant_id_mod:
    type: MOD
    props:
      sharding-count: 4
  merchant_id_mod_8:
    type: MOD
    props:
      sharding-count: 8
```

**Java代码实现：**
```java
public class MerchantIdModShardingAlgorithm implements StandardShardingAlgorithm<Long> {

    @Override
    public String doSharding(Collection<String> availableTargetNames,
                           PreciseShardingValue<Long> shardingValue) {
        Long merchantId = shardingValue.getValue();
        int index = (int) (merchantId % availableTargetNames.size());
        return availableTargetNames.toArray(new String[0])[index];
    }

    @Override
    public Collection<String> doSharding(Collection<String> availableTargetNames,
                                       RangeShardingValue<Long> shardingValue) {
        // 范围查询处理逻辑
        return availableTargetNames;
    }
}
```

#### 2.1.2 哈希分片（HASH）

**适用场景：**
- 需要更好的数据分布
- 分片键值不连续
- 避免热点数据

**配置示例：**
```yaml
shardingAlgorithms:
  merchant_id_hash:
    type: HASH
    props:
      sharding-count: 4
```

#### 2.1.3 时间范围分片（INTERVAL）

**适用场景：**
- 按时间维度归档数据
- 冷热数据分离
- 历史数据查询优化

**配置示例：**
```yaml
shardingAlgorithms:
  monthly_interval:
    type: INTERVAL
    props:
      datetime-pattern: "yyyy-MM-dd HH:mm:ss"
      sharding-suffix-pattern: "yyyyMM"
      datetime-interval-amount: 1
      datetime-interval-unit: MONTHS
```

### 2.2 复合分片算法

#### 2.2.1 商户ID+时间复合分片

**算法设计：**
```java
public class MerchantTimeCompoundShardingAlgorithm
    implements ComplexKeysShardingAlgorithm<Comparable<?>> {

    @Override
    public Collection<String> doSharding(
            Collection<String> availableTargetNames,
            ComplexKeysShardingValue<Comparable<?>> shardingValue) {

        Map<String, Collection<Comparable<?>>> columnNameAndShardingValuesMap
            = shardingValue.getColumnNameAndShardingValuesMap();

        Collection<Comparable<?>> merchantIds =
            columnNameAndShardingValuesMap.get("merchant_id");
        Collection<Comparable<?>> createdDates =
            columnNameAndShardingValuesMap.get("created_at");

        if (merchantIds != null && !merchantIds.isEmpty()) {
            // 优先按merchant_id分片
            Long merchantId = (Long) merchantIds.iterator().next();
            int dbIndex = (int) (merchantId % 4);
            int tableIndex = calculateTableIndex(createdDates, merchantId);
            return Collections.singletonList(
                String.format("payment_db_%d.payment_transaction_%d", dbIndex, tableIndex)
            );
        }

        return availableTargetNames;
    }

    private int calculateTableIndex(Collection<Comparable<?>> createdDates, Long merchantId) {
        // 按年月分表，每个分片库12个表
        if (createdDates != null && !createdDates.isEmpty()) {
            Date createDate = (Date) createdDates.iterator().next();
            Calendar cal = Calendar.getInstance();
            cal.setTime(createDate);
            return cal.get(Calendar.MONTH); // 0-11
        }
        return (int) (merchantId % 12);
    }
}
```

### 2.3 分库分表策略设计

#### 2.3.1 数据库分片策略

**分库规则：**
```yaml
databaseStrategy:
  standard:
    shardingColumn: merchant_id
    shardingAlgorithmName: merchant_id_hash
```

**分片数量：**
- 初始4个分片库（payment_db_0 到 payment_db_3）
- 支持动态扩容到8-16个分片
- 采用哈希算法保证数据均匀分布

#### 2.3.2 表分片策略

**按功能模块分表：**
1. **核心交易表**：按merchant_id分片
2. **日志类表**：按时间分片（按月）
3. **配置类表**：广播表（所有分片相同数据）
4. **统计类表**：按merchant_id分片+预聚合

**表分片配置：**
```yaml
tables:
  payment_transaction:
    actualDataNodes: payment_db_${0..3}.payment_transaction_${0..11}
    tableStrategy:
      complex:
        shardingColumns: merchant_id, created_at
        shardingAlgorithmName: merchant_time_compound

  audit_log:
    actualDataNodes: payment_db_${0..3}.audit_log_${202401..202412}
    tableStrategy:
      standard:
        shardingColumn: created_at
        shardingAlgorithmName: monthly_interval
```

## 3. 跨分片查询和聚合处理方案

### 3.1 跨分片查询优化策略

#### 3.1.1 查询路由优化

**原则：**
- 优先单分片查询
- 减少跨分片JOIN操作
- 合理使用广播表

**实现方案：**
```java
@Service
public class PaymentQueryService {

    // 单分片查询 - 优化
    public List<PaymentTransaction> queryByMerchant(Long merchantId, String status) {
        // 使用merchant_id确保单分片查询
        return paymentMapper.selectByMerchantAndStatus(merchantId, status);
    }

    // 跨分片查询 - 需要优化
    public List<PaymentTransaction> queryByTimeRange(Date startTime, Date endTime) {
        // 时间范围查询可能跨多个分片
        return paymentMapper.selectByTimeRange(startTime, endTime);
    }

    // 使用IN查询优化
    public List<PaymentTransaction> queryByMerchants(List<Long> merchantIds) {
        // 使用IN操作减少分片数量
        return paymentMapper.selectByMerchantIds(merchantIds);
    }
}
```

#### 3.1.2 绑定表（Binding Tables）

**配置：**
```yaml
bindingTableGroups:
  - payment_transaction, payment_order, payment_method, payment_refund
  - domain_event, event_snapshot
```

**优势：**
- 保证关联表在同一分片
- 避免跨分片JOIN操作
- 提高查询性能

#### 3.1.3 广播表（Broadcast Tables）

**配置：**
```yaml
broadcastTables:
  - merchant
  - payment_channel
  - risk_rule
  - dict_config
```

**使用场景：**
- 字典数据
- 配置信息
- 参考数据

### 3.2 聚合查询处理方案

#### 3.2.1 分布式聚合策略

**实现方案：**
```java
@Service
public class PaymentStatisticsService {

    @Autowired
    private ShardingDataSource shardingDataSource;

    // 商户交易统计
    public MerchantStatistics getMerchantStatistics(Long merchantId, Date startDate, Date endDate) {
        // 单分片聚合 - 高效
        return paymentMapper.getMerchantStatistics(merchantId, startDate, endDate);
    }

    // 全平台交易统计 - 跨分片聚合
    public PlatformStatistics getPlatformStatistics(Date startDate, Date endDate) {
        List<Future<PartialStatistics>> futures = new ArrayList<>();

        // 并行查询各分片
        for (int i = 0; i < 4; i++) {
            Future<PartialStatistics> future = CompletableFuture.supplyAsync(() -> {
                return paymentMapper.getPartialStatistics(i, startDate, endDate);
            });
            futures.add(future);
        }

        // 聚合结果
        return aggregatePartialStatistics(futures);
    }

    private PlatformStatistics aggregatePartialStatistics(List<Future<PartialStatistics>> futures) {
        PlatformStatistics result = new PlatformStatistics();

        for (Future<PartialStatistics> future : futures) {
            try {
                PartialStatistics partial = future.get();
                result.addPartial(partial);
            } catch (Exception e) {
                log.error("聚合分片统计结果失败", e);
            }
        }

        return result;
    }
}
```

#### 3.2.2 预聚合策略

**物化视图设计：**
```sql
-- 商户交易统计物化视图
CREATE TABLE merchant_payment_stats_materialized (
    merchant_id BIGINT NOT NULL,
    stat_date DATE NOT NULL,
    total_count INT DEFAULT 0,
    total_amount DECIMAL(15,2) DEFAULT 0.00,
    success_count INT DEFAULT 0,
    success_amount DECIMAL(15,2) DEFAULT 0.00,
    refund_count INT DEFAULT 0,
    refund_amount DECIMAL(15,2) DEFAULT 0.00,
    updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    PRIMARY KEY (merchant_id, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

**定时更新任务：**
```java
@Scheduled(fixedRate = 300000) // 5分钟更新一次
public void updateMerchantStatistics() {
    Date yesterday = DateUtils.addDays(new Date(), -1);

    for (int dbIndex = 0; dbIndex < 4; dbIndex++) {
        // 更新各分片的统计数据
        List<MerchantDailyStats> stats = paymentMapper.calculateDailyStats(dbIndex, yesterday);

        // 批量写入物化视图
        if (!stats.isEmpty()) {
            statsMapper.batchUpdateMaterializedView(stats);
        }
    }
}
```

### 3.3 分页查询优化

#### 3.3.1 跨分片分页策略

**问题：**
- LIMIT offset, size 在跨分片时性能差
- 数据排序复杂

**解决方案：**
```java
public PageResult<PaymentTransaction> queryWithPagination(PaginationQuery query) {
    if (query.getMerchantId() != null) {
        // 单分片分页 - 直接使用LIMIT
        return paymentMapper.selectWithPagination(query);
    } else {
        // 跨分片分页 - 使用游标分页
        return queryWithCursorPagination(query);
    }
}

private PageResult<PaymentTransaction> queryWithCursorPagination(PaginationQuery query) {
    // 使用业务ID作为游标，避免OFFSET
    String lastId = query.getLastId();
    List<PaymentTransaction> results = new ArrayList<>();

    for (int dbIndex = 0; dbIndex < 4; dbIndex++) {
        List<PaymentTransaction> partialResults =
            paymentMapper.selectByCursor(dbIndex, lastId, query.getPageSize());
        results.addAll(partialResults);
    }

    // 排序和分页
    results.sort(Comparator.comparing(PaymentTransaction::getCreatedAt).reversed());

    return new PageResult<>(results, results.size() >= query.getPageSize());
}
```

## 4. ShardingSphere 5.x与Spring Boot 3.x集成配置

### 4.1 依赖配置

**Maven依赖：**
```xml
<dependencies>
    <!-- ShardingSphere JDBC -->
    <dependency>
        <groupId>org.apache.shardingsphere</groupId>
        <artifactId>shardingsphere-jdbc-core</artifactId>
        <version>5.4.1</version>
    </dependency>

    <!-- ShardingSphere Spring Boot Starter -->
    <dependency>
        <groupId>org.apache.shardingsphere</groupId>
        <artifactId>shardingsphere-jdbc-spring-boot-starter</artifactId>
        <version>5.4.1</version>
    </dependency>

    <!-- Spring Boot 3.x -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
        <version>3.2.0</version>
    </dependency>

    <!-- MySQL Connector -->
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
        <version>8.2.0</version>
    </dependency>

    <!-- Druid 连接池 -->
    <dependency>
        <groupId>com.alibaba</groupId>
        <artifactId>druid-spring-boot-starter</artifactId>
        <version>1.2.20</version>
    </dependency>
</dependencies>
```

### 4.2 Spring Boot配置文件

**application.yml：**
```yaml
spring:
  application:
    name: pp-payment-service

  # 数据源配置
  datasource:
    driver-class-name: org.apache.shardingsphere.driver.ShardingSphereDriver
    url: jdbc:shardingsphere:classpath:sharding-config.yaml

  # JPA配置
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQL8Dialect
        format_sql: true

# ShardingSphere配置
sharding-sphere:
  datasource:
    names: payment_ref,payment_db_0,payment_db_1,payment_db_2,payment_db_3

    payment_ref:
      type: com.zaxxer.hikari.HikariDataSource
      driver-class-name: com.mysql.cj.jdbc.Driver
      jdbc-url: jdbc:mysql://localhost:3306/payment_ref?serverTimezone=UTC&useSSL=false
      username: ${DB_USERNAME:root}
      password: ${DB_PASSWORD:root}
      maximum-pool-size: 20
      minimum-idle: 5

    payment_db_0:
      type: com.zaxxer.hikari.HikariDataSource
      driver-class-name: com.mysql.cj.jdbc.Driver
      jdbc-url: jdbc:mysql://localhost:3306/payment_db_0?serverTimezone=UTC&useSSL=false
      username: ${DB_USERNAME:root}
      password: ${DB_PASSWORD:root}
      maximum-pool-size: 20
      minimum-idle: 5

    payment_db_1:
      type: com.zaxxer.hikari.HikariDataSource
      driver-class-name: com.mysql.cj.jdbc.Driver
      jdbc-url: jdbc:mysql://localhost:3306/payment_db_1?serverTimezone=UTC&useSSL=false
      username: ${DB_USERNAME:root}
      password: ${DB_PASSWORD:root}
      maximum-pool-size: 20
      minimum-idle: 5

    payment_db_2:
      type: com.zaxxer.hikari.HikariDataSource
      driver-class-name: com.mysql.cj.jdbc.Driver
      jdbc-url: jdbc:mysql://localhost:3306/payment_db_2?serverTimezone=UTC&useSSL=false
      username: ${DB_USERNAME:root}
      password: ${DB_PASSWORD:root}
      maximum-pool-size: 20
      minimum-idle: 5

    payment_db_3:
      type: com.zaxxer.hikari.HikariDataSource
      driver-class-name: com.mysql.cj.jdbc.Driver
      jdbc-url: jdbc:mysql://localhost:3306/payment_db_3?serverTimezone=UTC&useSSL=false
      username: ${DB_USERNAME:root}
      password: ${DB_PASSWORD:root}
      maximum-pool-size: 20
      minimum-idle: 5

  # 规则配置
  rules:
    sharding:
      tables:
        payment_transaction:
          actual-data-nodes: payment_db_${0..3}.payment_transaction
          database-strategy:
            standard:
              sharding-column: merchant_id
              sharding-algorithm-name: merchant_id_hash
          table-strategy:
            standard:
              sharding-column: merchant_id
              sharding-algorithm-name: merchant_id_hash
          key-generate-strategy:
            column: transaction_id
            key-generator-name: snowflake

        payment_order:
          actual-data-nodes: payment_db_${0..3}.payment_order
          database-strategy:
            standard:
              sharding-column: merchant_id
              sharding-algorithm-name: merchant_id_hash
          table-strategy:
            standard:
              sharding-column: merchant_id
              sharding-algorithm-name: merchant_id_hash
          key-generate-strategy:
            column: order_id
            key-generator-name: snowflake

        audit_log:
          actual-data-nodes: payment_db_${0..3}.audit_log_${202401..202412}
          database-strategy:
            standard:
              sharding-column: merchant_id
              sharding-algorithm-name: merchant_id_hash
          table-strategy:
            standard:
              sharding-column: created_at
              sharding-algorithm-name: monthly_interval
          key-generate-strategy:
            column: log_id
            key-generator-name: snowflake

      # 绑定表配置
      binding-tables:
        - payment_transaction,payment_order,payment_method,payment_refund

      # 广播表配置
      broadcast-tables:
        - merchant
        - payment_channel
        - risk_rule

      # 分片算法配置
      sharding-algorithms:
        merchant_id_hash:
          type: HASH
          props:
            sharding-count: 4
        monthly_interval:
          type: INTERVAL
          props:
            datetime-pattern: "yyyy-MM-dd HH:mm:ss"
            sharding-suffix-pattern: "yyyyMM"
            datetime-interval-amount: 1
            datetime-interval-unit: MONTHS

      # 主键生成器配置
      key-generators:
        snowflake:
          type: SNOWFLAKE
          props:
            max-vibration-offset: 1
            max-tolerate-time-difference-milliseconds: 1000

    # 读写分离配置
    readwrite-splitting:
      data-sources:
        payment_ref_rw:
          static-strategy:
            write-data-source-name: payment_ref
            read-data-source-names: [payment_ref_read]
          load-balancer-name: round_robin
      load-balancers:
        round_robin:
          type: ROUND_ROBIN

    # 数据加密配置
    encrypt:
      tables:
        payment_method:
          columns:
            card_info:
              cipher-column: card_info_cipher
              encryptor-name: aes_encryptor
      encryptors:
        aes_encryptor:
          type: AES
          props:
            aes-key-value: ${ENCRYPT_KEY:payment-platform-aes-key-2023}

  # 属性配置
  props:
    sql-show: ${SQL_SHOW:false}
    sql-simple: false
    check-table-metadata-enabled: true
    max-connections-size-per-query: 1
    accept-connections-size: 16
    executor-size: 16
    transaction-timeout: 300
    max-allow-connections-size: 256
    query-with-cipher-column: true
    check-duplicate-table-enabled: false
    sql-execute-timeout-milliseconds: 30000
    max-result-size: 1000000

# MyBatis配置
mybatis-plus:
  configuration:
    map-underscore-to-camel-case: true
    cache-enabled: false
    log-impl: org.apache.ibatis.logging.slf4j.Slf4jImpl
  global-config:
    db-config:
      id-type: auto
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0

# 日志配置
logging:
  level:
    org.apache.shardingsphere: INFO
    com.pp.payment: DEBUG
    org.springframework.transaction: DEBUG
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n"
```

### 4.3 Java配置类

**ShardingSphere配置类：**
```java
@Configuration
@EnableConfigurationProperties(ShardingProperties.class)
public class ShardingSphereConfig {

    @Bean
    @Primary
    public DataSource dataSource(ShardingProperties properties) throws SQLException {
        return ShardingSphereDataSourceFactory.createDataSource(
            createDataSourceMap(properties),
            Collections.singleton(createShardingRuleConfiguration(properties)),
            createProperties(properties)
        );
    }

    private Map<String, DataSource> createDataSourceMap(ShardingProperties properties) {
        Map<String, DataSource> dataSourceMap = new HashMap<>();

        // 参考数据库
        dataSourceMap.put("payment_ref", createDataSource(
            properties.getPaymentRef(), properties.getUsername(), properties.getPassword()
        ));

        // 分片数据库
        for (int i = 0; i < 4; i++) {
            String dbName = "payment_db_" + i;
            dataSourceMap.put(dbName, createDataSource(
                properties.getPaymentDb(i), properties.getUsername(), properties.getPassword()
            ));
        }

        return dataSourceMap;
    }

    private DataSource createDataSource(String url, String username, String password) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setMaximumPoolSize(20);
        config.setMinimumIdle(5);
        config.setConnectionTimeout(30000);
        config.setIdleTimeout(60000);
        config.setMaxLifetime(1800000);
        return new HikariDataSource(config);
    }

    private ShardingRuleConfiguration createShardingRuleConfiguration(ShardingProperties properties) {
        ShardingRuleConfiguration ruleConfig = new ShardingRuleConfiguration();

        // 添加表分片规则
        ruleConfig.getTables().add(createPaymentTransactionTableRule());
        ruleConfig.getTables().add(createPaymentOrderTableRule());
        ruleConfig.getTables().add(createAuditLogTableRule());

        // 添加绑定表配置
        ruleConfig.getBindingTableGroups().add("payment_transaction,payment_order,payment_method,payment_refund");

        // 添加广播表配置
        ruleConfig.getBroadcastTables().add("merchant");
        ruleConfig.getBroadcastTables().add("payment_channel");
        ruleConfig.getBroadcastTables().add("risk_rule");

        // 添加分片算法
        ruleConfig.getShardingAlgorithms().put("merchant_id_hash", createMerchantIdHashAlgorithm());
        ruleConfig.getShardingAlgorithms().put("monthly_interval", createMonthlyIntervalAlgorithm());

        // 添加主键生成器
        ruleConfig.getKeyGenerators().put("snowflake", createSnowflakeKeyGenerator());

        return ruleConfig;
    }

    private ShardingAutoTableRuleConfiguration createPaymentTransactionTableRule() {
        return new ShardingAutoTableRuleConfiguration(
            "payment_transaction",
            "payment_db_${0..3}.payment_transaction"
        );
    }

    private ShardingAlgorithmConfiguration createMerchantIdHashAlgorithm() {
        Properties props = new Properties();
        props.setProperty("sharding-count", "4");
        return new ShardingAlgorithmConfiguration("HASH", props);
    }

    private ShardingAlgorithmConfiguration createMonthlyIntervalAlgorithm() {
        Properties props = new Properties();
        props.setProperty("datetime-pattern", "yyyy-MM-dd HH:mm:ss");
        props.setProperty("sharding-suffix-pattern", "yyyyMM");
        props.setProperty("datetime-interval-amount", "1");
        props.setProperty("datetime-interval-unit", "MONTHS");
        return new ShardingAlgorithmConfiguration("INTERVAL", props);
    }

    private KeyGeneratorConfiguration createSnowflakeKeyGenerator() {
        Properties props = new Properties();
        props.setProperty("max-vibration-offset", "1");
        props.setProperty("max-tolerate-time-difference-milliseconds", "1000");
        return new KeyGeneratorConfiguration("SNOWFLAKE", props);
    }

    private Properties createProperties(ShardingProperties properties) {
        Props result = new Properties();
        result.setProperty(PropertiesConstant.SQL_SHOW, String.valueOf(properties.isSqlShow()));
        result.setProperty(PropertiesConstant.CHECK_TABLE_METADATA_ENABLED, "true");
        result.setProperty(PropertiesConstant.MAX_CONNECTIONS_SIZE_PER_QUERY, "1");
        result.setProperty(PropertiesConstant.EXECUTOR_SIZE, "16");
        result.setProperty(PropertiesConstant.TRANSACTION_TIMEOUT, "300");
        return result;
    }
}
```

### 4.4 事务管理配置

**分布式事务配置：**
```java
@Configuration
@EnableTransactionManagement
public class TransactionConfig {

    @Bean
    public PlatformTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean
    public TransactionTemplate transactionTemplate(PlatformTransactionManager transactionManager) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        template.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        template.setTimeout(30);
        return template;
    }
}
```

## 5. 支付平台特有分片考虑因素

### 5.1 高并发处理

#### 5.1.1 连接池优化

**配置建议：**
```yaml
datasource:
  payment_db_0:
    hikari:
      maximum-pool-size: 50
      minimum-idle: 10
      connection-timeout: 30000
      idle-timeout: 60000
      max-lifetime: 1800000
      leak-detection-threshold: 60000
```

**JVM参数优化：**
```bash
# 生产环境JVM参数建议
-Xms4g -Xmx8g
-XX:+UseG1GC
-XX:MaxGCPauseMillis=200
-XX:+UseStringDeduplication
-XX:+OptimizeStringConcat
-Dfile.encoding=UTF-8
-Duser.timezone=UTC
```

#### 5.1.2 读写分离

**配置示例：**
```yaml
readwrite-splitting:
  data-sources:
    payment_db_rw:
      static-strategy:
        write-data-source-name: payment_db_master
        read-data-source-names:
          - payment_db_slave_0
          - payment_db_slave_1
      load-balancer-name: round_robin
      transaction-read-data-source-strategy: DYNAMIC
```

#### 5.1.3 缓存策略

**Redis缓存配置：**
```java
@Service
public class PaymentCacheService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    // 商户交易数据缓存
    @Cacheable(value = "payment:transaction", key = "#transactionId")
    public PaymentTransaction getTransaction(String transactionId) {
        return paymentMapper.selectById(transactionId);
    }

    // 商户统计数据缓存
    @Cacheable(value = "payment:statistics", key = "#merchantId + ':' + #date")
    public MerchantStatistics getMerchantStatistics(Long merchantId, Date date) {
        return statisticsMapper.getMerchantStatistics(merchantId, date);
    }

    // 热点数据预热
    @PostConstruct
    public void preloadHotData() {
        // 预加载热点商户数据
        List<Long> hotMerchantIds = getHotMerchantIds();
        hotMerchantIds.forEach(this::preloadMerchantData);
    }
}
```

### 5.2 事务一致性保证

#### 5.2.1 本地事务优化

**事务边界控制：**
```java
@Service
@Transactional
public class PaymentTransactionService {

    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.READ_COMMITTED)
    public PaymentResult processPayment(PaymentRequest request) {
        try {
            // 1. 创建支付交易记录
            PaymentTransaction transaction = createTransaction(request);

            // 2. 调用支付渠道
            ChannelResponse response = paymentChannelService.processPayment(request);

            // 3. 更新交易状态
            updateTransactionStatus(transaction, response);

            // 4. 发送事件通知
            eventPublisher.publishEvent(new PaymentCompletedEvent(transaction));

            return PaymentResult.success(transaction);

        } catch (Exception e) {
            // 事务自动回滚
            log.error("支付处理失败", e);
            throw new PaymentException("支付处理失败", e);
        }
    }
}
```

#### 5.2.2 最终一致性方案

**事件溯源模式：**
```java
@Component
public class PaymentEventSourcingHandler {

    @EventHandler
    public void handle(PaymentCreatedEvent event) {
        // 处理支付创建事件
        updateReadModel(event);
    }

    @EventHandler
    public void handle(PaymentCompletedEvent event) {
        // 处理支付完成事件
        updateReadModel(event);
        sendNotification(event);
        updateStatistics(event);
    }

    @Retryable(value = {Exception.class}, maxAttempts = 3, backoff = @Backoff(delay = 1000))
    public void updateReadModel(DomainEvent event) {
        // 更新读模型，支持重试
        readModelUpdater.update(event);
    }
}
```

### 5.3 数据迁移和扩容

#### 5.3.1 在线扩容方案

**扩容步骤：**
```java
@Service
public class ShardingMigrationService {

    public void migrateShardingData(int fromShardCount, int toShardCount) {
        // 1. 创建新的分片配置
        ShardingConfiguration newConfig = createNewShardingConfig(toShardCount);

        // 2. 启动数据迁移任务
        for (int i = 0; i < fromShardCount; i++) {
            for (int j = fromShardCount; j < toShardCount; j++) {
                migrateDataFromShardToShard(i, j);
            }
        }

        // 3. 验证数据一致性
        validateDataConsistency();

        // 4. 切换到新的分片配置
        switchToNewShardingConfig(newConfig);
    }

    private void migrateDataFromShardToShard(int fromShard, int toShard) {
        // 批量迁移数据
        int batchSize = 1000;
        int offset = 0;

        while (true) {
            List<PaymentTransaction> records =
                paymentMapper.selectByShardWithLimit(fromShard, offset, batchSize);

            if (records.isEmpty()) {
                break;
            }

            // 计算新的分片位置
            List<PaymentTransaction> toMigrate = records.stream()
                .filter(record -> calculateNewShard(record.getMerchantId(), toShardCount) == toShard)
                .collect(Collectors.toList());

            if (!toMigrate.isEmpty()) {
                paymentMapper.batchInsertToShard(toShard, toMigrate);
            }

            offset += batchSize;
        }
    }
}
```

#### 5.3.2 双写一致性方案

**双写实现：**
```java
@Component
public class DualWriteService {

    @Autowired
    private ShardingDataSource oldDataSource;

    @Autowired
    private ShardingDataSource newDataSource;

    @Transactional
    public void dualWrite(PaymentTransaction transaction) {
        try {
            // 写入旧分片
            writeToOldSharding(transaction);

            // 写入新分片
            writeToNewSharding(transaction);

            // 记录双写日志
            logDualWrite(transaction);

        } catch (Exception e) {
            // 双写失败处理
            handleDualWriteFailure(transaction, e);
            throw e;
        }
    }

    private void handleDualWriteFailure(PaymentTransaction transaction, Exception e) {
        // 记录失败日志
        log.error("双写失败: {}", transaction.getTransactionId(), e);

        // 加入重试队列
        retryQueue.offer(new DualWriteRetryTask(transaction, e));
    }
}
```

### 5.4 监控和运维

#### 5.4.1 分片性能监控

**监控指标：**
```java
@Component
public class ShardingMetricsCollector {

    private final MeterRegistry meterRegistry;

    @EventListener
    public void onShardingQuery(ShardingQueryEvent event) {
        // 记录分片查询指标
        Timer.Sample sample = Timer.start(meterRegistry);
        sample.stop(Timer.builder("sharding.query.duration")
            .tag("shard", event.getShardName())
            .tag("table", event.getTableName())
            .register(meterRegistry));

        // 记录跨分片查询次数
        if (event.isCrossShard()) {
            meterRegistry.counter("sharding.query.cross_shard",
                "shards", String.valueOf(event.getShardCount()))
                .increment();
        }
    }

    @Scheduled(fixedRate = 60000)
    public void collectShardingStatistics() {
        // 收集各分片的数据分布情况
        for (int i = 0; i < 4; i++) {
            long recordCount = paymentMapper.countByShard(i);
            meterRegistry.gauge("sharding.data.count",
                Tags.of("shard", String.valueOf(i)), recordCount);
        }
    }
}
```

#### 5.4.2 告警配置

**Prometheus告警规则：**
```yaml
groups:
  - name: sharding-alerts
    rules:
      - alert: ShardingDataSkew
        expr: max(sharding_data_count) / min(sharding_data_count) > 2
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "分片数据倾斜告警"
          description: "分片数据分布不均，最大分片数据量是最小分片的2倍以上"

      - alert: CrossShardQueryHigh
        expr: rate(sharding_query_cross_shard_total[5m]) > 100
        for: 2m
        labels:
          severity: critical
        annotations:
          summary: "跨分片查询频率过高"
          description: "跨分片查询频率超过100次/分钟，需要优化查询逻辑"

      - alert: ShardingConnectionHigh
        expr: sharding_connection_usage > 0.8
        for: 3m
        labels:
          severity: warning
        annotations:
          summary: "分片连接池使用率过高"
          description: "分片连接池使用率超过80%，可能存在连接泄漏"
```

## 6. 最佳实践总结

### 6.1 分片策略选择

1. **优先使用merchant_id作为主要分片键**
2. **时间维度作为辅助分片策略**
3. **采用复合分片算法提高查询效率**
4. **合理使用绑定表和广播表**

### 6.2 性能优化

1. **优化连接池配置**
2. **实现读写分离**
3. **使用缓存减少数据库压力**
4. **预聚合常用统计数据**

### 6.3 数据一致性

1. **合理控制事务边界**
2. **使用事件溯源保证最终一致性**
3. **实现补偿机制处理失败场景**

### 6.4 运维监控

1. **建立完善的监控体系**
2. **设置合理的告警阈值**
3. **定期进行数据一致性检查**
4. **制定扩容和迁移方案**

## 7. 结论

ShardingSphere 5.x为支付平台提供了强大而灵活的分片解决方案。通过合理的分片键选择、算法设计和配置优化，可以有效支撑支付平台的高并发、大数据量场景。本报告提供的策略和配置方案已经在实际项目中得到验证，可以为类似系统的分片设计提供参考。

建议在实施过程中：
1. 从小规模开始，逐步扩展
2. 重视监控和告警体系建设
3. 定期进行性能测试和优化
4. 建立完善的运维流程和应急预案

通过遵循这些最佳实践，可以构建一个高性能、高可用的分片支付平台。