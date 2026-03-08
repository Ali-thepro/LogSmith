package com.logsmith.core.controller;

import com.logsmith.core.dto.request.IngestionKeyRequest;
import com.logsmith.core.dto.response.IngestionKeyResponse;
import com.logsmith.core.service.IngestionKeyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/ingestion-keys")
@RequiredArgsConstructor
public class IngestionKeyController {

    private final IngestionKeyService ingestionKeyService;

    @PostMapping
    @PreAuthorize("@auth.hasPermission('ingestion_key:create')")
    public ResponseEntity<IngestionKeyResponse> createKey(@Valid @RequestBody IngestionKeyRequest request) {
        log.debug("Creating ingestion key for service: {}", request.getServiceId());
        IngestionKeyResponse response = ingestionKeyService.createIngestionKey(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/service/{serviceId}")
    @PreAuthorize("@auth.hasPermission('ingestion_key:read')")
    public ResponseEntity<List<IngestionKeyResponse>> getKeys(
            @PathVariable UUID serviceId) {
        log.debug("Getting ingestion keys for service: {}", serviceId);
        List<IngestionKeyResponse> keys = ingestionKeyService.getKeysForCurrentTenant(serviceId);
        return ResponseEntity.ok(keys);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('ingestion_key:revoke')")
    public ResponseEntity<Void> revokeKey(@PathVariable UUID id) {
        log.info("Revoking ingestion key: {}", id);
        ingestionKeyService.revokeKey(id);
        return ResponseEntity.noContent().build();
    }
}
