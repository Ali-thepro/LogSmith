package com.logsmith.core.controller.internal;

import com.logsmith.core.dto.response.IngestionKeyValidationResponse;
import com.logsmith.core.service.IngestionKeyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/internal/ingestion-keys")
@RequiredArgsConstructor
public class InternalIngestionKeyController {

    private static final String INGESTION_KEY_HEADER = "X-INGESTION-KEY";
    private final IngestionKeyService ingestionKeyService;

    @GetMapping("/validate")
    public ResponseEntity<IngestionKeyValidationResponse> validateKey(
            @RequestHeader(INGESTION_KEY_HEADER) String key) {
        log.debug("Validating ingestion key");
        IngestionKeyValidationResponse response = ingestionKeyService.validateKey(key);
        return ResponseEntity.ok(response);
    }
}
