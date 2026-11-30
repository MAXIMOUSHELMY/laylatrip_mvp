package LaylaTrip.notification;

public interface EmailService {
    void send(String recipient, String subject, String html, String messageId) throws Exception;
}
