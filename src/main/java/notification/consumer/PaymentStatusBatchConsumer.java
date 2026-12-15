package com.mentorship.notification_service.consumer;

import com.mentorship.notification_service.model.NotificationEvent;
import com.mentorship.notification_service.model.PaymentStatusEvent;
import com.mentorship.notification_service.repository.PaymentStatusRepository;
import com.mentorship.notification_service.service.NotificationBatchService;
import com.mentorship.notification_service.service.PaymentStatusBatchService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Component
public class PaymentStatusBatchConsumer {

    private final PaymentStatusBatchService batchStatusService;

    public PaymentStatusBatchConsumer(PaymentStatusBatchService batchStatusService) {
        this.batchStatusService = batchStatusService;
    }

    @RabbitListener(
            queues = "${app.rabbitmq.payment-status-queue}",
            containerFactory = "batchRabbitListenerContainerFactory"
    )
    public void consume(List<PaymentStatusEvent> events) {
        batchStatusService.processBatch(events);
    }
}
