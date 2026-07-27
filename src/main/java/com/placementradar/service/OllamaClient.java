package com.placementradar.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

/**
 * Talks to a locally-running Ollama instance (e.g. `ollama run qwen3.6:8b`).
 * This is the privacy boundary of the whole system: email content never
 * leaves this box to reach a third-party LLM API.
 */
@Service
public class OllamaClient {

    private final RestClient restClient;
    private final String model;
    private final ObjectMapper mapper = new ObjectMapper();

    public OllamaClient(
            @Value("${placementradar.llm.ollama-base-url}") String baseUrl,
            @Value("${placementradar.llm.model}") String model) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.model = model;
    }

    /**
     * Sends a prompt and expects a raw JSON string back (we instruct the model,
     * in the prompt itself, to respond with JSON only -- no markdown fences, no preamble).
     */
    public String completeAsJson(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
                "model", model,
                "stream", false,
                "format", "json",
                "messages", new Object[]{
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                }
        );

        String response = restClient.post()
                .uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .body(body)
                .retrieve()
                .body(String.class);

        try {
            JsonNode root = mapper.readTree(response);
            return root.path("message").path("content").asText();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to parse Ollama response: " + response, e);
        }
    }
}
