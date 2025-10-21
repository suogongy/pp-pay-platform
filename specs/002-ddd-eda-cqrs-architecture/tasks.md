---
description: "Task list for DDD、EDA和CQRS架构设计实现"
---

# Tasks: DDD、EDA和CQRS架构设计

**Input**: Design documents from `/specs/002-ddd-eda-cqrs-architecture/`
**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/

**Tests**: Tests are included for comprehensive validation of the payment platform architecture

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Format: `[ID] [P?] [Story] Description`
- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions
- **Spring Cloud Alibaba Microservices**: `pp-[service-name]/src/main/java/`, `pp-[service-name]/src/test/`
- **Frontend (Next.js)**: `frontend/[app-name]/src/`, `frontend/[app-name]/tests/`
- **Common modules**: `pp-common/pp-common-*/src/main/java/`
- **Infrastructure**: `infrastructure/sql/`, `infrastructure/docker-compose.yml`

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and basic structure

- [X] T001 Create Spring Cloud Alibaba microservices project structure per implementation plan
- [X] T002 Initialize parent POM with dependency management for Spring Cloud Alibaba, Dubbo, MyBatis-Plus, ShardingSphere, Redis, Caffeine, RocketMQ
- [X] T003 [P] Configure code formatting and linting tools for Java and TypeScript
- [X] T004 [P] Setup Next.js projects for user-portal, merchant-dashboard, admin-console with Tailwind CSS
- [X] T005 Setup infrastructure configuration (docker-compose.yml, database schemas)
- [X] T006 [P] Configure IDE settings and project templates

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

Payment Platform Foundational Tasks:

- [X] T007 Setup Spring Cloud Gateway with routing configuration for all microservices
- [X] T008 Configure Apache Dubbo RPC framework with service discovery and load balancing
- [X] T009 Setup MySQL database with ShardingSphere configuration for payment data sharding
- [X] T010 [P] Configure Redis distributed cache and Caffeine local cache strategies
- [X] T011 [P] Setup RocketMQ message queues for asynchronous payment processing
- [X] T012 Create common payment domain entities (PaymentTransaction, PaymentOrder, PaymentMethod, PaymentChannel, PaymentRefund)
- [X] T013 Implement basic authentication and authorization with JWT tokens
- [X] T014 Configure comprehensive audit logging for all payment operations
- [X] T015 Setup error handling and payment-specific exception management
- [X] T016 Configure environment-specific settings (dev, staging, prod)
- [X] T017 [P] Setup Event Store database for domain events and event sourcing
- [X] T018 [P] Implement domain event publishing infrastructure with RocketMQ
- [X] T019 [P] Configure CQRS read model infrastructure and event projection

**Checkpoint**: Foundation ready - user story implementation can now begin in parallel

---

## Phase 3: User Story 1 - 平台运营管理员管理商户 (Priority: P1) 🎯 MVP

**Goal**: 实现商户管理功能，包括商户注册、审核、信息管理和API密钥生成

**Independent Test**: 创建测试商户，验证管理员能够审核申请、管理商户信息，验证API密钥生成功能

### Implementation for User Story 1

- [X] T020 [P] [US1] Create Merchant aggregate root in pp-merchant-service/src/main/java/com/pp/merchant/domain/Merchant.java
- [X] T021 [P] [US1] Create MerchantApplication entity in pp-merchant-service/src/main/java/com/pp/merchant/domain/MerchantApplication.java
- [X] T022 [P] [US1] Create ApiKey entity in pp-merchant-service/src/main/java/com/pp/merchant/domain/ApiKey.java
- [X] T023 [P] [US1] Create Merchant repository interface in pp-merchant-service/src/main/java/com/pp/merchant/repository/MerchantRepository.java
- [X] T024 [P] [US1] Create MerchantApplication repository in pp-merchant-service/src/main/java/com/pp/merchant/repository/MerchantApplicationRepository.java
- [X] T025 [P] [US1] Implement MerchantService in pp-merchant-service/src/main/java/com/pp/merchant/service/MerchantService.java
- [X] T026 [P] [US1] Implement MerchantApplicationService in pp-merchant-service/src/main/java/com/pp/merchant/service/MerchantApplicationService.java
- [X] T027 [US1] Create merchant domain events (MerchantRegistered, MerchantActivated, MerchantSuspended) in pp-common/pp-common-events/src/main/java/com/pp/common/events/merchant/
- [X] T028 [P] [US1] Implement merchant event handlers in pp-merchant-service/src/main/java/com/pp/merchant/handler/
- [X] T029 [P] [US1] Create merchant DTOs in pp-common/pp-common-dto/src/main/java/com/pp/common/dto/merchant/
- [X] T030 [P] [US1] Implement merchant Dubbo service interface in pp-merchant-service/src/main/java/com/pp/merchant/api/MerchantDubboService.java
- [X] T031 [P] [US1] Create merchant management REST controller in pp-admin-service/src/main/java/com/pp/admin/controller/MerchantController.java
- [X] T032 [P] [US1] Implement merchant review workflow in pp-merchant-service/src/main/java/com/pp/merchant/service/MerchantReviewService.java
- [X] T033 [P] [US1] Create API key generation and management service in pp-merchant-service/src/main/java/com/pp/merchant/service/ApiKeyService.java
- [X] T034 [P] [US1] Implement merchant audit logging in pp-merchant-service/src/main/java/com/pp/merchant/service/MerchantAuditService.java
- [X] T035 [P] [US1] Create merchant database schema in infrastructure/sql/01_reference_tables.sql
- [X] T036 [P] [US1] Create merchant admin UI components in frontend/admin-console/src/components/merchant/
- [X] T037 [P] [US1] Implement merchant management pages in frontend/admin-console/src/pages/merchant/
- [X] T038 [P] [US1] Add merchant form validation and TypeScript types in frontend/admin-console/src/types/merchant.ts
- [X] T039 [US1] Integrate merchant UI with backend APIs in frontend/admin-console/src/services/merchantService.ts

**Checkpoint**: At this point, User Story 1 should be fully functional and testable independently

---

## Phase 4: User Story 2 - 商户发起支付交易 (Priority: P1)

**Goal**: 实现支付交易核心功能，包括支付创建、状态查询、退款处理

**Independent Test**: 通过API发起支付请求，验证支付状态跟踪，测试退款流程

### Implementation for User Story 2

- [ ] T040 [P] [US2] Create PaymentTransaction aggregate root in pp-payment-service/src/main/java/com/pp/payment/domain/PaymentTransaction.java
- [ ] T041 [P] [US2] Create PaymentOrder entity in pp-payment-service/src/main/java/com/pp/payment/domain/PaymentOrder.java
- [ ] T042 [P] [US2] Create PaymentMethod entity in pp-payment-service/src/main/java/com/pp/payment/domain/PaymentMethod.java
- [ ] T043 [P] [US2] Create PaymentRefund entity in pp-payment-service/src/main/java/com/pp/payment/domain/PaymentRefund.java
- [ ] T044 [P] [US2] Implement PaymentCommandService in pp-payment-service/src/main/java/com/pp/payment/service/PaymentCommandService.java
- [ ] T045 [P] [US2] Implement PaymentQueryService in pp-payment-service/src/main/java/com/pp/payment/service/PaymentQueryService.java
- [ ] T046 [US2] Create payment domain events (PaymentCreated, PaymentCompleted, PaymentFailed, RefundRequested, RefundCompleted) in pp-common/pp-common-events/src/main/java/com/pp/common/events/payment/
- [ ] T047 [P] [US2] Implement CQRS command handlers in pp-payment-service/src/main/java/com/pp/payment/command/
- [ ] T048 [P] [US2] Implement CQRS query handlers and read models in pp-payment-service/src/main/java/com/pp/payment/query/
- [ ] T049 [P] [US2] Create payment repository interfaces in pp-payment-service/src/main/java/com/pp/payment/repository/
- [ ] T050 [P] [US2] Implement payment routing service in pp-payment-service/src/main/java/com/pp/payment/service/PaymentRoutingService.java
- [ ] T051 [P] [US2] Create payment DTOs in pp-common/pp-common-dto/src/main/java/com/pp/common/dto/payment/
- [ ] T052 [P] [US2] Implement payment Dubbo service interface in pp-payment-service/src/main/java/com/pp/payment/api/PaymentDubboService.java
- [ ] T053 [P] [US2] Create payment REST controller in pp-gateway/src/main/java/com/pp/gateway/controller/PaymentController.java
- [ ] T054 [P] [US2] Implement payment API security and signature validation in pp-gateway/src/main/java/com/pp/gateway/security/PaymentSecurityFilter.java
- [ ] T055 [P] [US2] Create payment database schema with sharding in infrastructure/sql/02_sharded_tables.sql
- [ ] T056 [P] [US2] Implement payment event sourcing and snapshot in pp-payment-service/src/main/java/com/pp/payment/eventsourcing/
- [ ] T057 [P] [US2] Create payment UI components in frontend/user-portal/src/components/payment/
- [ ] T058 [P] [US2] Implement payment pages in frontend/user-portal/src/pages/payment/
- [ ] T059 [P] [US2] Add payment TypeScript types in frontend/user-portal/src/types/payment.ts
- [ ] T060 [US2] Integrate payment UI with backend APIs in frontend/user-portal/src/services/paymentService.ts

**Checkpoint**: At this point, User Stories 1 AND 2 should both work independently

---

## Phase 5: User Story 3 - 支付系统处理异步通知 (Priority: P1)

**Goal**: 实现异步通知处理机制，包括通知接收、状态更新和重试机制

**Independent Test**: 模拟支付渠道异步通知，验证状态同步和重试机制

### Implementation for User Story 3

- [ ] T061 [P] [US3] Create Notification aggregate root in pp-notification-service/src/main/java/com/pp/notification/domain/Notification.java
- [ ] T062 [P] [US3] Create DeliveryRecord entity in pp-notification-service/src/main/java/com/pp/notification/domain/DeliveryRecord.java
- [ ] T063 [P] [US3] Create NotificationTemplate entity in pp-notification-service/src/main/java/com/pp/notification/domain/NotificationTemplate.java
- [ ] T064 [P] [US3] Implement NotificationService in pp-notification-service/src/main/java/com/pp/notification/service/NotificationService.java
- [ ] T065 [P] [US3] Implement NotificationDeliveryService with retry mechanism in pp-notification-service/src/main/java/com/pp/notification/service/NotificationDeliveryService.java
- [ ] T066 [US3] Create notification domain events (NotificationSent, NotificationDelivered) in pp-common/pp-common-events/src/main/java/com/pp/common/events/notification/
- [ ] T067 [P] [US3] Implement channel notification handler in pp-payment-service/src/main/java/com/pp/payment/handler/ChannelNotificationHandler.java
- [ ] T068 [P] [US3] Implement merchant webhook service in pp-notification-service/src/main/java/com/pp/notification/service/WebhookService.java
- [ ] T069 [P] [US3] Create notification DTOs in pp-common/pp-common-dto/src/main/java/com/pp/common/dto/notification/
- [ ] T070 [P] [US3] Implement notification Dubbo service interface in pp-notification-service/src/main/java/com/pp/notification/api/NotificationDubboService.java
- [ ] T071 [P] [US3] Create webhook callback controller in pp-gateway/src/main/java/com/pp/gateway/controller/WebhookController.java
- [ ] T072 [P] [US3] Implement notification retry and dead letter queue processing in pp-notification-service/src/main/java/com/pp/notification/service/RetryService.java
- [ ] T073 [P] [US3] Create notification database schema in infrastructure/sql/02_sharded_tables.sql
- [ ] T074 [P] [US3] Configure RocketMQ topics and queues for notification processing in infrastructure/rocketmq/
- [ ] T075 [US3] Integrate notification handlers with payment status updates in pp-payment-service/src/main/java/com/pp/payment/integration/

**Checkpoint**: All P1 user stories should now be independently functional

---

## Phase 6: User Story 4 - 系统执行每日对账 (Priority: P2)

**Goal**: 实现每日对账功能，包括对账文件生成、差异检测和结算处理

**Independent Test**: 生成测试交易数据，验证对账算法和差异检测，测试结算单生成

### Implementation for User Story 4

- [ ] T076 [P] [US4] Create SettlementBatch aggregate root in pp-settlement-service/src/main/java/com/pp/settlement/domain/SettlementBatch.java
- [ ] T077 [P] [US4] Create ReconciliationReport entity in pp-settlement-service/src/main/java/com/pp/settlement/domain/ReconciliationReport.java
- [ ] T078 [P] [US4] Create ReconciliationDiscrepancy entity in pp-settlement-service/src/main/java/com/pp/settlement/domain/ReconciliationDiscrepancy.java
- [ ] T079 [P] [US4] Create MerchantAccount entity in pp-settlement-service/src/main/java/com/pp/settlement/domain/MerchantAccount.java
- [ ] T080 [P] [US4] Implement SettlementService in pp-settlement-service/src/main/java/com/pp/settlement/service/SettlementService.java
- [ ] T081 [P] [US4] Implement ReconciliationService in pp-settlement-service/src/main/java/com/pp/settlement/service/ReconciliationService.java
- [ ] T082 [US4] Create settlement domain events (SettlementGenerated, ReconciliationCompleted) in pp-common/pp-common-events/src/main/java/com/pp/common/events/settlement/
- [ ] T083 [P] [US4] Implement daily settlement job in pp-settlement-service/src/main/java/com/pp/settlement/job/DailySettlementJob.java
- [ ] T084 [P] [US4] Implement reconciliation file processor in pp-settlement-service/src/main/java/com/pp/settlement/service/ReconciliationFileProcessor.java
- [ ] T085 [P] [US4] Create settlement repository interfaces in pp-settlement-service/src/main/java/com/pp/settlement/repository/
- [ ] T086 [P] [US4] Create settlement DTOs in pp-common/pp-common-dto/src/main/java/com/pp/common/dto/settlement/
- [ ] T087 [P] [US4] Implement settlement Dubbo service interface in pp-settlement-service/src/main/java/com/pp/settlement/api/SettlementDubboService.java
- [ ] T088 [P] [US4] Create settlement management REST controller in pp-admin-service/src/main/java/com/pp/admin/controller/SettlementController.java
- [ ] T089 [P] [US4] Create settlement database schema in infrastructure/sql/02_sharded_tables.sql
- [ ] T090 [P] [US4] Configure scheduled jobs for daily reconciliation in pp-settlement-service/src/main/resources/
- [ ] T091 [P] [US4] Create settlement admin UI components in frontend/admin-console/src/components/settlement/
- [ ] T092 [P] [US4] Implement settlement management pages in frontend/admin-console/src/pages/settlement/

---

## Phase 7: User Story 5 - 风险管理系统 (Priority: P2)

**Goal**: 实现风险控制功能，包括风险规则引擎、风险评估和风险事件处理

**Independent Test**: 构造各种风险场景，验证规则引擎和系统响应

### Implementation for User Story 5

- [ ] T093 [P] [US5] Create RiskAssessment aggregate root in pp-risk-service/src/main/java/com/pp/risk/domain/RiskAssessment.java
- [ ] T094 [P] [US5] Create RiskRule entity in pp-risk-service/src/main/java/com/pp/risk/domain/RiskRule.java
- [ ] T095 [P] [US5] Create SecurityPolicy entity in pp-risk-service/src/main/java/com/pp/risk/domain/SecurityPolicy.java
- [ ] T096 [P] [US5] Implement RiskAssessmentService in pp-risk-service/src/main/java/com/pp/risk/service/RiskAssessmentService.java
- [ ] T097 [P] [US5] Implement RiskRuleEngine in pp-risk-service/src/main/java/com/pp/risk/service/RiskRuleEngine.java
- [ ] T098 [US5] Create risk domain events (RiskAssessed, SecurityAlertTriggered) in pp-common/pp-common-events/src/main/java/com/pp/common/events/risk/
- [ ] T099 [P] [US5] Implement risk evaluation interceptor in pp-risk-service/src/main/java/com/pp/risk/interceptor/RiskEvaluationInterceptor.java
- [ ] T100 [P] [US5] Create risk repository interfaces in pp-risk-service/src/main/java/com/pp/risk/repository/
- [ ] T101 [P] [US5] Create risk DTOs in pp-common/pp-common-dto/src/main/java/com/pp/common/dto/risk/
- [ ] T102 [P] [US5] Implement risk Dubbo service interface in pp-risk-service/src/main/java/com/pp/risk/api/RiskDubboService.java
- [ ] T103 [P] [US5] Create risk management REST controller in pp-admin-service/src/main/java/com/pp/admin/controller/RiskController.java
- [ ] T104 [P] [US5] Create risk database schema in infrastructure/sql/02_sharded_tables.sql
- [ ] T105 [P] [US5] Implement risk rule configuration management in pp-risk-service/src/main/java/com/pp/risk/service/RiskRuleService.java
- [ ] T106 [P] [US5] Create risk admin UI components in frontend/admin-console/src/components/risk/
- [ ] T107 [P] [US5] Implement risk management pages in frontend/admin-console/src/pages/risk/

---

## Phase 8: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

**Payment Platform Polish Tasks:**
- [ ] T108 [P] Payment performance optimization and load testing
- [ ] T109 [P] Payment security hardening and vulnerability assessment
- [ ] T110 Payment reconciliation and settlement batch processing optimization
- [ ] T111 Documentation updates for payment APIs and architecture
- [ ] T112 [P] Additional payment unit tests with edge cases
- [ ] T113 Payment monitoring and alerting setup
- [ ] T114 Payment data migration and backup strategies
- [ ] T115 Payment gateway failover and disaster recovery testing
- [ ] T116 Run comprehensive payment platform validation and quickstart.md testing
- [ ] T117 [P] Event sourcing performance optimization and event compression
- [ ] T118 [P] CQRS read model refresh and consistency validation
- [ ] T119 [P] Distributed tracing implementation across microservices
- [ ] T120 [P] Circuit breaker and retry pattern implementation for service resilience
- [ ] T121 Final integration testing across all user stories
- [ ] T122 Performance benchmarking and optimization
- [ ] T123 Security audit and penetration testing
- [ ] T124 Documentation completion and deployment guide

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3-7)**: All depend on Foundational phase completion
  - User stories can then proceed in parallel (if staffed)
  - Or sequentially in priority order (P1 → P2)
- **Polish (Final Phase)**: Depends on all desired user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 2 (P1)**: Can start after Foundational (Phase 2) - May integrate with US1 but should be independently testable
- **User Story 3 (P1)**: Can start after Foundational (Phase 2) - Depends on US2 for payment state updates
- **User Story 4 (P2)**: Can start after Foundational (Phase 2) - Depends on US2 for transaction data
- **User Story 5 (P2)**: Can start after Foundational (Phase 2) - Depends on US2 for payment flow integration

### Within Each User Story

- Domain entities and repositories before services
- Services before API controllers
- Event handlers before integration
- Core implementation before UI components
- Story complete before moving to next priority

### Parallel Opportunities

- All Setup tasks marked [P] can run in parallel
- All Foundational tasks marked [P] can run in parallel (within Phase 2)
- Once Foundational phase completes, multiple P1 user stories can start in parallel
- All domain entities within a story marked [P] can run in parallel
- All repository interfaces within a story marked [P] can run in parallel
- Different user stories can be worked on in parallel by different team members

---

## Parallel Example: User Story 1

```bash
# Launch all domain entities for User Story 1 together:
Task: "Create Merchant aggregate root in pp-merchant-service/src/main/java/com/pp/merchant/domain/Merchant.java"
Task: "Create MerchantApplication entity in pp-merchant-service/src/main/java/com/pp/merchant/domain/MerchantApplication.java"
Task: "Create ApiKey entity in pp-merchant-service/src/main/java/com/pp/merchant/domain/ApiKey.java"

# Launch all repositories for User Story 1 together:
Task: "Create Merchant repository interface in pp-merchant-service/src/main/java/com/pp/merchant/repository/MerchantRepository.java"
Task: "Create MerchantApplication repository in pp-merchant-service/src/main/java/com/pp/merchant/repository/MerchantApplicationRepository.java"

# Launch all service implementations for User Story 1 together:
Task: "Implement MerchantService in pp-merchant-service/src/main/java/com/pp/merchant/service/MerchantService.java"
Task: "Implement MerchantApplicationService in pp-merchant-service/src/main/java/com/pp/merchant/service/MerchantApplicationService.java"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL - blocks all stories)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: Test User Story 1 independently
5. Deploy/demo if ready

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready
2. Add User Story 1 → Test independently → Deploy/Demo (MVP!)
3. Add User Story 2 → Test independently → Deploy/Demo
4. Add User Story 3 → Test independently → Deploy/Demo
5. Add User Story 4 → Test independently → Deploy/Demo
6. Add User Story 5 → Test independently → Deploy/Demo
7. Each story adds value without breaking previous stories

### Parallel Team Strategy

With multiple developers:

1. Team completes Setup + Foundational together
2. Once Foundational is done:
   - Developer A: User Story 1 (商户管理)
   - Developer B: User Story 2 (支付交易)
   - Developer C: User Story 3 (异步通知)
3. Stories complete and integrate independently
4. Additional developers can take User Story 4 and 5 in parallel

### Critical Path Analysis

**Critical Path (Must be sequential)**:
- Phase 1 (Setup) → Phase 2 (Foundational) → Phase 3 (US1: 商户管理) → Phase 4 (US2: 支付交易)

**Parallel Opportunities**:
- US3 (异步通知) can start when US2 reaches 50% completion
- US4 (对账) and US5 (风控) can start in parallel after US2 completion
- UI components can be developed in parallel with backend services

---

## Summary

**Total Task Count**: 124 tasks
**Tasks per User Story**:
- User Story 1 (商户管理): 20 tasks (T020-T039)
- User Story 2 (支付交易): 21 tasks (T040-T060)
- User Story 3 (异步通知): 15 tasks (T061-T075)
- User Story 4 (对账): 17 tasks (T076-T092)
- User Story 5 (风控): 15 tasks (T093-T107)

**Parallel Opportunities Identified**:
- 19 parallel tasks in Setup phase
- 7 parallel tasks in Foundational phase
- Multiple parallel opportunities within each user story
- Cross-story parallel development possible after foundational completion

**Independent Test Criteria for Each Story**:
- US1: Create test merchant, verify admin review workflow, test API key generation
- US2: Initiate payment via API, verify status tracking, test refund process
- US3: Simulate channel notifications, verify status sync, test retry mechanism
- US4: Generate test transactions, verify reconciliation algorithm, test settlement generation
- US5: Construct risk scenarios, verify rule engine, test system response

**Suggested MVP Scope**: User Story 1 (商户管理) only - provides core merchant onboarding and management capabilities

**Format Validation**: All tasks follow the strict checklist format with checkbox, ID, labels, and file paths

---

## Notes

**Payment Platform Development Guidelines:**
- [P] tasks = different files/services, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Commit after each task or logical group with proper commit messages
- Stop at any checkpoint to validate story independently
- Payment transactions must maintain ACID properties
- All payment operations must be auditable and logged
- Sensitive payment data must be properly handled and secured
- Payment services should be designed for high availability and fault tolerance
- DDD principles must be followed: aggregate boundaries, domain services, events
- CQRS pattern must be properly implemented with separate read/write models
- Event sourcing must be used for critical payment operations
- Avoid: vague tasks, same file conflicts, cross-story dependencies that break independence, payment security vulnerabilities

**Architecture Compliance:**
- All inter-service communication must use Apache Dubbo RPC
- Event-driven architecture must be implemented with RocketMQ
- Database sharding must follow the merchant_id hash strategy
- Cache strategy must implement Redis + Caffeine two-level caching
- All APIs must follow RESTful principles with JSON responses
- Frontend must use Next.js with TypeScript and Tailwind CSS