package com.placementradar.model.enums;

public enum ApplicationStage {
    DETECTED,           // email seen, not yet triaged
    ELIGIBLE,
    NOT_ELIGIBLE,
    NEEDS_REVIEW,       // low-confidence extraction, waiting on user confirmation
    OA_SCHEDULED,
    SHORTLISTED,
    REJECTED,
    OFFER
}
