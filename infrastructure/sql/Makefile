# 支付平台数据库操作 Makefile
# 提供常用的数据库操作命令

# 默认配置
DB_HOST ?= localhost
DB_PORT ?= 3306
DB_ROOT_USER ?= root
DB_ROOT_PASSWORD ?= root
DB_APP_PASSWORD ?= pp_app_password_2023

# 数据库配置
REFERENCE_DB = payment_ref
SHARD_DB_PREFIX = payment_db
SHARD_COUNT = 4

# 脚本目录
SCRIPT_DIR = $(dir $(MAKEFILE_LIST))
SQL_DIR = $(SCRIPT_DIR)

# 颜色输出
GREEN := \033[0;32m
YELLOW := \033[1;33m
RED := \033[0;31m
NC := \033[0m

.PHONY: help init init-reference init-shards verify clean backup restore status connect

# 默认目标
.DEFAULT_GOAL := help

# 显示帮助信息
help:
	@echo "支付平台数据库操作命令"
	@echo ""
	@echo "初始化命令:"
	@echo "  init               完整初始化所有数据库"
	@echo "  init-reference     仅初始化参考数据库"
	@echo "  init-shards        仅初始化分片数据库"
	@echo "  verify             验证数据库结构"
	@echo ""
	@echo "维护命令:"
	@echo "  status             显示数据库状态"
	@echo "  backup             备份数据库"
	@echo "  restore            恢复数据库"
	@echo "  clean              清理数据库"
	@echo ""
	@echo "连接命令:"
	@echo "  connect-ref        连接参考数据库"
	@echo "  connect-shard N    连接指定分片数据库 (0-3)"
	@echo "  connect-app        连接应用用户"
	@echo ""
	@echo "数据命令:"
	@echo "  load-test-data     加载测试数据"
	@echo "  clear-test-data    清理测试数据"
	@echo "  reset-counters     重置计数器"
	@echo ""
	@echo "配置变量:"
	@echo "  DB_HOST            MySQL主机地址 (当前: $(DB_HOST))"
	@echo "  DB_PORT            MySQL端口 (当前: $(DB_PORT))"
	@echo "  DB_ROOT_USER       MySQL用户名 (当前: $(DB_ROOT_USER))"
	@echo "  DB_ROOT_PASSWORD   MySQL密码 (当前: [hidden])"
	@echo ""
	@echo "示例:"
	@echo "  make init"
	@echo "  make DB_HOST=192.168.1.100 init"
	@echo "  make connect-shard 0"

# 完整初始化
init:
	@echo "$(GREEN)[INFO]$(NC) 开始完整初始化数据库..."
	@bash $(SCRIPT_DIR)/init_database.sh \
		--host $(DB_HOST) \
		--port $(DB_PORT) \
		--user $(DB_ROOT_USER) \
		--password $(DB_ROOT_PASSWORD)
	@echo "$(GREEN)[INFO]$(NC) 数据库初始化完成"

# 仅初始化参考数据库
init-reference:
	@echo "$(GREEN)[INFO]$(NC) 初始化参考数据库..."
	@bash $(SCRIPT_DIR)/init_database.sh \
		--host $(DB_HOST) \
		--port $(DB_PORT) \
		--user $(DB_ROOT_USER) \
		--password $(DB_ROOT_PASSWORD) \
		--reference-only
	@echo "$(GREEN)[INFO]$(NC) 参考数据库初始化完成"

# 仅初始化分片数据库
init-shards:
	@echo "$(GREEN)[INFO]$(NC) 初始化分片数据库..."
	@bash $(SCRIPT_DIR)/init_database.sh \
		--host $(DB_HOST) \
		--port $(DB_PORT) \
		--user $(DB_ROOT_USER) \
		--password $(DB_ROOT_PASSWORD) \
		--shards-only
	@echo "$(GREEN)[INFO]$(NC) 分片数据库初始化完成"

# 验证数据库结构
verify:
	@echo "$(GREEN)[INFO]$(NC) 验证数据库结构..."
	@bash $(SCRIPT_DIR)/init_database.sh \
		--host $(DB_HOST) \
		--port $(DB_PORT) \
		--user $(DB_ROOT_USER) \
		--password $(DB_ROOT_PASSWORD) \
		--verify-only
	@echo "$(GREEN)[INFO]$(NC) 数据库验证完成"

# 显示数据库状态
status:
	@echo "$(GREEN)[INFO]$(NC) 数据库状态检查..."
	@echo "参考数据库: $(REFERENCE_DB)"
	@mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) -e "
		SELECT
			TABLE_NAME as '表名',
			TABLE_ROWS as '行数',
			ROUND(DATA_LENGTH/1024/1024, 2) as '数据大小(MB)'
		FROM information_schema.TABLES
		WHERE TABLE_SCHEMA = '$(REFERENCE_DB)'
		ORDER BY DATA_LENGTH DESC;
	" 2>/dev/null || echo "$(RED)[ERROR]$(NC) 无法连接到参考数据库"
	@echo ""
	@for i in $$(seq 0 $$(($(SHARD_COUNT)-1))); do \
		db_name="$(SHARD_DB_PREFIX)_$$i"; \
		echo "分片数据库 $$i: $$db_name"; \
		mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) -e "
			SELECT
				TABLE_NAME as '表名',
				TABLE_ROWS as '行数'
			FROM information_schema.TABLES
			WHERE TABLE_SCHEMA = '$$db_name'
			ORDER BY TABLE_ROWS DESC
			LIMIT 5;
		" 2>/dev/null || echo "$(RED)[ERROR]$(NC) 无法连接到分片数据库 $$i"; \
		echo ""; \
	done

# 备份数据库
backup:
	@echo "$(GREEN)[INFO]$(NC) 开始备份数据库..."
	@mkdir -p $(SQL_DIR)/backups
	@backup_name=$$(date +"%Y%m%d_%H%M%S"); \
	backup_dir=$(SQL_DIR)/backups/$$backup_name; \
	mkdir -p $$backup_dir; \
	echo "备份到: $$backup_dir"; \
	\
	# 备份参考数据库
	mysqldump -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) \
		--single-transaction --routines --triggers $(REFERENCE_DB) > $$backup_dir/$(REFERENCE_DB).sql; \
	\
	# 备份分片数据库
	for i in $$(seq 0 $$(($(SHARD_COUNT)-1))); do \
		db_name="$(SHARD_DB_PREFIX)_$$i"; \
		mysqldump -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) \
			--single-transaction --routines --triggers $$db_name > $$backup_dir/$$db_name.sql; \
	done; \
	\
	echo "$(GREEN)[INFO]$(NC) 数据库备份完成: $$backup_dir"

# 恢复数据库
restore:
	@echo "$(YELLOW)[WARN]$(NC) 此操作将清空现有数据库并恢复备份"
	@read -p "请输入备份目录路径 (格式: YYYYMMDD_HHMMSS): " backup_name; \
	backup_dir=$(SQL_DIR)/backups/$$backup_name; \
	if [ ! -d "$$backup_dir" ]; then \
		echo "$(RED)[ERROR]$(NC) 备份目录不存在: $$backup_dir"; \
		exit 1; \
	fi; \
	echo "从 $$backup_dir 恢复数据库..."; \
	\
	# 恢复参考数据库
	mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) $(REFERENCE_DB) < $$backup_dir/$(REFERENCE_DB).sql; \
	\
	# 恢复分片数据库
	for i in $$(seq 0 $$(($(SHARD_COUNT)-1))); do \
		db_name="$(SHARD_DB_PREFIX)_$$i"; \
		mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) $$db_name < $$backup_dir/$$db_name.sql; \
	done; \
	\
	echo "$(GREEN)[INFO]$(NC) 数据库恢复完成"

# 清理数据库
clean:
	@echo "$(RED)[WARN]$(NC) 此操作将删除所有数据库和数据"
	@read -p "确认清理数据库? (输入 YES 继续): " confirm; \
	if [ "$$confirm" != "YES" ]; then \
		echo "操作已取消"; \
		exit 1; \
	fi; \
	echo "$(GREEN)[INFO]$(NC) 清理数据库..."; \
	\
	# 删除分片数据库
	for i in $$(seq 0 $$(($(SHARD_COUNT)-1))); do \
		db_name="$(SHARD_DB_PREFIX)_$$i"; \
		mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) -e "DROP DATABASE IF EXISTS $$db_name"; \
	done; \
	\
	# 删除参考数据库
	mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) -e "DROP DATABASE IF EXISTS $(REFERENCE_DB)"; \
	\
	echo "$(GREEN)[INFO]$(NC) 数据库清理完成"

# 连接参考数据库
connect-ref:
	@mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) $(REFERENCE_DB)

# 连接指定分片数据库
connect-shard:
	@read -p "请输入分片编号 (0-$(shell echo $(($(SHARD_COUNT)-1)))): " shard_id; \
	if [ -z "$$shard_id" ] || [ "$$shard_id" -lt 0 ] || [ "$$shard_id" -ge $(SHARD_COUNT) ]; then \
		echo "$(RED)[ERROR]$(NC) 无效的分片编号: $$shard_id"; \
		exit 1; \
	fi; \
	db_name="$(SHARD_DB_PREFIX)_$$shard_id"; \
	mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) $$db_name

# 连接应用用户
connect-app:
	@mysql -h$(DB_HOST) -P$(DB_PORT) -upp_app -p$(DB_APP_PASSWORD) $(REFERENCE_DB)

# 加载测试数据
load-test-data:
	@echo "$(GREEN)[INFO]$(NC) 加载测试数据..."
	@mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) $(REFERENCE_DB) -e "
		INSERT IGNORE INTO merchant (merchant_id, merchant_no, merchant_name, business_license,
			contact_person, contact_phone, contact_email, business_address, settlement_account,
			settlement_bank, status, risk_level, fee_rate, daily_limit, single_limit, created_at)
		VALUES
			(9001, 'TEST900001', '测试商户9001', '91110000000000901X', '测试用户1', '13900139001', 'test9001@test.com',
			 '北京市测试地址1', '6222021234567890901', '测试银行1', 'ACTIVE', 'LOW', 0.0060, 100000.00, 10000.00, NOW()),
			(9002, 'TEST900002', '测试商户9002', '91110000000000902X', '测试用户2', '13900139002', 'test9002@test.com',
			 '上海市测试地址2', '6222021234567890902', '测试银行2', 'ACTIVE', 'MEDIUM', 0.0080, 200000.00, 20000.00, NOW());
	"
	@echo "$(GREEN)[INFO]$(NC) 测试数据加载完成"

# 清理测试数据
clear-test-data:
	@echo "$(YELLOW)[WARN]$(NC) 清理测试数据..."
	@mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) $(REFERENCE_DB) -e "
		DELETE FROM api_key WHERE merchant_id IN (9001, 9002);
		DELETE FROM merchant_account WHERE merchant_id IN (9001, 9002);
		DELETE FROM merchant WHERE merchant_id IN (9001, 9002);
	"
	@for i in $$(seq 0 $$(($(SHARD_COUNT)-1))); do \
		db_name="$(SHARD_DB_PREFIX)_$$i"; \
		mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) $$db_name -e "
			DELETE FROM payment_transaction WHERE merchant_id IN (9001, 9002);
			DELETE FROM payment_order WHERE merchant_id IN (9001, 9002);
		" 2>/dev/null || true; \
	done
	@echo "$(GREEN)[INFO]$(NC) 测试数据清理完成"

# 重置计数器
reset-counters:
	@echo "$(GREEN)[INFO]$(NC) 重置计数器..."
	@mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) $(REFERENCE_DB) -e "
		ALTER TABLE merchant AUTO_INCREMENT = 10000;
		ALTER TABLE api_key AUTO_INCREMENT = 10000;
		ALTER TABLE merchant_application AUTO_INCREMENT = 10000;
	"
	@for i in $$(seq 0 $$(($(SHARD_COUNT)-1))); do \
		db_name="$(SHARD_DB_PREFIX)_$$i"; \
		mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) $$db_name -e "
			ALTER TABLE payment_transaction AUTO_INCREMENT = 1;
			ALTER TABLE payment_order AUTO_INCREMENT = 1;
			ALTER TABLE domain_event AUTO_INCREMENT = 1;
		" 2>/dev/null || true; \
	done
	@echo "$(GREEN)[INFO]$(NC) 计数器重置完成"

# 检查SQL语法
check-syntax:
	@echo "$(GREEN)[INFO]$(NC) 检查SQL文件语法..."
	@for sql_file in $(SQL_DIR)/*.sql; do \
		echo "检查: $$sql_file"; \
		mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) --execute="source $$sql_file" 2>&1 | grep -E "(ERROR|WARN)" || echo "语法正确"; \
	done

# 创建测试数据库（用于开发）
create-test:
	@echo "$(GREEN)[INFO]$(NC) 创建测试数据库..."
	@mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) -e "
		CREATE DATABASE IF NOT EXISTS payment_test
		CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci
		COMMENT '支付平台测试数据库';
	"
	@mysql -h$(DB_HOST) -P$(DB_PORT) -u$(DB_ROOT_USER) -p$(DB_ROOT_PASSWORD) payment_test < $(SQL_DIR)/01_reference_tables.sql
	@echo "$(GREEN)[INFO]$(NC) 测试数据库创建完成"