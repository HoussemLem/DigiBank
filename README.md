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
    ├── financial-management-service  :8087  PostgreSQL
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

## AI chat assistant

The client chat uses Spring AI with Gemini. Set `GEMINI_API_KEY` in the environment of the
`ai-assistant-service` process before starting it. The default model is `gemini-3.8-flash`; override it
with `GEMINI_MODEL` if needed. Keep the key out of source control and frontend code.

## Test the chain: Keycloak -> gateway -> service

```bash
TOKEN=$(curl -s -X POST http://localhost:8180/realms/digibank/protocol/openid-connect/token \
  -d client_id=digibank-frontend -d grant_type=password \
  -d username=client1 -d password=client1 | jq -r .access_token)

curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/users/ping
```

Demo users: `client1` / `client1` (CLIENT), `agent1` / `agent1` (BANK_AGENT),
`admin1` / `admin1` (ADMINISTRATOR), `client2` / `Client2@Demo26` (CLIENT),
`agent2` / `Agent2@Demo26` (BANK_AGENT), `admin2` / `Admin2@Demo26` (ADMINISTRATOR).
Sign in with either the username or email address as the identifier.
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
- The Config Server reads `../config-repo`: start it from the repository root or from its own folder.
- Database schemas are created by `ddl-auto: update` for now. Move to Flyway migrations before the demo.
