# Bank Account Service

Microservice **Bank Account** of the banking platform (Spring Boot, PostgreSQL, Kafka, Keycloak JWT, Eureka).

## Run locally

```bash
docker compose up -d          # PostgreSQL :5432, Kafka :9092, Keycloak :8180
mvn spring-boot:run           # service on :8082
```

Swagger UI: http://localhost:8082/swagger-ui.html

Eureka (`:8761`) and Config Server (`:8888`) are optional locally: the service starts without them.

### Keycloak (one-time setup)
1. Open http://localhost:8180 (admin / admin), create the realm **bank**.
2. Create realm roles: `CLIENT`, `BANK_AGENT`, `ADMIN`, `SERVICE`.
3. Create a public client (e.g. `bank-frontend`) with *Direct access grants* enabled (to get tokens from Postman).
4. Add a user attribute `userId` (a number) and a *User Attribute* mapper that puts it in the access token as the claim `userId` (type: long).

## What is implemented

### CRUD
| Method | URL | Who |
|---|---|---|
| POST | `/api/accounts` | CLIENT (own), BANK_AGENT, ADMIN |
| GET | `/api/accounts/{id}` , `/number/{accountNumber}` , `/me` | owner or staff |
| GET | `/api/accounts?ownerId=&status=&type=&page=&size=` | client: own only, staff: all |
| PUT | `/api/accounts/{id}` | owner or staff (type, only while ACTIVE) |
| DELETE | `/api/accounts/{id}?reason=` | staff (soft close, balance must be 0) |

### Advanced business logic (staff / `SERVICE` role)
| Method | URL | Rule |
|---|---|---|
| POST | `/api/accounts/{id}/debit` | ACTIVE only, cannot touch reserved funds, idempotent on `reference` |
| POST | `/api/accounts/{id}/credit` | ACTIVE or FROZEN, idempotent on `reference` |
| POST | `/api/accounts/{id}/reserve` | puts funds on hold, TTL (default 15 min) |
| POST | `/api/reservations/{reference}/capture` | reservation becomes a DEBIT |
| POST | `/api/reservations/{reference}/release` | funds given back |
| POST | `/api/accounts/{id}/freeze` / `unfreeze` | status change + audit history |

Queries: `/balance`, `/check-funds?amount=`, `/validate`, `/ledger?from=&to=`, `/reservations`, `/status-history`.

Other rules: `available = balance - reserved`, every money movement writes a `LedgerEntry` (with `balanceAfter`), every status change writes an `AccountStatusHistory`, row lock (`PESSIMISTIC_WRITE`) + `@Version`, expired reservations released by a scheduled job.

### Kafka (topic names in `application.yml`, to align with the other teams)
- **Published**: `AccountOpened` -> `account.opened`
- **Consumed**: `KycVerified` (opens a default account), `UserStatusChanged` (freeze / unfreeze), `PaymentCompleted` (capture), `LoanApproved` (credit), `AnomalyDetected` (freeze if HIGH / CRITICAL)

## Tests
```bash
mvn test
```
