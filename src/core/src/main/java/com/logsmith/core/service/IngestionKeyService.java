package com.logsmith.core.service;

import com.logsmith.core.dto.request.IngestionKeyRequest;
import com.logsmith.core.dto.response.IngestionKeyResponse;
import com.logsmith.core.dto.response.IngestionKeyValidationResponse;
import com.logsmith.core.entity.IngestionKey;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.IngestionKeyRepository;
import com.logsmith.core.repository.LogServiceRepository;
import com.logsmith.core.repository.ParserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class IngestionKeyService {

    private static final String KEY_PREFIX = "lsk_";
    private static final int API_KEY_BYTES = 32;
    /** Number of leading characters stored as non-secret prefix for "Your key starting with ..." display. */
    private static final int DISPLAY_PREFIX_LENGTH = 8;
    private static final String HASH_ALGORITHM = "SHA-256";

    private final IngestionKeyRepository ingestionKeyRepository;
    private final LogServiceRepository logServiceRepository;
    private final ParserProfileRepository parserProfileRepository;
    private final TenantService tenantService;

    @Transactional
    public IngestionKeyResponse createIngestionKey(IngestionKeyRequest request) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        LogService logService = logServiceRepository.findById(request.getServiceId())
                .orElseThrow(() -> new ApiException(ErrorCode.SERVICE_NOT_FOUND));
        if (!logService.getTenant().getId().equals(tenant.getId())) {
            throw new ApiException(ErrorCode.SERVICE_NOT_FOUND);
        }

        String plainKey = generateApiKey();
        String keyPrefix = plainKey.substring(0, Math.min(DISPLAY_PREFIX_LENGTH, plainKey.length()));
        String keyHash = hash(plainKey);
        // Store only prefix + hash; full key is returned once and never persisted.
        IngestionKey key = IngestionKey.builder()
                .tenant(tenant)
                .logService(logService)
                .name(request.getName())
                .keyPrefix(keyPrefix)
                .keyHash(keyHash)
                .build();
        key = ingestionKeyRepository.save(key);

        log.info("Created ingestion key for tenant: {} service: {}", tenant.getId(), logService.getId());
        return IngestionKeyResponse.builder()
                .id(key.getId())
                .name(key.getName())
                .key(plainKey)
                .keyPrefix(keyPrefix)
                .serviceId(logService.getId())
                .createdAt(key.getCreatedAt())
                .build();
    }

    @Transactional(readOnly = true)
    public IngestionKeyValidationResponse validateKey(String plainKey) {
        if (plainKey == null || plainKey.isBlank()) {
            throw new ApiException(ErrorCode.UNAUTHORIZED, "Ingestion key is required");
        }
        String keyHash = hash(plainKey);
        IngestionKey key = ingestionKeyRepository.findByKeyHash(keyHash)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHORIZED, "Invalid ingestion key"));
        LogService logService = key.getLogService();
        // Key is per service; derive a parser profile for that service to send back to ingest
        Optional<ParserProfile> firstProfile = parserProfileRepository.findByLogService(logService).stream().findFirst();
        return IngestionKeyValidationResponse.builder()
                .tenantId(key.getTenant().getId())
                .serviceId(logService.getId())
                .parserProfileId(firstProfile.map(ParserProfile::getId).orElse(null))
                .build();
    }

    @Transactional(readOnly = true)
    public List<IngestionKeyResponse> getKeysForCurrentTenant(UUID serviceId) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        List<IngestionKey> keys = (serviceId != null)
                ? ingestionKeyRepository.findByTenantAndLogServiceId(tenant, serviceId)
                : ingestionKeyRepository.findByTenant(tenant);
        return keys.stream()
                .map(k -> IngestionKeyResponse.builder()
                        .id(k.getId())
                        .name(k.getName())
                        .key(null)
                        .keyPrefix(k.getKeyPrefix())
                        .serviceId(k.getLogService().getId())
                        .createdAt(k.getCreatedAt())
                        .build())
                .toList();
    }

    @Transactional
    public void revokeKey(UUID keyId) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        IngestionKey key = ingestionKeyRepository.findById(keyId)
                .orElseThrow(() -> new ApiException(ErrorCode.INGESTION_KEY_NOT_FOUND));
        if (!key.getTenant().getId().equals(tenant.getId())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        ingestionKeyRepository.delete(key);
        log.info("Deleted ingestion key: {}", keyId);
    }

    // Generates a cryptographically secure API key: lsk_ + 64 hex chars (32 bytes from SecureRandom)
    private static String generateApiKey() {
        SecureRandom random = new SecureRandom();
        byte[] bytes = new byte[API_KEY_BYTES];
        random.nextBytes(bytes);
        return KEY_PREFIX + HexFormat.of().formatHex(bytes);
    }

    private static String hash(String plain) {
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            byte[] hashBytes = digest.digest(plain.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hashBytes.length * 2);
            for (byte b : hashBytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}
