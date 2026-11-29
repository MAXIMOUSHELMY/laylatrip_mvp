# LaylaTrip — Backend engineering handoff

**Purpose:** transfer the existing backend to another AI/engineering collaborator without losing the implemented work, paths, constraints, or known limitations. Source baseline: `LaylaTrip-Release-Candidate.zip`, the release corresponding to commit `47192bd` reported by the developer in GitHub Actions. The archive is the source of truth for this handoff; the private repository was not cloned or re-audited. The user reported successful CI and a ready Vercel deployment for this revision. The online site is a demo, not a commercially enabled backend.

## 1. Product and constraints

LaylaTrip is a travel booking platform with flight and hotel search, booking management, and Ask Layla, a conversational travel agent. The front end follows the Almosafer booking-flow reference with LaylaTrip's own Azure Horizon branding. Preserve existing behavior, design contracts and API compatibility; do not redesign or replace the project unnecessarily. Ask Layla is the differentiator: understand natural language, Egyptian Arabic (e.g. “أنا ومراتي رايحين الغردقة ومعايا 10 آلاف جنيه”), maintain trip context, search and compare supplier offers, help complete bookings and cancel eligible bookings only after explicit user confirmation. Handle hotel access failure without losing available flight results. Never invent supplier prices, reservations, or refunds. Multilingual UI and multilingual model capability are separate requirements.

All paid services and commercial contracts are the manager's responsibility. Use test-only supplier credentials and fictional traveller details during development. No real payments, tickets or commercial activation without approval. No secret keys, user databases, real passenger data or payment card data should be committed or shared with another AI.

## 2. Stack and original paths

- Java 17, Spring Boot 3.5.16, Gradle 8.14.8 in CI/Windows installer, project name `laylatrip-api`, group `com.laylatrip`. Gradle build version property is 1.4.0 (not the product release name). No checked-in Gradle wrapper is present in the source archive. The existing Docker builder uses Gradle 8.14.3.
- Spring MVC REST, Spring Security, OAuth2 resource server/JWT HS256, BCrypt, validation, Actuator, Spring Data JPA/Hibernate, JdbcTemplate, Flyway, Spring Mail.
- PostgreSQL 17 for production/staging and CI migration testing; persistent H2 file DB in the local profile; H2 in the integration-test profile. Flyway migrations V1–V13, Hibernate validation in main/local/production configurations.
- Optional Python FastAPI service under `ai-service/` (older read-only LLM/demo catalog integration); the newer Ask Layla intent endpoint calls Ollama directly from Java. Neither is a proven deployed production model integration.
- Main entry point: `src/main/java/com/laylatrip/LaylaTripApplication.java`.
- Source layout is package-by-feature; the Java backend lives at the project root, not in a new `backend/` folder.
- Original root `LaylaTrip-v3/` preserved in the accompanying archive. It contains Java sources/resources/tests, original build and run files, optional Python service, selected original engineering docs and the original CI workflow. Frontend/static assets and Vercel preview scripts are intentionally omitted. The original combined CI workflow still references the omitted frontend, and should be run in the full repository, not treated as a standalone backend CI workflow. The API remains accessible without a web UI; `/` is not expected to show the original website in this backend-only export.

## 3. Development history (verified from archived source snapshots)

The earliest complete archive available here is v1.9-demo; the full source history before that archive is unavailable. It already contains register/login, JWT/security, demo catalog, trip quotes and checkout, simulated payments, user profile, editorial content, flight/stay search, assistant services, initial migrations V1–V6 and tests. Do not confuse earlier prototype/demo flows with actual supplier bookings.

| Release | Backend work evidenced by source changes |
|---|---|
| v1.9-demo | Existing Spring Boot foundation; catalog, demo booking/trip/payment APIs, authentication, JPA, Flyway, initial assistant and Python service; supplier search. |
| v2-UI | Updated LiveSearchController and local configuration; supplier errors made visible in local development. Flight search initially hit HTTP 401; replacing invalid token resolved it on user's machine. |
| v2.1 | Added TestOrderController, V7 supplier test order persistence, updated DuffelGateway. |
| v2.2–v2.4 | Mainly frontend checkout/drawer/design and Azure Horizon theme changes; Java backend unchanged in compared sources. |
| v2.5 | Added baggage/offer revalidation, passenger identity document handling, booking tests; changed LiveSearchController/TestOrderController. |
| v2.6 | Added TestStayController and V8 hotel test-order storage; hotel rates/quotes/booking path. User received HTTP 403 in hotel search; Stays access was deferred to manager. |
| v3-Vercel | Frontend static demo deployment, not Java hosting. |
| PreLaunch | AdminController first added, profile editing and User updates. |
| Integrated | Consolidated frontend account, accessibility and Ask Layla experience; no Java changes in compared sources. |
| Agent-Upgrade | AgentController, MailSupport, OtpController, ReminderController, V9; Spring Mail dependency, OTP gate in registration, improved supplier handling and model integration. |
| Booking-Agent | Flight cancellation quote/confirm endpoints and V10; reminder changes. |
| OTP-Update / OTP-3-Attempts | Registration OTP changed to 7 numeric digits, 60-second expiry/resend interval, 3 failed attempts. |
| Quality-Upgrade | V11 lookup indexes, GitHub Actions automated quality checks. |
| Account-Admin-Upgrade | PasswordResetController, V12 session_version/reset codes/commission policy; session invalidation, admin orders and pricing config, production OTP. |
| Backend-Fix | User entity includes session_version to resolve H2 schema mismatch; AuthIntegrationTest expanded. User reported passing Gradle tests after fix. |
| Operations-Upgrade | V13 checkout resume, service fees, staff roles and audit; Commission/PricingController, staff/finance APIs, authenticated resume, supplier booking fee validation, PostgreSQL migration/role tests, updated CI actions. |
| Release-Candidate | Structured Ollama intent/context interface, concurrency and request limits, security configuration updates, additional cancellation test coverage, Gradle 8.14.8 in CI/Windows, PostgreSQL test non-skip verification. Multilingual UI changes were frontend work. User reported passing Gradle and browser preview jobs. |

## 4. Backend responsibilities and API map

All paths below are relative to `/api/v1` unless explicitly stated. Consult exact controller source for payloads, validation, conditional profiles and HTTP status codes. Do not assume all endpoints are enabled in production.

### Authentication and user management (`auth/`, `user/`, `config/`)
- `POST /auth/register` (201), `POST /auth/login` (JWT bearer, 60-minute lifetime), `GET /users/me`, `PATCH /users/me`.
- BCrypt password hashing; normalized email; duplicate email and invalid login error handling. UserResponse should not expose password hash.
- `GET /auth/otp/status`, `POST /auth/otp/send`; verification is consumed by registration through `X-Verification-Code`. Registration OTP is held in a synchronized in-memory map, with BCrypt code hashes, 7 digits, 60 seconds, 3 failed attempts, per-email cooldown and a bounded map. It is NOT persisted or distributed across replicas. Production profile requires OTP by default; email must be configured.
- `POST /auth/password-reset/request` and `/confirm`; DB-backed hashed codes, 7 digits, 60 seconds, 3 tries. Reset rotates `session_version` in app_users to invalidate previous JWTs. JWT decoder verifies issuer, signature, expiry and current session_version.
- Stateless Spring Security; explicit CORS origins/headers; public search/intent/auth endpoints and authenticated protected endpoints. Admin access is separately enforced at the controller layer.

### Supplier travel search and orders (`live/`)
- `GET /live/status`, `POST /live/flights/search`, `GET /live/flights/offers/{offerId}`, `POST /live/stays/search`, `POST /live/stays/results/{searchResultId}/rates`, `POST /live/stays/quotes/{rateId}`.
- DuffelGateway makes server-side HTTP calls with Duffel v2 header, bounded connection/request timeouts and redirects disabled. Credentials never reach the browser. Upstream 401/403 become controlled service-unavailable errors with supplier status text locally; no invented offers. Search/agent rate-limiting is in LiveSearchRateLimitFilter.
- `GET/POST /test-orders`: list/create flight orders for authenticated user; re-fetch offer, verify test mode and reviewed supplier amount/currency, validate offered baggage IDs/quantity/price and traveler count; submit test balance payment, store returned order ID/reference and status; do not repeat uncertain attempts automatically. `CHECK_SUPPLIER` means supplier reconciliation is needed.
- `POST /test-orders/{order}/cancellation`: get eligible cancellation quote; `POST /test-orders/{order}/cancellation/{quote}/confirm`: requires explicit confirmation, correct latest quote, ownership, supplier test mode; update cancellation status. `CANCEL_CHECK_SUPPLIER` is an uncertain state, not a confirmed cancellation.
- `GET/POST /test-stays`: authenticated test hotel booking/list; fresh quote validation, guest details, duplicate protection, store reference and service fee. Hotel cancellation is not implemented as a supplier integration. Stays HTTP 403 is an unresolved account/access dependency.
- Test-order data is separate from demo bookings. Supplier test mode is not production ticket issuance. Real live-order/payment handling is intentionally disabled.

### Older demo/catalog APIs (`catalog/`, `booking/`, `trip/`, `demo/`, `payment/`, `content/`)
- `/catalog/offers`, `/catalog/offers/{id}`, `/content/home`, `/demo/session`.
- `GET/POST /bookings`, `POST /bookings/{id}/cancel`, `POST /payments/{bookingId}/demo-confirm`.
- `POST /trips/preview`, `GET/POST /trips`, `POST /trips/{id}/demo-confirm`, `POST /trips/{id}/cancel`.
- Demo pathways have profile/property gates. Simulated payment is not a payment gateway, and no actual money is collected. Preserve separation between demo and test supplier order APIs.

### Ask Layla (`assistant/`, optional `ai-service/`)
- `POST /assistant/chat`: older deterministic travel planner with optional FastAPI/LLM integration for read-only demo catalog tools.
- `POST /agent/interpret`: optional Ollama `/api/chat` structured JSON intent extraction, bounded context and output; returns safe fields for route, date, passengers, nights, budget, currency/package and `chat`, `search`, `orders` action classes. Uses a concurrency semaphore and timeouts. It does not itself autonomously create or cancel orders. Frontend handles confirmation and calls existing booking APIs.
- GuidedDemoService, TripPlannerService, TripIntentInterpreter, TravelerCountParser are existing logic; do not replace without regression coverage. Egyptian Arabic parsing/context fallback also has frontend logic absent from this backend export.
- Ollama optional `LAYLA_OLLAMA_MODEL`, `LAYLA_OLLAMA_URL` (default localhost:11434). Example local model qwen2.5:3b. Full multilingual comprehension is unverified, depends on model and testing. No long-term server-side conversation persistence established in this release.
- Python `ai-service/app.py` is an older optional FastAPI OpenAI-based read-only demo helper, not the same as the Ollama intent path and not a real booking agent. Do not give it autonomous financial/cancellation tools.

### Checkout reminders and email (`notification/`)
- `GET /checkout-reminder/status`, `POST/DELETE /checkout-reminder`, `GET /checkout-reminder/resume/{id}`.
- Opt-in reminder after 2 hours; one draft per user; resume ID expires after 7 days and is checked against authenticated owner. Stores route/date/offer ID only, not passport/card data. Scheduled email requires SMTP and HTTPS public URL for the integrated app. Confirmed flight order clears reminder/resume. Fresh supplier quote/re-search necessary when offer expires. This is a limited checkout-resume path, not durable storage of every checkout step.
- MailSupport supplies sending and readiness checks. Production SMTP delivery and real resume link behavior still require end-to-end tests.

### Admin and pricing (`admin/`, `pricing/`)
- `/admin/role`, `/admin/staff` (GET/PUT), `/admin/finance`, `/admin/overview`, `/admin/orders`, `/admin/commission` (GET/PUT).
- Owner selected by configured `LAYLA_ADMIN_EMAIL`; staff roles SUPPORT/FINANCE in DB; only owner manages roles and sets commission. Finance/owner can view financial reports; support can view non-financial booking/overview operations. Changes recorded in staff_audit. Orders paginated 25 per category. Audit is not a comprehensive enterprise compliance ledger.
- `GET /pricing?type=...&amount=...&currency=...`: commission quote; BigDecimal service fee; independent flight/stay commission percentages, 0–100%, two decimal places. Validated again at order creation. Stored historical service fee does not change when policy changes. Flight fee currently based on original offer amount, not additional baggage. Reports group currencies and confirmed test orders; projected fees are not actual profit, revenue or payment reconciliation.

## 5. Database migration history

| Migration | Purpose |
|---|---|
| V1 | app_users |
| V2 | bookings |
| V3 | demo trip bookings |
| V4 | optional user phone contact |
| V5 | homepage editorial content |
| V6 | hotel picks |
| V7 | supplier test orders |
| V8 | stay test orders |
| V9 | checkout reminders |
| V10 | supplier cancellation quotes |
| V11 | lookup indexes |
| V12 | session_version, password_reset_codes, commission_policy |
| V13 | test-order service_fee, staff_roles, staff_audit, checkout_resume, constraints and expiry index |

Never edit existing applied migrations/checksums. Add V14+ for new schema changes. H2 and PostgreSQL schemas are not interchangeable; keep H2 entity-generated test schemas aligned where used. No production records/database dump included. PostgreSQL CI uses a fresh database, not a real production migration/restore rehearsal.

## 6. Run and test

Windows: from `LaylaTrip-v3`, use `RUN-LAYLATRIP.bat` or `powershell -ExecutionPolicy Bypass -File .\start-windows.ps1`. Local profile binds 127.0.0.1:8080, stores H2 under `data/` and creates a private local JWT secret if needed. The original Windows script uses installed Gradle if available or downloads 8.14.8. Use test-only credentials and never paste actual tokens into AI chat. A backend-only export does not contain the website UI. Check `/actuator/health` or API endpoints instead.

Gradle: `gradle test --no-daemon`; `gradle bootJar` for build. `test-windows.ps1` is included. CI uses Java 17, Gradle 8.14.8 and PostgreSQL 17 service. `PostgresMigrationTest` only runs under the CI-specific `LAYLA_CI_POSTGRES` value; CI checks its XML report to ensure not skipped. Original `.github/workflows/quality.yml` also contains a preview job referencing intentionally omitted frontend files; run combined CI in the original full project. Do not remove tests or suppress failures to achieve green CI.

Production/staging configuration reference: `.env.production.example`, `application-production.yml`, `compose.yaml`, Dockerfile and start-production-windows.ps1. Set DB_URL/DB_USER/DB_PASSWORD, JWT_SECRET_BASE64 (at least 32 random bytes), trusted CORS origin, server-side DUFFEL_ACCESS_TOKEN, LAYLA_ADMIN_EMAIL, SMTP settings, LAYLA_MAIL_FROM, HTTPS LAYLA_PUBLIC_URL, optional Ollama variables. `AI_SERVICE_URL` and `AI_SERVICE_TOKEN` apply to older Python path. Compose is local staging only; localhost inside container is the container itself. Use production TLS/secret manager, private networking, database backups and restore testing. No real secrets included; sample values and CI-only credentials are placeholders.

## 7. Verification and open work

Confirmed by user reports: Duffel flight search worked with replaced test token; hotel search returned 403; latest GitHub Actions Gradle 8.14.8 test build succeeded for 47192bd and preview job was shown successful; Vercel preview was reported Ready. The CI configuration requires the PostgreSQL integration test to execute. This handoff did not independently retrieve current CI artifacts, rerun Java tests, connect to suppliers, execute OTP/email, or deploy anything. The ZIP is an extraction from the released archive, not a new tested build.

Before production:
- Verify actual test flight order creation, cancellation quote/refund and confirmation in Duffel; add reconciliation workflow for CHECK_SUPPLIER and CANCEL_CHECK_SUPPLIER. Verify stays integration only when access is provided. Add real supplier hotel cancellation/changes when supported.
- Run actual model, test Egyptian dialect, language switching and multi-turn memory. Add durable per-user conversation state with privacy controls and explicit action confirmation. Ensure UI translations across all screens, supplier errors and accessibility labels; only partial translation in existing frontend.
- Test actual SMTP delivery, registration OTP/reset, reminder delivery and expired offer/resume handling. Move registration OTP/rate limits to shared, bounded storage for multi-instance deployment, consider abuse protection, enumeration/timing, lockout and race conditions. Audit authorization and secret rotation.
- Test commission rounding/currency precision, reconcile fees/refunds/payment webhooks, implement real payments only after manager provides approved gateway. Separate projected fees from realized net profit and costs.
- Harden production deployment, verify PostgreSQL TLS, least privilege, backup/restore, existing-data migration, observability, health probes, load and security tests. Review public endpoint rate-limiting, CORS, token revocation, PII retention, error handling, upstream failure and idempotency. Current in-process synchronization/rate limits are not distributed guarantees.
- Admin dashboard/API coverage for customer support, employee roles, audits and financial actions; add only authorized operations with clear business rules.
- Accessibility: screen reader testing (NVDA/VoiceOver), keyboard navigation, contrast, zoom, RTL/LTR; backend-only export excludes existing accessibility UI.
- Manager dependencies: supplier live/stays activation, payment provider, commercial AI hosting/model, SMTP, backend/database hosting, compliant hosting plan/domain, legal/privacy/refund policies. Existing public Vercel URL is frontend demo only; no live Java/DB behind that preview.

## 8. Instructions for the collaborating AI

Start by reading the actual source, `build.gradle`, `application*.yml`, SecurityConfig, all migrations and the test suite. Inspect exact API contracts before proposing modifications. Preserve package paths, existing migrations and client compatibility. Work from the full repo for changes affecting the frontend. Keep feature flags and test-only gates; do not substitute fake data for supplier failures. Plan changes, implement focused patches, add positive and negative tests, run them and disclose anything not tested. Prefer incremental changes and a reviewed diff over rewriting the entire backend. Do not claim a production launch or real payment capability from passing CI alone.

Public demo reference (frontend only): https://laylatrip-preview-y22e.vercel.app/ .

## Appendix — original file inventory

Verified export: 62 main Java files, 12 Java test files, 13 SQL migrations, 19 feature packages. Original source paths below (excluding the newly added handoff itself).

```text
.dockerignore
.env.production.example
.github/workflows/quality.yml
.gitignore
AGENT-AND-EMAIL-AR.md
Dockerfile
RELEASE-STATUS-AR.md
RUN-LAYLATRIP.bat
RUN-PRODUCTION.bat
V2.6-STAYS-README.md
V21-NOTES.txt
V25-NOTES-AR.md
ai-service/.env.example
ai-service/README.md
ai-service/app.py
ai-service/requirements.txt
ai-service/tests/test_app.py
build.gradle
compose.yaml
docs/LAUNCH-GATES-AR.md
docs/OPERATIONS-UPGRADE-AR.md
docs/PRODUCTION-READINESS-AR.md
docs/QUALITY-UPGRADE-AR.md
docs/RELEASE-CANDIDATE-AR.md
docs/production-launch.md
docs/provider-research.md
settings.gradle
src/main/java/com/laylatrip/LaylaTripApplication.java
src/main/java/com/laylatrip/admin/AdminController.java
src/main/java/com/laylatrip/assistant/AgentController.java
src/main/java/com/laylatrip/assistant/AssistantController.java
src/main/java/com/laylatrip/assistant/GuidedDemoService.java
src/main/java/com/laylatrip/assistant/TravelerCountParser.java
src/main/java/com/laylatrip/assistant/TripIntentInterpreter.java
src/main/java/com/laylatrip/assistant/TripPlannerService.java
src/main/java/com/laylatrip/auth/AuthController.java
src/main/java/com/laylatrip/auth/AuthService.java
src/main/java/com/laylatrip/auth/EmailAlreadyUsedException.java
src/main/java/com/laylatrip/auth/InvalidLoginException.java
src/main/java/com/laylatrip/auth/LoginRequest.java
src/main/java/com/laylatrip/auth/OtpController.java
src/main/java/com/laylatrip/auth/PasswordResetController.java
src/main/java/com/laylatrip/auth/RegisterRequest.java
src/main/java/com/laylatrip/auth/TokenResponse.java
src/main/java/com/laylatrip/booking/Booking.java
src/main/java/com/laylatrip/booking/BookingController.java
src/main/java/com/laylatrip/booking/BookingRepository.java
src/main/java/com/laylatrip/booking/BookingService.java
src/main/java/com/laylatrip/booking/package-info.java
src/main/java/com/laylatrip/catalog/CatalogController.java
src/main/java/com/laylatrip/catalog/CatalogService.java
src/main/java/com/laylatrip/catalog/Offer.java
src/main/java/com/laylatrip/common/ApiError.java
src/main/java/com/laylatrip/common/BadRequestException.java
src/main/java/com/laylatrip/common/GlobalExceptionHandler.java
src/main/java/com/laylatrip/config/SecurityConfig.java
src/main/java/com/laylatrip/content/HomeContentController.java
src/main/java/com/laylatrip/content/SiteDestination.java
src/main/java/com/laylatrip/content/SiteDestinationRepository.java
src/main/java/com/laylatrip/content/SiteHotelPick.java
src/main/java/com/laylatrip/content/SiteHotelPickRepository.java
src/main/java/com/laylatrip/content/SitePromotion.java
src/main/java/com/laylatrip/content/SitePromotionRepository.java
src/main/java/com/laylatrip/demo/InvestorDemoController.java
src/main/java/com/laylatrip/flight/package-info.java
src/main/java/com/laylatrip/hotel/package-info.java
src/main/java/com/laylatrip/live/DuffelGateway.java
src/main/java/com/laylatrip/live/LiveSearchController.java
src/main/java/com/laylatrip/live/LiveSearchRateLimitFilter.java
src/main/java/com/laylatrip/live/TestOrderController.java
src/main/java/com/laylatrip/live/TestStayController.java
src/main/java/com/laylatrip/notification/MailSupport.java
src/main/java/com/laylatrip/notification/ReminderController.java
src/main/java/com/laylatrip/notification/package-info.java
src/main/java/com/laylatrip/payment/PaymentController.java
src/main/java/com/laylatrip/payment/package-info.java
src/main/java/com/laylatrip/pricing/Commission.java
src/main/java/com/laylatrip/pricing/PricingController.java
src/main/java/com/laylatrip/provider/package-info.java
src/main/java/com/laylatrip/traveler/package-info.java
src/main/java/com/laylatrip/trip/TripBooking.java
src/main/java/com/laylatrip/trip/TripBookingRepository.java
src/main/java/com/laylatrip/trip/TripCheckoutController.java
src/main/java/com/laylatrip/trip/TripCheckoutService.java
src/main/java/com/laylatrip/trip/TripQuoteService.java
src/main/java/com/laylatrip/user/MeController.java
src/main/java/com/laylatrip/user/User.java
src/main/java/com/laylatrip/user/UserRepository.java
src/main/java/com/laylatrip/user/UserResponse.java
src/main/resources/application-local.yml
src/main/resources/application-production.yml
src/main/resources/application.yml
src/main/resources/db/migration/V10__supplier_cancel_quotes.sql
src/main/resources/db/migration/V11__booking_lookup_indexes.sql
src/main/resources/db/migration/V12__account_and_pricing.sql
src/main/resources/db/migration/V13__operations_and_checkout.sql
src/main/resources/db/migration/V1__create_users.sql
src/main/resources/db/migration/V2__create_bookings.sql
src/main/resources/db/migration/V3__create_demo_trip_bookings.sql
src/main/resources/db/migration/V4__add_optional_user_phone.sql
src/main/resources/db/migration/V5__homepage_editorial_content.sql
src/main/resources/db/migration/V6__site_hotel_picks.sql
src/main/resources/db/migration/V7__supplier_test_orders.sql
src/main/resources/db/migration/V8__stay_test_orders.sql
src/main/resources/db/migration/V9__checkout_reminders.sql
src/test/java/com/laylatrip/AuthIntegrationTest.java
src/test/java/com/laylatrip/BookingIntegrationTest.java
src/test/java/com/laylatrip/CatalogServiceTest.java
src/test/java/com/laylatrip/GuidedDemoServiceTest.java
src/test/java/com/laylatrip/InvestorDemoIntegrationTest.java
src/test/java/com/laylatrip/PostgresMigrationTest.java
src/test/java/com/laylatrip/TripCheckoutIntegrationTest.java
src/test/java/com/laylatrip/TripPlannerServiceTest.java
src/test/java/com/laylatrip/TripQuoteServiceTest.java
src/test/java/com/laylatrip/live/LiveSearchControllerTest.java
src/test/java/com/laylatrip/live/TestOrderControllerTest.java
src/test/java/com/laylatrip/pricing/CommissionTest.java
src/test/resources/application.yml
start-production-windows.ps1
start-windows.ps1
test-windows.ps1
```
