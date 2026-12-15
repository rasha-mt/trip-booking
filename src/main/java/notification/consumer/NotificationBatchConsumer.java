
package com.mentorship.notification_service.consumer;

import com.mentorship.notification_service.model.NotificationEvent;
import com.mentorship.notification_service.model.NotificationTemplate;
import com.mentorship.notification_service.model.ReservationTemplate;
import com.mentorship.notification_service.service.NotificationBatchService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class NotificationBatchConsumer {

    private final NotificationBatchService batchService;

    public NotificationBatchConsumer(NotificationBatchService batchService) {
        this.batchService = batchService;
    }

    @RabbitListener(
            queues = "${app.rabbitmq.notification-queue}",
            containerFactory = "batchRabbitListenerContainerFactory"
    )
    public void consume(List<NotificationEvent> events) {
        batchService.processBatch(events, ReservationTemplate.RESERVATION_NOTIFICATIOM);
    }
}
