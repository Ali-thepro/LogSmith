package com.logsmith.search.controller;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;
import com.logsmith.search.dto.livetail.FieldFilter;
import com.logsmith.search.dto.livetail.LiveTailQueryUpdate;
import com.logsmith.search.dto.livetail.LiveTailRequest;
import com.logsmith.search.livetail.LiveTailService;
import com.logsmith.search.livetail.LiveTailSession;
import com.logsmith.shared.security.TenantContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import jakarta.servlet.http.HttpServletRequest;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/search/live-tail")
@RequiredArgsConstructor
public class LiveTailController {

    private final LiveTailService liveTailService;
    private final JsonMapper jsonMapper;

    @GetMapping
    @PreAuthorize("@auth.hasPermission('log:read')")
    public Object openStream(
            @RequestParam String serviceId,
            @RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(required = false) String levels,
            @RequestParam(required = false) String fieldFilters,
            @AuthenticationPrincipal Jwt jwt,
            HttpServletRequest httpRequest
    ) {
        String tenantId = TenantContextHolder.getTenantId();
        String userId = TenantContextHolder.getUserId();

        if (tenantId == null || userId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("error", "unauthorized",
                            "message", "Authentication required - token may have expired"));
        }

        String postgresTenantId = httpRequest.getHeader("X-Postgres-Tenant-Id");
        if (postgresTenantId == null || postgresTenantId.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("error", "missing-postgres-tenant-id",
                            "message", "X-Postgres-Tenant-Id header is required"));
        }

        List<String> levelList = parseCsv(levels);
        List<FieldFilter> filterList = parseFieldFilters(fieldFilters);

        LiveTailRequest request = new LiveTailRequest(serviceId, query, levelList, filterList);
        Instant tokenExpiresAt = jwt != null ? jwt.getExpiresAt() : null;

        LiveTailService.OpenResult result = liveTailService.open(request, tenantId, postgresTenantId.trim(), userId, tokenExpiresAt);
        return switch (result) {
            case LiveTailService.OpenResult.Success s -> s.emitter();
            case LiveTailService.OpenResult.CapExceeded c -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(HttpHeaders.RETRY_AFTER, "30")
                    .body(Map.of(
                            "error", "live-tail-cap-exceeded",
                            "scope", c.scope(),
                            "limit", c.limit(),
                            "current", c.current()));
            case LiveTailService.OpenResult.Error e -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("error", "live-tail-open-failed", "message", e.message()));
        };
    }

    @PostMapping("/{streamId}/query")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<Void> updateQuery(
            @PathVariable UUID streamId,
            @RequestBody LiveTailQueryUpdate update
    ) {
        LiveTailSession session = liveTailService.getSession(streamId);
        if (session == null) {
            return ResponseEntity.notFound().build();
        }

        String tenantId = TenantContextHolder.getTenantId();
        String userId = TenantContextHolder.getUserId();
        if (!session.getTenantId().equals(tenantId) || !session.getUserId().equals(userId)) {
            return ResponseEntity.notFound().build();
        }

        session.updateQuery(update.query(), update.levels(), update.fieldFilters());
        session.noteInteraction();
        return ResponseEntity.noContent().build();
    }

    private List<String> parseCsv(String csv) {
        if (csv == null || csv.isBlank()) return Collections.emptyList();
        return List.of(csv.split(","));
    }

    private List<FieldFilter> parseFieldFilters(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return jsonMapper.readValue(json, new TypeReference<List<FieldFilter>>() {});
        } catch (Exception e) {
            log.warn("Failed to parse fieldFilters: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
