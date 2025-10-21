#!/bin/bash

# RocketMQ 通知主题创建脚本
# 用于创建通知服务相关的RocketMQ主题和订阅关系

set -e

# RocketMQ NameServer地址
NAMESERVER_ADDR=${ROCKETMQ_NAMESERVER:-localhost:9876}

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${GREEN}开始创建通知服务RocketMQ主题...${NC}"

# 检查RocketMQ是否可访问
echo -e "${YELLOW}检查RocketMQ连接...${NC}"
if ! docker exec rocketmq-namesrv sh mqadmin clusterList -n $NAMESERVER_ADDR >/dev/null 2>&1; then
    echo -e "${RED}无法连接到RocketMQ NameServer: $NAMESERVER_ADDR${NC}"
    exit 1
fi

# 创建通知发送主题
echo -e "${YELLOW}创建通知发送主题: NOTIFICATION_SEND${NC}"
docker exec rocketmq-namesrv sh mqadmin updateTopic \
    -t NOTIFICATION_SEND \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -o 'RW' \
    -w 8 \
    -r 10 \
    -u true || echo "主题 NOTIFICATION_SEND 可能已存在"

# 创建通知投递主题
echo -e "${YELLOW}创建通知投递主题: NOTIFICATION_DELIVERY${NC}"
docker exec rocketmq-namesrv sh mqadmin updateTopic \
    -t NOTIFICATION_DELIVERY \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -o 'RW' \
    -w 8 \
    -r 10 \
    -u true || echo "主题 NOTIFICATION_DELIVERY 可能已存在"

# 创建通知重试主题
echo -e "${YELLOW}创建通知重试主题: NOTIFICATION_RETRY${NC}"
docker exec rocketmq-namesrv sh mqadmin updateTopic \
    -t NOTIFICATION_RETRY \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -o 'RW' \
    -w 4 \
    -r 5 \
    -u true || echo "主题 NOTIFICATION_RETRY 可能已存在"

# 创建通知死信主题
echo -e "${YELLOW}创建通知死信主题: NOTIFICATION_DEAD_LETTER${NC}"
docker exec rocketmq-namesrv sh mqadmin updateTopic \
    -t NOTIFICATION_DEAD_LETTER \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -o 'RW' \
    -w 4 \
    -r 3 \
    -u true || echo "主题 NOTIFICATION_DEAD_LETTER 可能已存在"

# 创建消费者组
echo -e "${YELLOW}创建消费者组...${NC}"

# 通知服务消费者组
docker exec rocketmq-namesrv sh mqadmin updateSubGroup \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -t NOTIFICATION_SEND \
    -g NOTIFICATION_SERVICE_GROUP \
    -s 2048 \
    -r 100 \
    -c true || echo "订阅组 NOTIFICATION_SERVICE_GROUP 可能已存在"

docker exec rocketmq-namesrv sh mqadmin updateSubGroup \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -t NOTIFICATION_DELIVERY \
    -g NOTIFICATION_SERVICE_GROUP \
    -s 1024 \
    -r 200 \
    -c true || echo "订阅组可能已存在"

docker exec rocketmq-namesrv sh mqadmin updateSubGroup \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -t NOTIFICATION_RETRY \
    -g NOTIFICATION_SERVICE_GROUP \
    -s 512 \
    -r 50 \
    -c true || echo "订阅组可能已存在"

# 通知投递消费者组
docker exec rocketmq-namesrv sh mqadmin updateSubGroup \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -t NOTIFICATION_DELIVERY \
    -g NOTIFICATION_DELIVERY_GROUP \
    -s 1024 \
    -r 200 \
    -c true || echo "订阅组可能已存在"

# 通知重试消费者组
docker exec rocketmq-namesrv sh mqadmin updateSubGroup \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -t NOTIFICATION_RETRY \
    -g NOTIFICATION_RETRY_GROUP \
    -s 512 \
    -r 50 \
    -c true || echo "订阅组可能已存在"

# 支付服务通知消费者组
docker exec rocketmq-namesrv sh mqadmin updateSubGroup \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -t NOTIFICATION_SEND \
    -g PAYMENT_NOTIFICATION_GROUP \
    -s 1024 \
    -r 50 \
    -c true || echo "订阅组可能已存在"

# 商户Webhook消费者组
docker exec rocketmq-namesrv sh mqadmin updateSubGroup \
    -n $NAMESERVER_ADDR \
    -c 'Cluster1' \
    -t NOTIFICATION_DELIVERY \
    -g MERCHANT_WEBHOOK_GROUP \
    -s 512 \
    -r 100 \
    -c true || echo "订阅组可能已存在"

# 显示创建的主题列表
echo -e "${GREEN}已创建的主题列表:${NC}"
docker exec rocketmq-namesrv sh mqadmin topicList -n $NAMESERVER_ADDR | grep -E "NOTIFICATION|WEBHOOK" || true

# 显示创建的订阅组列表
echo -e "${GREEN}已创建的订阅组列表:${NC}"
docker exec rocketmq-namesrv sh mqadmin consumerProgress -n $NAMESERVER_ADDR | grep -E "NOTIFICATION|WEBHOOK" || true

# 设置消息过滤器配置
echo -e "${YELLOW}配置消息过滤器...${NC}"

# 这里可以添加更多的RocketMQ配置脚本
# 例如设置消息TTL、死信队列路由等

echo -e "${GREEN}RocketMQ通知主题创建完成!${NC}"