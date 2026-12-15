package com.mentorship.notification_service.model;

public enum PaymentTemplate implements NotificationTemplate{

    PAYMENT_NOTIFICATIOM(
            "Flight Reservation Confirmation",
            "Your Payment has been confirmed for your flight number is .\n\nRegards,\nMentorship Team");

    private final String subject;
    private final String body;

    PaymentTemplate(String subject, String body) {
        this.subject = subject;
        this.body = body;
    }

    @Override
    public String getSubject() {
        return subject;
    }

    @Override
    public String getBody() {
        return body;
    }
}
