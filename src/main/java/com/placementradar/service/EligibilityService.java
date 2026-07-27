package com.placementradar.service;

import com.placementradar.model.EligibilityResult;
import com.placementradar.model.EligibilityResult.CriterionCheck;
import com.placementradar.model.ExtractedField;
import com.placementradar.model.UserProfile;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class EligibilityService {

    /**
     * Compares extracted criteria against the user's profile and returns a
     * per-criterion breakdown -- so a "not eligible" verdict is verifiable,
     * not a black box.
     */
    public EligibilityResult evaluate(List<ExtractedField> fields, UserProfile profile) {
        List<CriterionCheck> checks = new ArrayList<>();

        findField(fields, "cgpaCutoff").ifPresent(f -> {
            try {
                double cutoff = Double.parseDouble(f.getValue().replaceAll("[^0-9.]", ""));
                boolean passed = profile.getCgpa() >= cutoff;
                checks.add(new CriterionCheck(
                        "CGPA cutoff",
                        passed,
                        "Your CGPA is " + profile.getCgpa() + ", required is >= " + cutoff,
                        f.getReasoning()
                ));
            } catch (NumberFormatException ignored) {
                checks.add(new CriterionCheck("CGPA cutoff", false,
                        "Could not parse a numeric cutoff from: " + f.getValue(), f.getReasoning()));
            }
        });

        findField(fields, "eligibleBranches").ifPresent(f -> {
            boolean passed = f.getValue().toLowerCase().contains(profile.getBranch().toLowerCase());
            checks.add(new CriterionCheck(
                    "Branch eligibility",
                    passed,
                    passed ? "Your branch (" + profile.getBranch() + ") is listed"
                           : "Your branch (" + profile.getBranch() + ") was not found in: " + f.getValue(),
                    f.getReasoning()
            ));
        });

        findField(fields, "backlogRule").ifPresent(f -> {
            boolean noBacklogsAllowed = f.getValue().toLowerCase().contains("no active backlog")
                    || f.getValue().toLowerCase().contains("zero backlog");
            boolean passed = !noBacklogsAllowed || profile.getActiveBacklogs() == 0;
            checks.add(new CriterionCheck(
                    "Backlog requirement",
                    passed,
                    "You have " + profile.getActiveBacklogs() + " active backlog(s); rule states: " + f.getValue(),
                    f.getReasoning()
            ));
        });

        boolean overall = checks.stream().allMatch(CriterionCheck::isPassed) && !checks.isEmpty();
        return new EligibilityResult(overall, checks);
    }

    private Optional<ExtractedField> findField(List<ExtractedField> fields, String name) {
        return fields.stream().filter(f -> name.equalsIgnoreCase(f.getFieldName())).findFirst();
    }
}
