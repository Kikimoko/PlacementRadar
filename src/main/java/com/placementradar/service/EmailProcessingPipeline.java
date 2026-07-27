package com.placementradar.service;

import com.placementradar.model.EmailRecord;
import com.placementradar.model.ExtractedField;
import com.placementradar.model.UserProfile;
import com.placementradar.model.enums.ApplicationStage;
import com.placementradar.repository.EmailRecordRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Single entry point that runs one raw email through every pipeline stage.
 * This class exists so the flow is readable in one place, mirroring the
 * architecture diagram: classify -> extract (confidence-scored) -> eligibility
 * (explainable) -> conflict detection -> store -> calendar/notify.
 */
@Service
public class EmailProcessingPipeline {

    private final ClassificationService classificationService;
    private final ExtractionService extractionService;
    private final EligibilityService eligibilityService;
    private final ConflictDetectionService conflictDetectionService;
    private final NotificationService notificationService;
    private final EmailRecordRepository repository;
    private final double confidenceThreshold;

    public EmailProcessingPipeline(
            ClassificationService classificationService,
            ExtractionService extractionService,
            EligibilityService eligibilityService,
            ConflictDetectionService conflictDetectionService,
            NotificationService notificationService,
            EmailRecordRepository repository,
            @Value("${placementradar.llm.confidence-threshold}") double confidenceThreshold) {
        this.classificationService = classificationService;
        this.extractionService = extractionService;
        this.eligibilityService = eligibilityService;
        this.conflictDetectionService = conflictDetectionService;
        this.notificationService = notificationService;
        this.repository = repository;
        this.confidenceThreshold = confidenceThreshold;
    }

    /**
     * @return the saved record, or null if the email was classified as not placement-related
     */
    public EmailRecord process(String userId, String gmailMessageId, String subject, String body) {
        var classification = classificationService.classify(subject, body);
        if (!classification.isPlacementRelated()) {
            return null; // filtered out -- never stored, never shown to the user
        }

        EmailRecord record = new EmailRecord();
        record.setUserId(userId);
        record.setGmailMessageId(gmailMessageId);
        record.setReceivedAt(Instant.now());

        List<ExtractedField> fields = extractionService.extract(subject, body);
        record.setExtractedFields(fields);

        fields.stream()
                .filter(f -> "companyName".equalsIgnoreCase(f.getFieldName()))
                .findFirst()
                .ifPresent(f -> record.setCompanyName(f.getValue()));

        boolean anyNeedsReview = fields.stream().anyMatch(f -> f.needsReview(confidenceThreshold));
        if (anyNeedsReview) {
            record.setStage(ApplicationStage.NEEDS_REVIEW);
            record.getAuditLog().add(new EmailRecord.AuditEntry(
                    "FLAGGED_FOR_REVIEW", "One or more fields below confidence threshold " + confidenceThreshold));
            record.setProcessedAt(Instant.now());
            return repository.save(record);
            // Eligibility and conflict checks resume once the user confirms the flagged
            // fields -- see confirmField() below, called from the review endpoint.
        }

        finishProcessing(record, fields);
        return repository.save(record);
    }

    /** Called after a user confirms a low-confidence field from the review UI. */
    public EmailRecord confirmFieldAndContinue(EmailRecord record) {
        boolean stillNeedsReview = record.getExtractedFields().stream()
                .anyMatch(f -> f.needsReview(confidenceThreshold));
        if (!stillNeedsReview) {
            finishProcessing(record, record.getExtractedFields());
        }
        return repository.save(record);
    }

    private void finishProcessing(EmailRecord record, List<ExtractedField> fields) {
        UserProfile profile = loadProfileStub(record.getUserId());

        var eligibility = eligibilityService.evaluate(fields, profile);
        record.setEligibilityResult(eligibility);
        record.setStage(eligibility.isOverallEligible() ? ApplicationStage.ELIGIBLE : ApplicationStage.NOT_ELIGIBLE);

        var conflicts = conflictDetectionService.detectConflicts(record);
        record.setConflictWarnings(conflicts);
        if (!conflicts.isEmpty()) {
            notificationService.notifyConflict(record);
        }

        record.setProcessedAt(Instant.now());
        record.getAuditLog().add(new EmailRecord.AuditEntry(
                "STAGE_CHANGED", "Set to " + record.getStage() + " after eligibility + conflict checks"));
    }

    // Placeholder -- replace with an actual UserProfileRepository lookup wired through
    // this class's constructor once auth is fully in place.
    private UserProfile loadProfileStub(String userId) {
        UserProfile profile = new UserProfile();
        profile.setId(userId);
        profile.setCgpa(7.5);
        profile.setBranch("Computer Science");
        profile.setActiveBacklogs(0);
        return profile;
    }
}
