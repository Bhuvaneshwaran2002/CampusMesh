# CampusMesh API contract

## December 15 implementation contract

The following supersedes older limitations below while verification is in progress:
- Account endpoints: `PUT /me` (fullName), `PUT /me/password` (currentPassword/newPassword), `POST /me/logout`, `PUT /me/read-all`. Passwords are form bodies, never URL parameters in the client. Logout/password/role changes revoke sessions.
- Admin accounts: `GET /admin/users`, `PUT /admin/users/{id}` (role/active). Self-demotion is refused.
- Resources accept location, capacity, active, maintenance, opens/closes. DELETE deactivates and preserves history.
- `/booking-requests/slots` recommends up to five future slots within seven days in 15-minute steps, respecting hours/capacity/active reservations. Alternatives require the same category.
- `PUT /booking-requests/{id}/reject` requires a reason. `COMPLETED` is permitted only for approved/confirmed bookings whose end has passed. Cancellation is permitted only before the booking starts.
- `GET /admin/analytics?from=YYYY-MM-DD&to=YYYY-MM-DD` returns database-backed totals, trends and utilization for the inclusive date window. `GET/PUT /admin/scheduling` controls maximum booking duration and role priority ceilings. Only Admin may modify policy.
- Timestamps in booking responses use campus-local ISO date-time without a timezone suffix.

Base path: `/api`. JSON responses use the backend's current controller shapes; most request parameters are form/query parameters rather than JSON. Send protected requests with `Authorization: Bearer <JWT>`.

## Authentication and access

| Endpoint | Method | Access | Request | Response |
|---|---|---|---|---|
| `/users` | POST | Public | `username`, `password`, `fullName` form fields | `201` on Student registration; `409` for duplicate username |
| `/users/login` | POST | Public | `username`, `password` form fields | User fields plus JWT `token`; `401` for invalid credentials |
| `/users/admin-create` | POST | Admin | `username`, `password`, `fullName`, `role` form fields | `201`; only `STUDENT`, `FACULTY`, or `ADMIN` accepted |

Public registration ignores the supplied role and always assigns `STUDENT`. Login returns the account role and token; password hash is removed from the returned map. The API currently has no refresh-token, server-side revocation, password change, profile update, account-disable, or email verification endpoints. Client logout clears the browser session only; previously issued JWTs remain valid until expiration.

## Resources

| Endpoint | Method | Access | Contract |
|---|---|---|---|
| `/resources` | GET | Authenticated | Returns the cached resource list |
| `/resources/{id}` | GET | Authenticated | Returns one resource or `404` |
| `/resources` | POST | Admin | JSON `{ "title", "description", "ownerName", "category" }`; returns `201` |
| `/resources/{id}` | PUT | Admin | Same JSON fields; returns `200` or `404` |
| `/resources/{id}` | DELETE | Admin | Hard delete; returns `204` or `404`. The frontend intentionally does not expose this operation because booking history should be preserved. |

The current resource schema does not include location, capacity, operating hours, maintenance periods, or active/deactivated state. Search and category filtering are performed in the browser over the returned list; pagination is not available.

## Booking requests

| Endpoint | Method | Access | Contract |
|---|---|---|---|
| `/booking-requests` | GET | Admin: all; others: caller's own | Returns only rows in the authorized scope |
| `/booking-requests/{id}` | GET | Admin or owner | Non-owner and missing rows both return `404` |
| `/booking-requests` | POST | Authenticated | Query/form fields: `resourceId`, `purpose`, `participantCount`, `startAt`, `endAt`, optional `priority` (`LOW`, `NORMAL`, `HIGH`, `ACADEMIC_HIGH`) |
| `/booking-requests/availability` | GET | Authenticated | Query: `resourceId`, `startAt`, `endAt`; returns `ApiResponse` whose `data` includes `resourceId` and `available` |
| `/booking-requests/alternatives` | GET | Authenticated | Same interval query; returns other resources free for the interval, same category first |
| `/booking-requests/simulate` | GET | Authenticated | Returns the requested resource with `simulation_status` |
| `/booking-requests/utilization` | GET | Authenticated | Confirmed booking count per resource |
| `/booking-requests/confirmed` | GET | Authenticated | Shared schedule fields only; does not expose requester, purpose, or participant count |
| `/booking-requests/{id}/status` | PUT | Admin: review/confirm/cancel; owner: cancel | Query `status`; valid transitions are enforced in the service |

Times use ISO local date-time (for example `2026-12-14T14:00`). Intervals are half-open `[startAt,endAt)`, so adjacent bookings do not overlap. Active statuses are `PENDING`, `APPROVED`, and `CONFIRMED`. A create conflict currently returns an HTTP success response containing a plain text failure message; this inconsistent status/body contract is a known API limitation. Alternative time slots are not implemented; only alternative resources are returned.

## Resource requests

| Endpoint | Method | Access | Contract |
|---|---|---|---|
| `/resource-requests` | GET | Admin: all; others: caller's own | Returns rows in the authorized scope |
| `/resource-requests/{id}` | GET | Admin or owner | Non-owner and missing rows both return `404` |
| `/resource-requests?resourceId={id}` | POST | Authenticated | Creates an access request for a resource |
| `/resource-requests/{id}/status?status=...` | PUT | Admin review; owner cancellation | Admin can approve/reject; non-admin can cancel own pending request |
| `/resource-requests/{id}` | DELETE | Admin | Deletes request row |

## Notifications and audit

- `GET /notifications/{userId}` returns an envelope containing that user's notifications. A caller may read their own notifications; Admin may read any user.
- `PUT /notifications/{notificationId}/read` marks one notification read after ownership verification. Mark-all and unread-count endpoints do not exist.
- `GET /audit-logs` is Admin-only. `POST /audit-logs` is also role-protected by the Admin-only route rule.

Swagger UI: `/swagger-ui.html`; OpenAPI JSON: `/v3/api-docs`. For exact response details, the current Spring controllers and generated OpenAPI are authoritative; DTO cleanup and consistent response envelopes remain future API work.
