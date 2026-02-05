package com.logsmith.core.controller.internal;

import com.logsmith.core.dto.request.IngestionKeyRequest;
import com.logsmith.core.dto.response.IngestionKeyResponse;
import com.logsmith.core.dto.response.IngestionKeyValidationResponse;
import com.logsmith.core.service.IngestionKeyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/internal/ingestion-keys")
@RequiredArgsConstructor
public class IngestionKeyController {

    private static final String INGESTION_KEY_HEADER = "X-INGESTION-KEY";
    private final IngestionKeyService ingestionKeyService;

    @PostMapping
    public ResponseEntity<IngestionKeyResponse> createKey(@Valid @RequestBody IngestionKeyRequest request) {
        log.debug("Creating ingestion key for log service: {}", request.getLogServiceId());
        IngestionKeyResponse response = ingestionKeyService.createIngestionKey(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<IngestionKeyResponse>> getKeys() {
        log.debug("Getting ingestion keys for current tenant");
        List<IngestionKeyResponse> keys = ingestionKeyService.getKeysForCurrentTenant();
        return ResponseEntity.ok(keys);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> revokeKey(@PathVariable UUID id) {
        log.info("Revoking ingestion key: {}", id);
        ingestionKeyService.revokeKey(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/validate")
    public ResponseEntity<IngestionKeyValidationResponse> validateKey(
            @RequestHeader(INGESTION_KEY_HEADER) String key) {
        log.debug("Validating ingestion key");
        IngestionKeyValidationResponse response = ingestionKeyService.validateKey(key);
        return ResponseEntity.ok(response);
    }
}
