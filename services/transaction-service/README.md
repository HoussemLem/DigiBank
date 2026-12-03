# transaction-service — Transfer (Virement)

Port **8084** · Eureka name **transaction-service** · Gateway route `/api/transactions/**` · MySQL `transaction_db` (Docker MySQL, port 3307)

## Run
```bash
# with the full stack (docker compose up -d, then discovery-server, config-server, api-gateway)
mvn -pl services/transaction-service spring-boot:run

# alone on a laptop, WITHOUT Docker (MySQL from XAMPP on 3306, no Keycloak, still registers in Eureka)
mvn -pl services/transaction-service spring-boot:run -Dspring-boot.run.profiles=local
```
Test console: http://localhost:8084 (profile `local`).

## Endpoints (`/api/transactions`)
| Method | URL | Role |
|---|---|---|
| POST | `/api/transactions` | Create a transfer (`PENDING`) |
| GET | `/api/transactions` | List (`?clientId=`, `?status=`, `?accountId=`) |
| GET | `/api/transactions/{id}` · `/reference/{ref}` | Read |
| PUT | `/api/transactions/{id}` | Update (only `PENDING`) |
| DELETE | `/api/transactions/{id}` | Delete (forbidden if `COMPLETED`) |
| POST | `/api/transactions/{id}/validate` | Checks → `VALIDATED` or `REJECTED` |
| POST | `/api/transactions/{id}/execute` | Debit + credit → `COMPLETED` (or `FAILED`, with refund) |
| POST | `/api/transactions/{id}/cancel` | Cancel (`PENDING` / `VALIDATED`) |
| GET | `/api/transactions/{id}/validations` · `/history` | Checks done · status history |

Life cycle: `PENDING → VALIDATED → COMPLETED`, `PENDING → REJECTED`, `PENDING/VALIDATED → CANCELLED`, `VALIDATED → FAILED`.
Checks: `SAME_ACCOUNT`, `ACCOUNT_STATUS`, `BALANCE_CHECK`, `DAILY_LIMIT` (5 000 TND / account / day).

## Bank Account (OpenFeign)
`app.bank-account.enabled: false` simulates accounts until bank-account-service is ready
(every account ACTIVE with 10 000 TND, except **99** = BLOCKED and **404** = not found).
Contract expected from bank-account-service: `GET /api/accounts/{id}`, `POST /api/accounts/{id}/debit`, `POST /api/accounts/{id}/credit`.
