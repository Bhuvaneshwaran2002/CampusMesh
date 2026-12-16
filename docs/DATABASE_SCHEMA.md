# CampusMesh database schema

Schema bootstrap is `src/main/resources/schema.sql`. It uses `CREATE TABLE/INDEX IF NOT EXISTS`, guarded checks and the `btree_gist` extension. It does not reset tables or rows. Existing data should be backed up before applying schema changes in a deployment.

```mermaid
erDiagram
  USERS ||--o{ NOTIFICATIONS : receives
  USERS ||--o{ AUDIT_LOGS : actor
  RESOURCES ||--o{ RESOURCE_REQUESTS : requested
  RESOURCES ||--o{ BOOKING_REQUESTS : scheduled
  USERS {
    bigint id PK
    varchar username UK
    varchar password
    varchar full_name
    varchar role
    timestamp created_at
  }
  RESOURCES {
    bigint id PK
    varchar title
    text description
    varchar owner_name
    varchar category
    timestamp created_at
  }
  RESOURCE_REQUESTS {
    bigint id PK
    bigint resource_id FK
    varchar requester_name
    varchar status
    timestamp requested_at
    timestamp updated_at
  }
  BOOKING_REQUESTS {
    bigint id PK
    bigint resource_id FK
    varchar requester_name
    varchar purpose
    integer participant_count
    timestamp start_at
    timestamp end_at
    varchar priority
    varchar status
  }
  NOTIFICATIONS {
    bigint id PK
    bigint user_id FK
    varchar message
    varchar type
    boolean is_read
  }
  AUDIT_LOGS {
    bigint id PK
    bigint user_id FK
    varchar action
    varchar entity_type
    bigint entity_id
    text details
  }
  PROCESSED_EVENTS {
    uuid event_id PK
    timestamp processed_at
  }
```

`resource_requests` has a unique `(resource_id, requester_name)` constraint and a status check. `booking_requests` requires positive participant count, `end_at > start_at`, and a known status. An exclusion constraint combines `resource_id =` and `tsrange(start_at,end_at,'[)') &&` for active statuses, protecting concurrent inserts. Indexes cover booking resource/time, booking status, notification user/time, and audit creation time.

Requester identity is stored as username text rather than a foreign key to users. The schema has no account activation field or scheduling configuration table. Resource capacity, location, operating hours, maintenance, and soft deletion are not represented.
