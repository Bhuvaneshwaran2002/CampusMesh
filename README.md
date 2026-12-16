# CampusMesh

CampusMesh coordinates shared rooms and equipment across a college. Pending requests reserve time immediately, so two departments cannot each get approval for the same interval. When the requested time is busy, users can choose another resource or move the booking.

**Verified locally with Docker on 16 December 2026.** See the [test results](docs/TEST_REPORT.md) and [completion tracker](PROJECT_COMPLETION_TRACKER.md) for local evidence and remaining checks.

## Getting started

For a public demo with Render and Neon, follow the [free demo guide](docs/DEMO_DEPLOYMENT.md). The optional `demo` profile skips Redis and Kafka. The local Compose stack below keeps both services.

For a new Compose environment, create a private .env from .env.example **only if .env does not exist**. Supply a unique database password and a cryptographically random JWT_SECRET of at least 32 bytes. Keep APP_BOOTSTRAP_ADMIN_ENABLED=false on an existing installation. See the [deployment guide](docs/DEPLOYMENT_GUIDE.md) for a first admin and local development.

```powershell
docker compose config --quiet
docker compose up -d --build
docker compose ps
```

Open [CampusMesh](http://localhost:3000), [Swagger UI](http://localhost:8080/swagger-ui.html) or the [OpenAPI document](http://localhost:8080/v3/api-docs). The API base is http://localhost:8080/api. For local Vite development open http://localhost:5173.

## Roles and workflows

| Role | Access |
|---|---|
| Student | Self-register, edit profile, request access, check schedules, book, track and cancel eligible requests, read personal alerts |
| Faculty | Admin-provisioned academic access, personal bookings and requests, configurable priority ceiling |
| Admin | Provision accounts, revoke sessions, maintain resources, review bookings and requests, inspect conflicts and audit events, set policy and export reports |

## Project map

```text
.github/workflows/ci.yml     Java, Node and Compose verification
.mvn/wrapper/                Maven Wrapper configuration
src/main/java/com/campusmesh/
  config/ security/          Bootstrap, JWT, HTTP policy, cache and Kafka
  controller/ dto/           REST endpoints and representations
  service/ repository/       Scheduling and parameterized JDBC
  messaging/                 Outbox publisher and idempotent consumer
src/main/resources/          Schema, runtime settings, optional dev seed
src/test/                    JUnit, Mockito, Spring MVC
frontend/src/                React, TypeScript, Router, Axios, TanStack Query, Tailwind, Lucide, Recharts
frontend/e2e.mjs             Playwright Core and Chrome
frontend/Dockerfile          Vite build and Nginx
Dockerfile                   Maven and Java 21 runtime
docker-compose.yml           PostgreSQL, Redis, Kafka, API and UI
scripts/                     Isolated API, cache and event checks
docs/                        Architecture, deployment and verification
```

## Guides

- [Architecture, sequence and scheduling](docs/ARCHITECTURE.md)
- [Database and ER diagram](docs/DATABASE_SCHEMA.md)
- [API requests and responses](docs/API_DOCUMENTATION.md)
- [Deployment and troubleshooting](docs/DEPLOYMENT_GUIDE.md)
- [User guide and demonstration](docs/USER_GUIDE.md)
- [Security review](docs/SECURITY_REPORT.md)
- [Testing and remaining limitations](docs/TEST_REPORT.md)

