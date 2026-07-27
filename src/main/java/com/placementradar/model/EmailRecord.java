package com.placementradar.model;

import com.placementradar.model.enums.ApplicationStage;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "email_records")
@Getter
@Setter
@NoArgsConstructor
public class EmailRecord {

    @Id
    private String id;

    private String userId;             // owning user (hashed identifier, see HashingService)
    private String gmailMessageId;     // Gmail's message id, for idempotent re-polling
    private String companyName;

    private List<ExtractedField> extractedFields = new ArrayList<>();
    private EligibilityResult eligibilityResult;

    private List<String> conflictWarnings = new ArrayList<>(); // e.g. "OA clashes with CompanyX on 12 Aug"

    private ApplicationStage stage = ApplicationStage.DETECTED;

    private Instant oaDateTime;
    private Instant applicationDeadline;
    private String calendarEventId;    // set once synced to Google Calendar, used for undo

    private Instant receivedAt;
    private Instant processedAt;

    private List<AuditEntry> auditLog = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    public static class AuditEntry {
        private Instant timestamp;
        private String action;         // e.g. "CALENDAR_EVENT_CREATED", "STAGE_CHANGED"
        private String details;
        private boolean reverted;

        public AuditEntry(String action, String details) {
            this.timestamp = Instant.now();
            this.action = action;
            this.details = details;
        }
    }
}
