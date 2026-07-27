package com.placementradar.controller;

import com.placementradar.model.EmailRecord;
import com.placementradar.repository.EmailRecordRepository;
import com.placementradar.service.EmailProcessingPipeline;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final EmailRecordRepository repository;
    private final EmailProcessingPipeline pipeline;

    public ApplicationController(EmailRecordRepository repository, EmailProcessingPipeline pipeline) {
        this.repository = repository;
        this.pipeline = pipeline;
    }

    /** Full funnel view for the dashboard: all applications for the logged-in user. */
    @GetMapping
    public List<EmailRecord> listApplications(Authentication auth) {
        return repository.findByUserId(auth.getName());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmailRecord> getApplication(@PathVariable String id, Authentication auth) {
        return repository.findById(id)
                .filter(r -> r.getUserId().equals(auth.getName()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /** Human-in-the-loop confirmation for a low-confidence extracted field. */
    @PostMapping("/{id}/fields/{fieldName}/confirm")
    public ResponseEntity<EmailRecord> confirmField(
            @PathVariable String id,
            @PathVariable String fieldName,
            @RequestBody Map<String, String> body,
            Authentication auth) {

        return repository.findById(id)
                .filter(r -> r.getUserId().equals(auth.getName()))
                .map(record -> {
                    record.getExtractedFields().stream()
                            .filter(f -> f.getFieldName().equalsIgnoreCase(fieldName))
                            .findFirst()
                            .ifPresent(f -> {
                                if (body.containsKey("correctedValue")) {
                                    f.setValue(body.get("correctedValue"));
                                }
                                f.setUserConfirmed(true);
                            });
                    var updated = pipeline.confirmFieldAndContinue(record);
                    return ResponseEntity.ok(updated);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /** Simple funnel analytics: counts per stage for the dashboard chart. */
    @GetMapping("/analytics")
    public Map<String, Long> funnelAnalytics(Authentication auth) {
        return repository.findByUserId(auth.getName()).stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        r -> r.getStage().name(),
                        java.util.stream.Collectors.counting()));
    }
}
