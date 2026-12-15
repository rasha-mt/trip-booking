package com.mentorship.notification_service.service;

import java.util.concurrent.CompletableFuture;

import com.mentorship.notification_service.model.Notification;
import com.mentorship.notification_service.model.NotificationTemplate;
import org.springframework.stereotype.Service;

import com.mentorship.notification_service.model.CustomerInfo;

import com.mentorship.notification_service.model.NotificationEvent;
import com.mentorship.notification_service.sender.EmailSender;
import com.mentorship.notification_service.sender.SmsSender;

@Service
public class NotificationDeliveryService {

    private final EmailSender emailSender;
    private final SmsSender smsSender;

    public NotificationDeliveryService(EmailSender emailSender, SmsSender smsSender) {
        this.emailSender = emailSender;
        this.smsSender = smsSender;
    }


    public void sendSMSAndEmail(CustomerInfo customer, NotificationTemplate template) {
        CompletableFuture<Boolean> email = emailSender.send(customer,template);
        CompletableFuture<Boolean> sms = smsSender.send(customer,template);

    }
}