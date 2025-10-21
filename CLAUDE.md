# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

The PP Payment Platform is a comprehensive learning-oriented payment processing system designed as a microservices architecture research project. It simulates a real payment platform connecting users, merchants, and payment channels through a complete payment workflow.

## Technology Stack

### Core Technologies
- **Backend**: Spring Cloud Alibaba microservices framework
- **RPC Communication**: Apache Dubbo
- **Database**: MySQL 8.0+ with ShardingSphere for sharding
- **ORM**: MyBatis-Plus
- **Caching**: Redis (distributed) + Caffeine (local)
- **Message Queue**: RocketMQ
- **API Gateway**: Spring Cloud Gateway
- **Frontend**: Next.js 14+ with TypeScript and Tailwind CSS
- **Build Tool**: Maven (multi-module parent project)
- **Java Version**: Java 17+

### Infrastructure
- **Service Discovery**: Nacos
- **Circuit Breaking**: Sentinel
- **Configuration Management**: Nacos Config
- **Distributed Transactions**: Seata (minimal usage)

## Architecture

### Microservices Structure
The system is organized into domain-aligned microservices:
- `pp-gateway` - Spring Cloud Gateway for external API management
- `pp-user-service` - User management and authentication
- `pp-merchant-service` - Merchant lifecycle management
- `pp-payment-service` - Core payment processing engine
- `pp-order-service` - Order lifecycle management
- `pp-risk-service` - Risk assessment and fraud detection
- `pp-settlement-service` - Daily settlement and reconciliation
- `pp-notification-service` - Webhook and notification delivery
- `pp-common` - Shared DTOs, enums, and utilities

### Database Architecture
- **Sharding Strategy**: Hybrid sharding with merchant_id hash + time-based partitioning
- **Data Sources**: 4 sharded databases (payment_db_0 through payment_db_3) + 1 reference database (payment_ref)
- **Key Tables**: payment_transaction, payment_order, payment_refund (sharded); merchant, payment_channel (broadcast)

## Development Commands

### Specification-Driven Development
This project uses a specification-first approach with custom Claude AI commands:

- `/speckit.specify` - Create detailed feature specifications from natural language
- `/speckit.plan` - Generate implementation plans using templates
- `/speckit.tasks` - Break down features into dependency-ordered development tasks
- `/speckit.implement` - Execute implementation by processing all tasks in tasks.md
- `/speckit.analyze` - Perform cross-artifact consistency analysis
- `/speckit.clarify` - Identify underspecified areas in specifications
- `/speckit.checklist` - Generate custom checklists based on requirements
- `/speckit.constitution` - Update project constitution from principles

### Database Setup
```bash
# Create databases and initialize schema
mysql -u root -p payment_ref < infrastructure/sql/01_reference_tables.sql
mysql -u root -p payment_db_0 < infrastructure/sql/02_sharded_tables.sql
mysql -u root -p payment_db_1 < infrastructure/sql/02_sharded_tables.sql
mysql -u root -p payment_db_2 < infrastructure/sql/02_sharded_tables.sql
mysql -u root -p payment_db_3 < infrastructure/sql/02_sharded_tables.sql

# Initialize procedures and seed data
mysql -u root -p payment_ref < infrastructure/sql/03_procedures_functions.sql
mysql -u root -p payment_ref < infrastructure/sql/04_seed_data.sql
```

### Local Development
```bash
# Start all services with Docker Compose
docker-compose up -d

# Build the entire project
mvn clean install

# Run specific microservice
mvn spring-boot:run -pl pp-payment-service

# Run tests
mvn test

# Run integration tests
mvn verify -P integration-test
```

## Key Principles (from Constitution)

### Learning-Oriented Architecture
- Prioritize functional completeness and logical clarity over production-grade security
- Maintain educational value with well-documented, understandable code
- Demonstrate modern microservices patterns

### Spring Cloud Alibaba Mandate
- All inter-service communication MUST use Apache Dubbo RPC
- Service boundaries align with payment domain concepts
- Use Nacos for service discovery and configuration management

### Payment Flow Requirements
The system implements complete payment workflows:
- Merchant onboarding and API key management
- Payment channel integration and routing (Alipay, WeChat, Bank Cards)
- Transaction processing (pay, refund, query) with status tracking
- Order lifecycle management with payment synchronization
- Risk control with configurable rules
- Daily settlement and reconciliation processes
- Reliable webhook notification delivery

## File Structure Conventions

### Maven Multi-Module Layout
```
pp-pay-platform/                 # Parent POM
├── pp-gateway/                  # API Gateway
├── pp-user-service/            # User management
├── pp-merchant-service/        # Merchant management
├── pp-payment-service/         # Payment processing
├── pp-order-service/           # Order management
├── pp-risk-service/            # Risk control
├── pp-settlement-service/      # Settlement processing
├── pp-notification-service/    # Notifications
├── pp-common/                  # Shared modules
└── pom.xml                     # Parent POM

frontend/
├── user-portal/               # Customer payment interface
├── merchant-dashboard/        # Merchant management
└── admin-console/            # Platform administration

infrastructure/
├── docker-compose.yml         # Local development
├── sql/                       # Database schemas
├── redis/                     # Redis configuration
└── rocketmq/                  # MQ configuration
```

### Specification Management
All feature specifications are managed in the `specs/` directory:
- `spec.md` - Feature requirements and user stories
- `plan.md` - Technical implementation plan
- `tasks.md` - Detailed development task breakdown
- `data-model.md` - Database schema and relationships
- `research.md` - Technical research and decisions
- `contracts/` - API specifications and test contracts

## Development Workflow

### Specification-First Process
1. **Specification**: Define feature requirements with `/speckit.specify`
2. **Planning**: Create implementation plan with `/speckit.plan`
3. **Task Breakdown**: Generate development tasks with `/speckit.tasks`
4. **Implementation**: Execute all tasks with `/speckit.implement`
5. **Validation**: Verify completeness with `/speckit.analyze`

### Testing Strategy
- **Unit Tests**: JUnit 5, Mockito for backend logic
- **Integration Tests**: Testcontainers for database integration
- **End-to-End Tests**: Cypress for frontend workflows
- **Performance Tests**: Load testing for payment scenarios

## Important Notes

### Database Sharding
- Always include `merchant_id` in queries for proper routing
- Use broadcast tables for reference data (merchants, channels)
- Test cross-shard query performance in development

### Payment Processing
- Implement proper idempotency for payment operations
- Use compensation patterns for distributed transactions
- Maintain comprehensive audit trails for all operations

### Error Handling
- Payment operations must handle network timeouts and retries
- Implement proper state machine for transaction status transitions
- Provide clear error codes for frontend integration

This project emphasizes educational value while demonstrating production-ready patterns for payment processing systems. All development should prioritize clarity, documentation, and learning outcomes.
- 所有文档和注释等，使用中文
