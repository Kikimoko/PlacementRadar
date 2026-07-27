package com.placementradar.service;

import com.placementradar.model.EmailRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Placeholder notification layer -- swap the log lines for actual SMTP / FCM
 * calls once you wire up credentials. Kept separate from CalendarSyncService
 * so each channel can fail independently without blocking the others.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public void notifyDeadlineApproaching(EmailRecord record) {
        log.info("[notify] Deadline approaching for {}: {}", record.getCompanyName(), record.getApplicationDeadline());
        // TODO: send via SMTP / Firebase Cloud Messaging
    }

    public void notifyDecision(EmailRecord record) {
        log.info("[notify] Decision update for {}: {}", record.getCompanyName(), record.getStage());
        // TODO: send via SMTP / Firebase Cloud Messaging
    }

    public void notifyConflict(EmailRecord record) {
        if (record.getConflictWarnings().isEmpty()) return;
        log.warn("[notify] Conflicts detected for {}: {}", record.getCompanyName(), record.getConflictWarnings());
        // TODO: send via SMTP / Firebase Cloud Messaging
    }
}
