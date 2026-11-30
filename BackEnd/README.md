# LaylaTrip Backend

Java 25, Spring Boot 4, Gradle, PostgreSQL 18 and Flyway.

- [Local startup, database and frontend integration](frontend-handover/README.md)
- [Current implementation and historical progress](LAYLATRIP-PROGRESS.md)
- [Final backend verification](LAYLATRIP-FINAL-BACKEND-REPORT.md)
- [Production release gates](LAYLATRIP-PRODUCTION-CHECKLIST.md)

## Frontend developer setup

Clone this private backend repository after accepting the GitHub invitation. Install Java 25 and PostgreSQL 18, then follow [the local setup guide](frontend-handover/SETUP.md) to create a dedicated database and configure the process environment from [the template](frontend-handover/backend.env.example).

Start the backend with `start-local.ps1` on Windows or `sh ./gradlew bootRun` under the `dev` profile. The local API listens on port 8080. Set the existing React app's API base URL to `http://localhost:8080` and add its exact origin to `CORS_ALLOWED_ORIGINS`. Check `/actuator/health/readiness` before opening `/swagger-ui.html`. Import the Postman collection and empty environment from [frontend-handover](frontend-handover/README.md). Keep provider credentials in the backend process only.

Use a dedicated local integration database. Set process-only configuration and run `start-local.ps1` on Windows or use the Gradle wrapper with the `dev` profile. Run `run-integration-tests.ps1 -PostgresBin <PostgreSQL 18 bin>` against its automatically isolated database. Any actual supplier call requires verified sandbox configuration.
