# Notification & Alert — test console

A small React app for testing `notification-alert-service` by hand. It's a developer tool, not the customer app.

## Run

Start the infrastructure (`docker compose up -d`), then discovery-server, config-server, api-gateway and the notification service, then:

```bash
cd services/notification-alert-service/test-ui
npm install
npm run dev
```

Open http://localhost:3000 and click **Sign in all demo users** (client1, agent1, admin1). Tokens refresh on their own.

The dev server forwards the browser's calls, so there is no CORS setup to do:

| Path | Goes to |
|---|---|
| `/api` | the API gateway, `http://localhost:8080`, which finds the service through Eureka |
| `/actuator` | the service itself, `http://localhost:8087` (health check) |
| `/realms` | Keycloak, `http://localhost:8180` |

To skip the gateway and call the service directly, set `VITE_API_TARGET=http://localhost:8087` before `npm run dev`.

## Pages

| Page | Signed-in user | What it tests |
|---|---|---|
| Inbox | client1 | list, unread filter, live refresh (5 s), read / unread, mark all, delete, deliveries |
| Send | agent1 | presets, templates + variables, addresses, idempotency (same event id), validation errors |
| Preferences | client1 | type × channel switches, saved vs default, reset |
| Templates | agent1 reads, admin1 writes | create, edit (version + 1), activate / deactivate, delete, preview |
| Admin | admin1 | stats, retry scheduler, all notifications, requeue / confirm deliveries, edit, delete |

The **Request log** at the bottom records every call with its request and response bodies, and can copy it as curl.
