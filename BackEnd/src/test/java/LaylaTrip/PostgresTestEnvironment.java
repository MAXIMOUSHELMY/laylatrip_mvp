package LaylaTrip;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Base64;
import java.util.concurrent.Executors;

class PostgresTestEnvironment {
    private static final String URL = "jdbc:postgresql://127.0.0.1:55483/laylatrip_test";
    private static final String USER = "laylatrip_test";
    static final String JWT_KEY = randomKey();
    static HttpServer stub;
    private static java.util.concurrent.ExecutorService workers;

    @DynamicPropertySource
    static void isolatedProperties(DynamicPropertyRegistry properties) throws SQLException, IOException {
        try (var connection = DriverManager.getConnection(URL, USER, "");
             var statement = connection.createStatement();
             var result = statement.executeQuery("""
                     SELECT current_setting('cluster_name'), current_setting('server_version_num')::int
                     """)) {
            if (!result.next() || !"laylatrip_automated_test".equals(result.getString(1))
                    || result.getInt(2) / 10000 != 18) {
                throw new IllegalStateException("Expected the isolated LaylaTrip PostgreSQL 18 test cluster");
            }
        }
        stub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        workers = Executors.newVirtualThreadPerTaskExecutor();
        stub.setExecutor(workers);
        stub.start();
        String localProvider = "http://127.0.0.1:" + stub.getAddress().getPort();
        properties.add("spring.datasource.url", () -> URL);
        properties.add("spring.datasource.username", () -> USER);
        properties.add("spring.datasource.hikari.schema", () -> "public");
        properties.add("spring.datasource.password", () -> "");
        properties.add("spring.flyway.url", () -> URL);
        properties.add("spring.flyway.user", () -> USER);
        properties.add("spring.flyway.password", () -> "");
        properties.add("spring.flyway.clean-disabled", () -> true);
        properties.add("spring.flyway.enabled", () -> true);
        properties.add("logging.level.root", () -> "INFO");
        properties.add("logging.level.org.springframework", () -> "INFO");
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        properties.add("app.jwt.secret", () -> JWT_KEY);
        String otpKey = randomKey();
        String outboxKey = randomKey();
        properties.add("app.otp.hmac-key", () -> otpKey);
        properties.add("app.email.outbox-key", () -> outboxKey);
        properties.add("app.email.poll-ms", () -> 3600000);
        properties.add("app.email.business-poll-ms", () -> 3600000);
        properties.add("app.admin.invitation-url", () -> "https://example.test/staff");
        properties.add("app.checkout.poll-ms", () -> 3600000);
        properties.add("app.checkout.resume-url", () -> "https://example.test/resume");
        properties.add("app.checkout.reminder-minutes", () -> "1");
        String snapshotKey = randomKey();
        properties.add("app.booking.snapshot-key", () -> snapshotKey);
        properties.add("app.booking.snapshot-key-id", () -> "test");
        properties.add("app.booking.sandbox-enabled", () -> true);
        String rateKey=randomKey();
        properties.add("app.security.cors-origins",()->"https://frontend.example.test");
        properties.add("app.security.shared-rate-limit",()->true);
        properties.add("app.security.rate-key",()->rateKey);
        String confirmationKey=randomKey();
        properties.add("app.ai.confirmation-key",()->confirmationKey);
        properties.add("app.ai.daily-usd",()->"5");
        properties.add("app.ai.account-daily-usd",()->"0.1");
        properties.add("app.ai.input-usd-per-million",()->"1");
        properties.add("app.ai.output-usd-per-million",()->"1");
        properties.add("app.payment.webhook-key", () -> WEBHOOK_KEY);
        properties.add("app.passport.active-key", () -> "new");
        properties.add("app.passport.keyring", () -> "old:" + PASSPORT_OLD + ",new:" + PASSPORT_NEW);
        properties.add("app.booking.timeout-ms", () -> 1500);
        properties.add("app.duffel.base-url", () -> localProvider);
        properties.add("app.duffel.token", () -> "duffel_test_" + randomKey());
        properties.add("app.liteapi.base-url", () -> localProvider);
        properties.add("app.liteapi.booking-base-url", () -> localProvider);
        properties.add("app.liteapi.api-key", () -> "sand_" + randomKey());
        properties.add("app.liteapi.prebook-read-timeout-ms", () -> 1200);
    }

    @AfterAll
    static void stopStub() {
        if (stub != null) {
            stub.stop(0);
            workers.shutdownNow();
        }
    }

    static void send(com.sun.net.httpserver.HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        try (exchange) {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
        }
    }

    static final String WEBHOOK_KEY = randomKey();
    static final String PASSPORT_OLD = randomKey();
    static final String PASSPORT_NEW = randomKey();

    private static String randomKey() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
}
