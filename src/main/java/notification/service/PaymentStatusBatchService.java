package com.mentorship.notification_service.service;

import com.mentorship.notification_service.model.PaymentStatusEvent;
import com.mentorship.notification_service.repository.PaymentStatusRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PaymentStatusBatchService {

    private final PaymentStatusRepository paymentStatusRepository;

    public PaymentStatusBatchService(PaymentStatusRepository paymentStatusRepository) {
        this.paymentStatusRepository = paymentStatusRepository;
    }

    @Transactional
    public void processBatch(List<PaymentStatusEvent> events) {
        if (events == null || events.isEmpty()) {
            return;
        }

        paymentStatusRepository.saveBatch(events);
    }

    @Transactional
    public void updateBatch(List<String> transactionId) {
        if (transactionId == null || transactionId.isEmpty()) {
            return;
        }

        paymentStatusRepository.updateBatch(transactionId);
    }
}
