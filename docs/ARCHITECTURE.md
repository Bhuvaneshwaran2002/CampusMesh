# System architecture

```mermaid
flowchart LR
  UI[React and TanStack Query] --> Proxy[Vite or Nginx]
  Proxy --> Auth[Spring Security and JWT]
  Auth --> REST[Spring MVC]
  REST --> S[Java 21 services]
  S --> DB[(PostgreSQL via JdbcTemplate)]
  S --> R[(Redis directory cache)]
  DB --> Publisher[Scheduled outbox reader]
  Publisher --> K[Kafka campusmesh-events]
  K --> C[Notification consumer]
  S --> C
  C --> DB
```

## Request sequence

```mermaid
sequenceDiagram
  actor User
  participant UI as Browser
  participant API as Spring
  participant DB as PostgreSQL
  participant K as Kafka
  User->>UI: Choose time and capacity
  UI->>API: Check availability
  API->>DB: Read restrictions and active intervals
  DB-->>UI: Result via API
  UI->>API: Submit
  API->>DB: Lock resource and recheck
  alt Overlap
    API->>DB: Audit and record conflict event
    API-->>UI: 409
    UI->>API: Fetch alternatives and slots
  else Eligible
    API->>DB: Insert request, audit, outbox and inbox
    API-->>UI: 201 after commit
  end
  API->>K: Publish committed outbox rows
  K->>API: Deliver event
  API->>DB: Claim event UUID once
```

## Scheduling rules

All dates are campus-local wall times. A request must start in the future and end after it starts. The configured duration limit is 1–24 hours, initially 12. Each interval must fit one operating day. Midnight closing is represented by 24:00 in PostgreSQL. An inactive resource, global maintenance, an overlapping scheduled maintenance window or insufficient capacity prevents booking. A null capacity means no configured limit.

Pending, approved and confirmed bookings block time when existing.start < requested.end and existing.end > requested.start. Adjacent intervals are allowed. Writes lock the resource, then recheck restrictions and overlaps. A GiST exclusion constraint protects concurrent inserts independently. Approval and confirmation recheck eligibility. Existing reservations survive resource changes. The admin must review affected bookings and coordinate cancellation or replacement.

1. For the requested time, keep active same-category resources satisfying hours, maintenance, capacity and occupancy. Return up to five ordered by smallest sufficient capacity, unlimited last, then resource ID.
2. For the original resource, PostgreSQL generates starts every 15 minutes after the requested start through seven days. Preserve duration and return the earliest five eligible windows.
3. The pending filter sorts by priority descending and then ID ascending. Limits range from LOW through NORMAL, HIGH and ACADEMIC_HIGH. Defaults are NORMAL for students and ACADEMIC_HIGH for faculty. Priority never displaces a reservation.

## Delivery

The service persists event JSON with the domain transaction and invokes the same consumer locally for immediate inbox delivery. The processed_events primary key prevents duplicate notification creation during broker replay. Inbox inserts enqueue NOTIFICATION_CREATED. The listener acknowledges this event without recursively creating another message. Publication polls up to 25 rows every five seconds, marks sent only on acknowledgement and retries pending rows. Consumer processing errors use three retries followed by dead-letter publication. Malformed JSON and missing identifiers are logged generically and skipped. PostgreSQL remains authoritative even during Redis or broker downtime.
