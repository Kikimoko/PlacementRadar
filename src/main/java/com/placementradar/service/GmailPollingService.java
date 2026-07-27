package com.placementradar.service;

import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.model.Message;
import com.placementradar.repository.EmailRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Base64;
import java.util.List;

/**
 * Fetches unread mail via the Gmail API for a single user and hands each one
 * to EmailProcessingPipeline. The Gmail client itself is built per-user from
 * their stored OAuth2 refresh token -- see GoogleApiClientFactory (not shown)
 * for credential resolution; kept out of this class so polling logic stays
 * testable independent of Google auth plumbing.
 */
@Service
public class GmailPollingService {

    private static final Logger log = LoggerFactory.getLogger(GmailPollingService.class);

    private final EmailProcessingPipeline pipeline;
    private final EmailRecordRepository repository;

    public GmailPollingService(EmailProcessingPipeline pipeline, EmailRecordRepository repository) {
        this.pipeline = pipeline;
        this.repository = repository;
    }

    public void pollForUser(String userId, Gmail gmailClient) {
        try {
            List<Message> messages = gmailClient.users().messages()
                    .list("me")
                    .setQ("newer_than:1d") // only recent mail on each poll
                    .setMaxResults(50L)
                    .execute()
                    .getMessages();

            if (messages == null) return;

            for (Message summary : messages) {
                // Skip mail we've already processed (idempotent re-polling)
                if (repository.findByGmailMessageId(summary.getId()).isPresent()) continue;

                Message full = gmailClient.users().messages().get("me", summary.getId()).execute();
                String subject = extractHeader(full, "Subject");
                String body = extractPlainTextBody(full);

                var record = pipeline.process(userId, summary.getId(), subject, body);
                if (record != null) {
                    log.info("Processed placement mail from {} -> stage {}", record.getCompanyName(), record.getStage());
                }
            }
        } catch (Exception e) {
            log.error("Gmail poll failed for user {}", userId, e);
        }
    }

    private String extractHeader(Message message, String name) {
        if (message.getPayload() == null || message.getPayload().getHeaders() == null) return "";
        return message.getPayload().getHeaders().stream()
                .filter(h -> h.getName().equalsIgnoreCase(name))
                .map(h -> h.getValue())
                .findFirst()
                .orElse("");
    }

    private String extractPlainTextBody(Message message) {
        try {
            var body = message.getPayload().getBody();
            if (body != null && body.getData() != null) {
                return new String(Base64.getUrlDecoder().decode(body.getData()));
            }
            // Multipart messages: walk parts for the first text/plain part
            if (message.getPayload().getParts() != null) {
                for (var part : message.getPayload().getParts()) {
                    if ("text/plain".equals(part.getMimeType()) && part.getBody() != null && part.getBody().getData() != null) {
                        return new String(Base64.getUrlDecoder().decode(part.getBody().getData()));
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "";
    }
}
