# CampusMesh verification ? 2026-12-16

1. Audit PASS. rg --files, Get-Content, rg TODO/FIXME, java -version, node -v, npm -v, netstat, docker version. Existing Spring + React app, SQL and outbox found. Java 21.0.12.1, Node 24.19, npm 11.17. No Git metadata. Docker BLOCKED. Prior test claims superseded. Restart constraint, missing audit events, calendar, policy UI, real reports and runtime QA pending. Existing .env and port 5432 excluded from testing.

2. Backend edits via Node file transformations. ResourceService, ResourceRepository, ResourceRequestController/Service/Repository, AuditLogController, AccountController, UserController and its test, KafkaProducerService. Removed client-forged audit writes, added access decisions, auth audit, resource update notices and unread count. Build pending.

3. schema.sql, application.properties, dev profile + seed, ResourceRequest DTO/repository, SecurityConfig, JWT filter, bootstrap runner, UserService/Repository, .env.example and resource request test. initdb + pg_ctl + createdb PASS isolated campus_qa, loopback 55446. Repeat migration test pending.

4. BookingRequestRepository/Service/Controller, SchedulingController and AvailabilityResponse now expose date schedules and reasons, lock the resource, apply maintenance windows, revalidate approval and rank suitable alternatives. Awaiting integration tests.

5. frontend/src Operations, Settings, pages, api, types, components and package files. Added analytics, policy editing, pagination, conflict audit, role controls, maintenance dates, unread badge and calendar. npm install -D playwright-core prettier PASS, npm audit PASS. Maven offline package PASS 26 tests. First JAR startup FAIL SQL dollar delimiter corrected, retry underway.

6. Connected scheduling policy, schedule, form defaults, status filters, priority ordering, actions and navigation in pages.tsx, Operations.tsx, styles.css and package.json. node scripts/qa.mjs PASS 49 checks on isolated JAR with corrected external schema, Redis offline and broker disabled. Browser tests pending.

7. Live Redis 5 launched locally on 16379. Kafka archive downloading slowly. NotificationController/Service/Repository, KafkaConfig, KafkaProducerService/NotificationConsumer, AnalyticsController, GlobalExceptionHandler, api.ts, e2e.mjs. First Chrome workflow PASS with isolated student and admin, but separate analytics GET FAIL reserved day alias. Fixed and strengthened E2E. Retest pending.

8. Added unit tests (BookingRequestServiceTest, JwtServiceTest, AdminBootstrapRunnerTest, routes.test), extended scripts/qa.mjs and frontend/e2e.mjs. Maven package PASS 31, npm test PASS 5, typecheck and build PASS. Split hooks.ts and Vite chunks. Added resource query pagination, OpenAPI form bodies, booking audit IDs. Latest verification pending.

9. Dockerfile, docker-compose.yml, .dockerignore, .gitignore, pom.xml, frontend/nginx.conf, .github/workflows/ci.yml and scripts/check-events.sh. Added health dependencies, CI Compose and isolated workflows, broker acknowledgement assertions. Docker runtime BLOCKED. 88 HTTP checks PASS, browser including Faculty and reports PASS. scripts/redis-check.mjs PASS live TTL/hit/evict/reload. 1 completed row survived packaged JAR startup. Swagger GET /v3/api-docs PASS login form verified.
10. Docker Desktop engine 29.10.1 reachable from Windows. Compose config PASS. Local Maven package PASS 34 tests, frontend lint, 5 tests and production build PASS. Docker Hub DNS interrupted initial pull and build. Retrying. Windows isolated verification added in scripts/verify-compose.ps1.
11. Docker pull and build retry failed. Windows DNS queries to auth.docker.io and registry-1.docker.io timed out, registry HTTPS timed out, local image list empty. No deployment or Kafka test ran. Both Compose configurations resolved matching image names.
12. Docker Hub recovered. Replaced curl installation with Bash HTTP check. Added Boot Kafka starter after detecting missing consumer acknowledgements. Maven 34 passed. Local JAR packaged into Java 21 Docker runtime. Isolated QA passed 88 HTTP checks, Chrome, Redis and Kafka. All five deployment services healthy. UI, Swagger and OpenAPI HTTP 200. Admin bootstrap disabled. See docs/TEST_REPORT.md for build scope.
