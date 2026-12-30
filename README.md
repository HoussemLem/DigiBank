# DigiBank

DigiBank is a digital banking demo built as a Spring Boot microservice project. Clients can manage accounts, transfers, cards, loans, identity verification, and notifications. Bank agents and administrators have separate workspaces for review and operations.

## Stack

- Java 17, Spring Boot 4, Spring Cloud Gateway, Eureka, and Config Server
- Keycloak for sign-in and role-based access
- MySQL, PostgreSQL, and MongoDB, with a separate database for each business service
- OpenFeign for service-to-service calls and Kafka for events
- React, TypeScript, and Vite for the web application
- Spring AI with Gemini for the optional banking assistant

## Services

| Service | Port | Database | Main purpose |
| --- | ---: | --- | --- |
| Discovery Server | 8761 | — | Eureka service registry |
| Config Server | 8888 | — | Shared configuration from `config-repo` |
| API Gateway | 8080 | — | Authenticated entry point and OpenAPI catalog |
| User Service | 8081 | MySQL `user_db` | User profiles and status |
| KYC Service | 8082 | MongoDB `kyc_db` | Identity requests and documents |
| Bank Account Service | 8083 | PostgreSQL `bank_db` | Accounts, ledger, limits, and reservations |
| Transaction Service | 8084 | PostgreSQL `transaction_db` | Transfer validation and execution |
| Card and Payment Service | 8085 | MySQL `card_db` | Cards, card catalogue, and payments |
| Loan and Credit Service | 8086 | PostgreSQL `loan_db` | Products, applications, eligibility, and repayment |
| Notification and Alert Service | 8087 | PostgreSQL `notification_db` | In-app notifications, delivery tracking, and risk alerts |
| AI Assistant Service | 8088 | MongoDB `ai_db` | Banking help chat and read-only account tools |

The browser uses the Gateway for application APIs. The frontend talks to Keycloak directly for sign-in. Services call one another by Eureka service name; they do not share databases.

## Run the whole project with Docker Compose

Requirements: Docker Desktop with Compose, and enough memory for the databases and Java services.

1. From the repository root, create a local `.env` file if you want to set the Gemini key or replace the demo database passwords. The key is optional for the rest of the banking app:

   ```dotenv
   GEMINI_API_KEY=
   # GEMINI_MODEL=gemini-3.8-flash
   ```

2. Build and start the stack:

   ```powershell
   docker compose up --build -d
   ```

   The first build takes longer because each Spring service is packaged in a container. Compose waits for the databases, Eureka, Config Server, and service health checks before it starts dependent services.

3. Check startup:

   ```powershell
   docker compose ps
   ```

   Open the frontend at [http://localhost:5173](http://localhost:5173), the Gateway at [http://localhost:8080](http://localhost:8080), Eureka at [http://localhost:8761](http://localhost:8761), and Keycloak at [http://localhost:8180](http://localhost:8180).

4. Stop the stack without deleting stored data:

   ```powershell
   docker compose down
   ```

   To remove the local database and Keycloak data too, run `docker compose down -v`.

The Compose file publishes the frontend, Gateway, Eureka, Keycloak, and database ports. Business services stay on the Compose network and are reached through the Gateway. Their health endpoints remain available to Compose for startup checks.

## Demo accounts

Use the identifier and password below on the sign-in page. These are local demonstration accounts, not production credentials.

| Role | Identifier | Password |
| --- | --- | --- |
| Client | `client1` | `client1` |
| Client | `client2` | `Client2@Demo26` |
| Bank agent | `agent1` | `agent1` |
| Bank agent | `agent2` | `Agent2@Demo26` |
| Administrator | `admin1` | `admin1` |
| Administrator | `admin2` | `Admin2@Demo26` |

Keycloak administration is at [http://localhost:8180](http://localhost:8180), with the local bootstrap account `admin` / `admin`. The imported realm is `digibank`; its source file is `infra/keycloak/digibank-realm.json`.

## API and security checks

The Swagger UI is aggregated at [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html). Choose a service from the list, use **Authorize**, and paste a Keycloak access token to try its protected endpoints. OpenAPI JSON is available through the Gateway at `/v3/api-docs/{service-name}`, for example:

```text
http://localhost:8080/v3/api-docs/transaction-service
```

To show that an API requires a token, call one of its protected routes without the `Authorization` header and confirm the response is `401`:

```powershell
curl.exe -i http://localhost:8080/api/accounts
```

To show role enforcement, sign in as a client and call an administrator-only endpoint such as `GET /api/card-types`; the expected response is `403`. Repeat with an administrator token to show that the role is accepted. The Gateway validates the JWT, while each service enforces access to its own operations.

## Suggested demonstration

1. Sign in as `client1`, submit an identity request, and upload the required documents.
2. Sign out and sign in as `agent1`. Review the request and approve it. KYC publishes a Kafka event; the account service consumes it and creates an account when the user has none.
3. Sign in as a client, create a transfer to the other client's account number, and run the transfer checks. A higher-value transfer needs an agent's second approval before execution.
4. Confirm the sender's balance went down and the recipient's balance went up. The recipient should see a **Money received** notification in the inbox after the credit succeeds.
5. In the Eureka page, show registered services. Stop one business service with `docker compose stop transaction-service`, show that its route cannot complete the operation, then restore it with `docker compose start transaction-service`.

The sequence diagrams and a short presentation outline are in `docs/diagrams` and `docs/presentation-outline.md`. The Postman collections are in `docs/postman`.

## Run services from the IDE instead

Compose can still be used for infrastructure only if you prefer starting Spring services in IntelliJ:

```powershell
docker compose up -d mysql postgres mongo kafka keycloak
```

Start `DiscoveryServerApplication`, `ConfigServerApplication`, the business services, then `GatewayApplication`. Keep the default local URLs in each service's `application.yml`; they point to `localhost` ports. The frontend can run separately with:

```powershell
cd frontend
npm ci
npm run dev
```

Set `GEMINI_API_KEY` in the AI Assistant run configuration to enable Gemini responses. Keep the key out of Git and the frontend.

## Project notes

- `docs/METIER_AVANCE.md` lists the business rules covered by the services.
- `docs/postman/DigiBank_All_Services.postman_collection.json` contains the main API requests.
- `docs/postman/DigiBank_Loan_Credit_Service.postman_collection.json` has loan-specific examples.
- `infra/mysql/init.sql` and `infra/postgres/init.sql` create the local service databases on the first database startup.
- The project currently has eight business services. There is no Financial Management service in the build; older planning notes may still mention one.
- The local database passwords and Keycloak admin password are deliberately simple for a classroom demo. Change them before using the stack outside a local environment.

## Branch and release checklist

The current working branch is `integrationFinale`. The evaluation handout asks for the final release on `main` with tag `v2.0`; before submitting, merge the reviewed changes to `main` and create the tag there:

```powershell
git switch main
git pull
git merge integrationFinale
git tag v2.0
git push origin main
git push origin v2.0
```

Add the repository link, tag, presentation link, team members, and each student's service assignment to the course submission as requested.
