package com.mentorship.notification_service.model;

public record CustomerInfo(
        String userId,
        String name,
        String email,
        String phoneNumber
) {}