# DigiBank – Digital Banking Platform (microservices)

Spring Boot 4.0.9 · Spring Cloud 2025.1.4 · Java 21 · Maven multi-module

## Structure

```
digibank/
├── pom.xml                  parent (versions, modules)
├── docker-compose.yml       MySQL, PostgreSQL, MongoDB, Kafka, Keycloak
├── infra/                   DB init scripts + Keycloak realm (roles + demo users)
├── config-repo/             configuration served by the Config Server
├── discovery-server/        Eureka                      :8761
├── config-server/           Spring Cloud Config         :8888
├── api-gateway/             Spring Cloud Gateway        :8080
└── services/
    ├── user-service                  :8081  MySQL
    ├── kyc-service                   :8082  MongoDB
    ├── bank-account-service          :8083  PostgreSQL
    ├── transaction-service           :8084  PostgreSQL   (Feign -> bank-account)
    ├── card-payment-service          :8085  MySQL        (Feign -> bank-account)
    ├── loan-credit-service           :8086  PostgreSQL   (Feign -> kyc)
    ├── notification-alert-service    :8087  PostgreSQL   (Kafka consumer, sends alerts)
    └── ai-assistant-service          :8088  MongoDB
```

Keycloak: http://localhost:8180 (admin / admin), realm `digibank`.

## Prerequisites
JDK 21, Maven 3.9+, Docker Desktop.

## Start (in this order)

```bash
# 1. infrastructure
docker compose up -d

# 2. discovery, then config, then gateway, then your service(s)
mvn -pl discovery-server spring-boot:run
mvn -pl config-server    spring-boot:run     # run from the repo root or the module folder
mvn -pl api-gateway      spring-boot:run
mvn -pl services/user-service spring-boot:run
```

Check Eureka at http://localhost:8761 – every started service must appear.

## Test the chain: Keycloak -> gateway -> service

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/digibank/protocol/openid-connect/token \
  -d client_id=digibank-frontend -d grant_type=password \
  -d username=client1 -d password=client1 | jq -r .access_token)

curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/users/ping
```

Demo users (password = username): `client1` (CLIENT), `agent1` (BANK_AGENT), `admin1` (ADMINISTRATOR).
The `/ping` controller in each service is temporary: delete it when you add real endpoints.

## Team conventions
- One module = one bounded context = one database. **Never** read another service's database.
- Other services are referenced **by ID only** (`userId`, `accountId`...). Use Feign for the few
  synchronous calls, Kafka events for everything else.
- Package layout inside a service: `api` (controllers + DTOs) · `application` (use cases) ·
  `domain` (entities, rules) · `infrastructure` (repositories, Kafka, Feign).
- Entities are never returned by controllers: use DTOs.
- Secure endpoints with `@PreAuthorize("hasRole('ADMINISTRATOR')")` etc.
- Every service must provide full CRUD + the advanced business functions listed in
  `docs/METIER_AVANCE.md`.
- Branches: `main` (stable) · `develop` · `feature/<service>-<topic>`. Pull request + one review.

## Known points to verify on first run
- Spring Boot 4 / Spring Cloud 2025.1 are recent: if Maven cannot resolve an artifact, check its
  name on https://start.spring.io (starters were renamed in Boot 4).
- The Config Server looks in both `../config-repo` and `./config-repo`, so it works when started from
  the repository root (IntelliJ) or from its own folder (`mvn spring-boot:run`). Check it with
  http://localhost:8888/api-gateway/default: `propertySources` must not be empty.
- The gateway needs port 8080. On Windows, an Oracle XE install keeps it busy (`TNSLSNR`); stop the
  `OracleXETNSListener` service (administrator PowerShell: `Stop-Service OracleXETNSListener`) before the demo.
- Database schemas are created by `ddl-auto: update` for now. Move to Flyway migrations before the demo.
