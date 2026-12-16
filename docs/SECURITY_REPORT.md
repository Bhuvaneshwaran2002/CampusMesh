# CampusMesh security review

Review scope: source and configuration present in this checkout, including the Spring security chain, JWT filter/service, controllers, SQL repositories, Docker/Compose configuration, and new React client. This is a focused code review, not an external penetration test or dependency scan.

## Controls observed

- BCrypt encodes newly created user passwords; login removes the password from the returned map.
- Public registration forces `STUDENT`; Faculty/Admin creation is protected by the Admin role.
- JWT signing key is injected from `JWT_SECRET` and validated for a minimum of 32 bytes; no application fallback is configured.
- JWT requests are stateless; missing/invalid authentication returns 401 and authenticated insufficient roles return 403.
- SQL uses JdbcTemplate parameters for request values.
- Audit reads are Admin-only. Notifications enforce owner access except for Admin.
- Booking and resource-request list/detail scopes are Admin-all versus owner-only; non-admin transition operations are limited to cancelling their own rows.
- Browser stores the bearer token in tab-scoped `sessionStorage`, clears cached query data on logout/session expiry, and uses same-origin `/api` in Compose.
- `.env` and `frontend/.env*` are ignored; examples contain placeholders only.

## Findings and open risks

| Severity | Finding | Status / consequence |
|---|---|---|
| High | Booking and resource-request list/detail endpoints previously exposed other requesters' data to any authenticated user. | Fixed in current source; tests added/updated. Re-run backend suite. |
| High | Faculty and Students previously could attempt status changes against arbitrary IDs because controller restrictions were Student-only for bookings and resource requests. | Fixed: non-Admin can only cancel own records. Live API verification remains pending in this session. |
| Medium | JWT claims carry role and there is no revocation/account-status check on each request. | Existing architecture limitation; token valid until expiry. |
| Medium | No verified institutional email or user lockout workflow exists. | Operators control Faculty/Admin provisioning; password policy and login throttling are server-side. |
| Medium | Kafka publication is retried from a database outbox, but delivery monitoring and dead-letter operations are not configured. | A booking remains durable if Kafka is unavailable; notification delivery can still be delayed. |
| Medium | API responses use maps/plain text and creation failures sometimes return HTTP 200 with a message string. | Makes clients less consistent and complicates error handling. |
| Low | Resource records do not have a separate maintenance-period calendar. | A maintenance flag and operating-hours/capacity rules are enforced for booking decisions. |
| Not assessed | Dependency vulnerabilities, TLS/proxy hardening, rate limits, and external OWASP testing. | No current dependency scan or penetration test was available. |

Do not treat the application as vulnerability-free. Before internet-facing deployment, add verified institutional identity, lockout policy, secure TLS termination, outbox monitoring/dead-letter handling, and an external security review.
