package com.mentorship.notification_service.service;

import com.mentorship.notification_service.model.CustomerInfo;
import com.mentorship.notification_service.model.PaymentTemplate;
import com.mentorship.notification_service.service.CustomerService;
import com.mentorship.notification_service.repository.ReconciliationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ReconciliationService {
    private final ReconciliationRepository reconciliationRepository;
    private final NotificationDeliveryService notificationDeliveryService;
    private final CustomerService customerService;
    private final PaymentStatusBatchService paymentStatusBatchService;

    public ReconciliationService(ReconciliationRepository reconciliationRepository,
                                 NotificationDeliveryService notificationDeliveryService,
                                 CustomerService customerService,
                                 PaymentStatusBatchService paymentStatusBatchService){

        this.reconciliationRepository = reconciliationRepository;
        this.notificationDeliveryService = notificationDeliveryService;
        this.customerService = customerService;
        this.paymentStatusBatchService = paymentStatusBatchService;
    }


    public void reconcile(){
        List<String> transactionIds = reconciliationRepository.findSuccessfulTransactionIds();
        Map<String, CustomerInfo> customers = customerService.getCustomerInfo(transactionIds);

        for (var entry : customers.entrySet()) {
            notificationDeliveryService.sendSMSAndEmail(entry.getValue(), PaymentTemplate.PAYMENT_NOTIFICATIOM);
        }
        paymentStatusBatchService.updateBatch(transactionIds);


    }
}
