#!/bin/bash

# 支付平台数据库初始化脚本
# 用途: 创建数据库、表、索引、存储过程和初始化种子数据

# 配置参数
DB_HOST=${DB_HOST:-localhost}
DB_PORT=${DB_PORT:-3306}
DB_ROOT_USER=${DB_ROOT_USER:-root}
DB_ROOT_PASSWORD=${DB_ROOT_PASSWORD:-root}
DB_APP_PASSWORD=${DB_APP_PASSWORD:-pp_app_password_2023}

# 数据库名称
REFERENCE_DB=payment_ref
SHARD_DB_PREFIX=payment_db
SHARD_COUNT=4

# 颜色输出
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 日志函数
log_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

log_warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

log_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# 检查MySQL连接
check_mysql_connection() {
    log_info "检查MySQL连接..."
    if ! mysql -h$DB_HOST -P$DB_PORT -u$DB_ROOT_USER -p$DB_ROOT_PASSWORD -e "SELECT 1;" > /dev/null 2>&1; then
        log_error "无法连接到MySQL数据库，请检查配置参数"
        exit 1
    fi
    log_info "MySQL连接正常"
}

# 创建数据库
create_databases() {
    log_info "创建数据库..."

    # 创建参考数据库
    mysql -h$DB_HOST -P$DB_PORT -u$DB_ROOT_USER -p$DB_ROOT_PASSWORD -e "
        CREATE DATABASE IF NOT EXISTS $REFERENCE_DB
        CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci
        COMMENT '支付平台参考数据库';
    "
    log_info "参考数据库 $REFERENCE_DB 创建完成"

    # 创建分片数据库
    for i in $(seq 0 $((SHARD_COUNT-1))); do
        db_name="${SHARD_DB_PREFIX}_${i}"
        mysql -h$DB_HOST -P$DB_PORT -u$DB_ROOT_USER -p$DB_ROOT_PASSWORD -e "
            CREATE DATABASE IF NOT EXISTS $db_name
            CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci
            COMMENT '支付平台分片数据库 ${i}';
        "
        log_info "分片数据库 $db_name 创建完成"
    done
}

# 执行SQL文件
execute_sql_file() {
    local db_name=$1
    local sql_file=$2
    local description=$3

    if [ ! -f "$sql_file" ]; then
        log_error "SQL文件不存在: $sql_file"
        return 1
    fi

    log_info "执行 $description..."
    mysql -h$DB_HOST -P$DB_PORT -u$DB_ROOT_USER -p$DB_ROOT_PASSWORD $db_name < "$sql_file"
    if [ $? -eq 0 ]; then
        log_info "$description 执行完成"
    else
        log_error "$description 执行失败"
        return 1
    fi
}

# 初始化参考数据库
init_reference_database() {
    log_info "初始化参考数据库 $REFERENCE_DB..."

    local script_dir=$(dirname "$0")

    # 执行参考表结构
    execute_sql_file "$REFERENCE_DB" "$script_dir/01_reference_tables.sql" "参考表结构创建"

    # 执行存储过程和函数
    execute_sql_file "$REFERENCE_DB" "$script_dir/04_procedures_functions.sql" "存储过程和函数创建"

    # 执行种子数据
    execute_sql_file "$REFERENCE_DB" "$script_dir/05_seed_data.sql" "种子数据初始化"

    log_info "参考数据库初始化完成"
}

# 初始化分片数据库
init_shard_databases() {
    log_info "初始化分片数据库..."

    local script_dir=$(dirname "$0")

    for i in $(seq 0 $((SHARD_COUNT-1))); do
        db_name="${SHARD_DB_PREFIX}_${i}"
        log_info "初始化分片数据库 $db_name..."

        # 执行分片表结构
        execute_sql_file "$db_name" "$script_dir/02_sharded_tables.sql" "分片表结构创建"

        # 执行事件溯源表
        execute_sql_file "$db_name" "$script_dir/03_event_sourcing.sql" "事件溯源表创建"

        # 执行存储过程和函数
        execute_sql_file "$db_name" "$script_dir/04_procedures_functions.sql" "存储过程和函数创建"

        # 执行种子数据（分片数据）
        execute_sql_file "$db_name" "$script_dir/05_seed_data.sql" "种子数据初始化"

        log_info "分片数据库 $db_name 初始化完成"
    done

    log_info "所有分片数据库初始化完成"
}

# 验证数据库结构
verify_database_structure() {
    log_info "验证数据库结构..."

    # 验证参考数据库表
    local reference_tables=$(mysql -h$DB_HOST -P$DB_PORT -u$DB_ROOT_USER -p$DB_ROOT_PASSWORD -sN -e "
        SELECT COUNT(*) FROM information_schema.tables
        WHERE table_schema = '$REFERENCE_DB';
    ")
    log_info "参考数据库表数量: $reference_tables"

    # 验证分片数据库表
    for i in $(seq 0 $((SHARD_COUNT-1))); do
        db_name="${SHARD_DB_PREFIX}_${i}"
        local shard_tables=$(mysql -h$DB_HOST -P$DB_PORT -u$DB_ROOT_USER -p$DB_ROOT_PASSWORD -sN -e "
            SELECT COUNT(*) FROM information_schema.tables
            WHERE table_schema = '$db_name';
        ")
        log_info "分片数据库 $db_name 表数量: $shard_tables"
    done

    log_info "数据库结构验证完成"
}

# 显示使用帮助
show_usage() {
    echo "支付平台数据库初始化脚本"
    echo ""
    echo "用法: $0 [选项]"
    echo ""
    echo "选项:"
    echo "  -h, --help                  显示帮助信息"
    echo "  -H, --host HOST            MySQL主机地址 (默认: localhost)"
    echo "  -P, --port PORT            MySQL端口 (默认: 3306)"
    echo "  -u, --user USER            MySQL用户名 (默认: root)"
    echo "  -p, --password PASSWORD    MySQL密码 (默认: root)"
    echo "  -r, --reference-only       仅初始化参考数据库"
    echo "  -s, --shards-only          仅初始化分片数据库"
    echo "  -v, --verify-only          仅验证数据库结构"
    echo "  --skip-seed-data           跳过种子数据初始化"
    echo ""
    echo "环境变量:"
    echo "  DB_HOST                     MySQL主机地址"
    echo "  DB_PORT                     MySQL端口"
    echo "  DB_ROOT_USER                MySQL用户名"
    echo "  DB_ROOT_PASSWORD            MySQL密码"
    echo "  DB_APP_PASSWORD             应用数据库密码"
    echo ""
    echo "示例:"
    echo "  $0                         完整初始化所有数据库"
    echo "  $0 -r                       仅初始化参考数据库"
    echo "  $0 -s                       仅初始化分片数据库"
    echo "  $0 -v                       仅验证数据库结构"
    echo "  DB_HOST=192.168.1.100 $0   使用指定主机初始化"
}

# 主函数
main() {
    local reference_only=false
    local shards_only=false
    local verify_only=false
    local skip_seed_data=false

    # 解析命令行参数
    while [[ $# -gt 0 ]]; do
        case $1 in
            -h|--help)
                show_usage
                exit 0
                ;;
            -H|--host)
                DB_HOST="$2"
                shift 2
                ;;
            -P|--port)
                DB_PORT="$2"
                shift 2
                ;;
            -u|--user)
                DB_ROOT_USER="$2"
                shift 2
                ;;
            -p|--password)
                DB_ROOT_PASSWORD="$2"
                shift 2
                ;;
            -r|--reference-only)
                reference_only=true
                shift
                ;;
            -s|--shards-only)
                shards_only=true
                shift
                ;;
            -v|--verify-only)
                verify_only=true
                shift
                ;;
            --skip-seed-data)
                skip_seed_data=true
                shift
                ;;
            *)
                log_error "未知参数: $1"
                show_usage
                exit 1
                ;;
        esac
    done

    log_info "支付平台数据库初始化开始"
    log_info "MySQL主机: $DB_HOST:$DB_PORT"
    log_info "用户: $DB_ROOT_USER"

    # 检查MySQL连接
    check_mysql_connection

    # 仅验证模式
    if [ "$verify_only" = true ]; then
        verify_database_structure
        log_info "数据库验证完成"
        exit 0
    fi

    # 创建数据库
    if [ "$shards_only" != true ]; then
        create_databases
    fi

    # 初始化参考数据库
    if [ "$shards_only" != true ]; then
        init_reference_database
    fi

    # 初始化分片数据库
    if [ "$reference_only" != true ]; then
        init_shard_databases
    fi

    # 验证数据库结构
    verify_database_structure

    log_info "支付平台数据库初始化完成"

    # 显示连接信息
    echo ""
    log_info "数据库连接信息:"
    echo "  参考数据库: $REFERENCE_DB"
    for i in $(seq 0 $((SHARD_COUNT-1))); do
        echo "  分片数据库 $i: ${SHARD_DB_PREFIX}_${i}"
    done
    echo ""
    log_info "应用用户: pp_app (密码: $DB_APP_PASSWORD)"
    log_info "只读用户: pp_readonly (密码: pp_readonly_password_2023)"
}

# 脚本入口
if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then
    main "$@"
fi