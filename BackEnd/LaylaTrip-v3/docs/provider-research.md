# Provider research notes (reviewed November 2026)

**No provider has been integrated or contractually selected.** All prices and offers in this project are demo data.

- **Flights — Amadeus for Developers**: Search → Offers Price (reprice) → Flight Create Orders → Order Management. Production ticket issuance can require accreditation or an airline consolidator; some countries/markets have restrictions. Pricing/free usage requires checking current contract. https://amadeus4dev.github.io/developer-guides/faq/ ; https://admin.developers.amadeus.com/self-service/apis-docs/guides/developer-guides/pricing/
- **Hotels — Booking.com Demand API**: Managed Affiliate Partner status and partner approval are prerequisites; booking flow involves offers and order preview/create. Order/payment capabilities depend on agreement and product. https://developers.booking.com/demand/docs/getting-started/prerequisites ; https://developers.booking.com/demand/docs/accommodations/accommodation-tutorial
- **Payments — Paymob**: Potential Egypt-relevant gateway; onboarding, merchant verification, integration method, live keys, webhook/signature verification and price quote are required. Not selected. https://developers.paymob.com/paymob-docs/getting-started/overview ; https://paymob.com/en/pricing

Before production choice: validate service coverage in Egypt, permitted business models, contracted fees, data protection, supported currencies, sandbox & production access, ticketing/fulfilment/settlement ownership, chargebacks, cancellation/refund rules, payment capture timing, and API throughput. Never assume travel supplier payment and platform card charges are interchangeable.
