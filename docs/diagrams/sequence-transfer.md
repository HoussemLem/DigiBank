# Transfer scenario

```mermaid
sequenceDiagram
    actor Sender
    actor Recipient
    participant UI as DigiBank frontend
    participant KC as Keycloak
    participant GW as API Gateway
    participant TX as Transaction Service
    participant Eureka
    participant BA as Bank Account Service
    participant Kafka
    participant NA as Notification and Alert Service

    Sender->>UI: Sign in
    UI->>KC: Request access token
    KC-->>UI: JWT with client role and bank user ID
    Sender->>UI: Enter sender account, recipient account number, amount
    UI->>GW: POST /api/transactions (Bearer JWT)
    GW->>TX: Forward authenticated request
    TX->>Eureka: Resolve bank-account-service
    TX->>BA: Look up source and recipient accounts
    BA-->>TX: Account status, balance, recipient owner ID
    TX-->>UI: Transfer created as PENDING
    Sender->>UI: Request transfer validation
    UI->>GW: POST validation request
    GW->>TX: Validate accounts, same-account rule, balance, and daily limit
    TX-->>UI: VALIDATED, REJECTED, or AWAITING_APPROVAL
    opt High-value transfer
        actor Agent
        Agent->>UI: Approve transfer
        UI->>GW: Approve transfer
        GW->>TX: Mark as VALIDATED
    end
    Sender->>UI: Execute validated transfer
    UI->>GW: POST execute
    GW->>TX: Execute transfer
    TX->>BA: Debit sender account
    BA-->>TX: Debit recorded
    TX->>BA: Credit recipient account
    BA-->>TX: Credit recorded
    TX->>Kafka: Publish completion notification event after commit
    TX-->>UI: Transfer COMPLETED
    Kafka->>NA: Consume notification-requests event
    NA->>NA: Store idempotent in-app notification for recipient
    Recipient->>UI: Open inbox
    UI->>GW: GET /api/notifications/my
    GW->>NA: Read recipient notifications
    NA-->>UI: Money received, amount, currency, reference
```

If the recipient credit fails after the sender debit, the Transaction Service attempts a compensating credit to the sender. It publishes no recipient notification unless both movements succeed.
