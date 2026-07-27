package com.placementradar.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EligibilityResult {

    private boolean overallEligible;
    private List<CriterionCheck> criteria;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CriterionCheck {
        private String criterionName;   // e.g. "CGPA cutoff"
        private boolean passed;
        private String reason;          // e.g. "Your CGPA is 8.1, required is >= 7.0"
        private String sourceQuote;     // short excerpt from the email that stated this criterion
    }
}
