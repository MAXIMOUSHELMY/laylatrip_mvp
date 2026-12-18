package LaylaTrip.notification;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.util.Properties;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;

@Configuration
@EnableScheduling
class EmailConfiguration {
    @Bean
    @Profile("dev & !test")
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.email.mode", havingValue="discard")
    EmailService developmentEmail() {
        return (recipient, subject, html, id) -> {};
    }

    @Bean
    @Profile("!test")
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.email.mode", havingValue="smtp")
    EmailService smtp(@Value("${app.email.approved:false}") boolean approved,
            @Value("${app.email.host:}") String host, @Value("${app.email.port:587}") int port,
            @Value("${app.email.username:}") String username, @Value("${app.email.password:}") String password,
            @Value("${app.email.from:}") String from) {
        if (!approved || host.isBlank() || username.isBlank() || password.isBlank() || from.isBlank()) {
            throw new IllegalStateException("SMTP delivery requires explicit operator approval and configuration");
        }
        var settings = new Properties();
        settings.setProperty("mail.smtp.host", host);
        settings.setProperty("mail.smtp.port", Integer.toString(port));
        settings.setProperty("mail.smtp.auth", "true");
        settings.setProperty("mail.smtp.starttls.enable", "true");
        settings.setProperty("mail.smtp.starttls.required", "true");
        settings.setProperty("mail.smtp.ssl.checkserveridentity", "true");
        for (String timeout : new String[]{"connectiontimeout", "timeout", "writetimeout"}) {
            settings.setProperty("mail.smtp." + timeout, "5000");
        }
        Session session = Session.getInstance(settings);
        return (recipient, subject, html, id) -> {
            var message = new MimeMessage(session) {
                @Override protected void updateMessageID() throws MessagingException {
                    setHeader("Message-ID", "<" + id + "@notifications.laylatrip.invalid>");
                }
            };
            message.setFrom(new InternetAddress(from, true));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(recipient, true));
            message.setSubject(subject, "UTF-8");
            message.setContent(html, "text/html; charset=UTF-8");
            Transport.send(message, username, password);
        };
    }

    @Bean
    @Profile("!test")
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.email.mode", havingValue="resend")
    EmailService resend(@Value("${app.email.approved:false}") boolean approved,
            @Value("${app.email.resend-key:}") String apiKey,
            @Value("${app.email.password:}") String fallbackKey,
            @Value("${app.email.from:}") String from) {
        String key = apiKey.isBlank() ? fallbackKey : apiKey;
        if (!approved || key.isBlank() || from.isBlank()) {
            throw new IllegalStateException("Resend delivery requires explicit operator approval and configuration");
        }
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        return (recipient, subject, html, id) -> {
            String body = "{\"from\":" + json(from) + ",\"to\":[" + json(recipient)
                + "],\"subject\":" + json(subject) + ",\"html\":" + json(html) + "}";
            var request = HttpRequest.newBuilder(URI.create("https://api.resend.com/emails"))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + key)
                .header("Content-Type", "application/json")
                .header("Idempotency-Key", id.toString())
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Resend delivery failed with status " + response.statusCode() + ": " + response.body().substring(0, Math.min(300, response.body().length())));
            }
        };
    }

    @Bean
    @Profile("!test")
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="app.email.mode", havingValue="brevo")
    EmailService brevo(@Value("${app.email.approved:false}") boolean approved,
            @Value("${app.email.brevo-key:}") String apiKey,
            @Value("${app.email.password:}") String fallbackKey,
            @Value("${app.email.from:}") String from) {
        String key = apiKey.isBlank() ? fallbackKey : apiKey;
        if (!approved || key.isBlank() || from.isBlank()) {
            throw new IllegalStateException("Brevo delivery requires explicit operator approval and configuration");
        }
        String senderEmail = from.replaceAll(".*<([^>]+)>.*", "$1").trim();
        String senderName = from.contains("<") ? from.substring(0, from.indexOf('<')).trim() : "LaylaTrip";
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        return (recipient, subject, html, id) -> {
            String body = "{\"sender\":{\"name\":" + json(senderName) + ",\"email\":" + json(senderEmail)
                + "},\"to\":[{\"email\":" + json(recipient) + "}],\"subject\":" + json(subject)
                + ",\"htmlContent\":" + json(html) + "}";
            var request = HttpRequest.newBuilder(URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(Duration.ofSeconds(10))
                .header("api-key", key)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("Brevo delivery failed with status " + response.statusCode() + ": " + response.body().substring(0, Math.min(300, response.body().length())));
            }
        };
    }

    private static String json(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> { if (c < 0x20) out.append(String.format("\\u%04x", (int) c)); else out.append(c); }
            }
        }
        return out.append('"').toString();
    }
}
