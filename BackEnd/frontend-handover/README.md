# LaylaTrip React integration handover

This package is for wiring the existing React application to the LaylaTrip backend. Keep the current screens, components and visual identity. The backend is the authority for price, availability, permissions and transaction status.

| Start here | Contents |
| --- | --- |
| [Local setup](SETUP.md) | Java 25, PostgreSQL 18, Flyway, Swagger UI, CORS and sandbox verification |
| [Integration flows](FLOWS.md) | Auth, OTP, travelers, flights, hotels, checkout, payments, cancellation, Ask Layla, accessibility |
| [Admin access](ADMIN.md) | Dashboard, endpoint permission matrix, and approval workflows |
| [Client behavior](CLIENT.md) | Errors, loading and recovery, versioning, accessibility and compatibility |
| [OpenAPI 3.1](openapi.json) | Routes, status codes, schemas, auth and inline synthetic examples |
| [Examples](examples.json) | Success bodies, request bodies, and SSE/WAV examples indexed by HTTP operation |
| [TypeScript contracts](dtos.ts) | DTO interfaces, operation-level request/response types and SSE union |
| [Postman collection](LaylaTrip.postman_collection.json) and [environment](Local.postman_environment.json) | Import both files, select LaylaTrip Local, and run individual requests in workflow order |

## Delivery

The backend-only ZIP can be rebuilt with `python frontend-handover/package_backend.py`. The ZIP and SHA-256 file are written to `build/handover-delivery/`. The archive contains source, migrations, the Gradle wrapper, scripts and integration documentation. Populate secrets separately after extracting. The Postman templates contain placeholders only.

## Availability

| Feature | Implementation and environment |
| --- | --- |
| Account and sessions, traveler CRUD, booking history | Implemented and covered using isolated database tests. New accounts need OTP verification to use travel and accessibility endpoints. |
| OTP, invitations and reminders | Backend workflow implemented. Delivery requires configured, approved nonproduction mail. The discard transport exercises the outbox without delivering an OTP. |
| Flight search/revalidate, hotel search/prebook | Implemented. Usable offer references require Duffel/LiteAPI sandbox credentials and supplier availability. |
| Booking and cancellation | Supplier sandbox only, with a backend feature flag and protected booking snapshot configuration. Supplier responses independently determine customer-visible booking status. |
| Payments and payment refunds | Simulated local gateway. Never ask for card numbers or CVV. Webhook is server-to-server and optional for React integration. |
| Administrative operations | Available in dev/test for active, verified staff. Configured IdP adds a step-up proof requirement for mutations. |
| Ask Layla | Conversation, search tools and confirmation workflows implemented. Real replies require an OpenAI key, model and positive budget/cost configuration. |
| Accessibility | Preferences and booking text implemented. Speech has an opt-in OpenAI adapter. Mocked protocol tests cover transcription and synthesis. Live verification requires separately approved audio credentials. |
| Production | Startup gate remains closed. |

Examples use fictitious names and placeholders. Replace them with test-owned values from prior responses. The examples do not establish any supplier price, quote, ID or confirmation. For generated artifacts, run the isolated suite first and then `python frontend-handover/generate.py --check`. The controller inventory is exported to `build/reports/openapi/laylatrip.json`. [OpenAPI 3.1 specification](https://spec.openapis.org/oas/v3.1.0) · [Swagger UI release](https://github.com/swagger-api/swagger-ui/releases/tag/v5.36.0) · [Postman import documentation](https://learning.postman.com/docs/integrations/available-integrations/working-with-openAPI)
