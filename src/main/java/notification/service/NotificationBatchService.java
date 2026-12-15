package com.mentorship.notification_service.service;

import com.mentorship.notification_service.model.*;
import com.mentorship.notification_service.service.CustomerService;
import com.mentorship.notification_service.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class NotificationBatchService {

    private final NotificationRepository notificationRepository;
    private final CustomerService customerService;
    private final NotificationDeliveryService deliveryService;

    public NotificationBatchService(NotificationRepository notificationRepository,
                                    CustomerService customerService,
                                    NotificationDeliveryService deliveryService)
    {
        this.notificationRepository = notificationRepository;
        this.customerService = customerService;
        this.deliveryService = deliveryService;
    }

    @Transactional
    public void processBatch(List<NotificationEvent> events, NotificationTemplate template) {
        if (events == null || events.isEmpty()) {
            return;
        }

        // 1. Persist the incoming events.
        notificationRepository.saveBatch(events);

        // 2. Collect distinct customer IDs.
        Set<String> userIds = events.stream()
                .map(NotificationEvent::getUserId)
                .collect(Collectors.toSet());

        // 3. Fetch all customers in one query.
        Map<String, CustomerInfo> customers = customerService.getCustomerInfo(userIds);

        // 4. Prepare delivery for each event.
        for (NotificationEvent event : events) {
            CustomerInfo customer = customers.get(event.getUserId());

            if (customer == null) {
                // Record or handle missing customer information.
                continue;
            }


            deliveryService.sendSMSAndEmail(customer,template);
        }
    }
}