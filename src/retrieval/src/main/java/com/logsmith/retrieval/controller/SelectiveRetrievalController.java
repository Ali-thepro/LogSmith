package com.logsmith.retrieval.controller;

import com.logsmith.retrieval.dto.request.CreateRetrievalJobRequest;
import com.logsmith.retrieval.dto.request.RetrievalSearchRequest;
import com.logsmith.retrieval.dto.response.RetrievalJobListResponse;
import com.logsmith.retrieval.dto.response.RetrievalJobResponse;
import com.logsmith.retrieval.dto.response.RetrievalSearchResponse;
import com.logsmith.retrieval.service.SelectiveRetrievalJobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/selective-retrieval")
@RequiredArgsConstructor
public class SelectiveRetrievalController {

    private final SelectiveRetrievalJobService jobService;

    @PostMapping("/jobs")
    @PreAuthorize("@auth.hasPermission('retrieval:restore')")
    public ResponseEntity<RetrievalJobResponse> create(@Valid @RequestBody CreateRetrievalJobRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(jobService.create(request));
    }

    @GetMapping("/jobs/{jobId}")
    @PreAuthorize("@auth.hasPermission('retrieval:read')")
    public ResponseEntity<RetrievalJobResponse> get(@PathVariable UUID jobId) {
        return ResponseEntity.ok(jobService.get(jobId));
    }

    @GetMapping("/jobs")
    @PreAuthorize("@auth.hasPermission('retrieval:read')")
    public ResponseEntity<RetrievalJobListResponse> list(
            @RequestParam(required = false) UUID serviceId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(jobService.list(serviceId, status, page, size));
    }

    @PostMapping("/jobs/{jobId}/cancel")
    @PreAuthorize("@auth.hasPermission('retrieval:read')")
    public ResponseEntity<RetrievalJobResponse> cancel(@PathVariable UUID jobId) {
        return ResponseEntity.ok(jobService.cancel(jobId));
    }

    @PostMapping("/jobs/{jobId}/search")
    @PreAuthorize("@auth.hasPermission('retrieval:read')")
    public ResponseEntity<RetrievalSearchResponse> search(@PathVariable UUID jobId,
                                                          @RequestBody RetrievalSearchRequest request) {
        return ResponseEntity.ok(jobService.search(jobId, request));
    }
}
