package com.laylatrip.notification;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
@Service public class MailSupport {
 private final ObjectProvider<JavaMailSender> sender; private final String from;
 public MailSupport(ObjectProvider<JavaMailSender> sender,@Value("${LAYLA_MAIL_FROM:}") String from){this.sender=sender;this.from=from;}
 public boolean ready(){return !from.isBlank()&&sender.getIfAvailable()!=null;}
 public void send(String to,String subject,String text){if(!ready())throw new IllegalStateException("Email service is not configured");var m=new SimpleMailMessage();m.setFrom(from);m.setTo(to);m.setSubject(subject);m.setText(text);sender.getObject().send(m);}
}
