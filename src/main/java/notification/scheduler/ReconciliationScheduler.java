
package com.mentorship.notification_service.scheduler;

import com.mentorship.notification_service.service.ReconciliationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReconciliationScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(ReconciliationScheduler.class);

    private final ReconciliationService reconciliationService;

    public ReconciliationScheduler(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @Scheduled(fixedDelayString = "${app.reconciliation.delay:30000}")
    public void reconcile() {
        log.info("Starting payment reconciliation");

        reconciliationService.reconcile();

        log.info("Payment reconciliation completed");
    }
}
