# Persistence and migrations

[Architecture](ARCHITECTURE.md) · [Migration source](../backend/src/main/resources/db/migration) · [Models](../backend/src/main/java/com/quicklift/backend/model)

```mermaid
erDiagram
    USERS ||--o| DRIVERS : owns
    USERS ||--o{ TRIPS : requests
    DRIVERS o|--o{ TRIPS : assigned
    TRIPS ||--o{ PAYMENTS : records
    USERS ||--o{ REFRESH_TOKENS : holds
    USERS ||--o{ OAUTH_ACCOUNTS : links
    USERS ||--o{ NOTIFICATIONS : receives
    TRIPS o|--o{ NOTIFICATIONS : concerns
    TRIPS ||--o{ TRIP_MESSAGES : contains
    USERS ||--o{ TRIP_MESSAGES : sends
    CITIES {
        bigint id PK
        string name
        string state
        string state_code
    }
```

## Data dictionary

All nine tables have numeric primary keys. Database identifiers for accounts and driver profiles are independent.

| Table | Key columns and constraints |
| --- | --- |
| users | Unique username, email and their normalized forms. Password hash, role, enabled flag, profile fields, version. |
| drivers | Unique user_id, license number and plate. Vehicle, status, rating, ride count, coordinates, verification and availability flags. Dispatch checks status. |
| trips | Required user_id, nullable driver_id, endpoint labels and coordinates, requested vehicle, status, timestamps, fare, method, paid, rating, review and version. |
| payments | trip_id, decimal amount, currency, method, provider, reference, status, unique nullable idempotency key. The service enforces payment eligibility. The schema permits multiple rows per trip. |
| refresh_tokens | user_id, unique token hash, creation, expiry and revocation timestamps. Raw values are issued to the browser. |
| oauth_accounts | user_id, unique combination of provider and provider subject, email and verification flag. |
| cities | Standalone lookup data. A booking stores its own coordinates and names. |
| notifications | Recipient user_id, optional trip_id, event type, title, message, target URL, read flag and timestamp. |
| trip_messages | trip_id, sender_user_id, message up to 2,000 characters, creation time. |

## Schema lifecycle

1. V1 creates a fresh PostgreSQL schema, keys, checks and indexes.
2. V2 contains compatibility DDL, adds missing fields and backfills normalized account identifiers. Review existing data for collisions and nulls before adoption.
3. V3 introduces notifications and indexes by recipient and read state or creation time.
4. V4 adds chat history indexed by trip and time, a sender index and foreign key changes.

The driver/status and rider/request-time indexes support common history lookups. The controller can still load full lists. SQL timestamps use local date-time semantics, so use consistent time zones across instances. Monetary amounts use decimal arithmetic. Rounding occurs before storing an estimate.

Use a new numbered migration for changes. Preserve applied checksums. Before touching a nonempty database, restore a backup into a disposable instance, inspect Flyway history, verify row counts and uniqueness, then rehearse startup and rollback. Automatic baselining can skip the initial script. Never use the dev profile against persistent data. H2 uses Hibernate create-drop and skips Flyway. Passing H2 tests cannot validate PostgreSQL DDL.
