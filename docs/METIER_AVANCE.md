# CRUD + advanced business ("métier avancé") per microservice

Rule agreed with the tutor: every microservice delivers
1. a **complete CRUD** on its main entities (REST, validation, pagination, error handling),
2. **at least two advanced business functions** that contain real business rules, not just storage.

Publish events (Kafka) with the outbox pattern where marked.

| Service | CRUD | Advanced business functions |
|---|---|---|
| **User Service** (MySQL) | Create / read / update / soft-delete users, addresses | Role assignment (synced with Keycloak) · suspend / reactivate with status history · publish `UserRegistered`, `UserStatusChanged` |
| **KYC & Verification** (MongoDB) | CRUD on KYC cases, identity documents | Verification workflow (submit → review → verify / reject) · risk level scoring · document expiry check · publish `KycVerified` |
| **Bank Account** (PostgreSQL) | Open / read / update / close accounts | Debit & credit with idempotency key and immutable ledger · funds reservation (reserve / capture / release) · freeze account · account statement for a period · overdraft rule (balance never below limit) |
| **Transaction** (PostgreSQL) | Initiate / read / list / cancel transfers | **Transfer saga** (debit → credit, compensation on failure) · idempotency by `reference` · daily limit check · outbox · publish `TransactionCompleted` / `TransactionFailed` |
| **Card & Payment** (MySQL) | Issue / read / update / delete cards, read payments | Activate / block / unblock · limits control (daily, monthly) · **payment saga** (reserve funds → confirm or release) · card expiry · publish `PaymentCompleted` |
| **Loan & Credit** (PostgreSQL) | CRUD on products, applications; read loan items and installments | Eligibility check with history and reapply · monthly payment + amortization schedule · approval workflow (agent decision) · **disbursement saga** · late installment detection (scheduler) · publish `LoanApproved` |
| **Notification & Alert** (PostgreSQL) | CRUD on notifications, preferences, templates; read deliveries | Consume Kafka events (`LoanApproved`, generic `notification-requests`) with idempotency by `sourceService:sourceEventId` · template rendering with `{{variables}}` and versioning · channel routing by user preferences (CRITICAL alerts cannot be muted) · multi-channel delivery (EMAIL, SMS, PUSH, IN_APP) with retry and exponential backoff (scheduler) · notification status aggregation (COMPLETED / PARTIALLY_FAILED / FAILED) · read / unread with unread counter |
| **AI Banking Assistant** (MongoDB) | CRUD on advice requests and alerts | Anomaly detection on transactions (statistical rule) · spending forecast (moving average) · personalized advice generation · publish `AnomalyDetected` |

## Definition of done for a service
- [ ] All CRUD endpoints work through the gateway with a valid JWT
- [ ] Role rules applied (CLIENT / BANK_AGENT / ADMINISTRATOR)
- [ ] Advanced functions implemented and covered by unit tests
- [ ] Kafka events published / consumed as in the architecture diagram
- [ ] Postman collection or Swagger available for the demo
