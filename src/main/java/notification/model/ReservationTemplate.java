package com.mentorship.notification_service.model;

public enum ReservationTemplate implements NotificationTemplate {

    RESERVATION_NOTIFICATIOM(
            "Flight Reservation",
            "Thank you for choosing us, your flight number is . You will receive a confirmation message once payment is completed.\n\nRegards,\nMentorship Team");

    private final String subject;
    private final String body;

    ReservationTemplate(String subject, String body) {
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
