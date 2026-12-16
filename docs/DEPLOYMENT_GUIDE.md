# Deployment and local run guide

## Docker Compose

1. Start Docker Desktop with Linux containers and Compose v2.
2. If `.env` is missing, copy `.env.example` to `.env`. Replace the database password and JWT placeholder with unique values. Keep `.env` out of source control.
3. Run `docker compose config --quiet` to validate interpolation.
4. Run `docker compose up -d --build`.
5. Open the frontend at `http://localhost:3000`, backend Swagger at `http://localhost:8080/swagger-ui.html` and database at host port `5433`.

The Compose stack has persistent `postgres_data`; do not use `docker compose down -v`. PostgreSQL is health-checked before the backend; Redis and Kafka have service health checks. Nginx proxies browser `/api` traffic to Spring Boot in the Compose network.

Both images use multi-stage builds. Maven packages the backend inside Docker and Node builds the frontend for Nginx.

## One-time initial Admin

Set `APP_BOOTSTRAP_ADMIN_ENABLED=true`, `APP_BOOTSTRAP_ADMIN_USERNAME`, `APP_BOOTSTRAP_ADMIN_PASSWORD`, and `APP_BOOTSTRAP_ADMIN_FULL_NAME` in the ignored `.env` before one startup only. The runner inserts through `UserService`, which hashes with BCrypt and refuses a duplicate username. On success, immediately set the enable flag to `false`; remove the username and full name. Keep the password only until an authorized operator copies it locally and signs in, then remove it. The bootstrap runner has no HTTP route. Do not commit `.env`.

If an Admin already exists, do not enable bootstrap. There is no password-reset API; account recovery must use an approved database/operator procedure.

## Local development

Run PostgreSQL, Redis, and Kafka separately, export `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET` (at least 32 bytes), and set `CORS_ALLOWED_ORIGIN=http://localhost:5173`. Start the backend with `./mvnw.cmd spring-boot:run`. Start the UI in a second terminal with `cd frontend; npm ci; npm run dev`; Vite proxies `/api` to `http://localhost:8080` by default.

Run checks with `./mvnw.cmd test`, then in `frontend/`: `npm ci`, `npm run lint`, `npm test`, `npm run build`.

## Operational limitations

The application retries unsent events from the PostgreSQL outbox. The default deployment uses one Kafka broker without a dedicated persistent volume. Schema changes rely on idempotent SQL. See [test results](TEST_REPORT.md) for verification status.

