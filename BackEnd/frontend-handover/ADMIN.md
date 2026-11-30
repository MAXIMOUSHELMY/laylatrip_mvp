# Admin integration

Admin features are enabled on the `dev` and `test` profiles. A signed-in employee must have an active staff record, an active account and a verified email. Roles grant defaults, and direct grants/permission groups can add permissions other than `STAFF_MANAGE`. The server validates current grants independently of any role displayed by React. The current API provides no general-purpose endpoint for querying the authenticated employee's effective permission set. Use server-side authorization responses even when the UI displays an action.

| Role | Default permissions |
| --- | --- |
| SUPER_ADMIN | All |
| ADMIN | DASHBOARD, STAFF_READ, CUSTOMER_READ, CUSTOMER_WRITE, BOOKING_READ, BOOKING_WRITE, RECONCILE, FINANCE_READ, AUDIT, PASSPORT_MAINTENANCE |
| BOOKING_MANAGER | DASHBOARD, CUSTOMER_READ, BOOKING_READ, BOOKING_WRITE, RECONCILE |
| FINANCE_MANAGER | DASHBOARD, BOOKING_READ, FINANCE_READ, FINANCE_PROPOSE, FINANCE_APPROVE |
| CUSTOMER_SUPPORT | CUSTOMER_READ, CUSTOMER_WRITE, BOOKING_READ |
| EMPLOYEE | STAFF_READ |
| AUDITOR | DASHBOARD, AUDIT, FINANCE_READ |

Paths below are relative to `/api/admin` unless shown in full. Details and examples are in [OpenAPI](openapi.json).

| Method and endpoint | Effective permission |
| --- | --- |
| GET `/dashboard/{metric}` | DASHBOARD. PAYMENTS/REFUNDS require FINANCE_READ too. SECURITY/EMPLOYEE_ACTIVITY require AUDIT too. |
| GET `/audit` | AUDIT |
| GET `/employees`, GET `/departments` | STAFF_READ |
| POST `/employees/invite`, PUT `/employees/{id}`, PUT `/employees/{id}/permissions`, POST `/permission-groups` | STAFF_MANAGE |
| POST `/departments`, PUT `/departments/{id}` | STAFF_MANAGE |
| POST `/api/staff/accept` | Bearer from the invited, eligible user and an owned invitation token |
| GET `/customers`, GET `/customers/{id}` | CUSTOMER_READ |
| PUT `/customers/{id}/status` | CUSTOMER_WRITE |
| GET `/customers/{id}/payments`, GET `/customers/{id}/refunds` | FINANCE_READ and CUSTOMER_READ |
| GET `/bookings`, `/bookings/{id}`, `/bookings/{id}/history` | BOOKING_READ |
| GET `/bookings/{id}/attempts` | BOOKING_READ and RECONCILE |
| PUT `/bookings/{id}/assignment` | BOOKING_WRITE and BOOKING_READ. Assignee needs BOOKING_READ. |
| POST `/bookings/{id}/reconcile` | RECONCILE |
| GET `/customers/{id}/notes` or `/bookings/{id}/notes` | CUSTOMER_READ or BOOKING_READ according to scope |
| POST `/customers/{id}/notes` or `/bookings/{id}/notes` | CUSTOMER_WRITE and CUSTOMER_READ, or BOOKING_WRITE and BOOKING_READ, according to scope |
| POST `/bookings/{id}/refund-requests` | FINANCE_PROPOSE |
| POST `/bookings/{id}/cancellation-requests` | BOOKING_WRITE |
| GET `/bookings/{id}/requests` | FINANCE_READ for refund requests or BOOKING_READ for cancellation requests |
| POST `/booking-requests/{id}/approve` | FINANCE_APPROVE for refund or BOOKING_WRITE for cancellation. Approver must differ from proposer. |
| GET `/finance`, `/finance/commissions`, `/finance/rules` | FINANCE_READ |
| POST `/finance/rules` | FINANCE_PROPOSE |
| POST `/finance/rules/{id}/approve` | FINANCE_APPROVE. Approver must differ from proposer. |
| POST `/travelers/passports/migrate` | PASSPORT_MAINTENANCE. Backend operator use only. |

Use `from` inclusive and `to` exclusive where required, with a maximum two-year window. Offset-based pages have endpoint-specific defaults and support up to 100 entries per page where a limit exists. Use the backend status as the approval result. Approval may leave a booking or payment outcome under review. Report sandbox financial amounts as simulated and group monetary reporting by currency.

When the backend has an IdP step-up configuration, acquire a fresh, hardware-backed proof via the approved IdP flow for each protected admin mutation. With `ADMIN_STEP_UP_REQUIRED=true`, startup requires the IdP configuration and all admin reads and mutations require fresh single-use proof. Send it as `X-Layla-Step-Up` with the existing bearer token. Proofs are session-bound and single-use. The backend team supplies IdP enrollment and client configuration.
