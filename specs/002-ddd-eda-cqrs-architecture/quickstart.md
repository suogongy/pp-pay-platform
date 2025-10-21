# 快速开始指南

**创建日期**: 2025-10-21
**更新日期**: 2025-10-21
**状态**: 完成
**版本**: 1.0

## 概述

本指南提供PP支付平台的完整快速开始流程，包括环境搭建、数据库配置、服务部署和API测试。平台采用DDD、EDA和CQRS架构，基于Spring Cloud Alibaba微服务框架构建。

## 系统要求

### 硬件要求

- **CPU**: 4核心以上
- **内存**: 16GB以上
- **存储**: 100GB以上可用空间
- **网络**: 稳定的互联网连接

### 软件要求

- **操作系统**: Linux (Ubuntu 20.04+) 或 macOS 10.15+
- **Java**: JDK 17+
- **Maven**: 3.8.0+
- **Docker**: 20.10+
- **Docker Compose**: 2.0+
- **Git**: 2.30+

## 环境搭建

### 1. 克隆项目

```bash
git clone https://github.com/example/pp-pay-platform.git
cd pp-pay-platform
```

### 2. 配置环境变量

创建 `.env` 文件：

```bash
# 数据库配置
DB_HOST=localhost
DB_PORT=3306
DB_USERNAME=payment_user
DB_PASSWORD=secure_password_here
DB_NAME_PAYMENT_0=payment_db_0
DB_NAME_PAYMENT_1=payment_db_1
DB_NAME_PAYMENT_2=payment_db_2
DB_NAME_PAYMENT_3=payment_db_3
DB_NAME_REF=payment_ref

# Redis配置
REDIS_HOST=localhost
REDIS_PORT=6379
REDIS_PASSWORD=redis_password_here

# RocketMQ配置
ROCKETMQ_NAME_SERVER=localhost:9876
ROCKETMQ_ACCESS_KEY=rocketmq_access_key
ROCKETMQ_SECRET_KEY=rocketmq_secret_key

# 应用配置
SPRING_PROFILES_ACTIVE=dev
LOG_LEVEL=INFO
```

### 3. 启动基础服务

```bash
# 启动数据库和缓存
docker-compose up -d mysql redis rocketmq

# 等待服务启动完成
./scripts/wait-for-services.sh
```

## 数据库初始化

### 1. 创建数据库

```bash
# 执行数据库创建脚本
mysql -h ${DB_HOST} -u root -p < infrastructure/sql/00_create_databases.sql
```

### 2. 初始化表结构

```bash
# 初始化参考数据库
mysql -h ${DB_HOST} -u ${DB_USERNAME} -p${DB_PASSWORD} payment_ref < infrastructure/sql/01_reference_tables.sql

# 初始化分片数据库
for i in {0..3}; do
    mysql -h ${DB_HOST} -u ${DB_USERNAME} -p${DB_PASSWORD} payment_db_${i} < infrastructure/sql/02_sharded_tables.sql
done
```

### 3. 创建存储过程和函数

```bash
# 创建存储过程
mysql -h ${DB_HOST} -u ${DB_USERNAME} -p${DB_PASSWORD} payment_ref < infrastructure/sql/03_procedures_functions.sql

for i in {0..3}; do
    mysql -h ${DB_HOST} -u ${DB_USERNAME} -p${DB_PASSWORD} payment_db_${i} < infrastructure/sql/03_procedures_functions.sql
done
```

### 4. 初始化基础数据

```bash
# 插入初始数据
mysql -h ${DB_HOST} -u ${DB_USERNAME} -p${DB_PASSWORD} payment_ref < infrastructure/sql/04_seed_data.sql
```

## 项目构建

### 1. 编译项目

```bash
# 清理并编译
mvn clean compile

# 运行测试
mvn test

# 打包项目
mvn package -DskipTests
```

### 2. 构建Docker镜像

```bash
# 构建服务镜像
./scripts/build-images.sh

# 查看镜像列表
docker images | grep pp-pay
```

## 服务部署

### 1. 启动所有服务

```bash
# 使用Docker Compose启动服务
docker-compose -f docker-compose.yml up -d

# 查看服务状态
docker-compose ps
```

### 2. 验证服务启动

```bash
# 检查服务健康状态
./scripts/health-check.sh

# 查看服务日志
docker-compose logs -f
```

### 3. 启动单个服务

```bash
# 启动网关服务
docker-compose up -d pp-gateway

# 启动支付服务
docker-compose up -d pp-payment-service

# 启动商户服务
docker-compose up -d pp-merchant-service
```

## 配置说明

### 1. ShardingSphere配置

```yaml
# sharding-config.yml
dataSources:
  ds_0:
    dataSourceClassName: com.zaxxer.hikari.HikariDataSource
    driverClassName: com.mysql.cj.jdbc.Driver
    jdbcUrl: jdbc:mysql://${DB_HOST}:3306/payment_db_0?useSSL=false&serverTimezone=UTC
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}

  ds_1:
    dataSourceClassName: com.zaxxer.hikari.HikariDataSource
    driverClassName: com.mysql.cj.jdbc.Driver
    jdbcUrl: jdbc:mysql://${DB_HOST}:3306/payment_db_1?useSSL=false&serverTimezone=UTC
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}

rules:
  - !SHARDING
    tables:
      payment_transaction:
        actualDataNodes: ds_${0..1}.payment_transaction_${0..11}
        tableStrategy:
          standard:
            shardingColumn: created_at
            shardingAlgorithmName: table_month_based
        databaseStrategy:
          standard:
            shardingColumn: merchant_id
            shardingAlgorithmName: database_merchant_hash

    shardingAlgorithms:
      database_merchant_hash:
        type: HASH_MOD
        props:
          sharding-count: 2

      table_month_based:
        type: INTERVAL
        props:
          datetime-pattern: yyyy-MM-dd HH:mm:ss
          datetime-lower: '2024-01-01 00:00:00'
          datetime-upper: '2030-12-31 23:59:59'
          sharding-seconds: 2592000
```

### 2. RocketMQ配置

```yaml
# rocketmq-config.yml
rocketmq:
  name-server: ${ROCKETMQ_NAME_SERVER}
  producer:
    group: payment-producer-group
    send-message-timeout: 3000
    retry-times-when-send-failed: 2
  consumer:
    group: payment-consumer-group
    consume-thread-min: 20
    consume-thread-max: 64
    message-consume-timeout: 120000
```

### 3. Redis配置

```yaml
# redis-config.yml
spring:
  redis:
    host: ${REDIS_HOST}
    port: ${REDIS_PORT}
    password: ${REDIS_PASSWORD}
    timeout: 3000
    lettuce:
      pool:
        max-active: 20
        max-idle: 10
        min-idle: 5
        max-wait: 3000
```

## API测试

### 1. 创建测试商户

```bash
# 使用curl创建商户
curl -X POST http://localhost:8080/admin/api/v1/merchants \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer admin_token_here" \
  -d '{
    "business_name": "测试商户有限公司",
    "business_registration": "91310000MA1FL1234B",
    "legal_person": "张三",
    "business_type": "E_COMMERCE",
    "contact_name": "李四",
    "contact_email": "test@example.com",
    "contact_phone": "13800138000",
    "business_address": {
      "province": "上海市",
      "city": "上海市",
      "district": "浦东新区",
      "street": "张江高科技园区"
    },
    "settlement_currency": "CNY",
    "settlement_cycle": "DAILY"
  }'
```

### 2. 审核商户

```bash
# 审核通过商户
curl -X POST http://localhost:8080/admin/api/v1/merchants/1001/review \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer admin_token_here" \
  -d '{
    "action": "APPROVE",
    "review_comment": "商户资料审核通过",
    "generate_api_key": true
  }'
```

### 3. 创建支付订单

```bash
# 创建支付订单
curl -X POST http://localhost:8080/api/v1/payments \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer merchant_api_key_here" \
  -H "X-Merchant-ID: 1001" \
  -d '{
    "merchant_order_id": "ORDER_20241021_001",
    "amount": 100.50,
    "currency": "CNY",
    "subject": "商品购买",
    "description": "购买商品测试",
    "payment_method": "ALIPAY",
    "notify_url": "https://webhook.example.com/notify",
    "expire_time": 1697980800
  }'
```

### 4. 查询支付状态

```bash
# 查询支付状态
curl -X GET http://localhost:8080/api/v1/payments/PAY_123456789 \
  -H "Authorization: Bearer merchant_api_key_here" \
  -H "X-Merchant-ID: 1001"
```

### 5. 申请退款

```bash
# 申请退款
curl -X POST http://localhost:8080/api/v1/payments/PAY_123456789/refunds \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer merchant_api_key_here" \
  -H "X-Merchant-ID: 1001" \
  -d '{
    "refund_amount": 50.25,
    "refund_reason": "测试退款",
    "external_refund_id": "REF_001"
  }'
```

## 监控和运维

### 1. 健康检查

```bash
# 检查所有服务健康状态
curl http://localhost:8080/actuator/health

# 检查特定服务
curl http://localhost:8081/payment-service/actuator/health
curl http://localhost:8082/merchant-service/actuator/health
```

### 2. 查看指标

```bash
# 查看应用指标
curl http://localhost:8080/actuator/metrics

# 查看支付相关指标
curl http://localhost:8080/actuator/metrics/payment.count
curl http://localhost:8080/actuator/metrics/payment.amount
```

### 3. 日志查看

```bash
# 查看应用日志
docker-compose logs -f pp-payment-service

# 查看网关日志
docker-compose logs -f pp-gateway

# 查看所有服务日志
docker-compose logs -f
```

### 4. 性能监控

```bash
# 查看JVM信息
curl http://localhost:8080/actuator/info

# 查看线程信息
curl http://localhost:8080/actuator/threaddump

# 查看堆内存使用
curl http://localhost:8080/actuator/heapdump
```

## 故障排查

### 1. 常见问题

#### 服务启动失败

```bash
# 检查端口占用
netstat -tulpn | grep 8080

# 检查Docker容器状态
docker ps -a

# 查看容器日志
docker logs container_name_here
```

#### 数据库连接失败

```bash
# 检查数据库连接
mysql -h ${DB_HOST} -u ${DB_USERNAME} -p${DB_PASSWORD} -e "SELECT 1"

# 检查数据库状态
docker exec mysql_container mysqladmin ping
```

#### 消息队列连接失败

```bash
# 检查RocketMQ状态
docker exec rocketmq_container mqadmin clusterList -n localhost:9876

# 查看Topic状态
docker exec rocketmq_container mqadmin topicList -n localhost:9876
```

### 2. 调试技巧

#### 启用调试模式

```bash
# 启用调试日志
export LOG_LEVEL=DEBUG

# 启动调试服务
java -agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=5005 -jar app.jar
```

#### 查看事件流转

```bash
# 查看RocketMQ消息
docker exec rocketmq_container sh mqadmin queryMsgByTopic -n localhost:9876 -t payment-events

# 查看消费组状态
docker exec rocketmq_container sh mqadmin consumerProgress -n localhost:9876 -g payment-service-group
```

## 开发指南

### 1. 本地开发环境

```bash
# 启动开发环境
./scripts/dev-start.sh

# 启动单个服务进行开发
mvn spring-boot:run -pl pp-payment-service

# 运行测试
mvn test -pl pp-payment-service
```

### 2. 代码生成

```bash
# 生成实体类
./scripts/generate-entities.sh

# 生成API接口
./scripts/generate-apis.sh

# 生成测试代码
./scripts/generate-tests.sh
```

### 3. 数据库迁移

```bash
# 创建新的迁移脚本
./scripts/create-migration.sh add_new_table

# 执行迁移
./scripts/run-migration.sh

# 回滚迁移
./scripts/rollback-migration.sh migration_id_here
```

## 部署指南

### 1. 生产环境部署

```bash
# 构建生产镜像
./scripts/build-prod-images.sh

# 部署到生产环境
./scripts/deploy-prod.sh

# 验证部署
./scripts/verify-deployment.sh
```

### 2. 配置管理

```bash
# 更新生产配置
./scripts/update-config.sh production

# 重新加载配置
./scripts/reload-config.sh

# 备份配置
./scripts/backup-config.sh
```

### 3. 版本升级

```bash
# 执行蓝绿部署
./scripts/blue-green-deploy.sh v1.2.0

# 执行滚动更新
./scripts/rolling-update.sh v1.2.0

# 回滚版本
./scripts/rollback.sh v1.1.0
```

## 最佳实践

### 1. 开发最佳实践

- **代码规范**: 遵循团队代码规范和命名约定
- **测试覆盖**: 保持80%以上的测试覆盖率
- **文档更新**: 及时更新API文档和技术文档
- **代码审查**: 所有代码变更都需要经过代码审查

### 2. 运维最佳实践

- **监控告警**: 配置完善的监控和告警机制
- **备份策略**: 定期备份数据库和配置文件
- **安全加固**: 定期更新依赖包和安全补丁
- **性能优化**: 持续监控和优化系统性能

### 3. 安全最佳实践

- **密钥管理**: 使用密钥管理服务管理敏感信息
- **访问控制**: 实施最小权限原则
- **数据加密**: 敏感数据传输和存储加密
- **审计日志**: 记录所有重要操作的审计日志

## 总结

本快速开始指南提供了PP支付平台的完整部署和使用流程。通过遵循本指南，您可以：

1. **快速搭建**: 在30分钟内完成完整的开发环境搭建
2. **理解架构**: 了解DDD、EDA和CQRS架构的实际应用
3. **掌握API**: 熟悉支付平台的API使用方法
4. **运维监控**: 掌握系统的监控和运维技巧

该支付平台采用了现代化的微服务架构，具有良好的可扩展性、可维护性和可靠性。通过持续的学习和实践，您可以深入理解分布式系统的设计和实现。

如有问题，请参考项目文档或联系技术支持团队。