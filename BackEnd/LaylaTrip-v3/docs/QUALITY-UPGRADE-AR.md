# Quality upgrade
- frontend-design: preserve Azure Horizon; improve focus, accessibility menu and narrow viewport controls.
- superpowers: scope, repeatable checks, CI and explicit limitations. Not a Claude Code plugin installation.
- React: cache flight bounds per result identity, preload entry modules; no migration to Next.js.
- PostgreSQL: V11 indexes for actual query predicates and sorting. Existing Spring authentication and ownership checks retained. RLS not enabled: direct browser database access is not used; a separate role/policy design and integration tests are required before enabling RLS.
- webapp-testing: Playwright tests of built preview at 1440 and 390 widths. Browser launch succeeded locally but navigation was blocked by environment policy. Run in GitHub Actions or on local machine after installing Playwright. No successful browser run is claimed.

Commands: `node scripts/check-preview.mjs`, `python -m pip install playwright`, `python -m playwright install chromium`, `python tests/preview_browser.py`, `gradle test`.
JS checks and preview build passed here. Java and PostgreSQL migration not executed here. No external service activated. OTP settings unchanged. Upstream skills not installed; changes are targeted applications of their general practices, not full certification.
