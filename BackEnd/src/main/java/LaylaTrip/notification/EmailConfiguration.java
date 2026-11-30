package LaylaTrip.notification;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.util.Properties;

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
}
