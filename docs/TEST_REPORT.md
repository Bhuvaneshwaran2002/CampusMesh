# CampusMesh test report

## 16 December 2026

| Check | Result | Evidence |
|---|---|---|
| Java 21 Maven package | 34 passed, zero skipped | target/maven-fix.log |
| Frontend ESLint | Passed | target/local-lint.log |
| Vitest | 5 passed | target/local-test.log |
| TypeScript and Vite production build | Passed | target/local-build.log |
| Local API | 88 HTTP checks passed in the earlier isolated run | Completion tracker, entry 9 |
| Local browser and Redis workflows | Passed in the earlier isolated run | Completion tracker, entry 9 |
| Docker Engine and Compose configuration | Engine 29.10.1 responded and configuration validated | Local Docker CLI |
| Isolated Docker stack | 88 HTTP checks, Chrome workflows, Redis, Kafka publication and consumption passed | target/qa-runtime.log |
| Local deployment | Five healthy services, HTTP 200 for UI, Swagger UI and OpenAPI | Docker Compose and curl |

The first Compose run exposed missing Kafka listener registration. After switching to the Spring Boot Kafka starter, the tested backend image used the locally packaged JAR in the same Java 21 runtime. The separate Maven-in-Docker rebuild was stopped during slow downloads. The deployed database is separate from QA and has no initial admin.

## Repeat the Docker checks on Windows

Run from the repository root with ports 3000, 5433 and 8080 free. The checks require Docker Desktop with Linux containers, Node, installed frontend dependencies and Chrome. Run the script as a separate process so its test credentials stay isolated.

```powershell
docker compose -p campusmesh build
docker compose pull postgres redis kafka
powershell.exe -NoProfile -File scripts/verify-compose.ps1
```

The script uses the two locally built images in a randomly named project. It checks HTTP responses, Chrome workflows, Redis resource keys and notification event acknowledgements in PostgreSQL. It removes only that disposable project's containers and volumes. The normal CampusMesh deployment has its own database.


