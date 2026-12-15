package com.mentorship.notification_service.sender;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.mentorship.notification_service.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class SmsSender {

    private static final Logger log = LoggerFactory.getLogger(SmsSender.class);

    private final RestClient restClient;

    public SmsSender(RestClient.Builder builder,
                     @Value("${notification.sms.gateway-url}") String gatewayUrl,
                     @Value("${notification.sms.api-key}") String apiKey) {
        this.restClient = builder
                .baseUrl(gatewayUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .build();
    }

    @Async("notificationExecutor")
    public CompletableFuture<Boolean> send(CustomerInfo customer, NotificationTemplate template) {
        try {
            restClient.post()
                    .body(Map.of("to", customer.phoneNumber(), "text", "Dear " + customer.name() + ",\n\n" + template.getBody()))
                    .retrieve()
                    .toBodilessEntity();
            log.info("SMS sent: customer={} ", customer.userId());
            return CompletableFuture.completedFuture(true);
        } catch (Exception e) {
            log.error("SMS failed: customer={} ", customer.userId(), e);
            return CompletableFuture.completedFuture(false);
        }
    }
}
