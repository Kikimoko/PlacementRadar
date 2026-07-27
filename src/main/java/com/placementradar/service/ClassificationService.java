package com.placementradar.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

@Service
public class ClassificationService {

    private static final String SYSTEM_PROMPT = """
        You are a classifier for a student's inbox. Given an email's subject and body,
        decide whether it is genuinely related to campus placements or internships
        (e.g. eligibility announcements, online assessment / OA invites, interview
        schedules, shortlist or rejection results, pre-placement talk invites).
        Respond ONLY with JSON: {"isPlacementRelated": true|false, "confidence": 0.0-1.0}
        No markdown, no explanation outside the JSON.
        """;

    private final OllamaClient ollamaClient;
    private final ObjectMapper mapper = new ObjectMapper();

    public ClassificationService(OllamaClient ollamaClient) {
        this.ollamaClient = ollamaClient;
    }

    public record ClassificationResult(boolean isPlacementRelated, double confidence) {}

    public ClassificationResult classify(String subject, String body) {
        String userPrompt = "Subject: " + subject + "\n\nBody:\n" + body;
        String json = ollamaClient.completeAsJson(SYSTEM_PROMPT, userPrompt);
        try {
            var node = mapper.readTree(json);
            return new ClassificationResult(
                    node.path("isPlacementRelated").asBoolean(false),
                    node.path("confidence").asDouble(0.0)
            );
        } catch (Exception e) {
            // Fail closed: if the model output couldn't be parsed, treat as "not placement mail"
            // rather than risk silently mis-filing something.
            return new ClassificationResult(false, 0.0);
        }
    }
}
