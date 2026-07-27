package com.placementradar.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A single structured field pulled out of an email by the LLM (e.g. "oaDate", "cgpaCutoff"),
 * along with a 0-1 confidence score and, if the score is low, the reasoning trace so the
 * user can see why the model was unsure.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExtractedField {

    private String fieldName;
    private String value;
    private double confidence;
    private String reasoning;      // short LLM-provided justification, shown in explainable eligibility view
    private boolean userConfirmed; // true once a human has approved a low-confidence field

    public boolean needsReview(double threshold) {
        return confidence < threshold && !userConfirmed;
    }
}
