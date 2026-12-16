# CampusMesh user guide

## Sign in and registration

- Students can register from the public page. The backend always creates a `STUDENT`, even if a caller changes a submitted role field.
- Faculty and Admin accounts are provisioned by an Admin; there is no public Faculty registration.
- Sign in with your username and password. The browser stores the JWT in `sessionStorage`; closing the tab ends the local session. Sign out clears the token and cached query data.
- Profile updates, password changes and server-side session revocation are available from Profile.

## Browse and request a resource

Open **Resources** to search by title, owner, description or category. Use the category filter to narrow the list. Students and Faculty may submit a resource-access request from a resource card. Admins may add and edit resource details. The UI does not expose hard deletion because the backend only has a destructive delete route.

## Booking workflow

1. Open **Bookings**, select a resource, state a purpose and participant count, then select start/end times and priority.
2. Use **Check availability** to check the selected interval. When occupied, CampusMesh lists other resources free for that same interval, ranked with the same category first.
3. Submit the request. PostgreSQL enforces active-booking overlap protection even if two requests arrive concurrently.
4. Students and Faculty see only their own bookings; they may cancel active requests they own. Admin reviews the campus queue, approves or rejects pending requests, confirms approved requests, and may cancel active bookings.

Booking intervals are half-open: a booking ending at 11:00 does not conflict with another starting at 11:00. Conflicts offer same-category resources and nearby 15-minute alternatives. Capacity, operating hours and maintenance are checked server-side. Admin rejection requires a reason, and completed status is available after the booking ends.

## Requests, notifications, and reports

- **Resource requests** shows personal requests for Students and Faculty; Admin sees the campus queue and can approve/reject pending requests.
- **Notifications** lists the signed-in account's records and supports marking one item read. Mark-all is not available.
- Admin **Reports** summarizes actual booking and resource API results and exports CSV. Admin **Audit log** is read-only in the UI.
- Account provisioning includes an Admin-only user directory with role and active-state controls; changing a role or active state revokes existing sessions.

## Role guidance

Faculty may manage their own booking/request cancellation; this deployment grants no Faculty authority to review student requests. Admin access is server-enforced. If you believe access is wrong, contact the institution's CampusMesh administrator.
