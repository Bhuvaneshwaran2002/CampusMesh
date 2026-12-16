# CampusMesh public demo on a zero budget

These are instructions for a future manual deployment. Use synthetic data only. Public visitors can register Student accounts and submit requests. CORS does not stop direct API clients. There is no public abuse protection or automatic cleanup of demo records. Use a separate empty database, monitor usage and take the demo offline when finished.

## Free services and limits

Use [Neon Free](https://neon.com/pricing), one [Render Free web service](https://render.com/docs/free) and one [Render static site](https://render.com/docs/static-sites). Use only the assigned HTTPS URLs. Do not add a payment method, paid instance, disk, managed cache or broker. Turn auto-deploy off for both Render services to conserve build minutes.

Render shares 750 free instance hours per workspace per month. Bandwidth and builds also have limits. The backend sleeps after 15 idle minutes and can take about a minute to wake. Neon can sleep independently and has compute, storage and transfer quotas. If a quota runs out, pause the demo until it resets. This setup cannot promise continuous uptime.

Neon advertises free use without a card. If Render requests a card or the Free choice is missing, stop. A temporary no-card alternative is a [Cloudflare Quick Tunnel](https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/do-more-with-tunnels/trycloudflare/) to the local Compose frontend on port 3000. Use only an isolated demo stack with fake data. Set its CORS origin to the issued HTTPS URL and recreate the backend before sharing. The frontend proxies /api. Never expose PostgreSQL or the Docker daemon. This alternative requires your computer to stay on and the URL changes between sessions. A local screen share also works without a public URL.

## 1. Prepare Neon

Create a Free project near the Render region. Select PostgreSQL 17 to match Compose. In **Connect**, turn pooling off and copy the direct host, database name, role and password separately. Use the project owner role for this isolated database. Spring runs schema.sql automatically and needs permission to create tables and the [btree_gist extension](https://neon.com/docs/extensions/pg-extensions) for booking conflict checks. Do not remove the constraint or run the file manually with its custom @@ separators.

Use the [PostgreSQL JDBC TLS settings](https://jdbc.postgresql.org/documentation/ssl/) below. Replace the host and database placeholders. Use the raw password in DB_PASSWORD. Never paste the credential-bearing Neon URI into source code, logs, frontend settings or a commit.

## 2. Render backend

After you decide to push these changes, use **New → Web Service**. Select the repository and the branch containing this profile. The examples below assume main. Deploy the API first. Use the planned frontend origin initially, then correct it in step 3 if Render assigns a different URL.

| Render field | Value |
|---|---|
| Repository | https://github.com/Bhuvaneshwaran2002/CampusMesh |
| Name | campusmesh-api or a unique available name |
| Branch | main |
| Root Directory | Leave blank |
| Language / runtime | Docker |
| Dockerfile Path | ./Dockerfile |
| Docker Build Context Directory | . |
| Docker Command | Leave blank to use the Java 21 image entrypoint |
| Region | Closest available to Neon |
| Instance Type | Free |
| Health Check Path | Leave blank for the default TCP check |
| Auto-Deploy | Off |

Do not run Compose on Render. The [Docker runtime](https://render.com/docs/docker) builds the backend directly. No build secrets or extra start command are required. Add the following **backend environment variables** in Render.

| Key | Value |
|---|---|
| SPRING_PROFILES_ACTIVE | `demo` only |
| DB_URL | `jdbc:postgresql://<direct-neon-host>:5432/<database>?sslmode=verify-full&sslfactory=org.postgresql.ssl.DefaultJavaSSLFactory` |
| DB_USERNAME | Neon role |
| DB_PASSWORD | Neon password, kept private |
| JWT_SECRET | Unique random secret. Generate 32 random bytes or more and use their hex encoding. Keep it stable across restarts. |
| CORS_ALLOWED_ORIGIN | Exact frontend origin, for example `https://campusmesh-ui.onrender.com`. No path, wildcard or trailing slash. |
| JAVA_TOOL_OPTIONS | `-Xmx256m -XX:+UseSerialGC` to leave memory for the JVM outside its heap |
| TZ | `Asia/Kolkata` |
| CAMPUS_TIMEZONE | `Asia/Kolkata` to match the JVM and database sessions |

Render supplies [PORT](https://render.com/docs/web-services#port-binding). Leave it unset. The demo listens on 0.0.0.0 and falls back to port 10000. Leave Redis, Kafka and event overrides unset.

**First administrator on a fresh database.** For a usable booking demo, set APP_BOOTSTRAP_ADMIN_ENABLED to true on first startup only. Supply APP_BOOTSTRAP_ADMIN_USERNAME, APP_BOOTSTRAP_ADMIN_FULL_NAME and APP_BOOTSTRAP_ADMIN_PASSWORD as private backend variables. Use a unique strong password. Once startup succeeds, set the flag to false, remove the other three variables and redeploy. The account persists in Neon. Skip bootstrap if an administrator already exists. Never share admin credentials with demo visitors.

Check the assigned API URL followed by `/v3/api-docs` for a JSON response. This public endpoint confirms HTTP startup, not database readiness. Do not use real credentials in Swagger examples.

## 3. Render frontend

Use **New → Static Site** with the same repository and branch. This builds Vite directly without the local Nginx proxy.

| Render field | Value |
|---|---|
| Name | campusmesh-ui or a unique available name |
| Root Directory | `frontend` |
| Build Command | `npm ci && npm run build` |
| Publish Directory | `dist` relative to that root |
| Auto-Deploy | Off |
| NODE_VERSION | `24.19.0` |
| VITE_API_BASE_URL | Actual Render backend URL plus `/api`, for example `https://campusmesh-api.onrender.com/api` |
| Redirects/Rewrites | Source `/*`, destination `/index.html`, action **Rewrite** |

All VITE_ variables are public build inputs. Never add database credentials, JWT or admin secrets to this service. Rebuild the frontend after changing its API URL. Compare the actual static site origin to CORS_ALLOWED_ORIGIN on the backend. If different, update that variable and redeploy the backend. The [rewrite](https://render.com/docs/redirects-rewrites) keeps React Router working on refresh.

## 4. Check the demo

1. Open the API docs first after a long idle period. Hosted HTTPS API requests wait up to 120 seconds. If startup times out, check whether a write succeeded before resubmitting.
2. Refresh /login and /register on the frontend. Both should load the React app. Check that browser requests target the API host with exactly one /api prefix.
3. Sign in as the administrator and add a sample room. In another browser session register a fictional Student, request the room, approve it as the administrator and check the student's inbox.
4. If the API starts but login fails, check the exact origin, JDBC host, database role, TLS and extension permissions. Never disable certificate checks or allow every origin to fix a configuration error.

## What changes in demo mode

Resource listings query PostgreSQL directly. The database still enforces conflicts and stores users, bookings, audit logs and inbox notifications. Booking notifications are handled synchronously in the application transaction. Kafka listeners and publication are stopped, and neither booking nor notification events are added to the outbox. There is no external event stream, broker retry, dead-letter delivery or later replay of demo events. Existing queued rows are left alone. Keep the database separate from the normal deployment.

Local development still uses the default profile, the existing docker-compose.yml, Redis, Kafka and same-origin /api. Keep hosted settings out of the local .env. For local setup see the [deployment guide](DEPLOYMENT_GUIDE.md).
