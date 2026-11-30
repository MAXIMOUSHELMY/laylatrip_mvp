# Local backend setup

Use Java 25 and PostgreSQL 18. The Gradle wrapper resolves dependencies on first use. Use a dedicated database for frontend integration and reserve the isolated test runner for automated tests.

1. In `psql` as a local database administrator, create a dedicated login and set its password using the interactive prompt. Then create the database owned by that login.

   ```sql
   CREATE ROLE laylatrip_local LOGIN;
   \password laylatrip_local
   CREATE DATABASE laylatrip_local OWNER laylatrip_local;
   ```

2. From the project root, set process-only configuration. On PowerShell 7 use `-MaskInput` or inject the password from your local secret manager. Leave provider keys empty for basic startup. The Gradle wrapper reads the process environment. Spring Boot does not load a dotenv file automatically.

   ```powershell
   $env:SPRING_PROFILES_ACTIVE = 'dev'
   $env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/laylatrip_local'
   $env:SERVER_ADDRESS = '127.0.0.1'
   $env:DB_USERNAME = 'laylatrip_local'
   $env:DB_PASSWORD = Read-Host 'Local PostgreSQL password' -MaskInput
   $env:JWT_SECRET_BASE64 = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
   $env:CORS_ALLOWED_ORIGINS = 'http://localhost:5173,http://127.0.0.1:5173'
   .\gradlew.bat bootRun
   ```

   On macOS/Linux export the matching variables and run `sh ./gradlew bootRun`. Keep the local JWT key stable across restarts when testing session reuse. Rotate it by ending existing local sessions and setting a new value. See [environment template](backend.env.example) for feature-specific variables.

3. Flyway applies V1–V27 and Hibernate validates the schema. Inspect `GET /actuator/health/readiness` and `GET /actuator/health/liveness`. Use `http://localhost:8080/swagger-ui.html` under `dev` via `bootRun`. Swagger serves assets locally and uses the enriched contract at `/swagger-ui/openapi.json`. The underlying MVC inventory remains at `/api/docs/openapi`. Keep this backend loopback-only for local work. Use `SERVER_ADDRESS=127.0.0.1` or `localhost` consistently with your browser and network setup.

4. Put only the API URL in frontend environment variables, for example `VITE_API_BASE_URL=http://localhost:8080` if the existing project uses Vite. The React origin must match scheme, hostname and port in `CORS_ALLOWED_ORIGINS`; omit paths and trailing slashes. Requests use explicit bearer auth and `credentials: "omit"`. The browser may send `Authorization`, `Content-Type`, `Idempotency-Key` and `X-Layla-Step-Up`; `Retry-After` is exposed. Keep webhook signature keys and headings out of React.

`start-local.ps1` is an equivalent Windows entry point after setting the dedicated loopback JDBC URL and process credentials. Speech is disabled by default. To test with an approved provider, configure `SPEECH_ENABLED`, `SPEECH_OPENAI_API_KEY`, and the optional model/voice settings. Retention also defaults off. Enable it only after reviewing the retention windows and rollback plan.

## Sandbox verification

- Import [the collection](LaylaTrip.postman_collection.json) and [the environment](Local.postman_environment.json). Store runtime values as local/current values. Select the environment, log in, and use the captured bearer/refresh token pair. Never export a populated environment. For admin Step-up enable the request header when the IdP is configured.
- Run the automated suite with `powershell -ExecutionPolicy Bypass -File .\run-integration-tests.ps1 -PostgresBin <path-to-PostgreSQL-18-bin>`. The runner uses a dedicated cluster and supplier mocks. Never configure the development DB as its target.
- For manual end-to-end OTP, ask the backend team for an approved sandbox mail transport with a test inbox. Set `EMAIL_MODE=smtp` and `SMTP_SEND_APPROVED=true` only for that transport and approved destinations. Fresh accounts remain pending when code delivery is unavailable. Use the automated suite to verify OTP behavior with synthetic values.
- For supplier tests, use account-approved Duffel/LiteAPI sandbox credentials exclusively. Enable `BOOKING_SANDBOX_ENABLED` only for authorized sandbox booking checks. Keep `PAYMENT_SANDBOX_ENABLED` separately controlled. Use synthetic travelers and runtime offer references. Confirm which sandbox environment you are pointing at before any checkout or cancellation.
- For UI development without supplier credentials, exercise error/empty states and use the supplied synthetic JSON for local component mocks. Never promote those mocks to customer-facing results.
