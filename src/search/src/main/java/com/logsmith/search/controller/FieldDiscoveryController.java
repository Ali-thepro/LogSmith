package com.logsmith.search.controller;

import com.logsmith.search.dto.response.FieldInfo;
import com.logsmith.search.service.FieldDiscoveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
public class FieldDiscoveryController {

    private final FieldDiscoveryService fieldDiscoveryService;

    @GetMapping("/fields")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<List<FieldInfo>> getFields(@RequestParam UUID serviceId) throws Exception {
        List<FieldInfo> fields = fieldDiscoveryService.getFields(serviceId);
        return ResponseEntity.ok(fields);
    }
}
