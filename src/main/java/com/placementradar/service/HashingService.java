package com.placementradar.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Single choke point for hashing PII. Nothing in the codebase should call
 * MessageDigest directly -- always go through here, so the "clean room"
 * guarantee (PII is always hashed before it reaches storage or the LLM)
 * is enforced in one place instead of trusted to every call site.
 */
@Service
public class HashingService {

    // A per-deployment pepper, kept out of source control, strengthens the hash
    // against rainbow-table attacks even if the Mongo dump leaks.
    private final String pepper = System.getenv().getOrDefault("HASH_PEPPER", "dev-only-pepper-change-me");

    public String hash(String rawValue) {
        if (rawValue == null) return null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] result = digest.digest((rawValue + pepper).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(result);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
