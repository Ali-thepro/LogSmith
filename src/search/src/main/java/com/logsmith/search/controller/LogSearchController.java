package com.logsmith.search.controller;

import com.logsmith.search.dto.request.LogSearchRequest;
import com.logsmith.search.dto.response.LogEntry;
import com.logsmith.search.dto.response.LogSearchResponse;
import com.logsmith.search.service.LogSearchService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class LogSearchController {

    private final LogSearchService logSearchService;

    @PostMapping("/logs")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<LogSearchResponse> searchLogs(@Valid @RequestBody LogSearchRequest request) throws Exception {
        LogSearchResponse response = logSearchService.search(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/logs/{id}")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<LogEntry> getLogById(@PathVariable String id, @RequestParam UUID serviceId) throws Exception {
        LogEntry entry = logSearchService.getById(id, serviceId.toString());
        if (entry == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(entry);
    }
}
