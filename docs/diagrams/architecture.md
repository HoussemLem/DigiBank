# DigiBank architecture

```mermaid
flowchart LR
    Browser[Client, agent, or administrator browser]
    Keycloak[Keycloak\nrealm: digibank]
    Frontend[React frontend\nport 5173]
    Gateway[Spring Cloud Gateway\nport 8080]
    Eureka[Eureka Discovery\nport 8761]
    Config[Spring Cloud Config\nport 8888]
    Kafka[(Kafka)]

    User[User Service]
    KYC[KYC Service]
    Account[Bank Account Service]
    Transaction[Transaction Service]
    Card[Card and Payment Service]
    Loan[Loan and Credit Service]
    Notification[Notification and Alert Service]
    Assistant[AI Assistant Service]

    MySQL[(MySQL\nuser_db, card_db)]
    PostgreSQL[(PostgreSQL\nbank_db, transaction_db, loan_db, notification_db)]
    Mongo[(MongoDB\nkyc_db, ai_db)]

    Browser --> Frontend
    Frontend -. sign-in and token .-> Keycloak
    Frontend -->|Bearer token, /api/*| Gateway
    Gateway -->|lb:// service name| User
    Gateway -->|lb:// service name| KYC
    Gateway -->|lb:// service name| Account
    Gateway -->|lb:// service name| Transaction
    Gateway -->|lb:// service name| Card
    Gateway -->|lb:// service name| Loan
    Gateway -->|lb:// service name| Notification
    Gateway -->|lb:// service name| Assistant

    User --> MySQL
    Card --> MySQL
    Account --> PostgreSQL
    Transaction --> PostgreSQL
    Loan --> PostgreSQL
    Notification --> PostgreSQL
    KYC --> Mongo
    Assistant --> Mongo

    Transaction <-->|OpenFeign| Account
    Card <-->|OpenFeign| Account
    Loan <-->|OpenFeign| Account
    Loan <-->|OpenFeign| KYC
    KYC <-->|OpenFeign| User

    KYC -->|kyc-verified| Kafka
    Kafka --> Account
    Transaction -->|notification-requests after commit| Kafka
    Kafka --> Notification

    Eureka -. registration and lookup .- Gateway
    Eureka -. registration and lookup .- User
    Eureka -. registration and lookup .- KYC
    Eureka -. registration and lookup .- Account
    Eureka -. registration and lookup .- Transaction
    Eureka -. registration and lookup .- Card
    Eureka -. registration and lookup .- Loan
    Eureka -. registration and lookup .- Notification
    Eureka -. registration and lookup .- Assistant
    Config -. configuration .- Gateway
    Config -. configuration .- User
    Config -. configuration .- KYC
    Config -. configuration .- Account
    Config -. configuration .- Transaction
    Config -. configuration .- Card
    Config -. configuration .- Loan
    Config -. configuration .- Notification
    Config -. configuration .- Assistant
```

The Gateway is the browser's API entry point. Keycloak signs users in and issues JWTs. Each business service validates tokens and applies its role rules. OpenFeign calls use Eureka service names. Kafka carries cross-service events without sharing a service database.
