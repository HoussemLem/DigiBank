# Identity verification scenario

```mermaid
sequenceDiagram
    actor Client
    actor Agent
    participant UI as DigiBank frontend
    participant KC as Keycloak
    participant GW as API Gateway
    participant KYC as KYC Service
    participant Kafka
    participant Account as Bank Account Service

    Client->>UI: Sign in and open Identity check
    UI->>KC: Request access token
    KC-->>UI: JWT with CLIENT role
    Client->>UI: Submit identity request and upload documents
    UI->>GW: POST /api/kyc/requests (Bearer JWT)
    GW->>KYC: Create request for authenticated client
    KYC-->>UI: Request submitted, status PENDING
    Agent->>UI: Sign in and review submitted documents
    UI->>GW: Review request
    GW->>KYC: Approve or reject (BANK_AGENT role)
    KYC-->>UI: Updated verification status
    opt Request approved
        KYC->>Kafka: Publish kyc-verified event
        Kafka->>Account: Consume verified client event
        Account->>Account: Open initial account if the client has none
    end
    UI-->>Client: Show current verification status
```
