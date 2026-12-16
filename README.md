# CampusMesh

**Live Demo:** [https://campusmesh-1.onrender.com/](https://campusmesh-1.onrender.com/)

CampusMesh coordinates shared rooms and equipment across a college. Pending requests reserve time immediately, so two departments cannot each get approval for the same interval. When the requested time is busy, users can choose another resource or move the booking.

See the [test results](docs/TEST_REPORT.md) and [completion tracker](PROJECT_COMPLETION_TRACKER.md) for local verification evidence and remaining checks.

## Getting started

For a public demo with Render and Neon, follow the [free demo guide](docs/DEMO_DEPLOYMENT.md). The optional `demo` profile skips Redis and Kafka. The local Compose stack below keeps both services.

For a new Compose environment, create a private `.env` from `.env.example` **only if `.env` does not exist**. Supply a unique database password and a cryptographically random `JWT_SECRET` of at least 32 bytes. Keep `APP_BOOTSTRAP_ADMIN_ENABLED=false` on an existing installation. See the [deployment guide](docs/DEPLOYMENT_GUIDE.md) for a first admin and local development.

```powershell
docker compose config --quiet
docker compose up -d --build
docker compose ps
