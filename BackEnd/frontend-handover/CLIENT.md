# React client contract

## Status and errors

Try JSON parsing only when a body is present and the content type is JSON. Authorization, malformed requests, and infrastructure failures can be empty or use a framework envelope. For application JSON, use the HTTP status, then an optional `code` and `issues`. Translate client-facing copy using the frontend locale. Treat `message` as display text, never as a stable identifier or HTML.

```json
{
  "success": false,
  "status": 400,
  "message": "textSizePercent: must be less than or equal to 200",
  "timestamp": "2030-01-10T09:00:00Z",
  "code": "VALIDATION_FAILED",
  "issues": [{ "field": "textSizePercent", "code": "INVALID_FIELD" }]
}
```

| HTTP status | React behavior |
| --- | --- |
| 200 / 201 | Decode the DTO, binary WAV or SSE according to the endpoint contract. |
| 202 / 204 | Advance the UI without a response body. OTP request acceptance does not prove delivery. |
| 400 | Link field messages to inputs, retain valid entries and focus the first invalid input. May also indicate invalid OTP, malformed JSON or query parameters. |
| 401 | Refresh once for an authenticated request when appropriate, then request login if necessary. Login failure remains a credential error. |
| 403 | Check account verification, permission, step-up or voice consent. Browser origin rejection can appear as a network error. |
| 404 | Render unavailable. Resource ownership is intentionally indistinguishable from missing resources. |
| 409 | Recheck current state. Price conflict needs a fresh quote and approval; idempotency conflict or uncertain mutation needs reconciliation. |
| 410 | Offer, session or quote expired. Return to search or request a fresh review. |
| 413 / 415 | Show size or media guidance. JSON write-body cap is 256 KiB; webhook and speech have narrower limits. |
| 429 | Honor numeric `Retry-After` when present. Require explicit retry for mutations when outcome is uncertain. |
| 500 / 502 / 503 | Show a recoverable failure or unavailable feature. Check state after a failed mutation and avoid automatic resubmission. |

Application identifiers include `VALIDATION_FAILED` with `INVALID_FIELD`, `BAD_REQUEST` where produced by application handlers, `NOT_FOUND`, `UNAUTHORIZED`, `CONFLICT` and `INTERNAL_SERVER_ERROR` where a corresponding application envelope is emitted. Read successful business status fields independently of HTTP codes.

## Required interaction states

- Loading and submission use `aria-busy`, preserve current inputs and suppress duplicate presses. Show search progress, and suppress stale results after the route or inputs change.
- Empty arrays display a neutral empty state and a recovery action such as changing filters. Distinguish them from a provider failure or an unconfigured feature.
- Preserve amount and currency as a pair. Keep offer expiry visible, fetch a fresh quote before approval and prominently show changed amounts and supplier fees. Use decimal-safe amounts and avoid browser arithmetic for totals.
- Treat unknown booking/payment states as under review. Use owned status/history endpoints and reconciliation. Retain the operation's idempotency key for an identical retry and never create a new booking/payment to clear the state.
- Keep text alternatives across search, checkout and confirmation. Announce concise changes with a polite live region, and use a focused summary for validation errors. Implement accessible names, labelled controls, keyboard navigation and visible focus, high contrast, 100–200% text, reduced motion and error text that works without color.
- Use page language and per-response `lang`; prefer `dir="auto"` for assistant strings and correct RTL layout for Arabic. Keep IATA, dates and amounts readable in mixed direction text. Provide captions or transcripts wherever voice is used. Validate with keyboard-only tests, screen readers and WCAG 2.2 AA checks using the existing design.

## Compatibility

Current wire URLs use `/api` with no version segment. The OpenAPI document's `info.version` identifies the documentation revision, and `openapi` identifies the OpenAPI format. Neither changes URLs. Use additive compatibility for new optional fields and endpoints. Treat new state values defensively and render an unknown status with an explicit fallback. Breaking changes require a coordinated versioned route and a migration window. Booking/audit IDs are JSON integers; if deployments approach JavaScript's safe integer limit, coordinate a string-ID compatibility change before continuing. Some supplier snapshots and JSON values remain open-shaped; keep them as `JsonValue` and narrow them before rendering. Java dates, times and decimal values are represented as strings or numbers according to the schema. [WCAG 2.2](https://www.w3.org/TR/WCAG22/)
