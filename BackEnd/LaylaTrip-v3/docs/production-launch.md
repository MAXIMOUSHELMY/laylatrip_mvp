# Historical production requirements (legacy MVP)

This document describes earlier demo milestones and launch work. For the current codebase see `../README.md`, `../README-AR.md` and `LAUNCH-GATES-AR.md`.

# LaylaTrip: roadmap from public DEMO to real travel commerce

**Status:** The zip is a demonstrable MVP with fake inventory and local demo payments only. It must not be marketed as issuing actual airline tickets or hotel reservations. Existing `POST /payments/{id}/demo-confirm` and demo booking routes are conditionally enabled **only** with `app.demo.enabled=true` (Windows demo profile), and are disabled in the default profile. Do not switch the demo flag on in a public commercial deployment.

## What the AI can do today

- Deterministic, budget-aware Spring Boot planner: understands selected English/Arabic phrases, suggests sample flights and hotels, calculates full multi-night price, flags budget overruns, and links the sample offers to the existing demo booking UI.
- Optional Python FastAPI LLM service using Responses API function tools: `search_flights`, `search_hotels`, `calculate_trip`. The LLM cannot call payment or booking endpoints. API key must be supplied privately, and the function catalog is DEMO-only.
- Do **not** display fake data as live availability. A 5-day stay is assumed to mean 4 nights; explicitly verify that with the user.

## Real commerce integration sequence

1. **Business model, licensing, identity and compliance:** determine merchant-of-record, travel agent/reseller duties, Egypt/other-market consumer protection, refunds, VAT/taxes, personal data protection, supplier ticketing responsibility and chargeback ownership with appropriate advisors. Legal/licensing status is not verified by this project.
2. **Supplier application & sandbox:** obtain live partner access/contract for a flight ticketing provider (e.g. Duffel subject to Egypt eligibility), hotel bookable inventory (Booking.com Demand / Expedia Rapid subject to approval) and a local payment gateway (e.g. Paymob). Confirm fees/limits/currencies, commission, cancellation, rate shopping, booking order and settlement per provider. Check official docs and commercial terms rather than assuming public APIs allow production bookings.
3. **Provider interfaces:** separate `FlightProvider`, `HotelProvider` with `search`, `details`, `reprice`, `hold/confirm`, `cancel` and idempotency/correlation IDs as supported. Suppliers return quote expiry timestamps and full taxes/fees; never rely on a catalog snapshot.
4. **Quote and pricing:** store customer-visible quotes with travelers, occupancy, dates, inclusions, fees, cancellation policy, currency and expiry. Reprice before checkout; obtain explicit consent when the total changes.
5. **Secure payments:** gateway-hosted checkout/tokenization, HMAC-verified server-to-server callbacks, duplicate webhook deduplication, payment attempt ledger, correct amount/currency/booking IDs, reconciliation, retry/reversal controls. NEVER trust the browser's success screen as proof of payment. NEVER collect raw card numbers in LaylaTrip forms. Payment authorization, supplier order and capture/refund ordering depends on supplier/gateway contract; choose it deliberately to avoid charging for unconfirmed bookings.
6. **Order state machine:** `DRAFT -> QUOTED -> AWAITING_PAYMENT -> PAYMENT_AUTHORIZED -> SUPPLIER_PENDING -> CONFIRMED` or recovery states such as `FAILED/REVIEW_REQUIRED/REFUND_PENDING/REFUNDED`. Do not mark `CONFIRMED` without supplier order references and ticketing/room confirmations. Log each transition and ensure idempotent retries/concurrent booking handling.
7. **AI safety:** tool results from suppliers are untrusted; sanitize data, prohibit autonomous payment/booking tools, require explicit user confirmation on the exact quote, validate server-side identities and amounts, rate-limit public chat and track LLM cost budgets. Never forward passport/payment details to the LLM unnecessarily.
8. **Infrastructure:** PostgreSQL and Flyway migrations (not H2 `ddl-auto:update`), secret manager, HTTPS, backups, monitoring, alerting, transactional outbox where needed, abuse controls, audit logs, CI tests, sandbox contract tests, load testing, accessibility, privacy policy and incident response.
9. **Pilot:** public landing page with clearly marked demo or waitlist first. Enable real checkout only after sandbox end-to-end tests and agreements, then limited live pilot with manual operational support before general launch.

## External providers investigated on 21 November 2026 (no provider chosen)

| Area | Candidate | Official developer entry | Gate before launch |
|---|---|---|---|
| Flights | Duffel | https://duffel.com/docs/api/v2/orders/create-order | Ticketing/payment eligibility, local entity support, cost and settlement agreement |
| Hotels | Booking.com Demand API | https://developers.booking.com/demand/docs/getting-started/prerequisites | Contract and partner API/Orders approval |
| Hotels alternative | Expedia Rapid | https://developers.expediagroup.com/rapid/setup | Approved partner access and launch requirements |
| Payments Egypt | Paymob | https://developers.paymob.com/paymob-docs/ | Merchant onboarding, pricing, integration credentials and webhook HMAC verification |

No live integration credentials or commercial account approvals are included in this deliverable. Provider availability, onboarding and fees must be confirmed with the vendors before making a production decision.
