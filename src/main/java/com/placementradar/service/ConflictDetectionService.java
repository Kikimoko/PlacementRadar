package com.placementradar.service;

import com.placementradar.model.EmailRecord;
import com.placementradar.model.enums.ApplicationStage;
import com.placementradar.repository.EmailRecordRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class ConflictDetectionService {

    private static final Duration OA_CLASH_WINDOW = Duration.ofHours(2);

    private final EmailRecordRepository repository;

    public ConflictDetectionService(EmailRecordRepository repository) {
        this.repository = repository;
    }

    /**
     * Checks the incoming record against the user's existing applications for:
     *  - OA time clashes (two OAs within OA_CLASH_WINDOW of each other)
     *  - Exclusivity violations (an earlier company's mail said "if selected you may not
     *    apply elsewhere" and the user already has an active application with that flag)
     *  - Deadline collisions on the same day, so nothing gets missed in the rush
     */
    public List<String> detectConflicts(EmailRecord incoming) {
        List<String> warnings = new ArrayList<>();
        List<EmailRecord> existing = repository.findByUserId(incoming.getUserId());

        for (EmailRecord other : existing) {
            if (other.getId() != null && other.getId().equals(incoming.getId())) continue;

            if (incoming.getOaDateTime() != null && other.getOaDateTime() != null) {
                Duration gap = Duration.between(incoming.getOaDateTime(), other.getOaDateTime()).abs();
                if (gap.compareTo(OA_CLASH_WINDOW) < 0) {
                    warnings.add("OA time clashes with " + other.getCompanyName()
                            + " (within " + OA_CLASH_WINDOW.toHours() + "h)");
                }
            }

            if (incoming.getApplicationDeadline() != null && other.getApplicationDeadline() != null
                    && sameDay(incoming.getApplicationDeadline(), other.getApplicationDeadline())) {
                warnings.add("Deadline falls on the same day as " + other.getCompanyName());
            }

            boolean otherHasExclusivity = other.getConflictWarnings().stream()
                    .anyMatch(w -> w.toLowerCase().contains("exclusivity"));
            boolean otherIsActive = other.getStage() == ApplicationStage.SHORTLISTED
                    || other.getStage() == ApplicationStage.OA_SCHEDULED
                    || other.getStage() == ApplicationStage.OFFER;
            if (otherHasExclusivity && otherIsActive) {
                warnings.add("Possible exclusivity conflict: you have an active application with "
                        + other.getCompanyName() + " which may bar applying elsewhere");
            }
        }
        return warnings;
    }

    private boolean sameDay(Instant a, Instant b) {
        return a.truncatedTo(java.time.temporal.ChronoUnit.DAYS)
                .equals(b.truncatedTo(java.time.temporal.ChronoUnit.DAYS));
    }
}
