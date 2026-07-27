package com.placementradar.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.placementradar.model.ExtractedField;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ExtractionService {

    private static final String SYSTEM_PROMPT = """
        You extract structured fields from a campus placement email. For EACH field you
        find, output an object with: fieldName, value, confidence (0.0-1.0, your own
        certainty that the value is correct and unambiguous), and reasoning (one short
        sentence on why, especially useful when confidence is not high).

        Fields to look for: companyName, cgpaCutoff, eligibleBranches, backlogRule,
        oaDateTime (ISO-8601 if possible), applicationDeadline (ISO-8601 if possible),
        interviewDateTime, decisionStatus (one of: shortlisted, not_shortlisted, rejected,
        pending, unclear), exclusivityClause (text describing any "if selected here you
        cannot apply elsewhere" rule, or null).

        If a date is relative or ambiguous ("next Monday", "within 48 hours"), still
        extract it but give it a LOW confidence score and explain the ambiguity in
        reasoning -- do not silently guess a specific date with high confidence.

        Respond ONLY with JSON: {"fields": [ {fieldName, value, confidence, reasoning}, ... ]}
        No markdown, no text outside the JSON.
        """;

    private final OllamaClient ollamaClient;
    private final ObjectMapper mapper = new ObjectMapper();

    public ExtractionService(OllamaClient ollamaClient) {
        this.ollamaClient = ollamaClient;
    }

    public List<ExtractedField> extract(String subject, String body) {
        String userPrompt = "Subject: " + subject + "\n\nBody:\n" + body;
        String json = ollamaClient.completeAsJson(SYSTEM_PROMPT, userPrompt);

        List<ExtractedField> fields = new ArrayList<>();
        try {
            JsonNode root = mapper.readTree(json);
            for (JsonNode f : root.path("fields")) {
                ExtractedField field = new ExtractedField();
                field.setFieldName(f.path("fieldName").asText());
                field.setValue(f.path("value").asText());
                field.setConfidence(f.path("confidence").asDouble(0.0));
                field.setReasoning(f.path("reasoning").asText(""));
                field.setUserConfirmed(false);
                fields.add(field);
            }
        } catch (Exception e) {
            // If parsing fails entirely, return no fields rather than fabricate data --
            // the email will be routed to NEEDS_REVIEW by the caller.
        }
        return fields;
    }
}
