# LaylaTrip — Free API Guide (verified 2026-12-17)

Goal: start for free without fabricating prices, availability or bookings.

## Recommended free start (already integrated)

| Need | Provider | Free start | Limits / when you pay |
|---|---|---|---|
| Flights search + booking | **Duffel** (already integrated) | Self-serve signup, free **test mode** token `duffel_test_...` | Live: $3/order + 1% managed content; search fee $0.005/search beyond 1,500 searches per order. Live needs business/KYC verification. |
| Hotels search + booking | **LiteAPI / Nuitée Connect** (already integrated) | Self-serve **sandbox** key `sand_...`; core Rates → Prebook → Book free to start | ~5,000:1 search-to-book ratio; sandbox 5 RPS; production needs card/funded wallet; some endpoints paid (price index, places). |

These two are already wired in this backend (`DUFFEL_API_TOKEN`,
`LITEAPI_API_KEY` environment variables, backend only — never in React).
Sandbox keys only: the code rejects non-sandbox keys and fails closed
with HTTP 503 when keys are missing.

## Alternatives checked

- **Amadeus Self-Service: closed.** The free self-service portal was
  decommissioned on 17 July 2026; only Enterprise access by request
  remains. Do not build on old Amadeus tutorials.
- **SerpApi Google Flights:** 250 free searches/month, then paid.
  Price research only — no booking. Useful later for comparison, not
  as the booking supplier.
- **Hotelbeds APItude:** free evaluation key (~50 requests/day),
  certification + commercial agreement for production.
- **Kiwi Tequila:** new partners by invitation only.

## How to get the free keys (owner action, no secrets in chat)

1. Duffel: sign up at duffel.com, create a **test** access token in
   the dashboard, set it as `DUFFEL_API_TOKEN` in the backend process
   environment only.
2. LiteAPI/Nuitée: sign up, copy the **sandbox** key, set it as
   `LITEAPI_API_KEY` in the backend process environment only.
3. Run sandbox smoke tests (search only first). Never enable live
   booking/payment without explicit approval and verification.

## Rules

- Never fabricate prices, availability, bookings or confirmations.
- Supplier keys stay on the backend; never commit `.env` files.
- Uncertain supplier outcomes are never treated as confirmed.
