package com.mentorship.notification_service.sender;

import java.util.concurrent.CompletableFuture;

import com.mentorship.notification_service.model.CustomerInfo;
import com.mentorship.notification_service.model.NotificationTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class EmailSender {

    private static final Logger log = LoggerFactory.getLogger(EmailSender.class);

    private final JavaMailSender mailSender;
    private final String from;

    public EmailSender(JavaMailSender mailSender,
                       @Value("${notification.email.from}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Async("notificationExecutor")
    public CompletableFuture<Boolean> send(CustomerInfo customer, NotificationTemplate template) {
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(from);
            mail.setTo(customer.email());
            mail.setSubject(template.getSubject());
            mail.setText("Dear " + customer.name() + ",\n\n" + template.getBody());
            mailSender.send(mail);
            log.info("Email sent: customer={}", customer.userId());
            return CompletableFuture.completedFuture(true);
        } catch (Exception e) {
            log.error("Email failed: customer={}", customer.userId(),  e);
            return CompletableFuture.completedFuture(false);
        }
    }
}
