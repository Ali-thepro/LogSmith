package com.logsmith.retrieval.service;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Component
public class RestoreDocumentIdFactory {

    public String generate(
            String tenantId,
            String serviceId,
            String timestamp,
            String raw,
            String sourceObjectKey,
            long sourceLineNo
    ) {
        String material = String.join("|",
                tenantId,
                serviceId,
                timestamp,
                raw == null ? "" : raw,
                sourceObjectKey,
                String.valueOf(sourceLineNo)
        );
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(material.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 digest not available", e);
        }
    }
}
